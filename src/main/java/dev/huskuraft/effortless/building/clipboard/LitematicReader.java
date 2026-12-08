package dev.huskuraft.effortless.building.clipboard;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.file.FileType;
import dev.huskuraft.universal.api.math.Vector3i;
import dev.huskuraft.universal.api.platform.ContentFactory;
import dev.huskuraft.universal.api.tag.ListTag;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.universal.api.tag.Tag;

// Litematica's .litematic schematics, positions kept relative to the schematic's origin
public final class LitematicReader {

    public static final String EXTENSION = ".litematic";

    private static final String TAG_DATA_VERSION = "MinecraftDataVersion";
    private static final String TAG_METADATA = "Metadata";
    private static final String TAG_NAME = "Name";
    private static final String TAG_AUTHOR = "Author";
    private static final String TAG_DESCRIPTION = "Description";
    private static final String TAG_TIME_CREATED = "TimeCreated";
    private static final String TAG_REGIONS = "Regions";
    private static final String TAG_POSITION = "Position";
    private static final String TAG_SIZE = "Size";
    private static final String TAG_PALETTE = "BlockStatePalette";
    private static final String TAG_BLOCK_STATES = "BlockStates";
    private static final String TAG_TILE_ENTITIES = "TileEntities";
    private static final String TAG_ENTITIES = "Entities";
    private static final String TAG_PENDING_BLOCK_TICKS = "PendingBlockTicks";
    private static final String TAG_PENDING_FLUID_TICKS = "PendingFluidTicks";
    private static final String TAG_EXTRAS_DATA_VERSION = "DataVersion";
    private static final String TAG_EXTRAS_POS = "Pos";
    private static final String TAG_X = "x";
    private static final String TAG_Y = "y";
    private static final String TAG_Z = "z";

    // schematics from before Litematica saved a data version are 1.12.2 ones
    private static final int DEFAULT_DATA_VERSION = 1343;

    private LitematicReader() {
    }

    public static RecordTag readTag(File file) throws IOException {
        return FileType.NBT.<Tag>getAdapter().read(file).asRecord();
    }

    public static String getDefaultName(File file) {
        var fileName = file.getName();
        return fileName.substring(0, fileName.length() - EXTENSION.length());
    }

    public static Snapshot read(File file) throws IOException {
        var tag = readTag(file);
        return read(tag, getDefaultName(file), getRegionNames(tag));
    }

    public static List<String> getRegionNames(RecordTag tag) {
        return tag.getTag(TAG_REGIONS).asRecord().keySet().stream().sorted().toList();
    }

    public static Vector3i getRegionSize(RecordTag tag, String regionName) {
        return getVector(tag.getTag(TAG_REGIONS).asRecord().getTag(regionName).asRecord().getTag(TAG_SIZE).asRecord()).abs();
    }

    // some of the regions start at the origin, so they paste where clicked; all of them keep the schematic's origin
    public static Snapshot read(RecordTag tag, String defaultName, List<String> regionNames) {
        var contentFactory = ContentFactory.getInstance();
        var dataVersion = tag.getIntOrElse(TAG_DATA_VERSION, DEFAULT_DATA_VERSION);
        if (dataVersion > contentFactory.getDataVersion()) {
            throw new IllegalStateException("Saved by a newer Minecraft (data version " + dataVersion + ")");
        }

        var metadata = tag.getTag(TAG_METADATA);
        var name = defaultName;
        var author = "";
        var description = "";
        var created = System.currentTimeMillis();
        if (metadata != null) {
            var record = metadata.asRecord();
            if (record.getTag(TAG_NAME) != null && !record.getString(TAG_NAME).isBlank()) {
                name = record.getString(TAG_NAME);
            }
            if (record.getTag(TAG_AUTHOR) != null) {
                author = record.getString(TAG_AUTHOR);
            }
            if (record.getTag(TAG_DESCRIPTION) != null) {
                description = record.getString(TAG_DESCRIPTION);
            }
            if (record.getTag(TAG_TIME_CREATED) != null) {
                created = record.getLong(TAG_TIME_CREATED);
            }
        }

        var regions = tag.getTag(TAG_REGIONS).asRecord();
        var selected = regionNames.stream().sorted().toList();
        var offset = Vector3i.ZERO;
        if (selected.size() < regions.keySet().size()) {
            var mins = selected.stream().map(key -> getMinCorner(regions.getTag(key).asRecord())).toList();
            offset = new Vector3i(mins.stream().mapToInt(Vector3i::x).min().orElse(0), mins.stream().mapToInt(Vector3i::y).min().orElse(0), mins.stream().mapToInt(Vector3i::z).min().orElse(0));
            if (selected.size() == 1) {
                name = name + " (" + selected.get(0) + ")";
            }
        }

        // regions in name order, a later one replacing an earlier one where they overlap
        var blockData = new LinkedHashMap<BlockPosition, BlockData>();
        var extraRegions = new ArrayList<Tag>();
        for (var key : selected) {
            readRegion(key, regions.getTag(key).asRecord(), dataVersion, offset, blockData, extraRegions);
        }
        return new Snapshot(name, author, description, created, List.copyOf(blockData.values()), getExtras(dataVersion, extraRegions));
    }

