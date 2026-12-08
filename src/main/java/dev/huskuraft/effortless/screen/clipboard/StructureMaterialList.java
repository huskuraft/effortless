package dev.huskuraft.effortless.screen.clipboard;

import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.gui.Dimens;
import dev.huskuraft.universal.api.gui.container.EditableEntryList;
import dev.huskuraft.universal.api.gui.slot.ItemSlot;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.ChatFormatting;
import dev.huskuraft.universal.api.text.Text;

// one row per item a structure needs: its icon, its name and the whole count
public final class StructureMaterialList extends EditableEntryList<ItemStack> {

    public StructureMaterialList(Entrance entrance, int x, int y, int width, int height) {
        super(entrance, x, y, width, height);
        setRenderSelection(false);
    }

    @Override
    protected MaterialEntry createHolder(ItemStack itemStack) {
        return new MaterialEntry(getEntrance(), itemStack);
    }

    private static class MaterialEntry extends EditableEntryList.Entry<ItemStack> {

        public MaterialEntry(Entrance entrance, ItemStack itemStack) {
            super(entrance, itemStack);
        }

        @Override
        public void onCreate() {
            addWidget(new ItemSlot(getEntrance(), getX() + 1, getY() + 1, Dimens.SLOT_WIDTH, Dimens.SLOT_HEIGHT, getItem().withCount(1), Text.empty()));
            addWidget(new TextWidget(getEntrance(), getX() + 6 + Dimens.SLOT_WIDTH, getY() + 6, getItem().getHoverName()));
            addWidget(new TextWidget(getEntrance(), getRight() - 4, getY() + 6, Text.text(String.valueOf(getItem().getCount())).withStyle(ChatFormatting.GRAY), TextWidget.Gravity.END));
        }

        @Override
        public int getHeight() {
            return Dimens.SLOT_HEIGHT + 6;
        }

    }
}
