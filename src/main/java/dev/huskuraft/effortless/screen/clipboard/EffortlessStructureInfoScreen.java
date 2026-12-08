package dev.huskuraft.effortless.screen.clipboard;

import java.util.function.Consumer;

import dev.huskuraft.effortless.building.clipboard.Snapshot;
import dev.huskuraft.effortless.building.pattern.Transformer;
import dev.huskuraft.effortless.screen.settings.SettingOptionsList;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.Text;

public class EffortlessStructureInfoScreen extends AbstractPanelScreen {

    private final Consumer<Snapshot> consumer;
    private final Snapshot snapshot;
    private String name;
    private String author;
    private String description;

    public EffortlessStructureInfoScreen(Entrance entrance, Snapshot snapshot, Consumer<Snapshot> consumer) {
        super(entrance, Text.translate("effortless.structure.info.title"), PANEL_WIDTH_60, PANEL_HEIGHT_FULL);
        this.consumer = consumer;
        this.snapshot = snapshot;
        this.name = snapshot.name();
        this.author = snapshot.author();
        this.description = snapshot.description();
    }

    @Override
    public void onCreate() {
        addWidget(new TextWidget(getEntrance(), getLeft() + getWidth() / 2, getTop() + PANEL_TITLE_HEIGHT_1 - 10, getScreenTitle().withColor(AbstractPanelScreen.TITLE_COLOR), TextWidget.Gravity.CENTER));

        var entries = addWidget(new SettingOptionsList(getEntrance(), getLeft() + PADDINGS_H, getTop() + PANEL_TITLE_HEIGHT_1, getWidth() - PADDINGS_H * 2 - 8, getHeight() - PANEL_TITLE_HEIGHT_1 - PANEL_BUTTON_ROW_HEIGHT_1, false, false));
        entries.setAlwaysShowScrollbar(true);
        entries.addTextEntry(Text.translate("effortless.structure.info.name"), null, name, Text.translate("effortless.structure.unnamed"), Transformer.MAX_NAME_LENGTH, value -> {
            this.name = value;
        });
        entries.addTextEntry(Text.translate("effortless.structure.info.author"), null, author, Text.translate("effortless.structure.info.author_hint"), Transformer.MAX_NAME_LENGTH, value -> {
            this.author = value;
        });
        entries.addTextEntry(Text.translate("effortless.structure.info.description"), null, description, Text.translate("effortless.structure.info.description_hint"), Transformer.MAX_NAME_LENGTH, value -> {
            this.description = value;
        });

        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.cancel"), button -> {
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0f, 0.5f).build());
        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.save"), button -> {
            consumer.accept(snapshot.withInfo(name.trim(), author.trim(), description.trim()));
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0.5f, 0.5f).build());
    }

    @Override
    public void onReload() {
    }

}
