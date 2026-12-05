package dev.huskuraft.effortless.building;

import javax.annotation.Nullable;

import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.tag.RecordTag;

/**
 * What a build should place: an item, and optionally the exact data it carries (a filled shulker
 * box, a named or dyed block), picked from an inventory. Without data any stack of the item will
 * do, preferably one carrying none.
 *
 * <p>The data is the stack as {@link World#saveItemStack} writes it, kept as a tag so a template
 * can be loaded from the config, or arrive over the network, before there is a world to turn it
 * back into a stack ({@link #toStack}). It is kept exactly as saved, stamped with the data version
 * of the Minecraft that saved it: an older game cannot read data a newer one saved, so it shows the
 * entry as unsupported and skips it, and saving the config there writes the data back untouched.
 */
public record ItemTemplate(Item item, @Nullable RecordTag data) {

    public static ItemTemplate of(Item item) {
        return new ItemTemplate(item, null);
    }

    /** The stack's item, and its data if it has any; the count is not kept. */
    public static ItemTemplate of(World world, ItemStack itemStack) {
        if (itemStack.isSameItemSameData(itemStack.getItem().getDefaultStack())) {
            return of(itemStack.getItem());
        }
        return new ItemTemplate(itemStack.getItem(), world.saveItemStack(itemStack.withCount(1)));
    }

    public boolean hasData() {
        return data != null;
    }

    /** Whether a newer Minecraft saved the data, which this game cannot read. */
    public boolean isFromNewerVersion(World world) {
        return data != null && !world.canLoadItemStack(data);
    }

    /**
     * One of it, data included, data from an older Minecraft upgraded; null if this game cannot read
     * the data (a newer Minecraft saved it, or its mod is gone), so it is never placed as a plain item.
     */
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

    /** Whether this game can use it, see {@link #loadStack}. */
    public boolean isSupported(World world) {
        return loadStack(world) != null;
    }

    /** {@link #loadStack}, or the plain item where that is null: what to show for the entry. */
    public ItemStack toStack(World world) {
        var itemStack = loadStack(world);
        return itemStack == null ? item.getDefaultStack() : itemStack;
    }

    /**
     * It as a build in this game uses it: data an older Minecraft saved upgraded once, so placing
     * does not run the data fixer for every block; null if it is not supported here.
     */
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
