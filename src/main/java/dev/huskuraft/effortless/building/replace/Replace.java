package dev.huskuraft.effortless.building.replace;

import java.util.List;

import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.effortless.building.Option;

public record Replace(
        ReplaceStrategy replaceStrategy,
        List<ItemStack> replaceList,
        boolean isQuick,
        List<ResourceLocation> replaceTags
) implements Option  {

    public static final Replace DISABLED = new Replace(ReplaceStrategy.DISABLED, List.of(), false, List.of());

    public Replace withReplaceStrategy(ReplaceStrategy replaceStrategy) {
        return new Replace(replaceStrategy, replaceList(), isQuick(), replaceTags());
    }

    public Replace withReplaceMode(ReplaceMode replaceMode) {
        return new Replace(replaceStrategy(), replaceList(), replaceMode == ReplaceMode.QUICK, replaceTags());
    }

    public Replace withQuick(boolean isQuick) {
        return new Replace(replaceStrategy(), replaceList(), isQuick, replaceTags());
    }

    public Replace withReplaceList(List<ItemStack> replaceList) {
        return new Replace(replaceStrategy(), replaceList, isQuick(), replaceTags());
    }

    public Replace withReplaceTags(List<ResourceLocation> replaceTags) {
        return new Replace(replaceStrategy(), replaceList(), isQuick(), replaceTags);
    }

    public Replace next() {
        return withReplaceStrategy(replaceStrategy().next());
    }

    public boolean isInReplaceList(Item item) {
        return replaceList().stream().anyMatch(itemStack -> itemStack.getItem().equals(item)) || replaceTags().stream().anyMatch(item::isIn);
    }

    @Override
    public String getName() {
        return replaceStrategy().getName();
    }

    @Override
    public String getCategory() {
        return isQuick ? "quick_replace" : "replace";
    }
}
