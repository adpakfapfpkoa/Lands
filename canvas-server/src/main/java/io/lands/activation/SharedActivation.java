package io.lands.activation;

import ca.spottedleaf.moonrise.common.util.CoordinateUtils;
import ca.spottedleaf.moonrise.common.util.TickThread;
import ca.spottedleaf.moonrise.patches.chunk_system.level.ChunkSystemServerLevel;
import ca.spottedleaf.moonrise.patches.chunk_system.level.entity.ChunkEntitySlices;
import ca.spottedleaf.moonrise.patches.chunk_system.level.entity.EntityLookup;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.AABB;

/**
 * Activates the entities around the players of a region, looking at each chunk once. Vanilla Paper looks at a chunk,
 * and its entities, once for each player close to it. Which entities get activated is the same.
 */
public final class SharedActivation {

    /**
     * The area of one player: where entities are searched, and the range of each activation type
     */
    public record Area(AABB search, AABB[] byType) {

        boolean activates(final AABB box, final int type, final boolean always) {
            return this.search.intersects(box) && (always || this.byType[type].intersects(box));
        }
    }

    private SharedActivation() {
    }

    public static void activate(final ServerLevel level, final List<Area> areas, final boolean tickMarkers,
                                final long currentTick) {
        final EntityLookup lookup = ((ChunkSystemServerLevel) level).moonrise$getEntityLookup();
        for (final Long2ObjectMap.Entry<List<Area>> entry : byChunk(areas).long2ObjectEntrySet()) {
            final ChunkEntitySlices slices = lookup.getChunk(
                CoordinateUtils.getChunkX(entry.getLongKey()), CoordinateUtils.getChunkZ(entry.getLongKey()));
            if (slices == null || slices.isEmpty() || !slices.status.isOrAfter(FullChunkStatus.FULL)) {
                continue;
            }
            for (final Entity entity : slices.getAllEntities()) {
                if (currentTick <= entity.activatedTick || !TickThread.isTickThreadFor(entity)
                    || !tickMarkers && entity instanceof Marker) {
                    continue;
                }
                if (isActivated(entry.getValue(), entity.getBoundingBox(), entity.activationType.ordinal(),
                    entity.defaultActivationState)) {
                    entity.activatedTick = currentTick;
                }
            }
        }
    }

    static boolean isActivated(final List<Area> areas, final AABB box, final int type, final boolean always) {
        for (int i = 0, size = areas.size(); i < size; ++i) {
            if (areas.get(i).activates(box, type, always)) {
                return true;
            }
        }
        return false;
    }

    /** The chunks which the entity lookup would search for each area, and the areas of each of them */
    static Long2ObjectMap<List<Area>> byChunk(final List<Area> areas) {
        final Long2ObjectOpenHashMap<List<Area>> chunks = new Long2ObjectOpenHashMap<>();
        for (final Area area : areas) {
            final int maxX = (Mth.floor(area.search.maxX) + 2) >> 4;
            final int maxZ = (Mth.floor(area.search.maxZ) + 2) >> 4;
            for (int x = (Mth.floor(area.search.minX) - 2) >> 4; x <= maxX; ++x) {
                for (int z = (Mth.floor(area.search.minZ) - 2) >> 4; z <= maxZ; ++z) {
                    chunks.computeIfAbsent(CoordinateUtils.getChunkKey(x, z), key -> new ArrayList<>(1)).add(area);
                }
            }
        }
        return chunks;
    }
}
