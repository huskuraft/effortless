package dev.huskuraft.effortless.building.config.universal;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import dev.huskuraft.effortless.Effortless;
import dev.huskuraft.effortless.building.config.BuilderConfig;
import dev.huskuraft.effortless.building.config.ClientConfig;
import dev.huskuraft.effortless.building.config.ClipboardConfig;
import dev.huskuraft.effortless.building.config.GeneralConfig;
import dev.huskuraft.effortless.building.config.PatternConfig;
import dev.huskuraft.effortless.building.config.RenderConfig;
import dev.huskuraft.effortless.building.pattern.Transformer;
import dev.huskuraft.universal.api.config.ConfigSerializer;
import dev.huskuraft.universal.api.nightconfig.core.CommentedConfig;
import dev.huskuraft.universal.api.nightconfig.core.Config;
import dev.huskuraft.universal.api.nightconfig.core.ConfigSpec;

public class ClientConfigConfigSerializer implements ConfigSerializer<ClientConfig> {

    private static final String KEY_GENERAL = "general";
    private static final String KEY_CHECK_FOR_UPDATES = "checkForUpdates";

    private static final String KEY_RENDER = "render";
    private static final String KEY_SHOW_OTHER_PLAYERS_BUILD = "showOtherPlayersBuild";
    //    private static final String KEY_SHOW_OTHER_PLAYERS_BUILD_TOOLTIPS = "showOtherPlayersBuildTooltips";
    private static final String KEY_SHOW_BLOCK_PREVIEW = "showBlockPreview";
    private static final String KEY_SHOW_BUILD_TOOLTIP = "showBuildTooltip";
    private static final String KEY_MAX_RENDER_VOLUME = "maxRenderVolume";

    private static final String KEY_BUILDER = "builder";
    private static final String KEY_PATTERN = "pattern";
    private static final String KEY_TRANSFORMER_PRESETS = "transformerPresets";
    private static final String KEY_CLIPBOARD = "clipboard";
    private static final String KEY_COLLECTIONS = "collections";

    private static final String KEY_RESERVED_TOOL_DURABILITY = "reservedToolDurability";
    private static final String KEY_PASSIVE_MODE = "passiveMode";


    // Out-of-range values are clamped, not reset to their defaults (#258).
    @Override
    public void validate(Config config) {
        ConfigRanges.clamp(config, List.of(KEY_RENDER, KEY_MAX_RENDER_VOLUME), RenderConfig.MAX_RENDER_VOLUME_MIN, RenderConfig.MAX_RENDER_VOLUME_MAX);
        ConfigRanges.clamp(config, List.of(KEY_BUILDER, KEY_RESERVED_TOOL_DURABILITY), BuilderConfig.RESERVED_TOOL_DURABILITY_RANGE.min(), BuilderConfig.RESERVED_TOOL_DURABILITY_RANGE.max());
        ConfigSerializer.super.validate(config);
    }

    @Override
    public ConfigSpec getSpec(Config config) {
        var spec = new ConfigSpec();

        spec.define(List.of(KEY_GENERAL, KEY_CHECK_FOR_UPDATES), () -> getDefault().generalConfig().checkForUpdates(), Boolean.class::isInstance);
        spec.define(List.of(KEY_RENDER, KEY_SHOW_BLOCK_PREVIEW), () -> getDefault().renderConfig().showBlockPreview(), Boolean.class::isInstance);
        spec.define(List.of(KEY_RENDER, KEY_SHOW_BUILD_TOOLTIP), () -> getDefault().renderConfig().showBuildTooltip(), Boolean.class::isInstance);
        spec.define(List.of(KEY_RENDER, KEY_SHOW_OTHER_PLAYERS_BUILD), () -> getDefault().renderConfig().showOtherPlayersBuild(), Boolean.class::isInstance);
//        spec.define(List.of(KEY_RENDER, KEY_SHOW_OTHER_PLAYERS_BUILD_TOOLTIPS), () -> getDefault().renderConfig().showOtherPlayersBuildTooltips(), Boolean.class::isInstance);
        spec.defineInRange(List.of(KEY_RENDER, KEY_MAX_RENDER_VOLUME), getDefault().renderConfig().maxRenderVolume(), RenderConfig.MAX_RENDER_VOLUME_MIN, RenderConfig.MAX_RENDER_VOLUME_MAX);
//        spec.defineInRange(List.of(KEY_RENDER, KEY_MAX_RENDER_DISTANCE), () -> getDefault().renderConfig().maxRenderDistance(), RenderConfig.MIN_MAX_RENDER_DISTANCE, RenderConfig.MAX_MAX_RENDER_DISTANCE);
        spec.defineList(List.of(KEY_CLIPBOARD, KEY_COLLECTIONS), () -> getDefault().clipboardConfig().collections().stream().map(SnapshotConfigSerializer.INSTANCE::serialize).toList(), Config.class::isInstance);
        spec.defineInRange(List.of(KEY_BUILDER, KEY_RESERVED_TOOL_DURABILITY), getDefault().builderConfig().reservedToolDurability(), BuilderConfig.RESERVED_TOOL_DURABILITY_RANGE.min(), BuilderConfig.RESERVED_TOOL_DURABILITY_RANGE.max());
        spec.define(List.of(KEY_BUILDER, KEY_PASSIVE_MODE), () -> getDefault().builderConfig().passiveMode(), Boolean.class::isInstance);

        return spec;
    }

