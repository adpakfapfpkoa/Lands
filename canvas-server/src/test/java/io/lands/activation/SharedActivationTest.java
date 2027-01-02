package io.lands.activation;

import ca.spottedleaf.moonrise.common.util.CoordinateUtils;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Normal
class SharedActivationTest {

    @Test
    void activatesTheSameAsLookingAtEachPlayer() {
        final Random random = new Random(1);
        int activated = 0;
        for (int run = 0; run < 200; ++run) {
            final List<SharedActivation.Area> areas = new ArrayList<>();
            for (int i = 0; i < 1 + random.nextInt(8); ++i) {
                final AABB player = at(random, 200);
                areas.add(new SharedActivation.Area(player.inflate(32, 384, 32),
                    new AABB[]{player.inflate(16, 384, 16), player.inflate(48, 384, 48)}));
            }
            final Long2ObjectMap<List<SharedActivation.Area>> chunks = SharedActivation.byChunk(areas);

            for (int i = 0; i < 200; ++i) {
                final AABB entity = at(random, 300);
                final int type = random.nextInt(2);
                final boolean always = random.nextInt(8) == 0;
                final int chunkX = Mth.floor(entity.getCenter().x) >> 4;
                final int chunkZ = Mth.floor(entity.getCenter().z) >> 4;

                // each player on its own: the chunk is searched, and both boxes are reached
                final boolean expected = areas.stream().anyMatch(area ->
                    chunkX >= (Mth.floor(area.search().minX) - 2) >> 4 && chunkX <= (Mth.floor(area.search().maxX) + 2) >> 4
                        && chunkZ >= (Mth.floor(area.search().minZ) - 2) >> 4 && chunkZ <= (Mth.floor(area.search().maxZ) + 2) >> 4
                        && area.activates(entity, type, always));
                final List<SharedActivation.Area> near = chunks.get(CoordinateUtils.getChunkKey(chunkX, chunkZ));
                assertEquals(expected, near != null && SharedActivation.isActivated(near, entity, type, always));
                activated += expected ? 1 : 0;
            }
        }
        // both outcomes were tested
        assertEquals(true, activated > 500 && activated < 39500, "activated " + activated);
    }

    private static AABB at(final Random random, final int spread) {
        final double x = random.nextDouble() * 2 * spread - spread;
        final double z = random.nextDouble() * 2 * spread - spread;
        return new AABB(x - 0.3, 64, z - 0.3, x + 0.3, 65.8, z + 0.3);
    }
}
