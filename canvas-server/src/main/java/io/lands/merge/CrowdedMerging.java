package io.lands.merge;

import io.lands.LandsConfiguration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Merging of dropped items and experience orbs over a larger distance, only where many of them are piled up.
 */
public final class CrowdedMerging {

    private CrowdedMerging() {
    }

    public static boolean items(final ItemEntity item) {
        final LandsConfiguration.Merging options = LandsConfiguration.get().merging();
        return options.items() && isCrowded(item, ItemEntity.class, options);
    }

    public static boolean experienceOrbs(final ExperienceOrb orb) {
        final LandsConfiguration.Merging options = LandsConfiguration.get().merging();
        return options.experienceOrbs() && isCrowded(orb, ExperienceOrb.class, options);
    }

    /** How far entities of a crowded spot are merged. */
    public static double radius() {
        return LandsConfiguration.get().merging().radius();
    }

    private static <T extends Entity> boolean isCrowded(final Entity center, final Class<T> type,
                                                        final LandsConfiguration.Merging options) {
        final List<T> found = new ArrayList<>(options.count());
        // stops searching once there are enough; the center counts as one of them
        center.level().getEntities(EntityTypeTest.forClass(type), center.getBoundingBox().inflate(options.radius()),
            Entity::isAlive, found, options.count());
        return found.size() >= options.count();
    }

    /** Merging over a larger distance must not move anything through walls. */
    public static boolean isBlocked(final Entity from, final Entity to) {
        return from.level().clipDirect(from.position(), to.position(), CollisionContext.of(from)) == HitResult.Type.BLOCK;
    }

    /**
     * Returns the value of a single orb holding the experience of both, which are {@code count} orbs of {@code value}
     * each, or -1 if it would not fit.
     */
    public static int combinedValue(final int value, final int count, final int otherValue, final int otherCount) {
        final long total = (long) value * count + (long) otherValue * otherCount;
        return total > Integer.MAX_VALUE ? -1 : (int) total;
    }
}
