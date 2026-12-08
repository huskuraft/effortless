package dev.huskuraft.effortless.screen.clipboard;

import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.gui.Dimens;
import dev.huskuraft.universal.api.gui.container.AbstractEntryList;
import dev.huskuraft.universal.api.gui.container.EditableEntryList;
import dev.huskuraft.universal.api.gui.slot.ItemSlot;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.ChatFormatting;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.effortless.building.clipboard.Snapshot;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class StructureSnapshotList extends EditableEntryList<Snapshot> {

    private static final int ITEMS_PER_ROW = 9;
    private static final int SLOT_SPACING = 1;

    public StructureSnapshotList(Entrance entrance, int x, int y, int width, int height) {
        super(entrance, x, y, width, height);
    }

    @Override
    protected SnapshotEntry createHolder(Snapshot Snapshot) {
        return new SnapshotEntry(getEntrance(), Snapshot);
    }

    private static class SnapshotEntry extends Entry<Snapshot> {

        private StructureSnapshotWidget snapshotWidget;
        private TextWidget textWidget;
        private TextWidget detailsTextWidget;
        private Snapshot itemsSnapshot;
        private List<ItemStack> items;

        public SnapshotEntry(Entrance entrance, Snapshot snapshot) {
            super(entrance, snapshot);
        }

        @Override
        public void onCreate() {
            this.snapshotWidget = addWidget(new StructureSnapshotWidget(getEntrance(), getX() + 1, getY() + 1, Dimens.Icon.SIZE_66, Dimens.Icon.SIZE_66, getItem()));
            this.snapshotWidget.setBackgroundColor(0x9f6c6c6c);
            this.textWidget = addWidget(new TextWidget(getEntrance(), getX() + 6 + Dimens.Icon.SIZE_66, getY() + 4, getItem().getDisplayName()));
            this.detailsTextWidget = addWidget(new TextWidget(getEntrance(), getX() + 6 + Dimens.Icon.SIZE_66, getY() + 4 + 11, Text.text(getDetails(getItem())).withStyle(ChatFormatting.GRAY)));

            var items = getItems();
            for (var i = 0; i < items.size(); i++) {
                var x = getX() + 5 + Dimens.Icon.SIZE_66 + i % ITEMS_PER_ROW * (Dimens.SLOT_WIDTH + SLOT_SPACING);
                var y = getY() + 4 + 11 + 11 + i / ITEMS_PER_ROW * (Dimens.SLOT_HEIGHT + SLOT_SPACING);
                addWidget(new ItemSlot(getEntrance(), x, y, Dimens.SLOT_WIDTH, Dimens.SLOT_HEIGHT, items.get(i), Text.text(String.valueOf(items.get(i).getCount()))));
            }
        }

        @Override
        public void onReload() {

        }

        @Override
        public int getHeight() {
            if (((AbstractEntryList) getParent()).getSelected() == this) {
                return Dimens.Icon.SIZE_66 + 4 + Math.max((getItems().size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW - 2, 0) * (Dimens.SLOT_HEIGHT + SLOT_SPACING);
            }
            return Dimens.Icon.SIZE_66 + 6;
        }

        private static String getDetails(Snapshot snapshot) {
            return Stream.of(snapshot.author(), snapshot.description()).filter(text -> !text.isBlank()).collect(Collectors.joining(" · "));
        }

        // the layout asks for every row's height several times a frame, and counting walks every block
        private List<ItemStack> getItems() {
            if (itemsSnapshot != getItem()) {
                itemsSnapshot = getItem();
                items = getItem().getItems();
            }
            return items;
        }

    }
}
