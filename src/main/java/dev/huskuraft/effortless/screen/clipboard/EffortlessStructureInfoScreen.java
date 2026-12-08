package dev.huskuraft.effortless.screen.clipboard;

import java.util.function.Consumer;

import dev.huskuraft.effortless.building.clipboard.Snapshot;
import dev.huskuraft.effortless.building.pattern.Transformer;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.gui.input.EditBox;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.Text;

public class EffortlessStructureInfoScreen extends AbstractPanelScreen {

    private static final int LABEL_WIDTH = 64;

    private final Consumer<Snapshot> consumer;
    private final Snapshot snapshot;
    private EditBox nameEditBox;
    private EditBox authorEditBox;
    private EditBox descriptionEditBox;

    public EffortlessStructureInfoScreen(Entrance entrance, Snapshot snapshot, Consumer<Snapshot> consumer) {
        super(entrance, Text.translate("effortless.structure.info.title"), PANEL_WIDTH_60, PANEL_TITLE_HEIGHT_1 + PANEL_TITLE_HEIGHT_2 * 3 + PANEL_BUTTON_ROW_HEIGHT_1);
        this.consumer = consumer;
        this.snapshot = snapshot;
    }

    @Override
    public void onCreate() {
        addWidget(new TextWidget(getEntrance(), getLeft() + getWidth() / 2, getTop() + PANEL_TITLE_HEIGHT_1 - 10, getScreenTitle().withColor(AbstractPanelScreen.TITLE_COLOR), TextWidget.Gravity.CENTER));

        this.nameEditBox = addRow(0, "effortless.structure.info.name", "effortless.structure.unnamed", snapshot.name());
        this.authorEditBox = addRow(1, "effortless.structure.info.author", "effortless.structure.info.author_hint", snapshot.author());
        this.descriptionEditBox = addRow(2, "effortless.structure.info.description", "effortless.structure.info.description_hint", snapshot.description());

        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.cancel"), button -> {
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0f, 0.5f).build());
        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.save"), button -> {
            consumer.accept(snapshot.withInfo(nameEditBox.getValue().trim(), authorEditBox.getValue().trim(), descriptionEditBox.getValue().trim()));
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0.5f, 0.5f).build());
    }

    private EditBox addRow(int row, String label, String hint, String value) {
        var y = getTop() + PANEL_TITLE_HEIGHT_1 + PANEL_TITLE_HEIGHT_2 * row;
        addWidget(new TextWidget(getEntrance(), getLeft() + PADDINGS_H, y + 6, Text.translate(label)));
        var editBox = addWidget(new EditBox(getEntrance(), getLeft() + PADDINGS_H + LABEL_WIDTH, y, getWidth() - PADDINGS_H * 2 - LABEL_WIDTH, PANEL_TITLE_HEIGHT_2 - Button.COMPAT_SPACING_V, Text.translate(label)));
        editBox.setMaxLength(Transformer.MAX_NAME_LENGTH);
        editBox.setHint(Text.translate(hint));
        editBox.setValue(value);
        return editBox;
    }

    @Override
    public void onReload() {
    }

}
