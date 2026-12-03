package dev.huskuraft.effortless.building.config.universal;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dev.huskuraft.universal.api.nightconfig.core.Config;

public final class ConfigRanges {

    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigRanges.class);

    private ConfigRanges() {
    }

    /**
     * night-config replaces a number outside a {@code defineInRange} range with the default rather
     * than clamping it, so asking for a limit above the maximum silently gave back 10,000 (#258).
     * Call this before validating: it clamps the value to the range and logs that it did. It also
     * turns a Long, TOML's type for numbers past int, into the Integer the range expects.
     */
    public static void clamp(Config config, List<String> path, int min, int max) {
        if (!(config.get(path) instanceof Number number)) {
            return;
        }
        var value = number.longValue();
        var clamped = (int) Math.max(min, Math.min(max, value));
        if (clamped != value) {
            LOGGER.warn("Config value {} = {} is outside {} ~ {}, using {}", String.join(".", path), number, min, max, clamped);
        }
        if (clamped != value || !(number instanceof Integer)) {
            config.set(path, clamped);
        }
    }

}
