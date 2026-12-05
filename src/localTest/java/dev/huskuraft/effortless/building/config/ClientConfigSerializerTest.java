package dev.huskuraft.effortless.building.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import dev.huskuraft.effortless.building.config.universal.ClientConfigConfigSerializer;

class ClientConfigSerializerTest {

    private static ClientConfig config(BuilderConfig builderConfig) {
        return new ClientConfig(builderConfig, RenderConfig.DEFAULT, new PatternConfig(List.of()), new ClipboardConfig(List.of(), List.of()), ClientConfig.DEFAULT.structureMap());
    }

    /** #218: the builder settings were never written or read, so every load reset them. */
    @Test
    void builderSettingsSurviveSaveAndLoad() {
        var serializer = new ClientConfigConfigSerializer();
        var saved = config(new BuilderConfig(7, true));
        var loaded = serializer.deserialize(serializer.serialize(saved));
        assertEquals(7, loaded.builderConfig().reservedToolDurability());
        assertEquals(true, loaded.builderConfig().passiveMode());
    }

    /** A file from before the fix has no builder section; it loads with the defaults. */
    @Test
    void missingBuilderSectionLoadsDefaults() {
        var serializer = new ClientConfigConfigSerializer();
        var config = serializer.serialize(config(BuilderConfig.DEFAULT));
        config.remove(List.of("builder"));
        assertEquals(BuilderConfig.DEFAULT, serializer.deserialize(config).builderConfig());
    }

}
