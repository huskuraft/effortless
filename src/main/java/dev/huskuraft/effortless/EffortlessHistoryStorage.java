package dev.huskuraft.effortless;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.effortless.building.clipboard.Snapshot;
import dev.huskuraft.effortless.building.config.tag.SnapshotTagSerializer;

public final class EffortlessHistoryStorage {

    private static final String TAG_SNAPSHOT = "Snapshot";

    private final EffortlessFiles files = new EffortlessFiles("history", 1);
    private final Set<Snapshot> saved = Collections.newSetFromMap(new IdentityHashMap<>());

    public synchronized List<Snapshot> load() {
        saved.clear();
        var snapshots = new ArrayList<Snapshot>();
        for (var tag : files.readAll()) {
            try {
                var snapshot = tag.getTag(TAG_SNAPSHOT, new SnapshotTagSerializer());
                snapshots.add(snapshot);
                saved.add(snapshot);
            } catch (Exception e) {
                Effortless.LOGGER.warn("Skipping unreadable snapshot", e);
            }
        }
        // newest first, as appendHistory keeps them
        snapshots.sort(Comparator.comparingLong(Snapshot::createdTimestamp).reversed());
        return snapshots;
    }

    public synchronized void save(List<Snapshot> snapshots) throws IOException {
        for (var snapshot : snapshots) {
            if (snapshot.isEmpty() || saved.contains(snapshot)) {
                continue;
            }
            var tag = RecordTag.newRecord();
            tag.putTag(TAG_SNAPSHOT, snapshot, new SnapshotTagSerializer());
            files.write(UUID.randomUUID(), tag);
            saved.add(snapshot);
        }
    }

}
