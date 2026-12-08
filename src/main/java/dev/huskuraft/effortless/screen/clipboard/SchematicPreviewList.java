package dev.huskuraft.effortless.screen.clipboard;

import java.util.List;
import java.util.function.Function;

import dev.huskuraft.effortless.building.clipboard.Snapshot;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.gui.Dimens;
import dev.huskuraft.universal.api.gui.container.AbstractEntryList;
import dev.huskuraft.universal.api.gui.container.EditableEntryList;
import dev.huskuraft.universal.api.gui.slot.ItemSlot;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.ChatFormatting;
import dev.huskuraft.universal.api.text.Text;

// rows like the history list: a preview, a title, a gray line and the items; snapshot is null for an unreadable file
public final class SchematicPreviewList<T> extends EditableEntryList<T> {

    private static final int ITEMS_PER_ROW = 9;
    private static final int SLOT_SPACING = 1;

    private final Function<T, Snapshot> snapshots;
    private final Function<T, Text> titles;
    private final Function<T, Text> subtitles;

    public SchematicPreviewList(Entrance entrance, int x, int y, int width, int height, Function<T, Snapshot> snapshots, Function<T, Text> titles, Function<T, Text> subtitles) {
        super(entrance, x, y, width, height);
        this.snapshots = snapshots;
        this.titles = titles;
        this.subtitles = subtitles;
    }

    @Override
    protected PreviewEntry<T> createHolder(T key) {
        return new PreviewEntry<>(getEntrance(), key, snapshots.apply(key), titles.apply(key), subtitles.apply(key));
    }

    private static class PreviewEntry<T> extends EditableEntryList.Entry<T> {

        private final Snapshot snapshot;
        private final Text title;
        private final Text subtitle;
        private final List<ItemStack> items;

        public PreviewEntry(Entrance entrance, T key, Snapshot snapshot, Text title, Text subtitle) {
            super(entrance, key);
            this.snapshot = snapshot;
            this.title = title;
            this.subtitle = subtitle;
            this.items = snapshot == null ? List.of() : snapshot.getItems();
        }

        @Override
        public void onCreate() {
            var snapshotWidget = addWidget(new StructureSnapshotWidget(getEntrance(), getX() + 1, getY() + 1, Dimens.Icon.SIZE_66, Dimens.Icon.SIZE_66, snapshot == null ? Snapshot.EMPTY : snapshot));
            snapshotWidget.setBackgroundColor(0x9f6c6c6c);
            addWidget(new TextWidget(getEntrance(), getX() + 6 + Dimens.Icon.SIZE_66, getY() + 4, title));
            if (snapshot == null) {
                addWidget(new TextWidget(getEntrance(), getX() + 6 + Dimens.Icon.SIZE_66, getY() + 4 + 11, Text.translate("effortless.structure.import.litematic.unreadable").withStyle(ChatFormatting.RED)));
                return;
            }
            addWidget(new TextWidget(getEntrance(), getX() + 6 + Dimens.Icon.SIZE_66, getY() + 4 + 11, subtitle.withStyle(ChatFormatting.GRAY)));

            for (var i = 0; i < items.size(); i++) {
                var x = getX() + 5 + Dimens.Icon.SIZE_66 + i % ITEMS_PER_ROW * (Dimens.SLOT_WIDTH + SLOT_SPACING);
                var y = getY() + 4 + 11 + 11 + i / ITEMS_PER_ROW * (Dimens.SLOT_HEIGHT + SLOT_SPACING);
                addWidget(new ItemSlot(getEntrance(), x, y, Dimens.SLOT_WIDTH, Dimens.SLOT_HEIGHT, items.get(i), Text.text(String.valueOf(items.get(i).getCount()))));
            }
        }

        @Override
        public int getHeight() {
            if (((AbstractEntryList) getParent()).getSelected() == this) {
                return Dimens.Icon.SIZE_66 + 4 + Math.max((items.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW - 2, 0) * (Dimens.SLOT_HEIGHT + SLOT_SPACING);
            }
            return Dimens.Icon.SIZE_66 + 6;
        }

    }
}
