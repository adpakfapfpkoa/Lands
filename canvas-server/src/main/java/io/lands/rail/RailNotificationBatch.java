/*
 * Based on RailOptimization, licensed under GPL-3.0
 * https://github.com/EasterGhost/RailOptimization (963fee2)
 * Changed for region threading and Bukkit events, see package-info.java
 */
package io.lands.rail;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.redstone.CollectingNeighborUpdater;
import net.minecraft.world.level.redstone.NeighborUpdater;

import org.jspecify.annotations.Nullable;

public final class RailNotificationBatch implements CollectingNeighborUpdater.NeighborUpdates {
    private static final byte NC = 0;
    private static final byte PP = 1;
    private static final byte SINGLE_NC = 2;
    private static final Direction[] SHAPE_ORDER = { Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH, Direction.DOWN, Direction.UP };
    private final ArrayDeque<RailNotificationBatch> pool; // the one of the region this was created in
    private final long[] positions;
    private final BlockState[] shapes;
    private final byte[] kinds;
    private final byte[] directionMasks;
    private final int[] neighborOffsets = new int[NeighborUpdater.UPDATE_ORDER.length];
    private long[] seenBits;
    private Block source;
    private int size;
    private int cost;
    private int current;
    private int directionIndex;
    private @Nullable BlockPos origin;
    private boolean eastWest;
    private int minColumn;
    private int columnStride;
    private int minY;
    private int perpendicular;

    private RailNotificationBatch(ArrayDeque<RailNotificationBatch> pool) {
        this.pool = pool;
        int railCount = RailPath.POWER_LIMIT * 2 + 1;
        int capacity = railCount * 4 + 2;
        positions = new long[capacity];
        shapes = new BlockState[capacity];
        kinds = new byte[capacity];
        directionMasks = new byte[capacity];
        seenBits = new long[((railCount + 2) * 15 + 63) >>> 6];
    }

    static void enqueue(Level level, CollectingNeighborUpdater updater, RailShape shape, RailUpdateContext context) {
        RailChangeList changes = context.changeList;
        RailNotificationBatch batch = context.batchPool.pollFirst();
        if (batch == null)
            batch = new RailNotificationBatch(context.batchPool);
        batch.size = batch.cost = batch.current = batch.directionIndex = 0;
        batch.origin = null;
        batch.prepareColumns(shape, changes);
        batch.plan(level, context.firstCount, context.secondCount, changes);
        // this may run the updates immediately, so the context can be used by other updates from here
        updater.lands$enqueue(batch.firstPosition(), batch, batch.cost);
    }

    private void plan(Level level, int firstCount, int secondCount, RailChangeList changes) {
        int secondStart = firstCount + 1;
        int secondEnd = firstCount + secondCount;
        boolean endpoint = !changes.hasSlope() && firstCount == 0 && secondCount > 0;
        source = changes.state(0).getBlock();
        long sourcePosition = changes.position(0);
        if (eastWest) {
            for (int index = firstCount; index >= 1; --index)
                rail(level, changes, index);
            if (endpoint)
                single(sourcePosition, Direction.WEST);
            for (int index = secondEnd; index >= secondStart; --index)
                rail(level, changes, index);
            appendNeighbors(level, sourcePosition, endpoint ? Direction.WEST : null);
        } else {
            appendNeighbors(level, sourcePosition, endpoint ? Direction.SOUTH : null);
            branch(level, changes, secondStart, secondEnd);
            if (endpoint)
                single(sourcePosition, Direction.SOUTH);
            branch(level, changes, 1, firstCount);
        }
        shape(changes, 0);
        support(level, changes, 0);
    }

    private void branch(Level level, RailChangeList changes, int start, int end) {
        for (int index = start; index <= end; ++index)
            appendNeighbors(level, changes.position(index), null);
        for (int index = end; index >= start; --index) {
            shape(changes, index);
            support(level, changes, index);
        }
    }

    private void rail(Level level, RailChangeList changes, int index) {
        appendNeighbors(level, changes.position(index), null);
        shape(changes, index);
        support(level, changes, index);
    }

    private void support(Level level, RailChangeList changes, int index) {
        long position = changes.position(index);
        appendNeighbors(level, BlockPos.asLong(BlockPos.getX(position), BlockPos.getY(position) - 1, BlockPos.getZ(position)), null);
        if (changes.isAscending(index)) {
            appendNeighbors(level, BlockPos.asLong(BlockPos.getX(position), BlockPos.getY(position) + 1, BlockPos.getZ(position)), null);
        }
    }

    private void appendNeighbors(Level level, long position, @Nullable Direction skipped) {
        ++cost;
        int mask = 0;
        int originIndex = bitIndex(position);
        for (int index = 0; index < NeighborUpdater.UPDATE_ORDER.length; ++index) {
            Direction direction = NeighborUpdater.UPDATE_ORDER[index];
            if (direction == skipped)
                continue;
            if (!duplicate(originIndex + neighborOffsets[index]))
                mask |= 1 << index;
        }
        if (mask == 0)
            return;
        positions[size] = position;
        kinds[size] = NC;
        directionMasks[size++] = (byte) mask;
    }

    private void shape(RailChangeList changes, int index) {
        positions[size] = changes.position(index);
        shapes[size] = changes.target(index);
        kinds[size++] = PP;
        cost += SHAPE_ORDER.length;
    }

