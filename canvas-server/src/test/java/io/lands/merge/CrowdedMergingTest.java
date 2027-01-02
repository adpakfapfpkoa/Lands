package io.lands.merge;

import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Normal
class CrowdedMergingTest {

    @Test
    void combiningKeepsTheExperience() {
        assertEquals(3 * 5 + 2 * 7, CrowdedMerging.combinedValue(3, 5, 7, 2));
        assertEquals(Integer.MAX_VALUE, CrowdedMerging.combinedValue(Integer.MAX_VALUE - 1, 1, 1, 1));
        assertEquals(-1, CrowdedMerging.combinedValue(Integer.MAX_VALUE, 1, 1, 1));
        assertEquals(-1, CrowdedMerging.combinedValue(2477, 1_000_000, 1, 1));
    }
}
