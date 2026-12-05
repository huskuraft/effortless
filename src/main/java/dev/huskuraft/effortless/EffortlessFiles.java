package dev.huskuraft.effortless;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import dev.huskuraft.universal.api.file.FileType;
import dev.huskuraft.universal.api.platform.Platform;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.universal.api.tag.Tag;

// effortless/<kind>/<uuid>.effortless in the game folder, see AGENTS.md
final class EffortlessFiles {

    private static final String EXTENSION = ".effortless";
    private static final String TAG_VERSION = "Version";

    private final String kind;
    private final int version;

    EffortlessFiles(String kind, int version) {
        this.kind = kind;
        this.version = version;
    }

    List<RecordTag> readAll() {
        var files = getDir().toFile().listFiles((dir, name) -> name.endsWith(EXTENSION));
        if (files == null) {
            return List.of();
        }
        Arrays.sort(files);
        var tags = new ArrayList<RecordTag>();
        for (var file : files) {
            try {
                var tag = FileType.NBT.<Tag>getAdapter().read(file).asRecord();
                if (tag.getIntOrElse(TAG_VERSION, version) > version) {
                    Effortless.LOGGER.warn("Skipping {} saved by a newer version", file);
                    continue;
                }
                tags.add(tag);
            } catch (Exception e) {
                Effortless.LOGGER.warn("Skipping unreadable {}", file, e);
            }
        }
        return tags;
    }

    void write(UUID id, RecordTag tag) throws IOException {
        Files.createDirectories(getDir());
        tag.putInt(TAG_VERSION, version);
        FileType.NBT.<Tag>getAdapter().write(getFile(id), tag);
    }

    void delete(UUID id) throws IOException {
        Files.deleteIfExists(getFile(id).toPath());
    }

    private File getFile(UUID id) {
        return getDir().resolve(id + EXTENSION).toFile();
    }

    private Path getDir() {
        return Platform.getInstance().getGameDir().resolve("effortless").resolve(kind);
    }

}
