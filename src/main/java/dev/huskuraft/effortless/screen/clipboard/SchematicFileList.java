package dev.huskuraft.effortless.screen.clipboard;

import java.util.function.Function;

import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.gui.Dimens;
import dev.huskuraft.universal.api.gui.container.EditableEntryList;
import dev.huskuraft.universal.api.gui.slot.ItemSlot;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.Text;

// one line per folder or file: an icon and a title
public final class SchematicFileList extends EditableEntryList<String> {

    private final Function<String, Item> icons;
    private final Function<String, Text> titles;

    public SchematicFileList(Entrance entrance, int x, int y, int width, int height, Function<String, Item> icons, Function<String, Text> titles) {
        super(entrance, x, y, width, height);
        this.icons = icons;
        this.titles = titles;
    }

    @Override
    protected FileEntry createHolder(String row) {
        return new FileEntry(getEntrance(), row, icons.apply(row), titles.apply(row));
    }

    private static class FileEntry extends EditableEntryList.Entry<String> {

        private final Item icon;
        private final Text title;

        public FileEntry(Entrance entrance, String row, Item icon, Text title) {
            super(entrance, row);
            this.icon = icon;
            this.title = title;
        }

        @Override
        public void onCreate() {
            addWidget(new ItemSlot(getEntrance(), getX() + 1, getY() + 1, Dimens.SLOT_WIDTH, Dimens.SLOT_HEIGHT, icon, Text.empty()));
            addWidget(new TextWidget(getEntrance(), getX() + 6 + Dimens.SLOT_WIDTH, getY() + 6, title));
        }

        @Override
        public int getHeight() {
            return Dimens.SLOT_HEIGHT + 6;
        }

    }
}
