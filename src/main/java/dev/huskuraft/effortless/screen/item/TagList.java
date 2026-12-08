package dev.huskuraft.effortless.screen.item;

import dev.huskuraft.universal.api.core.Items;
import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.gui.Dimens;
import dev.huskuraft.universal.api.gui.container.EditableEntryList;
import dev.huskuraft.universal.api.gui.slot.ItemSlot;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.Text;

public final class TagList extends EditableEntryList<ResourceLocation> {

    public TagList(Entrance entrance, int x, int y, int width, int height) {
        super(entrance, x, y, width, height);
    }

    @Override
    protected Entry createHolder(ResourceLocation item) {
        return new Entry(getEntrance(), item);
    }

    public static class Entry extends EditableEntryList.Entry<ResourceLocation> {

        private TextWidget nameTextWidget;

        public Entry(Entrance entrance, ResourceLocation tag) {
            super(entrance, tag);
        }

        @Override
        public void onCreate() {
            addWidget(new ItemSlot(getEntrance(), getX() + 1, getY() + 1, Dimens.SLOT_WIDTH, Dimens.SLOT_HEIGHT, Items.NAME_TAG.item(), Text.empty()));
            this.nameTextWidget = addWidget(new TextWidget(getEntrance(), getX() + 24, getY() + 6, getDisplayName(getItem())));
        }

        @Override
        public void onReload() {
            nameTextWidget.setMessage(getDisplayName(item));
        }

        @Override
        public Text getNarration() {
            return Text.translate("effortless.narrator.select", getDisplayName(getItem()));
        }

        @Override
        public int getHeight() {
            return 24;
        }

        private Text getDisplayName(ResourceLocation tag) {
            return Text.text("#" + tag.getString());
        }

    }
}
