package dev.huskuraft.effortless;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.effortless.building.clipboard.Snapshot;
import dev.huskuraft.effortless.building.config.tag.SnapshotTagSerializer;

public final class EffortlessLibraryStorage {

    private static final String TAG_UUID = "UUID";
    private static final String TAG_SNAPSHOT = "Snapshot";

    private final EffortlessFiles files = new EffortlessFiles("library", 1);
    private final Map<Snapshot, UUID> saved = new IdentityHashMap<>();

    public synchronized List<Snapshot> load() {
        saved.clear();
        var snapshots = new ArrayList<Snapshot>();
        for (var tag : files.readAll()) {
            try {
                var snapshot = tag.getTag(TAG_SNAPSHOT, new SnapshotTagSerializer());
                snapshots.add(snapshot);
                saved.put(snapshot, tag.getUUID(TAG_UUID));
            } catch (Exception e) {
                Effortless.LOGGER.warn("Skipping unreadable snapshot", e);
            }
        }
        snapshots.sort(Comparator.comparingLong(Snapshot::createdTimestamp).reversed());
        return snapshots;
    }

    public synchronized void save(List<Snapshot> snapshots) throws IOException {
        for (var snapshot : snapshots) {
            if (snapshot.isEmpty() || saved.containsKey(snapshot)) {
                continue;
            }
            var id = UUID.randomUUID();
            var tag = RecordTag.newRecord();
            tag.putUUID(TAG_UUID, id);
            tag.putTag(TAG_SNAPSHOT, snapshot, new SnapshotTagSerializer());
            files.write(id, tag);
            saved.put(snapshot, id);
        }
        // only deletes snapshots it read or wrote, so an unreadable file stays on disk
        for (var entry : List.copyOf(saved.entrySet())) {
            if (snapshots.stream().noneMatch(snapshot -> snapshot == entry.getKey())) {
                files.delete(entry.getValue());
                saved.remove(entry.getKey());
            }
        }
    }

}
