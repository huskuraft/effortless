package dev.huskuraft.effortless;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.effortless.building.config.tag.TransformerTagSerializer;
import dev.huskuraft.effortless.building.pattern.Transformer;

public final class EffortlessTransformerStorage {

    private static final String TAG_TRANSFORMER = "Transformer";

    private final EffortlessFiles files = new EffortlessFiles("transformers", 1);
    private List<Transformer> saved = List.of();

    public synchronized List<Transformer> load(List<? extends Transformer> legacy) {
        var transformers = new ArrayList<Transformer>();
        for (var tag : files.readAll()) {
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
                var tag = RecordTag.newRecord();
                tag.putTag(TAG_TRANSFORMER, transformer, new TransformerTagSerializer());
                files.write(transformer.getId(), tag);
            }
        }
        // only deletes presets it read or wrote, so an unreadable file stays on disk
        for (var transformer : saved) {
            if (transformers.stream().noneMatch(other -> other.getId().equals(transformer.getId()))) {
                files.delete(transformer.getId());
            }
        }
        this.saved = List.copyOf(transformers);
    }

}
