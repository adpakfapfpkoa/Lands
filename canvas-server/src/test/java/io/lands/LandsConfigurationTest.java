package io.lands;

import java.util.List;
import java.util.Map;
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
    void mergingIsOffByDefaultAndLimited() {
        final LandsConfiguration.Merging defaults = LandsConfiguration.read(new YamlConfiguration()).merging();
        assertEquals(new LandsConfiguration.Merging(false, false, 2.0, 16), defaults);

        final YamlConfiguration written = new YamlConfiguration();
        written.set("merging.crowded-items", true);
        written.set("merging.crowded-radius", 100);
        written.set("merging.crowded-count", 0);
        assertEquals(new LandsConfiguration.Merging(true, false, 8.0, 2), LandsConfiguration.read(written).merging());
    }

    @Test
    void brainActivationIsOffByDefaultAndLimited() {
        final LandsConfiguration.BrainActivation defaults = LandsConfiguration.read(new YamlConfiguration()).brainActivation();
        assertFalse(defaults.enabled());
        assertTrue(defaults.excluded().contains("minecraft:villager"));

        final YamlConfiguration written = new YamlConfiguration();
        written.set("dynamic-brain-activation.max-tick-interval", 0);
        written.set("dynamic-brain-activation.excluded", List.of());
        final LandsConfiguration.BrainActivation changed = LandsConfiguration.read(written).brainActivation();
        assertEquals(1, changed.maxInterval());
        assertTrue(changed.excluded().isEmpty());
    }

    @Test
    void updateIntervalsAreCheckedAndKept() throws InvalidConfigurationException {
        assertTrue(LandsConfiguration.read(new YamlConfiguration()).updateIntervals().isEmpty());

        final YamlConfiguration written = new YamlConfiguration();
        written.set("tracking.update-intervals.player", 1);
        written.set("tracking.update-intervals.minecraft:item", 1000);
        written.set("tracking.update-intervals.not_an_entity", 5);
        written.set("tracking.update-intervals.zombie", "often");
        final Map<String, Integer> expected = Map.of("minecraft:player", 1, "minecraft:item", 100);
        assertEquals(expected, LandsConfiguration.read(written).updateIntervals());

        final YamlConfiguration reloaded = new YamlConfiguration();
        reloaded.loadFromString(written.saveToString());
        assertEquals(expected, LandsConfiguration.read(reloaded).updateIntervals());
    }

    @Test
    void edgeChecksAreOnlySkippedIfEnabled() {
        assertFalse(LandsConfiguration.read(new YamlConfiguration()).skipEdgeChecks());

        final YamlConfiguration written = new YamlConfiguration();
        written.set("player-movement.skip-edge-checks", true);
        assertTrue(LandsConfiguration.read(written).skipEdgeChecks());
    }

    @Test
    void rewrittenRandomTickingIsOffByDefault() {
        assertFalse(LandsConfiguration.read(new YamlConfiguration()).rewrittenRandomTicking());

        final YamlConfiguration written = new YamlConfiguration();
        written.set("random-ticking.rewritten", true);
        assertTrue(LandsConfiguration.read(written).rewrittenRandomTicking());
    }

    @Test
    void dataStructureDefaults() {
        final LandsConfiguration defaults = LandsConfiguration.read(new YamlConfiguration());
        assertFalse(defaults.sharedEntityActivation());
        assertTrue(defaults.efficientTickerMap());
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
