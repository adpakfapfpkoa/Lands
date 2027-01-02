package io.lands.dab;

import io.lands.LandsConfiguration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/**
 * Ticks the brains of mobs less often the further they are from players.
 * <p>
 * Based on Dynamic Activation of Brain of Pufferfish, GPL-3.0, as found in Leaf. Unlike there, a mob only looks for the
 * nearest player when its brain is due.
 */
public final class DynamicBrain {

    // ids of the types, looked up once
    private static final Map<EntityType<?>, String> IDS = new ConcurrentHashMap<>();

    private DynamicBrain() {
    }

    /**
     * Called instead of each brain tick, returns whether to skip it
     */
    public static boolean skips(final ServerLevel level, final Mob mob) {
        final LandsConfiguration.BrainActivation config = LandsConfiguration.get().brainActivation();
        if (!config.enabled()) {
            return false;
        }
        if (mob.lands$brainDelay > 0) {
            --mob.lands$brainDelay;
            return true;
        }

        final int interval = interval(level, mob, config);
        // spread mobs which start together over different ticks
        mob.lands$brainDelay = mob.lands$brainDelay < 0 ? Math.floorMod(mob.getId(), interval) : interval - 1;
        return false;
    }

    private static int interval(final ServerLevel level, final Mob mob, final LandsConfiguration.BrainActivation config) {
        // brains make mobs swim, so they could drown or burn
        if (mob.isInLava() || (mob.isInWater() && !mob.canBreatheUnderwater())) {
            return 1;
        }
        if (config.excluded().contains(IDS.computeIfAbsent(mob.getType(), type -> EntityType.getKey(type).toString()))) {
            return 1;
        }

        double nearest = Double.MAX_VALUE;
        // players of other regions are far away
        for (final ServerPlayer player : level.getLocalPlayers()) {
            if (!player.isSpectator()) {
                nearest = Math.min(nearest, player.distanceToSqr(mob.getX(), mob.getY(), mob.getZ()));
            }
        }
        return interval(nearest, config);
    }

    static int interval(final double distanceSquared, final LandsConfiguration.BrainActivation config) {
        if (distanceSquared <= config.startDistance() * config.startDistance()) {
            return 1;
        }
        // the cast of a huge distance saturates
        return (int) Math.clamp((long) distanceSquared >> config.distanceModifier(), 1L, config.maxInterval());
    }
}
