/*
 * Based on RailOptimization, licensed under GPL-3.0
 * https://github.com/EasterGhost/RailOptimization (963fee2)
 * Changed for region threading and Bukkit events, see package-info.java
 */
package io.lands.rail;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;

final class RailLaneUpdater {

    private RailLaneUpdater() {
    }

    static void planPowering(PoweredRailBlock self, Level level, BlockPos pos, BlockState state, RailUpdateContext context, boolean directlyPowered) {
        context.beginPlanning(false);
        context.queue(pos, state, true);
        context.firstCount = setRailPositionsPower(self, level, pos, state, context, true, directlyPowered);
        context.secondCount = setRailPositionsPower(self, level, pos, state, context, false, directlyPowered);
    }

    static void planDepowering(PoweredRailBlock self, Level level, BlockPos pos, BlockState state, RailUpdateContext context, int firstPlan, int secondPlan) {
        context.beginPlanning(true);
        context.queue(pos, state, false);
        context.firstCount = firstPlan < 0 ? setRailPositionsDePower(self, level, pos, state, true, context)
                : queueConnectedRailsToDepower(firstPlan, context, 0);
        context.secondCount = secondPlan < 0 ? setRailPositionsDePower(self, level, pos, state, false, context)
                : queueConnectedRailsToDepower(secondPlan, context, RailPath.POWER_LIMIT);
    }

    private static int setRailPositionsPower(PoweredRailBlock self, Level world, BlockPos pos, BlockState sourceState, RailUpdateContext context,
            boolean forward, boolean directlyPowered) {
        int count = 0;
        MutableBlockPos cursor = context.railCursor;
        cursor.set(pos.getX(), pos.getY(), pos.getZ());
        BlockState previousState = sourceState;
        int sourceShape = RailPath.railData(sourceState) & RailPath.SHAPE_MASK;
        int directFlatOrdinal = directlyPowered && (sourceShape == RailShape.EAST_WEST.ordinal() || sourceShape == RailShape.NORTH_SOUTH.ordinal())
                ? sourceShape : -1;
        boolean directPath = directlyPowered;

        for (int i = 1; i <= RailPath.POWER_LIMIT; ++i) {
            int previousY = cursor.getY();
            BlockState state = RailPath.findNextRailState(self, world, cursor, previousState, forward, context);
            if (state == null || RailPath.isPowered(state)) {
                break;
            }

            boolean continuesDirectFlatPath = directFlatOrdinal >= 0 && cursor.getY() == previousY
                    && (RailPath.railData(state) & RailPath.SHAPE_MASK) == directFlatOrdinal;
            if (!continuesDirectFlatPath) {
                directFlatOrdinal = -1;
            }
            boolean continuesDirectPath = directPath
                    && (continuesDirectFlatPath || RailPath.connectsBackTo(self, world, cursor, state, forward, previousY, previousState, context));
            if (!continuesDirectPath) {
                directPath = false;
            }

            if (!continuesDirectPath && !(context.hasNeighborSignal(world, cursor) ||
                    RailSignalSearcher.findPoweredRailSignalFaster(self, world, cursor, state, true, 0, context) ||
                    RailSignalSearcher.findPoweredRailSignalFaster(self, world, cursor, state, false, 0, context))) {
                break;
            }

            context.queue(cursor, state, true);
            previousState = state;
            count++;
        }

        return count;
    }

    private static int setRailPositionsDePower(PoweredRailBlock self, Level world, BlockPos pos, BlockState sourceState, boolean forward,
            RailUpdateContext context) {
        RailShape sourceShape = RailPath.railShape(sourceState);
        int straightCount = RailSignalSearcher.countStraightRailsToDepower(self, world, pos, sourceShape, forward, context);
        if (straightCount != RailSignalSearcher.COMPLEX_PATH) {
            return queueStraightRailsToDepower(pos, sourceShape, forward, straightCount, context);
        }
        int connectedCount = RailSignalSearcher.countConnectedRailsToDepower(self, world, pos, sourceState, forward, context);
        if (connectedCount != RailSignalSearcher.COMPLEX_PATH) {
            return queueConnectedRailsToDepower(connectedCount, context, 0);
        }

        int count = 0;
        MutableBlockPos cursor = context.railCursor;
        cursor.set(pos.getX(), pos.getY(), pos.getZ());
        BlockState previousState = sourceState;

        for (int i = 1; i <= RailPath.POWER_LIMIT; ++i) {
            BlockState state = RailPath.findNextRailState(self, world, cursor, previousState, forward, context);
            if (state == null) {
                break;
            }

            if (!RailPath.isPowered(state) || context.hasNeighborSignal(world, cursor) ||
                    RailSignalSearcher.findPoweredRailSignalFaster(self, world, cursor, state, true, 0, context) ||
                    RailSignalSearcher.findPoweredRailSignalFaster(self, world, cursor, state, false, 0, context)) {
                break;
            }

            context.queue(cursor, state, false);
            previousState = state;
            count++;
        }

        return count;
    }

    private static int queueConnectedRailsToDepower(int count, RailUpdateContext context, int offset) {
        MutableBlockPos cursor = context.railCursor;
        for (int index = 0; index < count; ++index) {
            long position = context.connectedRailPositions[offset + index];
            cursor.set(BlockPos.getX(position), BlockPos.getY(position), BlockPos.getZ(position));
            context.queue(cursor, context.straightRailStates[offset + index], false);
        }
        return count;
    }

    private static int queueStraightRailsToDepower(BlockPos pos, RailShape railShape, boolean forward, int count, RailUpdateContext context) {
        int stepIndex = (railShape.ordinal() << 1) | (forward ? 0 : 1);
        int stepX = RailPath.STEP_X[stepIndex];
        int stepY = RailPath.STEP_Y[stepIndex];
        int stepZ = RailPath.STEP_Z[stepIndex];
        MutableBlockPos cursor = context.railCursor;
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();

        for (int index = 0; index < count; ++index) {
            x += stepX;
            y += stepY;
            z += stepZ;
            cursor.set(x, y, z);
            context.queue(cursor, context.straightRailStates[index], false);
        }
        return count;
    }
}
