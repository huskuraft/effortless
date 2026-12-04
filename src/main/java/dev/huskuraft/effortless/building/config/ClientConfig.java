package dev.huskuraft.effortless.building.config;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.google.common.collect.Maps;

import dev.huskuraft.effortless.building.structure.BuildMode;
import dev.huskuraft.effortless.building.structure.builder.Structure;

public record ClientConfig(
        GeneralConfig generalConfig,
        BuilderConfig builderConfig,
        RenderConfig renderConfig,
        PatternConfig patternConfig,
        ClipboardConfig clipboardConfig,
        Map<BuildMode, Structure> structureMap
) {

    public ClientConfig(
            RenderConfig renderConfig,
            PatternConfig patternConfig,
            ClipboardConfig clipboardConfig) {
        this(GeneralConfig.DEFAULT, BuilderConfig.DEFAULT, renderConfig, patternConfig, clipboardConfig, DEFAULT.structureMap());
    }

    public static ClientConfig DEFAULT = new ClientConfig(
            GeneralConfig.DEFAULT, BuilderConfig.DEFAULT, RenderConfig.DEFAULT, PatternConfig.DEFAULT, ClipboardConfig.DEFAULT, Arrays.stream(BuildMode.values()).collect(Collectors.toMap(Function.identity(), BuildMode::getDefaultStructure, (e1, e2) -> e1, LinkedHashMap::new))
    );

    public ClientConfig withGeneralConfig(GeneralConfig generalConfig) {
        return new ClientConfig(generalConfig, builderConfig, renderConfig, patternConfig, clipboardConfig, structureMap);
    }

    public ClientConfig withBuilderConfig(BuilderConfig builderConfig) {
        return new ClientConfig(generalConfig, builderConfig, renderConfig, patternConfig, clipboardConfig, structureMap);
    }

    public ClientConfig withRenderConfig(RenderConfig renderConfig) {
        return new ClientConfig(generalConfig, builderConfig, renderConfig, patternConfig, clipboardConfig, structureMap);
    }

    public ClientConfig withPatternConfig(PatternConfig patternConfig) {
        return new ClientConfig(generalConfig, builderConfig, renderConfig, patternConfig, clipboardConfig, structureMap);
    }

    public ClientConfig withClipboardConfig(ClipboardConfig clipboardConfig) {
        return new ClientConfig(generalConfig, builderConfig, renderConfig, patternConfig, clipboardConfig, structureMap);
    }

    public ClientConfig withPassiveMode(boolean passiveMode) {
        return new ClientConfig(generalConfig, builderConfig.withPassiveMode(passiveMode), renderConfig, patternConfig, clipboardConfig, structureMap);
    }

    public ClientConfig withStructure(Structure structure) {
        var structureMap = Maps.newLinkedHashMap(this.structureMap);
        structureMap.put(structure.getMode(), structure);
        return new ClientConfig(generalConfig, builderConfig, renderConfig, patternConfig, clipboardConfig, Collections.unmodifiableMap(structureMap));
    }

    public Structure getStructure(BuildMode buildMode) {
        return structureMap.get(buildMode);
    }

}
