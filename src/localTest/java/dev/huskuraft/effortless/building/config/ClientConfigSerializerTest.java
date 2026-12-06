package dev.huskuraft.effortless.building.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import dev.huskuraft.effortless.building.config.universal.ClientConfigConfigSerializer;
import dev.huskuraft.effortless.building.config.universal.TransformerConfigSerializer;
import dev.huskuraft.effortless.building.pattern.randomize.ItemRandomizer;
import dev.huskuraft.universal.api.nightconfig.core.Config;

class ClientConfigSerializerTest {

    private static ClientConfig config(BuilderConfig builderConfig) {
        return new ClientConfig(GeneralConfig.DEFAULT, builderConfig, RenderConfig.DEFAULT, new PatternConfig(List.of()), new ClipboardConfig(List.of(), List.of()), ClientConfig.DEFAULT.structureMap());
    }

    // #218: the builder settings were never written or read, so every load reset them.
    @Test
    void builderSettingsSurviveSaveAndLoad() {
        var serializer = new ClientConfigConfigSerializer();
        var saved = config(new BuilderConfig(7, true));
        var loaded = serializer.deserialize(serializer.serialize(saved));
        assertEquals(7, loaded.builderConfig().reservedToolDurability());
        assertEquals(true, loaded.builderConfig().passiveMode());
    }

    // A file from before the fix has no builder section; it loads with the defaults.
    @Test
    void missingBuilderSectionLoadsDefaults() {
        var serializer = new ClientConfigConfigSerializer();
        var config = serializer.serialize(config(BuilderConfig.DEFAULT));
        config.remove(List.of("builder"));
        assertEquals(BuilderConfig.DEFAULT, serializer.deserialize(config).builderConfig());
    }

    @Test
    void checkForUpdatesSurvivesSaveAndLoad() {
        var serializer = new ClientConfigConfigSerializer();
        var saved = config(BuilderConfig.DEFAULT).withGeneralConfig(new GeneralConfig(false));
        assertEquals(false, serializer.deserialize(serializer.serialize(saved)).generalConfig().checkForUpdates());
    }

    // a file from before the setting checks for updates
    @Test
    void missingGeneralSectionChecksForUpdates() {
        var serializer = new ClientConfigConfigSerializer();
        var config = serializer.serialize(config(BuilderConfig.DEFAULT));
        config.remove(List.of("general"));
        assertEquals(true, serializer.deserialize(config).generalConfig().checkForUpdates());
    }

    // #273
    @Test
    void showBuildTooltipSurvivesSaveAndLoad() {
        var serializer = new ClientConfigConfigSerializer();
        var saved = config(BuilderConfig.DEFAULT).withRenderConfig(new RenderConfig(true, false, true, false, RenderConfig.MAX_RENDER_VOLUME_DEFAULT, 128));
        assertEquals(false, serializer.deserialize(serializer.serialize(saved)).renderConfig().showBuildTooltip());
    }

    // a file from before the setting shows the build tooltip
    @Test
    void missingShowBuildTooltipShowsIt() {
        var serializer = new ClientConfigConfigSerializer();
        var config = serializer.serialize(config(BuilderConfig.DEFAULT));
        config.remove(List.of("render", "showBuildTooltip"));
        assertEquals(true, serializer.deserialize(config).renderConfig().showBuildTooltip());
    }

    // Presets live in effortless/transformers now.
    @Test
    void presetsAreNotWrittenToTheToml() {
        var serializer = new ClientConfigConfigSerializer();
        var withPreset = config(BuilderConfig.DEFAULT).withPatternConfig(new PatternConfig(List.of(ItemRandomizer.EMPTY.withRandomId())));
        assertNull(serializer.serialize(withPreset).get(List.of("pattern", "transformerPresets")));
    }

    // Presets older versions left in the TOML are still read, skipping broken ones.
    @Test
    void legacyPresetsAreReadOneByOne() {
        var serializer = new ClientConfigConfigSerializer();
        var preset = ItemRandomizer.EMPTY.withRandomId();
        var broken = Config.inMemory();
        broken.set("type", "no_such_transformer");
        var config = serializer.serialize(config(BuilderConfig.DEFAULT));
        config.set(List.of("pattern", "transformerPresets"), List.of(TransformerConfigSerializer.INSTANCE.serialize(preset), broken));

        var presets = serializer.deserialize(config).patternConfig().transformerPreset();
        assertEquals(1, presets.size());
        assertEquals(preset.getId(), presets.get(0).getId());
    }

    @Test
    void noLegacyPresetsReadsAsNone() {
        var serializer = new ClientConfigConfigSerializer();
        assertTrue(serializer.deserialize(serializer.serialize(config(BuilderConfig.DEFAULT))).patternConfig().transformerPreset().isEmpty());
    }

}
