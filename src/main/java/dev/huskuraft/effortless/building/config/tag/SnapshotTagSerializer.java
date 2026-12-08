package dev.huskuraft.effortless.building.config.tag;

import java.util.ArrayList;
import java.util.List;

import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.BlockState;
import dev.huskuraft.universal.api.platform.ContentFactory;
import dev.huskuraft.universal.api.tag.ListTag;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.universal.api.tag.Tag;
import dev.huskuraft.universal.api.tag.TagSerializer;
import dev.huskuraft.effortless.building.clipboard.BlockData;
import dev.huskuraft.effortless.building.clipboard.Snapshot;

public class SnapshotTagSerializer implements TagSerializer<Snapshot> {

    private static final String TAG_NAME = "Name";
    private static final String TAG_AUTHOR = "Author";
    private static final String TAG_DESCRIPTION = "Description";
    private static final String TAG_CREATED = "Created";
    private static final String TAG_DATA_VERSION = "DataVersion";
    private static final String TAG_PALETTE = "Palette";
    private static final String TAG_BLOCKS = "Blocks";
    private static final String TAG_POS = "Pos";
    private static final String TAG_STATE = "State";
    private static final String TAG_DATA = "Data";
    private static final String TAG_EXTRAS = "Extras";

    private static final int NO_STATE = -1;

    @Override
    public Snapshot decode(Tag tag) {
        var contentFactory = ContentFactory.getInstance();
        var record = tag.asRecord();
        var dataVersion = record.getInt(TAG_DATA_VERSION);
        if (dataVersion > contentFactory.getDataVersion()) {
            throw new IllegalStateException("Saved by a newer Minecraft (data version " + dataVersion + ")");
        }

        var palette = record.getTag(TAG_PALETTE).asList().stream().map(state -> contentFactory.loadBlockState(state.asRecord(), dataVersion)).toList();

        var blockData = new ArrayList<BlockData>();
        for (var block : record.getTag(TAG_BLOCKS).asList().stream().toList()) {
            var entry = block.asRecord();
            var index = entry.getInt(TAG_STATE);
            var blockState = index == NO_STATE ? null : palette.get(index);
            var data = entry.getTag(TAG_DATA);
            var entityTag = data == null || blockState == null ? null : contentFactory.upgradeBlockEntityTag(blockState, data.asRecord(), dataVersion);
            blockData.add(new BlockData(BlockPosition.at(entry.getVector3i(TAG_POS)), blockState, entityTag));
        }
        var author = record.getTag(TAG_AUTHOR) == null ? "" : record.getString(TAG_AUTHOR);
        var description = record.getTag(TAG_DESCRIPTION) == null ? "" : record.getString(TAG_DESCRIPTION);
        var extras = record.getTag(TAG_EXTRAS);
        return new Snapshot(record.getString(TAG_NAME), author, description, record.getLong(TAG_CREATED), blockData, extras == null ? null : extras.asRecord());
    }

    @Override
    public Tag encode(Snapshot snapshot) {
        var contentFactory = ContentFactory.getInstance();
        var palette = new ArrayList<BlockState>();
        var blocks = new ArrayList<Tag>();
        for (var blockData : snapshot.blockData()) {
            var entry = RecordTag.newRecord();
            entry.putVector3i(TAG_POS, blockData.blockPosition().toVector3i());
            entry.putInt(TAG_STATE, getIndex(palette, blockData.blockState()));
            if (blockData.entityTag() != null) {
                entry.putTag(TAG_DATA, blockData.entityTag());
            }
            blocks.add(entry);
        }

        var tag = RecordTag.newRecord();
        tag.putString(TAG_NAME, snapshot.name());
        if (!snapshot.author().isEmpty()) {
            tag.putString(TAG_AUTHOR, snapshot.author());
        }
        if (!snapshot.description().isEmpty()) {
            tag.putString(TAG_DESCRIPTION, snapshot.description());
        }
        tag.putLong(TAG_CREATED, snapshot.createdTimestamp());
        tag.putInt(TAG_DATA_VERSION, contentFactory.getDataVersion());
        tag.putTag(TAG_PALETTE, ListTag.of(palette.stream().map(contentFactory::saveBlockState).toList()));
        tag.putTag(TAG_BLOCKS, ListTag.of(blocks));
        if (snapshot.extras() != null) {
            tag.putTag(TAG_EXTRAS, snapshot.extras());
        }
        return tag;
    }

    private static int getIndex(List<BlockState> palette, BlockState blockState) {
        if (blockState == null) {
            return NO_STATE;
        }
        var index = palette.indexOf(blockState);
        if (index == NO_STATE) {
            palette.add(blockState);
            index = palette.size() - 1;
        }
        return index;
    }

}
