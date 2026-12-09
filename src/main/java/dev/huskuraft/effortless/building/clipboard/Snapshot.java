package dev.huskuraft.effortless.building.clipboard;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.math.Vector3d;
import dev.huskuraft.universal.api.math.Vector3i;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.universal.api.text.ChatFormatting;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.effortless.building.operation.ItemStackUtils;
import dev.huskuraft.effortless.building.pattern.MirrorContext;
import dev.huskuraft.effortless.building.pattern.MoveContext;
import dev.huskuraft.effortless.building.pattern.RotateContext;

// extras: what a schematic has beyond blocks (entities, pending ticks), kept as read and unused for now
public record Snapshot(
        String name, String author, String description, long createdTimestamp, List<BlockData> blockData, RecordTag extras
) {

    public static Snapshot EMPTY = new Snapshot("", 0, List.of());

    public Snapshot(String name, long createdTimestamp, List<BlockData> blockData) {
        this(name, "", "", createdTimestamp, blockData, null);
    }

    public boolean isEmpty() {
        return blockData.isEmpty();
    }

    public Text getDisplayName() {
        if (name.isBlank()) {
            return Text.translate("effortless.structure.unnamed").withStyle(ChatFormatting.GRAY);
        }
        return Text.text(name);
    }

    public Snapshot withInfo(String name, String author, String description) {
        return new Snapshot(name, author, description, createdTimestamp, blockData, extras);
    }

    public List<ItemStack> getItems() {
        return ItemStackUtils.flattenStack(blockData().stream().map(BlockData::blockState).filter(Objects::nonNull).map(blockState -> blockState.getItem().getDefaultStack().withCount(blockState.getRequiredItemCount())).collect(Collectors.toList()));
    }

    // what building it takes, one stack per item with the whole count, most needed first
    public List<ItemStack> getMaterials() {
        var counts = new LinkedHashMap<Item, Integer>();
        for (var block : blockData) {
            if (block.blockState() != null) {
                counts.merge(block.blockState().getItem(), block.blockState().getRequiredItemCount(), Integer::sum);
            }
        }
        return counts.entrySet().stream().sorted(Map.Entry.<Item, Integer>comparingByValue().reversed()).map(entry -> entry.getKey().getDefaultStack().withCount(entry.getValue())).filter(itemStack -> !itemStack.isEmpty()).toList();
    }

    public int volume() {
        var box = box();
        return (int) Math.min(Integer.MAX_VALUE, (long) box.x() * box.y() * box.z());
    }

    public Vector3i box() {
        if (blockData().isEmpty()) {
            return Vector3i.ZERO;
        }
        return new Vector3i(
                blockData().stream().mapToInt(blockSnapshot -> blockSnapshot.blockPosition().x()).max().getAsInt() - blockData().stream().mapToInt(blockSnapshot -> blockSnapshot.blockPosition().x()).min().getAsInt() + 1,
                blockData().stream().mapToInt(blockSnapshot -> blockSnapshot.blockPosition().y()).max().getAsInt() - blockData().stream().mapToInt(blockSnapshot -> blockSnapshot.blockPosition().y()).min().getAsInt() + 1,
                blockData().stream().mapToInt(blockSnapshot -> blockSnapshot.blockPosition().z()).max().getAsInt() - blockData().stream().mapToInt(blockSnapshot -> blockSnapshot.blockPosition().z()).min().getAsInt() + 1
        );
    }

    public Vector3d getCenter() {
        if (blockData().isEmpty()) {
            return Vector3d.ZERO;
        }

        var maxX = blockData().stream().mapToInt(blockSnapshot -> blockSnapshot.blockPosition().x()).max().getAsInt();
        var maxY = blockData().stream().mapToInt(blockSnapshot -> blockSnapshot.blockPosition().y()).max().getAsInt();
        var maxZ = blockData().stream().mapToInt(blockSnapshot -> blockSnapshot.blockPosition().z()).max().getAsInt();
        var minX = blockData().stream().mapToInt(blockSnapshot -> blockSnapshot.blockPosition().x()).min().getAsInt();
        var minY = blockData().stream().mapToInt(blockSnapshot -> blockSnapshot.blockPosition().y()).min().getAsInt();
        var minZ = blockData().stream().mapToInt(blockSnapshot -> blockSnapshot.blockPosition().z()).min().getAsInt();

        return new Vector3d(
                minX + (maxX - minX) / 2f + 0.5f,
                minY + (maxY - minY) / 2f + 0.5f,
                minZ + (maxZ - minZ) / 2f + 0.5f
        );

    }

    public Snapshot withBlockData(List<BlockData> blockData) {
        return new Snapshot(name, author, description, createdTimestamp, blockData, extras);
    }

    public Snapshot update(SnapshotTransform action) {
        switch (action) {
            case ROTATE_X -> {
                return withBlockData(blockData().stream().map(blockSnapshot -> blockSnapshot.rotate(RotateContext.CLOCKWISE_X_90)).collect(Collectors.toList()));
            }
            case ROTATE_Y -> {
                return withBlockData(blockData().stream().map(blockSnapshot -> blockSnapshot.rotate(RotateContext.CLOCKWISE_Y_90)).collect(Collectors.toList()));
            }
            case ROTATE_Z -> {
                return withBlockData(blockData().stream().map(blockSnapshot -> blockSnapshot.rotate(RotateContext.CLOCKWISE_Z_90)).collect(Collectors.toList()));
            }
            case MIRROR_X -> {
                return withBlockData(blockData().stream().map(blockSnapshot -> blockSnapshot.mirror(MirrorContext.MIRROR_X)).collect(Collectors.toList()));
            }
            case MIRROR_Y -> {
                return withBlockData(blockData().stream().map(blockSnapshot -> blockSnapshot.mirror(MirrorContext.MIRROR_Y)).collect(Collectors.toList()));
            }
            case MIRROR_Z -> {
                return withBlockData(blockData().stream().map(blockSnapshot -> blockSnapshot.mirror(MirrorContext.MIRROR_Z)).collect(Collectors.toList()));
            }
            case INCREASE_X -> {
                return withBlockData(blockData().stream().map(blockSnapshot -> blockSnapshot.move(MoveContext.relative(1, 0, 0))).collect(Collectors.toList()));
            }
            case INCREASE_Y -> {
                return withBlockData(blockData().stream().map(blockSnapshot -> blockSnapshot.move(MoveContext.relative(0, 1, 0))).collect(Collectors.toList()));
            }
            case INCREASE_Z -> {
                return withBlockData(blockData().stream().map(blockSnapshot -> blockSnapshot.move(MoveContext.relative(0, 0, 1))).collect(Collectors.toList()));
            }
            case DECREASE_X -> {
                return withBlockData(blockData().stream().map(blockSnapshot -> blockSnapshot.move(MoveContext.relative(-1, 0, 0))).collect(Collectors.toList()));
            }
            case DECREASE_Y -> {
                return withBlockData(blockData().stream().map(blockSnapshot -> blockSnapshot.move(MoveContext.relative(0, -1, 0))).collect(Collectors.toList()));
            }
            case DECREASE_Z -> {
                return withBlockData(blockData().stream().map(blockSnapshot -> blockSnapshot.move(MoveContext.relative(0, 0, -1))).collect(Collectors.toList()));
            }
        }
        return this;
    }
}
