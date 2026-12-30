/*
 * Based on RailOptimization, licensed under GPL-3.0
 * https://github.com/EasterGhost/RailOptimization (963fee2)
 * Changed for region threading and Bukkit events, see package-info.java
 */
package io.lands.rail;

import java.util.ArrayDeque;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * State of rail updates in a region, reused for each update.
 */
public final class RailUpdateContext {
    final RailSearchCache searchCache = new RailSearchCache();
    final RailUpdateMemo memo = new RailUpdateMemo();
    final RailChangeList changeList = new RailChangeList(RailPath.POWER_LIMIT * 2 + 1);
    final ArrayDeque<RailNotificationBatch> batchPool = new ArrayDeque<>();
    final MutableBlockPos railCursor = new MutableBlockPos();
    final MutableBlockPos scratchPos = new MutableBlockPos();
    final BlockState[] straightRailStates = new BlockState[RailPath.POWER_LIMIT * 2];
    final long[] connectedRailPositions = new long[RailPath.POWER_LIMIT * 2];
    long pendingConnectionChecks;
    int firstCount;
    int secondCount;
    boolean inUse;
    // plugins cancelled or changed something in this tick, so don't try to change multiple rails at once
    long vanillaUntilTick = Long.MIN_VALUE;
    private boolean cachePoweredSearchResults;
    private boolean planning;

    void reset() {
        searchCache.clear();
        changeList.reset();
        cachePoweredSearchResults = true;
        planning = false;
        firstCount = secondCount = 0;
    }

    boolean hasNeighborSignal(Level level, BlockPos pos) {
        long position = pos.asLong();
        int entry = searchCache.directSignalEntry(position);
        byte cached = searchCache.entryState(entry);
        if (cached != RailSearchCache.CHECKED_UNKNOWN) {
            return cached == RailSearchCache.CHECKED_POWERED;
        }

        boolean powered = level.hasNeighborSignal(pos);
        searchCache.putDirectSignal(position, entry, powered ? RailSearchCache.CHECKED_POWERED : RailSearchCache.CHECKED_BLOCKED);
        return powered;
    }

    BlockState getBlockState(Level level, BlockPos pos) {
        if (planning) {
            BlockState pending = pendingState(pos);
            if (pending != null) {
                return pending;
            }
        }
        return level.getBlockState(pos);
    }

    private @Nullable BlockState pendingState(BlockPos pos) {
        long position = pos.asLong();
        for (int index = changeList.size() - 1; index >= 0; --index) {
            if (changeList.position(index) == position) {
                return changeList.target(index);
            }
        }
        return null;
    }

    void queue(BlockPos pos, BlockState previous, boolean powered) {
        changeList.add(pos, previous, previous.setValue(PoweredRailBlock.POWERED, powered));
    }

    int getPoweredSearchCost(long position, byte flags) {
        return searchCache.getPoweredSearchCost(position, flags);
    }

    void cachePoweredSearchCost(long position, byte flags, int searchCost) {
        if (cachePoweredSearchResults) {
            searchCache.putPoweredSearchCost(position, flags, searchCost);
        }
    }

    void beginPlanning(boolean depowering) {
        planning = true;
        if (depowering) {
            // rails which were a source of power before may be changed by this
            searchCache.advanceSearchGeneration();
            cachePoweredSearchResults = false;
        }
    }
}