    @Override
    public ClientConfig deserialize(Config config) {
        // read before validate drops them, so EffortlessTransformerStorage can move them to files
        var legacyPresets = readLegacyPresets(config);
        validate(config);
        // The builder settings were neither written nor read, so they reset on every load (#218).
        return new ClientConfig(
                new GeneralConfig(
                        config.<Boolean>get(List.of(KEY_GENERAL, KEY_CHECK_FOR_UPDATES))
                ),
                new BuilderConfig(
                        config.<Integer>get(List.of(KEY_BUILDER, KEY_RESERVED_TOOL_DURABILITY)),
                        config.<Boolean>get(List.of(KEY_BUILDER, KEY_PASSIVE_MODE))
                ),
                new RenderConfig(
                        config.get(List.of(KEY_RENDER, KEY_SHOW_BLOCK_PREVIEW)),
                        config.get(List.of(KEY_RENDER, KEY_SHOW_BUILD_TOOLTIP)),
                        config.get(List.of(KEY_RENDER, KEY_SHOW_OTHER_PLAYERS_BUILD)),
                        false,
//                        config.get(List.of(KEY_RENDER, KEY_SHOW_OTHER_PLAYERS_BUILD_TOOLTIPS)),
                        config.get(List.of(KEY_RENDER, KEY_MAX_RENDER_VOLUME)),
                        128
                ),
                new PatternConfig(legacyPresets),
                new ClipboardConfig(
                        config.<List<Config>>get(List.of(KEY_CLIPBOARD, KEY_COLLECTIONS)).stream().map(SnapshotConfigSerializer.INSTANCE::deserialize).toList(),
                        List.of()
                ),
                getDefault().structureMap()
        );
    }

    @Override
    public Config serialize(ClientConfig settings) {
        var config = CommentedConfig.inMemory();
        config.set(List.of(KEY_GENERAL, KEY_CHECK_FOR_UPDATES), settings.generalConfig().checkForUpdates());
        config.set(List.of(KEY_RENDER, KEY_SHOW_BLOCK_PREVIEW), settings.renderConfig().showBlockPreview());
        config.set(List.of(KEY_RENDER, KEY_SHOW_BUILD_TOOLTIP), settings.renderConfig().showBuildTooltip());
        config.set(List.of(KEY_RENDER, KEY_SHOW_OTHER_PLAYERS_BUILD), settings.renderConfig().showOtherPlayersBuild());
//        config.set(List.of(KEY_RENDER, KEY_SHOW_OTHER_PLAYERS_BUILD_TOOLTIPS), settings.renderConfig().showOtherPlayersBuildTooltips());
        config.set(List.of(KEY_RENDER, KEY_MAX_RENDER_VOLUME), settings.renderConfig().maxRenderVolume());
        config.set(List.of(KEY_CLIPBOARD, KEY_COLLECTIONS), settings.clipboardConfig().collections().stream().map(SnapshotConfigSerializer.INSTANCE::serialize).filter(Objects::nonNull).toList());
        config.set(List.of(KEY_BUILDER, KEY_RESERVED_TOOL_DURABILITY), settings.builderConfig().reservedToolDurability());
        config.set(List.of(KEY_BUILDER, KEY_PASSIVE_MODE), settings.builderConfig().passiveMode());
        validate(config);
        return config;
    }

    private static List<Transformer> readLegacyPresets(Config config) {
        var presets = config.get(List.of(KEY_PATTERN, KEY_TRANSFORMER_PRESETS));
        if (!(presets instanceof List<?> list)) {
            return List.of();
        }
        var transformers = new ArrayList<Transformer>();
        for (var preset : list) {
            Transformer transformer;
            try {
                transformer = TransformerConfigSerializer.INSTANCE.deserialize((Config) preset);
            } catch (Exception e) {
                transformer = null;
            }
            // an unknown type reads as null; saving it would fail the whole config
            if (transformer == null) {
                Effortless.LOGGER.warn("Cannot read a transformer preset from the client config, skipping it");
                continue;
            }
            transformers.add(transformer);
        }
        return transformers;
    }

    @Override
    public ClientConfig getDefault() {
        return ClientConfig.DEFAULT;
    }

}
