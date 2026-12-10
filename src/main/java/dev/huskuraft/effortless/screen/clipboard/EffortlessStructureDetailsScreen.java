package dev.huskuraft.effortless.screen.clipboard;

import dev.huskuraft.effortless.EffortlessClient;
import dev.huskuraft.effortless.building.Storage;
import dev.huskuraft.effortless.building.clipboard.Snapshot;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.Text;

// a structure before it is imported: a Preview tab, and an Items tab with its size and block count beside what it needs
public class EffortlessStructureDetailsScreen extends AbstractPanelScreen {

    private final Snapshot snapshot;
    private final Runnable onImport;
    private boolean showItems;
    private Button previewTabButton;
    private Button itemsTabButton;
    private StructureSnapshotWidget previewWidget;
    private StructureStatList statList;
    private StructureMaterialList materialList;

    public EffortlessStructureDetailsScreen(Entrance entrance, Snapshot snapshot, Runnable onImport) {
        super(entrance, snapshot.getDisplayName(), PANEL_WIDTH_60, PANEL_HEIGHT_FULL);
        this.snapshot = snapshot;
        this.onImport = onImport;
    }

    @Override
    protected EffortlessClient getEntrance() {
        return (EffortlessClient) super.getEntrance();
    }

    @Override
    public void onCreate() {
        addWidget(new TextWidget(getEntrance(), getLeft() + getWidth() / 2, getTop() + PANEL_TITLE_HEIGHT_1 - 10, getScreenTitle().copy().withColor(AbstractPanelScreen.TITLE_COLOR), TextWidget.Gravity.CENTER));

        this.previewTabButton = addWidget(Button.builder(getEntrance(), Text.translate("effortless.structure.details.preview"), button -> {
            this.showItems = false;
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), PANEL_TITLE_HEIGHT_1 + PANEL_BUTTON_ROW_HEIGHT_1, 0f, 0f, 0.5f).build());
        this.itemsTabButton = addWidget(Button.builder(getEntrance(), Text.translate("effortless.structure.details.items"), button -> {
            this.showItems = true;
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), PANEL_TITLE_HEIGHT_1 + PANEL_BUTTON_ROW_HEIGHT_1, 0f, 0.5f, 0.5f).build());

        var contentTop = getTop() + PANEL_TITLE_HEIGHT_1 + PANEL_BUTTON_ROW_HEIGHT_1N;
        var contentHeight = getHeight() - PANEL_TITLE_HEIGHT_1 - PANEL_BUTTON_ROW_HEIGHT_1N - PANEL_BUTTON_ROW_HEIGHT_1;

        this.previewWidget = addWidget(new StructureSnapshotWidget(getEntrance(), getLeft() + PADDINGS_H, contentTop, getWidth() - PADDINGS_H * 2, contentHeight, snapshot));

        this.statList = addWidget(new StructureStatList(getEntrance(), getLeft() + PADDINGS_H, contentTop, StructureStatList.WIDTH, contentHeight));
        this.statList.reset(StructureStatList.getStats(snapshot));

        var materialsLeft = getLeft() + PADDINGS_H + StructureStatList.WIDTH + StructureStatList.SPACING;
        this.materialList = addWidget(new StructureMaterialList(getEntrance(), materialsLeft, contentTop, getRight() - PADDINGS_H - 8 - materialsLeft, contentHeight));
        this.materialList.setAlwaysShowScrollbar(true);
        this.materialList.setStorage(Storage.create(getEntrance().getClient().getPlayer(), true));
        this.materialList.reset(snapshot.getMaterials());

        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.back"), button -> {
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0f, 0.5f).build());
        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.import"), button -> {
            detach();
            onImport.run();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0.5f, 0.5f).build());
    }

    @Override
    public void onReload() {
        previewTabButton.setActive(showItems);
        itemsTabButton.setActive(!showItems);
        previewWidget.setVisible(!showItems);
        statList.setVisible(showItems);
        materialList.setVisible(showItems);
    }

}
