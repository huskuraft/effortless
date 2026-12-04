package dev.huskuraft.effortless;

import java.io.File;
import java.io.IOException;

import dev.huskuraft.universal.api.file.ConfigFileStorage;
import dev.huskuraft.universal.api.file.FileType;
import dev.huskuraft.effortless.building.config.ClientConfig;
import dev.huskuraft.effortless.building.config.PatternConfig;
import dev.huskuraft.effortless.building.config.universal.ClientConfigConfigSerializer;
import dev.huskuraft.effortless.building.structure.BuildMode;
import dev.huskuraft.effortless.building.structure.builder.Structure;

public final class EffortlessClientConfigStorage extends ConfigFileStorage<ClientConfig> {

    public static final String CONFIG_NAME = "effortless-client.toml";

    private final EffortlessTransformerStorage transformerStorage = new EffortlessTransformerStorage();

    public EffortlessClientConfigStorage(EffortlessClient entrance) {
        super(CONFIG_NAME, FileType.TOML, new ClientConfigConfigSerializer());
    }

    @Override
    protected ClientConfig read(File file) throws IOException {
        return withTransformers(super.read(file));
    }

    @Override
    protected void write(File file, ClientConfig config) throws IOException {
        transformerStorage.save(config.patternConfig().transformerPreset());
        super.write(file, config);
    }

    @Override
    public ClientConfig getDefault() {
        return withTransformers(super.getDefault());
    }

    private ClientConfig withTransformers(ClientConfig config) {
        return config.withPatternConfig(new PatternConfig(transformerStorage.load(config.patternConfig().transformerPreset())));
    }

    public void setStructure(Structure structure) {
        set(get().withStructure(structure));
    }

    public Structure getStructure(BuildMode buildMode) {
        return get().getStructure(buildMode);
    }

}
