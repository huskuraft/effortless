package dev.huskuraft.effortless.screen.clipboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import dev.huskuraft.effortless.Effortless;
import dev.huskuraft.effortless.EffortlessClient;
import dev.huskuraft.effortless.building.clipboard.LitematicReader;
import dev.huskuraft.effortless.building.clipboard.Snapshot;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.math.Vector3i;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.universal.api.text.Text;

// each row is the regions it imports: all of them first, then each one alone
public class EffortlessLitematicRegionsScreen extends AbstractPanelScreen {

    private final Consumer<Snapshot> consumer;
    private final RecordTag tag;
    private final String defaultName;
    private final List<String> regionNames;
    // read once per screen, null when unreadable
    private final Map<List<String>, Snapshot> snapshots = new HashMap<>();
    private SchematicPreviewList<List<String>> entries;
    private Button selectButton;

    public EffortlessLitematicRegionsScreen(Entrance entrance, RecordTag tag, String defaultName, Consumer<Snapshot> consumer) {
        super(entrance, Text.translate("effortless.structure.import.litematic.regions.title"), StructureSnapshotList.PANEL_WIDTH, PANEL_HEIGHT_FULL);
        this.consumer = consumer;
        this.tag = tag;
        this.defaultName = defaultName;
        this.regionNames = LitematicReader.getRegionNames(tag);
    }

    @Override
    protected EffortlessClient getEntrance() {
        return (EffortlessClient) super.getEntrance();
    }

    @Override
    public void onCreate() {

        addWidget(new TextWidget(getEntrance(), getLeft() + getWidth() / 2, getTop() + PANEL_TITLE_HEIGHT_1 - 10, getScreenTitle().withColor(AbstractPanelScreen.TITLE_COLOR), TextWidget.Gravity.CENTER));

        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.cancel"), button -> {
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0f, 0.5f).build());
        this.selectButton = addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.select"), button -> {
            detach();
            importSelected();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0.5f, 0.5f).build());

        this.entries = addWidget(new SchematicPreviewList<List<String>>(getEntrance(), getLeft() + PADDINGS_H, getTop() + PANEL_TITLE_HEIGHT_1, getWidth() - PADDINGS_H * 2 - 8, getHeight() - PANEL_TITLE_HEIGHT_1 - PANEL_BUTTON_ROW_HEIGHT_1,
                this::getSnapshot,
                selected -> selected.size() == regionNames.size() ? Text.translate("effortless.structure.import.litematic.regions.all") : Text.text(selected.get(0)),
                selected -> {
                    if (selected.size() == regionNames.size()) {
                        var box = getSnapshot(selected) == null ? Vector3i.ZERO : getSnapshot(selected).box();
                        return Text.translate("effortless.structure.import.litematic.regions.all_size", box.x(), box.y(), box.z(), regionNames.size());
                    }
                    var size = LitematicReader.getRegionSize(tag, selected.get(0));
                    return Text.text(size.x() + " × " + size.y() + " × " + size.z());
                }));
        this.entries.setAlwaysShowScrollbar(true);

        var rows = new ArrayList<List<String>>();
        rows.add(regionNames);
        for (var regionName : regionNames) {
            rows.add(List.of(regionName));
        }
        this.entries.reset(rows);
        this.entries.setSelected(this.entries.children().get(0));
    }

    @Override
    public void onReload() {
        selectButton.setActive(entries.hasSelected() && getSnapshot(entries.getSelected().getItem()) != null);
        if (entries.consumeDoubleClick() && entries.hasSelected()) {
            detach();
            importSelected();
        }
    }

    private Snapshot getSnapshot(List<String> selected) {
        if (!snapshots.containsKey(selected)) {
            try {
                snapshots.put(selected, LitematicReader.read(tag, defaultName, selected));
            } catch (Exception e) {
                Effortless.LOGGER.warn("Cannot import {} from {}", selected, defaultName, e);
                snapshots.put(selected, null);
            }
        }
        return snapshots.get(selected);
    }

    private void importSelected() {
        var snapshot = getSnapshot(entries.getSelected().getItem());
        if (snapshot == null) {
            getEntrance().getClient().getPlayer().sendMessage(Effortless.getSystemMessage(Text.translate("effortless.message.clipboard.client.cannot_import_snapshot", defaultName)));
            return;
        }
        consumer.accept(snapshot);
    }

}
