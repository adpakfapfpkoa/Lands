package io.lands.tracking;

import io.lands.LandsConfiguration;
import net.minecraft.world.entity.EntityType;

/**
 * How often the movement of entities is sent to players, as configured
 */
public final class UpdateIntervals {

    private UpdateIntervals() {
    }

    public static int of(final EntityType<?> type) {
        return LandsConfiguration.get().updateIntervals()
            .getOrDefault(EntityType.getKey(type).toString(), type.updateInterval());
    }
}
