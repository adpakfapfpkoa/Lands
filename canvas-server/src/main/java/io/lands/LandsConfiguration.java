package io.lands;

import com.mojang.logging.LogUtils;
import java.io.File;
import java.io.IOException;
import java.util.List;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.slf4j.Logger;

/**
 * Options added by Lands. This is separate from the configuration of Canvas, to not cause conflicts when updating.
 */
public record LandsConfiguration(boolean railOptimization) {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final File FILE = new File("config", "lands.yml");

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

        if (!config.isSet("rail-optimization")) {
            config.set("rail-optimization", true);
        }
        config.setComments("rail-optimization", List.of(
            "Updates lines of powered and activator rails at once. Uses vanilla logic if disabled."
        ));

        if (canSave) {
            try {
                config.save(FILE);
            } catch (final IOException ex) {
                LOGGER.error("Failed to save {}", FILE, ex);
            }
        }
        return new LandsConfiguration(config.getBoolean("rail-optimization", true));
    }

    private static final class Holder {
        private static final LandsConfiguration INSTANCE = load();
    }
}
