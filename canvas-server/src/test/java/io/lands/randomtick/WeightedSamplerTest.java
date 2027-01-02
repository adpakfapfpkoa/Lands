package io.lands.randomtick;

import java.util.Random;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Normal
class WeightedSamplerTest {

    @Test
    void sectionsGetAsManyTicksAsInVanillaOnAverage() {
        final int[] tickable = {1, 0, 7, 300, 4096, 2000};
        final int speed = 3;
        final long[] ticks = new long[tickable.length];
        // every start once is exactly the average
        for (int start = 0; start < 4096; ++start) {
            final WeightedSampler sampler = new WeightedSampler(start);
            for (int i = 0; i < tickable.length; ++i) {
                ticks[i] += sampler.take(tickable[i], speed);
            }
        }
        for (int i = 0; i < tickable.length; ++i) {
            assertEquals((long) tickable[i] * speed, ticks[i], "section " + i);
        }
    }

    @Test
    void ticksAreProportionalForRandomStarts() {
        final Random random = new Random(1);
        long ticks = 0;
        final int runs = 200_000;
        for (int run = 0; run < runs; ++run) {
            final WeightedSampler sampler = new WeightedSampler(random.nextInt(4096));
            sampler.take(1000, 3);
            ticks += sampler.take(100, 3);
        }
        assertEquals(300.0 / 4096, (double) ticks / runs, 0.002);
    }

    @Test
    void hugeSpeedDoesNotOverflow() {
        assertEquals(Integer.MAX_VALUE, new WeightedSampler(0).take(4096, Integer.MAX_VALUE));
    }
}