    private static RecordTag getExtras(int dataVersion, List<Tag> extraRegions) {
        if (extraRegions.isEmpty()) {
            return null;
        }
        var extras = RecordTag.newRecord();
        extras.putInt(TAG_EXTRAS_DATA_VERSION, dataVersion);
        extras.putTag(TAG_REGIONS, ListTag.of(extraRegions));
        return extras;
    }

    // what is not a block is kept untouched, with where its region starts in the snapshot
    private static void readExtras(String regionName, RecordTag region, Vector3i min, List<Tag> extraRegions) {
        var extra = RecordTag.newRecord();
        for (var key : List.of(TAG_ENTITIES, TAG_PENDING_BLOCK_TICKS, TAG_PENDING_FLUID_TICKS)) {
            var list = region.getTag(key);
            if (list != null && list.asList().size() > 0) {
                extra.putTag(key, list);
            }
        }
        if (extra.keySet().isEmpty()) {
            return;
        }
        extra.putString(TAG_NAME, regionName);
        extra.putVector3i(TAG_EXTRAS_POS, min);
        extraRegions.add(extra);
    }

    private static void readRegion(String regionName, RecordTag region, int dataVersion, Vector3i offset, Map<BlockPosition, BlockData> blockData, List<Tag> extraRegions) {
        var contentFactory = ContentFactory.getInstance();
        var size = getVector(region.getTag(TAG_SIZE).asRecord());
        var min = getMinCorner(region).sub(offset);
        readExtras(regionName, region, min, extraRegions);
        var sizeX = Math.abs(size.x());
        var sizeY = Math.abs(size.y());
        var sizeZ = Math.abs(size.z());

        var palette = region.getTag(TAG_PALETTE).asList().stream().map(state -> contentFactory.loadBlockState(state.asRecord(), dataVersion)).toList();
        var bits = getBits(palette.size());
        var states = region.getLongArray(TAG_BLOCK_STATES);
        if ((long) states.length * Long.SIZE < (long) sizeX * sizeY * sizeZ * bits) {
            throw new IllegalStateException("Region has fewer block states than its size");
        }

        var tileEntities = new HashMap<Vector3i, RecordTag>();
        var tileEntitiesTag = region.getTag(TAG_TILE_ENTITIES);
        if (tileEntitiesTag != null) {
            for (var entry : tileEntitiesTag.asList().stream().toList()) {
                var tileEntity = entry.asRecord();
                var relative = getVector(tileEntity);
                tileEntity.remove(TAG_X);
                tileEntity.remove(TAG_Y);
                tileEntity.remove(TAG_Z);
                tileEntities.put(relative, tileEntity);
            }
        }

        for (var y = 0; y < sizeY; y++) {
            for (var z = 0; z < sizeZ; z++) {
                for (var x = 0; x < sizeX; x++) {
                    var index = getEntry(states, bits, ((long) y * sizeZ + z) * sizeX + x);
                    if (index >= palette.size()) {
                        throw new IllegalStateException("Block state " + index + " is not in the palette");
                    }
                    var blockState = palette.get(index);
                    if (blockState == null || blockState.isAir()) {
                        continue;
                    }
                    var tileEntity = tileEntities.get(new Vector3i(x, y, z));
                    var entityTag = tileEntity == null ? null : contentFactory.upgradeBlockEntityTag(blockState, tileEntity, dataVersion);
                    var blockPosition = BlockPosition.at(min.add(x, y, z));
                    blockData.put(blockPosition, new BlockData(blockPosition, blockState, entityTag));
                }
            }
        }
    }

    private static Vector3i getVector(RecordTag tag) {
        return new Vector3i(tag.getInt(TAG_X), tag.getInt(TAG_Y), tag.getInt(TAG_Z));
    }

    private static Vector3i getMinCorner(RecordTag region) {
        return getMinCorner(getVector(region.getTag(TAG_POSITION).asRecord()), getVector(region.getTag(TAG_SIZE).asRecord()));
    }

    // a region grows from its position along its size, which is negative when it was selected backwards
    static Vector3i getMinCorner(Vector3i position, Vector3i size) {
        return position.add(size.x() < 0 ? size.x() + 1 : 0, size.y() < 0 ? size.y() + 1 : 0, size.z() < 0 ? size.z() + 1 : 0);
    }

    static int getBits(int paletteSize) {
        return Math.max(2, Integer.SIZE - Integer.numberOfLeadingZeros(paletteSize - 1));
    }

    // unlike Minecraft's own containers, Litematica packs entries across long boundaries
    static int getEntry(long[] data, int bits, long index) {
        var startBit = index * bits;
        var startLong = (int) (startBit >> 6);
        var endLong = (int) (((index + 1) * bits - 1) >> 6);
        var offset = (int) (startBit & 63);
        var mask = (1L << bits) - 1;
        if (startLong == endLong) {
            return (int) (data[startLong] >>> offset & mask);
        }
        return (int) ((data[startLong] >>> offset | data[endLong] << (Long.SIZE - offset)) & mask);
    }

}
