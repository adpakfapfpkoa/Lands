package io.lands.despawn;

import net.minecraft.world.entity.EquipmentSlot;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Normal
class DespawnTest {

    @Test
    void pickedSlotsAreIndependent() {
        for (final EquipmentSlot picked : EquipmentSlot.VALUES) {
            for (final EquipmentSlot other : EquipmentSlot.VALUES) {
                assertTrue(DespawnRules.isPicked(DespawnRules.bit(picked), other) == (picked == other), picked + " " + other);
            }
        }
        assertFalse(DespawnRules.isPicked(0, EquipmentSlot.MAINHAND));
    }
}
