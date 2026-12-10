package dev.huskuraft.effortless.screen.clipboard;

import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.gui.Dimens;
import dev.huskuraft.universal.api.gui.container.EditableEntryList;
import dev.huskuraft.universal.api.gui.slot.ItemSlot;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.ChatFormatting;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.effortless.building.Storage;

// one row per item a structure needs: its icon, its name and how many you have of the whole count
public final class StructureMaterialList extends EditableEntryList<ItemStack> {

    private Storage storage;

    public StructureMaterialList(Entrance entrance, int x, int y, int width, int height) {
        super(entrance, x, y, width, height);
        setRenderSelection(false);
    }

    public void setStorage(Storage storage) {
        this.storage = storage;
    }

    @Override
    protected MaterialEntry createHolder(ItemStack itemStack) {
        return new MaterialEntry(getEntrance(), itemStack, storage == null ? Integer.MAX_VALUE : storage.getCount(itemStack.getItem()));
    }

    private static class MaterialEntry extends EditableEntryList.Entry<ItemStack> {

        private final int available;

        public MaterialEntry(Entrance entrance, ItemStack itemStack, int available) {
            super(entrance, itemStack);
            this.available = available;
        }

        @Override
        public void onCreate() {
            addWidget(new ItemSlot(getEntrance(), getX() + 1, getY() + 1, Dimens.SLOT_WIDTH, Dimens.SLOT_HEIGHT, getItem().withCount(1), Text.empty()));
            addWidget(new TextWidget(getEntrance(), getX() + 6 + Dimens.SLOT_WIDTH, getY() + 6, getItem().getHoverName()));
            addWidget(new TextWidget(getEntrance(), getRight() - 4, getY() + 6, getCountText(), TextWidget.Gravity.END));
        }

        private Text getCountText() {
            var required = getItem().getCount();
            if (available == Integer.MAX_VALUE) {
                return Text.text(String.valueOf(required)).withStyle(ChatFormatting.GRAY);
            }
            return Text.text(available + "/" + required).withStyle(available < required ? ChatFormatting.RED : ChatFormatting.GRAY);
        }

        @Override
        public int getHeight() {
            return Dimens.SLOT_HEIGHT + 6;
        }

    }
}
