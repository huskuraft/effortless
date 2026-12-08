package dev.huskuraft.effortless.screen.clipboard;

import java.util.List;
import java.util.Map;

import dev.huskuraft.effortless.building.clipboard.Snapshot;

import dev.huskuraft.universal.api.gui.container.EditableEntryList;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.ChatFormatting;
import dev.huskuraft.universal.api.text.Text;

// a label over its value, one per row, like "Size" over "7 × 8 × 7"
public final class StructureStatList extends EditableEntryList<Map.Entry<Text, Text>> {

    // beside a StructureMaterialList, SPACING apart
    public static final int WIDTH = 84;
    public static final int SPACING = 4;

    public static List<Map.Entry<Text, Text>> getStats(Snapshot snapshot) {
        var box = snapshot.box();
        return List.of(
                Map.entry(Text.translate("effortless.structure.details.size"), Text.text(box.x() + " × " + box.y() + " × " + box.z())),
                Map.entry(Text.translate("effortless.structure.details.blocks"), Text.text(String.valueOf(snapshot.blockData().size())))
        );
    }

    public StructureStatList(Entrance entrance, int x, int y, int width, int height) {
        super(entrance, x, y, width, height);
        setRenderSelection(false);
        setShowScrollBar(false);
    }

    @Override
    protected StatEntry createHolder(Map.Entry<Text, Text> stat) {
        return new StatEntry(getEntrance(), stat);
    }

    private static class StatEntry extends EditableEntryList.Entry<Map.Entry<Text, Text>> {

        public StatEntry(Entrance entrance, Map.Entry<Text, Text> stat) {
            super(entrance, stat);
        }

        @Override
        public void onCreate() {
            addWidget(new TextWidget(getEntrance(), getX() + 4, getY() + 2, getItem().getKey()));
            addWidget(new TextWidget(getEntrance(), getX() + 4, getY() + 2 + 11, getItem().getValue().copy().withStyle(ChatFormatting.GRAY)));
        }

        @Override
        public int getHeight() {
            return 26;
        }

    }
}