    private void single(long position, Direction direction) {
        ++cost;
        long target = BlockPos.asLong(BlockPos.getX(position) + direction.getStepX(), BlockPos.getY(position), BlockPos.getZ(position) + direction.getStepZ());
        if (duplicate(bitIndex(target)))
            return;
        positions[size] = target;
        kinds[size++] = SINGLE_NC;
    }

    private BlockPos firstPosition() {
        return BlockPos.of(positions[0]);
    }

    @Override
    public boolean runNext(Level level) {
        if (origin == null)
            origin = BlockPos.of(positions[current]);
        byte kind = kinds[current];
        if (kind == PP) {
            if (directionIndex == 0 && isPhysicsCancelled(level)) {
                directionIndex = SHAPE_ORDER.length;
            } else {
                Direction direction = SHAPE_ORDER[directionIndex++];
                BlockPos target = origin.relative(direction);
                if (level.getBlockStateIfLoaded(target) != null) { // block updates in unloaded chunks
                    NeighborUpdater.executeShapeUpdate(level, direction.getOpposite(), target, origin, shapes[current],
                            Block.UPDATE_CLIENTS, Block.UPDATE_LIMIT - 1);
                }
            }
        } else {
            BlockPos target;
            if (kind == SINGLE_NC) {
                target = origin;
                directionIndex = NeighborUpdater.UPDATE_ORDER.length;
            } else {
                int mask = directionMasks[current];
                Direction direction = NeighborUpdater.UPDATE_ORDER[Integer.numberOfTrailingZeros(mask)];
                directionMasks[current] = (byte) (mask & (mask - 1));
                target = origin.relative(direction);
                directionIndex = directionMasks[current] == 0 ? NeighborUpdater.UPDATE_ORDER.length : 0;
            }
            BlockState targetState = level.getBlockStateIfLoaded(target);
            if (targetState != null) { // block updates in unloaded chunks
                NeighborUpdater.executeUpdate(level, targetState, target, source, null, false, origin);
            }
        }
        if (directionIndex == NeighborUpdater.UPDATE_ORDER.length) {
            ++current;
            directionIndex = 0;
            origin = null;
        }
        boolean more = current < size;
        if (!more)
            release();
        return more;
    }

    // same event as in Level#notifyAndUpdatePhysics
    private boolean isPhysicsCancelled(Level level) {
        return level.getCurrentWorldData().hasPhysicsEvent
                && !new org.bukkit.event.block.BlockPhysicsEvent(org.bukkit.craftbukkit.block.CraftBlock.at(level, origin), shapes[current].asBlockData()).callEvent();
    }

    private int bitIndex(long position) {
        int column = (eastWest ? BlockPos.getX(position) : BlockPos.getZ(position)) - minColumn;
        int lateral = (eastWest ? BlockPos.getZ(position) : BlockPos.getX(position)) - perpendicular + 1;
        return column * columnStride + (BlockPos.getY(position) - minY) * 3 + lateral;
    }

    private boolean duplicate(int bitIndex) {
        int word = bitIndex >>> 6;
        long bit = 1L << bitIndex;
        long previous = seenBits[word];
        seenBits[word] = previous | bit;
        return (previous & bit) != 0;
    }

    private void prepareColumns(RailShape shape, RailChangeList changes) {
        eastWest = RailPath.RAIL_AXIS[shape.ordinal()] == RailPath.AXIS_EAST_WEST;
        long origin = changes.position(0);
        perpendicular = eastWest ? BlockPos.getZ(origin) : BlockPos.getX(origin);
        int minimum = eastWest ? BlockPos.getX(origin) : BlockPos.getZ(origin);
        int maximum = minimum;
        minY = BlockPos.getY(origin);
        int maxY = minY;
        for (int index = 1; index < changes.size(); ++index) {
            long position = changes.position(index);
            int coordinate = eastWest ? BlockPos.getX(position) : BlockPos.getZ(position);
            minimum = Math.min(minimum, coordinate);
            maximum = Math.max(maximum, coordinate);
            minY = Math.min(minY, BlockPos.getY(position));
            maxY = Math.max(maxY, BlockPos.getY(position));
        }
        int columns = maximum - minimum + 3;
        minColumn = minimum - 1;
        columnStride = (maxY - minY + 5) * 3;
        minY -= 2;
        int xStride = eastWest ? columnStride : 1;
        int zStride = eastWest ? 1 : columnStride;
        for (int index = 0; index < neighborOffsets.length; ++index) {
            Direction direction = NeighborUpdater.UPDATE_ORDER[index];
            neighborOffsets[index] = direction.getStepX() * xStride + direction.getStepY() * 3 + direction.getStepZ() * zStride;
        }
        int words = (columns * columnStride + 63) >>> 6;
        if (seenBits.length < words)
            seenBits = new long[words];
        else
            Arrays.fill(seenBits, 0, words, 0L);
    }

    private void release() {
        Arrays.fill(shapes, 0, size, null);
        if (pool.size() < 4)
            pool.addFirst(this);
    }

    @Override
    public void forEachUpdatedPos(Consumer<BlockPos> output) {
        BlockPos source = BlockPos.of(positions[current]);
        if (kinds[current] == SINGLE_NC) {
            output.accept(source);
        } else if (kinds[current] == PP) {
            for (int index = directionIndex; index < SHAPE_ORDER.length; ++index)
                output.accept(source.relative(SHAPE_ORDER[index]));
        } else {
            for (int mask = directionMasks[current]; mask != 0; mask &= mask - 1) {
                output.accept(source.relative(NeighborUpdater.UPDATE_ORDER[Integer.numberOfTrailingZeros(mask)]));
            }
        }
    }
}
