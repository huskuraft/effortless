package dev.huskuraft.effortless.building.clipboard;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import dev.huskuraft.effortless.building.config.tag.SnapshotTagSerializer;
import dev.huskuraft.universal.api.file.FileType;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.universal.api.tag.Tag;

// a structure saved by hand, laid out like the history files: a root Version and the Snapshot
public final class EffortlessStructureFile {

    public static final String EXTENSION = ".effortless";

    private static final String TAG_VERSION = "Version";
    private static final String TAG_SNAPSHOT = "Snapshot";
    private static final int VERSION = 1;

    private EffortlessStructureFile() {
    }

    public static Snapshot read(File file) throws IOException {
        var tag = FileType.NBT.<Tag>getAdapter().read(file).asRecord();
        if (tag.getIntOrElse(TAG_VERSION, VERSION) > VERSION) {
            throw new IllegalStateException("Saved by a newer Effortless");
        }
        return tag.getTag(TAG_SNAPSHOT, new SnapshotTagSerializer());
    }

    public static void write(File file, Snapshot snapshot) throws IOException {
        Files.createDirectories(file.toPath().getParent());
        var tag = RecordTag.newRecord();
        tag.putInt(TAG_VERSION, VERSION);
        tag.putTag(TAG_SNAPSHOT, snapshot, new SnapshotTagSerializer());
        FileType.NBT.<Tag>getAdapter().write(file, tag);
    }

}
