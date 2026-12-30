/*
 * Based on RailOptimization, licensed under GPL-3.0
 * https://github.com/EasterGhost/RailOptimization (963fee2)
 * Changed for region threading and Bukkit events, see package-info.java
 */
package io.lands.rail;

import ca.spottedleaf.moonrise.common.util.TickThread;
import io.lands.LandsConfiguration;
import io.papermc.paper.threadedregions.RegionizedWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.event.block.BlockRedstoneEvent;

public final class RailOptimization {
    /** Not final to allow comparing with vanilla while the server is running */
    public static volatile boolean enabled = LandsConfiguration.get().railOptimization();

    private static final int WRITE_FLAGS = Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Rails up to twice the limit away may be checked, and blocks up to two blocks away from those for signals */
    private static final int REACH = RailPath.POWER_LIMIT * 2 + 2;
    private static final int SIDE_REACH = 2;
    /** Same distance as vanilla block updates have to the edge of a region */
    private static final int REGION_EDGE = 25;
    private static final int MAX_TASKS = (RailPath.POWER_LIMIT * 2 + 1) * 9 + 2;

    private RailOptimization() {
    }

    /**
     * @return whether the update was handled, vanilla logic must be used otherwise
     */
    public static boolean tryUpdateState(PoweredRailBlock self, BlockState state, Level level, BlockPos pos, Block sourceBlock) {
        if (!enabled || self != Blocks.POWERED_RAIL && self != Blocks.ACTIVATOR_RAIL) {
            return false;
        }

        RegionizedWorldData worldData = level.getCurrentWorldData();
        if (worldData.captureBlockStates || worldData.captureTreeGeneration) {
            return false;
        }

        RailUpdateContext context = worldData.lands$railUpdateContext;
        if (context == null) {
            worldData.lands$railUpdateContext = context = new RailUpdateContext();
        }
        long tick = level.getGameTime();
        if (context.inUse || context.vanillaUntilTick == tick) {
            return false;
        }

        boolean powered = RailPath.isPowered(state);
        if (context.memo.isConfirmed(pos.asLong(), powered, worldData.lands$blockChanges, tick) && canReuseConfirmedState(self, sourceBlock)) {
            return true;
        }

        context.inUse = true;
        try {
            context.reset();
            if (!plan(self, state, level, pos, powered, context, worldData, tick)) {
                return false;
            }
            if (context.changeList.size() == 0) {
                return true;
            }
            if (!callEvents(level, context, worldData, tick)) {
                // same as vanilla if only the change of this rail was cancelled
                return context.changeList.size() == 0;
            }
            write(level, context, worldData, tick);
        } finally {
            context.inUse = false;
        }
        RailNotificationBatch.enqueue(level, worldData.neighborUpdater, RailPath.railShape(state), context);
        return true;
    }

    // these may change their signal without changing the block state
    private static boolean canReuseConfirmedState(PoweredRailBlock self, Block sourceBlock) {
        if (sourceBlock == self) {
            return true;
        }
        BlockState sourceState = sourceBlock.defaultBlockState();
        return !sourceState.hasBlockEntity() && !sourceState.isSignalSource() && !sourceState.hasAnalogOutputSignal();
    }

    /**
     * Adds all rails which have to be changed to the change list, without changing anything
     *
     * @return false if vanilla logic must be used
     */
    private static boolean plan(PoweredRailBlock self, BlockState state, Level level, BlockPos pos, boolean powered, RailUpdateContext context,
                                RegionizedWorldData worldData, long tick) {
        boolean directlyPowered = context.hasNeighborSignal(level, pos);
        if (powered && directlyPowered) {
            return true;
        }
        if (!worldData.neighborUpdater.lands$canEnqueue(MAX_TASKS)
            || level.enabledFeatures().contains(FeatureFlags.REDSTONE_EXPERIMENTS)
            || !canAccessLine(level, pos, state)) {
            return false;
        }

        if (powered) {
            int plan = RailDepowerPlanner.findSupplyOrPlan(self, level, pos, state, context);
            if (plan >= 0) {
                RailLaneUpdater.planDepowering(self, level, pos, state, context, plan >>> 8, plan & 255);
                return true;
            }
            if (plan == RailDepowerPlanner.KEEP_POWERED) {
                context.memo.confirm(pos.asLong(), true, worldData.lands$blockChanges, tick);
                return true;
            }
        }

        boolean shouldBePowered = directlyPowered
            || RailSignalSearcher.findPoweredRailSignalFaster(self, level, pos, state, true, 0, context)
            || RailSignalSearcher.findPoweredRailSignalFaster(self, level, pos, state, false, 0, context);
        if (shouldBePowered == powered) {
            context.memo.confirm(pos.asLong(), powered, worldData.lands$blockChanges, tick);
        } else if (shouldBePowered) {
            RailLaneUpdater.planPowering(self, level, pos, state, context, directlyPowered);
        } else {
            RailLaneUpdater.planDepowering(self, level, pos, state, context, -1, -1);
        }
        return true;
    }

    /**
     * Vanilla checks this for each rail. Do it once for all blocks which may be accessed, and leave the edges to vanilla.
     */
    private static boolean canAccessLine(Level level, BlockPos pos, BlockState state) {
        boolean eastWest = RailPath.RAIL_AXIS[RailPath.railShape(state).ordinal()] == RailPath.AXIS_EAST_WEST;
        int reachX = eastWest ? REACH : SIDE_REACH;
        int reachZ = eastWest ? SIDE_REACH : REACH;
        int x = pos.getX();
        int z = pos.getZ();
        if (!TickThread.isTickThreadFor(
            level, (x - reachX - REGION_EDGE) >> 4, (z - reachZ - REGION_EDGE) >> 4, (x + reachX + REGION_EDGE) >> 4, (z + reachZ + REGION_EDGE) >> 4
        )) {
            return false;
        }
        for (int chunkX = (x - reachX) >> 4, maxX = (x + reachX) >> 4; chunkX <= maxX; ++chunkX) {
            for (int chunkZ = (z - reachZ) >> 4, maxZ = (z + reachZ) >> 4; chunkZ <= maxZ; ++chunkZ) {
                if (level.getChunkIfLoaded(chunkX, chunkZ) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean callEvents(Level level, RailUpdateContext context, RegionizedWorldData worldData, long tick) {
        if (BlockRedstoneEvent.getHandlerList().getRegisteredListeners().length == 0) {
            return true;
        }
        RailChangeList changes = context.changeList;
        long blockChanges = worldData.lands$blockChanges;
        for (int index = 0; index < changes.size(); ++index) {
            boolean cancelled = !CraftEventFactory.callBinaryRedstoneChange(level, BlockPos.of(changes.position(index)), RailPath.isPowered(changes.target(index)));
            if (cancelled || worldData.lands$blockChanges != blockChanges) {
                if (index == 0 && cancelled) {
                    changes.reset();
                } else {
                    context.vanillaUntilTick = tick;
                }
                return false;
            }
        }
        return true;
    }

    private static void write(Level level, RailUpdateContext context, RegionizedWorldData worldData, long tick) {
        RailChangeList changes = context.changeList;
        for (int index = 0; index < changes.size(); ++index) {
            level.setBlock(BlockPos.of(changes.position(index)), changes.target(index), WRITE_FLAGS);
        }
        // the state of each of them was determined with all of these changes applied
        for (int index = 0; index < changes.size(); ++index) {
            context.memo.confirm(changes.position(index), RailPath.isPowered(changes.target(index)), worldData.lands$blockChanges, tick);
        }
    }
}
