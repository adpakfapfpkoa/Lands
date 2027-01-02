package io.lands;

import com.mojang.logging.LogUtils;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.slf4j.Logger;

/**
 * Options added by Lands. This is separate from the configuration of Canvas, to not cause conflicts when updating.
 */
public record LandsConfiguration(boolean railOptimization, Despawn despawn, Merging merging,
                                 BrainActivation brainActivation) {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final File FILE = new File("config", "lands.yml");

    public record Despawn(boolean pickedUpItems, boolean dropPickedUpItems, boolean keepSpawnerMobs,
                          Set<String> structures, Set<String> namespaces) {

        public boolean keepsEverywhere() {
            return this.structures.isEmpty() && this.namespaces.isEmpty();
        }

        public boolean isListed(final String namespace, final String id) {
            return this.namespaces.contains(namespace) || this.structures.contains(id);
        }
    }

    public record Merging(boolean items, boolean experienceOrbs, double radius, int count) {
    }

    public record BrainActivation(boolean enabled, double startDistance, int maxInterval, int distanceModifier,
                                  Set<String> excluded) {
    }

    public static LandsConfiguration get() {
        return Holder.INSTANCE;
    }

    private static LandsConfiguration load() {
        final YamlConfiguration config = new YamlConfiguration();
        boolean canSave = true;
        if (FILE.exists()) {
            try {
                config.load(FILE);
            } catch (final IOException | InvalidConfigurationException ex) {
                LOGGER.error("Failed to load {}, using the default values", FILE, ex);
                canSave = false; // keep the file, so that it can be fixed
            }
        }

        final LandsConfiguration result = read(config);

        if (canSave) {
            try {
                config.save(FILE);
            } catch (final IOException ex) {
                LOGGER.error("Failed to save {}", FILE, ex);
            }
        }
        return result;
    }

    /** Reads the options, and adds missing ones with their default value. */
    static LandsConfiguration read(final YamlConfiguration config) {
        final boolean railOptimization = option(config, "rail-optimization", true,
            "Updates lines of powered and activator rails at once. Uses vanilla logic if disabled.");
        final boolean pickedUpItems = option(config, "despawn.mobs-with-picked-up-items", true,
            "Mobs which picked up an item can still despawn, unless they have a name. In vanilla they stay forever.");
        final boolean dropPickedUpItems = option(config, "despawn.drop-picked-up-items", true,
            "Those mobs drop what they picked up when they despawn, except items with Curse of Vanishing.");
        final boolean keepSpawnerMobs = option(config, "despawn.keep-spawner-mobs", false,
            "Mobs from spawners don't despawn. They also don't count toward the mob cap by default, so they can pile up.");
        final Set<String> structures = list(config, "despawn.keep-spawner-mobs-only-in.structures",
            "Structure ids, such as minecraft:stronghold.").stream()
            .map(id -> id.indexOf(':') < 0 ? "minecraft:" + id : id)
            .collect(Collectors.toUnmodifiableSet());
        final Set<String> namespaces = Set.copyOf(list(config, "despawn.keep-spawner-mobs-only-in.namespaces",
            "All structures of these namespaces, such as of a datapack."));
        config.setComments("despawn.keep-spawner-mobs-only-in", List.of(
            "Only keeps mobs of spawners in these structures. If both lists are empty, all spawner mobs are kept."
        ));
        final boolean mergeItems = option(config, "merging.crowded-items", false,
            "Dropped items merge over a larger distance where many are piled up. Stacks stay at their normal size.");
        final boolean mergeOrbs = option(config, "merging.crowded-xp-orbs", false,
            "Experience orbs of any value combine into one where many are piled up. Does nothing with fast-orbs of Canvas.");
        final double radius = number(config, "merging.crowded-radius", 2.0,
            "How far, in blocks, to look for a crowd and to merge in it. At most 8.");
        final int count = (int) number(config, "merging.crowded-count", 16,
            "How many items, or orbs, within that distance make a crowd. At least 2.");
        final boolean dab = option(config, "dynamic-brain-activation.enabled", false,
            "Brains of mobs far from players are ticked less often. Villagers and other brain mobs then react later there.");
        final double startDistance = number(config, "dynamic-brain-activation.start-distance", 12,
            "Brains within this many blocks of a player are ticked every tick.");
        final int maxInterval = (int) number(config, "dynamic-brain-activation.max-tick-interval", 20,
            "The most ticks between two ticks of a brain. At most 100.");
        final int distanceModifier = (int) number(config, "dynamic-brain-activation.distance-modifier", 8,
            "Ticks between brain ticks are the squared distance divided by 2 to this power. Lower slows down sooner.");
        final Set<String> excluded = list(config, "dynamic-brain-activation.excluded",
            List.of("villager", "axolotl", "hoglin", "zombified_piglin", "goat"),
            "Mobs which are always ticked every tick.").stream()
            .map(id -> id.indexOf(':') < 0 ? "minecraft:" + id : id)
            .collect(Collectors.toUnmodifiableSet());
        return new LandsConfiguration(railOptimization,
            new Despawn(pickedUpItems, dropPickedUpItems, keepSpawnerMobs, structures, namespaces),
            new Merging(mergeItems, mergeOrbs, Math.clamp(radius, 0.5, 8.0), Math.clamp(count, 2, 1000)),
            new BrainActivation(dab, Math.clamp(startDistance, 0.0, 1024.0), Math.clamp(maxInterval, 1, 100),
                Math.clamp(distanceModifier, 0, 30), excluded));
    }

    private static boolean option(final YamlConfiguration config, final String path, final boolean def, final String comment) {
        if (!config.isSet(path)) {
            config.set(path, def);
        }
        config.setComments(path, List.of(comment));
        return config.getBoolean(path, def);
    }

    private static double number(final YamlConfiguration config, final String path, final Number def, final String comment) {
        if (!config.isSet(path)) {
            config.set(path, def);
        }
        config.setComments(path, List.of(comment));
        return config.getDouble(path, def.doubleValue());
    }

    private static List<String> list(final YamlConfiguration config, final String path, final String comment) {
        return list(config, path, List.of(), comment);
    }

    private static List<String> list(final YamlConfiguration config, final String path, final List<String> def,
                                     final String comment) {
        if (!config.isSet(path)) {
            config.set(path, new ArrayList<>(def));
        }
        config.setComments(path, List.of(comment));
        return config.getStringList(path);
    }

    private static final class Holder {
        private static final LandsConfiguration INSTANCE = load();
    }
}
