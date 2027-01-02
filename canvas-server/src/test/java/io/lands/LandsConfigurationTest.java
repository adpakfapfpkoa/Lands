package io.lands;

import java.util.List;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Normal
class LandsConfigurationTest {

    @Test
    void defaultsAreThoseOfTheMod() {
        final LandsConfiguration.Despawn despawn = LandsConfiguration.read(new YamlConfiguration()).despawn();
        assertTrue(despawn.pickedUpItems());
        assertTrue(despawn.dropPickedUpItems());
        assertFalse(despawn.keepSpawnerMobs());
        assertTrue(despawn.keepsEverywhere());
    }

    @Test
    void writtenFileReadsTheSame() throws InvalidConfigurationException {
        final YamlConfiguration written = new YamlConfiguration();
        written.set("despawn.keep-spawner-mobs", true);
        written.set("despawn.keep-spawner-mobs-only-in.structures", List.of("stronghold", "example:tower"));
        written.set("despawn.keep-spawner-mobs-only-in.namespaces", List.of("dungeons"));
        final LandsConfiguration first = LandsConfiguration.read(written);

        final YamlConfiguration reloaded = new YamlConfiguration();
        reloaded.loadFromString(written.saveToString());
        assertEquals(first, LandsConfiguration.read(reloaded));

        final LandsConfiguration.Despawn despawn = first.despawn();
        assertTrue(despawn.keepSpawnerMobs());
        assertFalse(despawn.keepsEverywhere());
        assertTrue(despawn.isListed("minecraft", "minecraft:stronghold"));
        assertTrue(despawn.isListed("example", "example:tower"));
        assertTrue(despawn.isListed("dungeons", "dungeons:crypt"));
        assertFalse(despawn.isListed("minecraft", "minecraft:mansion"));
    }
}
