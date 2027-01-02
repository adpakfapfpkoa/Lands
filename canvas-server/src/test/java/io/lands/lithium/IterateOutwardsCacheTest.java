package io.lands.lithium;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@Normal
public class IterateOutwardsCacheTest {

    @Test
    public void sameOrderAsVanilla() {
        final BlockPos origin = new BlockPos(-30_000_000, -64, 12345);
        for (int x = 0; x <= 8; ++x) {
            for (int y = 0; y <= 8; ++y) {
                for (int z = 0; z <= 8; ++z) {
                    assertEquals(
                        collect(BlockPos.lands$uncachedBoxByManhattanDistance(origin, x, y, z)),
                        collect(BlockPos.withinBoxByManhattanDistance(origin, x, y, z)),
                        x + " " + y + " " + z
                    );
                }
            }
        }
    }

    @Test
    public void keepsTheOriginOfTheCall() {
        final BlockPos.MutableBlockPos origin = new BlockPos.MutableBlockPos(1, 2, 3);
        final Iterable<BlockPos> positions = BlockPos.withinBoxByManhattanDistance(origin, 1, 1, 1);
        origin.set(100, 100, 100);
        assertEquals(new BlockPos(1, 2, 3), positions.iterator().next());
    }

    @Test
    public void onlySmallBoxesAreCached() {
        assertFalse(IterateOutwardsCache.isCached(9, 1, 1));
        assertFalse(IterateOutwardsCache.isCached(1, -1, 1));
    }

    private static List<BlockPos> collect(final Iterable<BlockPos> positions) {
        final List<BlockPos> ret = new ArrayList<>();
        positions.forEach(pos -> ret.add(pos.immutable()));
        return ret;
    }
}
