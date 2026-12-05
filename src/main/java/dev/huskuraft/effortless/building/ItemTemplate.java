package dev.huskuraft.effortless.building;

import javax.annotation.Nullable;

import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.tag.RecordTag;

// an item and optionally the exact data it carries, kept as saved with its data version
public record ItemTemplate(Item item, @Nullable RecordTag data) {

    public static ItemTemplate of(Item item) {
        return new ItemTemplate(item, null);
    }

    // the count is not kept
    public static ItemTemplate of(World world, ItemStack itemStack) {
        if (itemStack.isSameItemSameData(itemStack.getItem().getDefaultStack())) {
            return of(itemStack.getItem());
        }
        return new ItemTemplate(itemStack.getItem(), world.saveItemStack(itemStack.withCount(1)));
    }

    public boolean hasData() {
        return data != null;
    }

    public boolean isFromNewerVersion(World world) {
        return data != null && !world.canLoadItemStack(data);
    }

    // null if this game cannot read the data, so it is never placed as a plain item
    @Nullable
    public ItemStack loadStack(World world) {
        if (data == null) {
            return item.getDefaultStack();
        }
        if (!world.canLoadItemStack(data)) {
            return null;
        }
        var itemStack = world.loadItemStack(data);
        return itemStack == null || itemStack.isEmpty() ? null : itemStack;
    }

    public boolean isSupported(World world) {
        return loadStack(world) != null;
    }

    // the plain item where loadStack is null: what to show for the entry
    public ItemStack toStack(World world) {
        var itemStack = loadStack(world);
        return itemStack == null ? item.getDefaultStack() : itemStack;
    }

    // data an older Minecraft saved upgraded once; null if not supported here
    @Nullable
    public ItemTemplate forBuild(World world) {
        if (data == null) {
            return this;
        }
        var itemStack = loadStack(world);
        if (itemStack == null) {
            return null;
        }
        return world.getDataVersion(data) == world.getDataVersion() ? this : of(world, itemStack);
    }

}
