package dev.huskuraft.effortless;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import dev.huskuraft.universal.api.file.FileType;
import dev.huskuraft.universal.api.platform.Platform;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.universal.api.tag.Tag;
import dev.huskuraft.effortless.building.config.tag.TransformerTagSerializer;
import dev.huskuraft.effortless.building.pattern.Transformer;

public final class EffortlessTransformerStorage {

    private static final int VERSION = 1;

    private static final String TAG_VERSION = "Version";
    private static final String TAG_TRANSFORMER = "Transformer";

    private List<Transformer> saved = List.of();

    public synchronized List<Transformer> load(List<? extends Transformer> legacy) {
        var transformers = new ArrayList<Transformer>();
        for (var tag : readAll()) {
            try {
                transformers.add(tag.getTag(TAG_TRANSFORMER, new TransformerTagSerializer()));
            } catch (Exception e) {
                Effortless.LOGGER.warn("Skipping unreadable transformer preset", e);
            }
        }
        this.saved = List.copyOf(transformers);
        // presets older versions kept in effortless-client.toml, moved here by the next save
        for (var transformer : legacy) {
            if (transformers.stream().noneMatch(other -> other.getId().equals(transformer.getId()))) {
                transformers.add(transformer);
            }
        }
        return transformers;
    }

    public synchronized void save(List<? extends Transformer> transformers) throws IOException {
        for (var transformer : transformers) {
            if (!saved.contains(transformer)) {
                write(transformer);
            }
        }
        // only deletes presets it read or wrote, so an unreadable file stays on disk
        for (var transformer : saved) {
            if (transformers.stream().noneMatch(other -> other.getId().equals(transformer.getId()))) {
                Files.deleteIfExists(getFile(transformer).toPath());
            }
        }
        this.saved = List.copyOf(transformers);
    }

    private List<RecordTag> readAll() {
        var files = getDir().toFile().listFiles((dir, name) -> name.endsWith(".nbt"));
        if (files == null) {
            return List.of();
        }
        Arrays.sort(files);
        var tags = new ArrayList<RecordTag>();
        for (var file : files) {
            try {
                var tag = FileType.NBT.<Tag>getAdapter().read(file).asRecord();
                if (tag.getIntOrElse(TAG_VERSION, VERSION) > VERSION) {
                    Effortless.LOGGER.warn("Skipping transformer preset {} saved by a newer version", file);
                    continue;
                }
                tags.add(tag);
            } catch (Exception e) {
                Effortless.LOGGER.warn("Skipping unreadable transformer preset {}", file, e);
            }
        }
        return tags;
    }

    private void write(Transformer transformer) throws IOException {
        Files.createDirectories(getDir());
        var tag = RecordTag.newRecord();
        tag.putInt(TAG_VERSION, VERSION);
        tag.putTag(TAG_TRANSFORMER, transformer, new TransformerTagSerializer());
        FileType.NBT.<Tag>getAdapter().write(getFile(transformer), tag);
    }

    private static File getFile(Transformer transformer) {
        return getDir().resolve(transformer.getId() + ".nbt").toFile();
    }

    private static Path getDir() {
        return Platform.getInstance().getGameDir().resolve("effortless").resolve("transformers");
    }

}
