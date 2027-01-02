package io.lands.lithium;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicReferenceArray;
import net.minecraft.core.BlockPos;

/**
 * Remembers the order of {@link BlockPos#withinBoxByManhattanDistance} for small boxes, so it isn't worked out again
 * for each search. Shared by all regions.
 * <p>
 * Based on the iterate outwards cache of Lithium by 2No2Name, SuperCoder7979 and Gegy1000, LGPL-3.0, as ported by
 * Leaf.
 */
public final class IterateOutwardsCache {

    // larger boxes are rare, and not caching them keeps the memory use small
    private static final int MAX_REACH = 8;
    private static final int SIZE = MAX_REACH + 1;
    private static final AtomicReferenceArray<long[]> OFFSETS = new AtomicReferenceArray<>(SIZE * SIZE * SIZE);

    private IterateOutwardsCache() {
    }

    public static boolean isCached(final int reachX, final int reachY, final int reachZ) {
        return reachX >= 0 && reachX <= MAX_REACH
            && reachY >= 0 && reachY <= MAX_REACH
            && reachZ >= 0 && reachZ <= MAX_REACH;
    }

    /**
     * Like vanilla, each iterator returns the same mutable position for all steps
     */
    public static Iterable<BlockPos> iterate(final BlockPos origin, final int reachX, final int reachY, final int reachZ) {
        final long[] offsets = offsets(reachX, reachY, reachZ);
        // the origin may be mutable and change before the iteration
        final int originX = origin.getX();
        final int originY = origin.getY();
        final int originZ = origin.getZ();

        return () -> new Iterator<>() {
            private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            private int index;

            @Override
            public boolean hasNext() {
                return this.index < offsets.length;
            }

            @Override
            public BlockPos next() {
                if (this.index >= offsets.length) {
                    throw new NoSuchElementException();
                }
                final long offset = offsets[this.index++];
                return this.cursor.set(originX + BlockPos.getX(offset), originY + BlockPos.getY(offset), originZ + BlockPos.getZ(offset));
            }
        };
    }

    private static long[] offsets(final int reachX, final int reachY, final int reachZ) {
        final int index = (reachX * SIZE + reachY) * SIZE + reachZ;
        long[] offsets = OFFSETS.get(index);
        if (offsets == null) {
            // two regions may compute this at once, both get the same result
            offsets = new long[(2 * reachX + 1) * (2 * reachY + 1) * (2 * reachZ + 1)];
            int count = 0;
            for (final BlockPos pos : BlockPos.lands$uncachedBoxByManhattanDistance(BlockPos.ZERO, reachX, reachY, reachZ)) {
                offsets[count++] = pos.asLong();
            }
            OFFSETS.set(index, offsets);
        }
        return offsets;
    }
}
