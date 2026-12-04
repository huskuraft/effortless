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
 * back into a stack ({@link #toStack}).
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

    /** One of it, data included; the plain item if the data no longer loads (a removed mod item). */
    public ItemStack toStack(World world) {
        if (data == null) {
            return item.getDefaultStack();
        }
        var itemStack = world.loadItemStack(data);
        return itemStack == null || itemStack.isEmpty() ? item.getDefaultStack() : itemStack;
    }

}
