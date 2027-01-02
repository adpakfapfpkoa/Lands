package io.lands.dab;

import io.lands.LandsConfiguration;
import java.util.Set;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Normal
class DynamicBrainTest {

    private static final LandsConfiguration.BrainActivation CONFIG =
        new LandsConfiguration.BrainActivation(true, 12.0, 20, 8, Set.of());

    @Test
    void ticksLessOftenFurtherAway() {
        assertEquals(1, DynamicBrain.interval(0, CONFIG));
        assertEquals(1, DynamicBrain.interval(12 * 12, CONFIG));
        assertEquals(1, DynamicBrain.interval(13 * 13, CONFIG));
        assertEquals(4, DynamicBrain.interval(32 * 32, CONFIG));
        assertEquals(16, DynamicBrain.interval(64 * 64, CONFIG));
        assertEquals(20, DynamicBrain.interval(1000 * 1000, CONFIG));
        assertEquals(20, DynamicBrain.interval(Double.MAX_VALUE, CONFIG));
    }
}
