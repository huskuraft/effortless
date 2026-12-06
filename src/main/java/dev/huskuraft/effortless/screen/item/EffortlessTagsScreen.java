package dev.huskuraft.effortless.screen.item;

import java.util.List;
import java.util.function.Consumer;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.gui.input.EditBox;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.Text;

public class EffortlessTagsScreen extends AbstractPanelScreen {

    private static final int ADD_BUTTON_WIDTH = 60;

    private final Consumer<List<ResourceLocation>> consumer;
    private EditBox tagEditBox;
    private TagList entries;
    private Button addButton;
    private Button deleteButton;
    private Button clearButton;

    private List<ResourceLocation> tags;

    public EffortlessTagsScreen(Entrance entrance, Text title, List<ResourceLocation> tags, Consumer<List<ResourceLocation>> consumer) {
        super(entrance, title, PANEL_WIDTH_60, PANEL_HEIGHT_FULL);
        this.consumer = consumer;
        this.tags = tags.stream().distinct().toList();
    }

    @Override
    public void onCreate() {

        addWidget(new TextWidget(getEntrance(), getLeft() + getWidth() / 2, getTop() + PANEL_TITLE_HEIGHT_1 - 10, getScreenTitle().withColor(AbstractPanelScreen.TITLE_COLOR), TextWidget.Gravity.CENTER));

        this.tagEditBox = addWidget(new EditBox(getEntrance(), getLeft() + PADDINGS_H, getTop() + PANEL_TITLE_HEIGHT_1, getWidth() - PADDINGS_H * 2 - ADD_BUTTON_WIDTH - INNER_PADDINGS_H, PANEL_TITLE_HEIGHT_2 - Button.COMPAT_SPACING_V, Text.translate("effortless.tags.hint")));
        this.tagEditBox.setMaxLength(256);
        this.tagEditBox.setHint(Text.translate("effortless.tags.hint"));

        this.addButton = addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.add"), button -> {
            var tag = toTagId(tagEditBox.getValue());
            if (!tag.isEmpty() && tags.stream().noneMatch(location -> location.getString().equals(tag))) {
                entries.insertSelected(ResourceLocation.decompose(tag));
            }
            tagEditBox.setValue("");
        }).setBounds(getLeft() + getWidth() - PADDINGS_H - ADD_BUTTON_WIDTH, getTop() + PANEL_TITLE_HEIGHT_1, ADD_BUTTON_WIDTH, PANEL_TITLE_HEIGHT_2 - Button.COMPAT_SPACING_V).build());

        this.entries = addWidget(new TagList(getEntrance(), getLeft() + PADDINGS_H, getTop() + PANEL_TITLE_HEIGHT_1 + PANEL_TITLE_HEIGHT_2, getWidth() - PADDINGS_H * 2 - 8, getHeight() - PANEL_TITLE_HEIGHT_1 - PANEL_TITLE_HEIGHT_2 - PANEL_BUTTON_ROW_HEIGHT_2));
        this.entries.setAlwaysShowScrollbar(true);
        this.entries.reset(tags);

        this.deleteButton = addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.delete"), button -> {
            if (entries.hasSelected()) {
                entries.deleteSelected();
            }
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 1f, 0f, 0.5f).build());

        this.clearButton = addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.clear"), button -> {
            entries.clear();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 1f, 0.5f, 0.5f).build());

        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.cancel"), button -> {
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0f, 0.5f).build());

        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.save"), button -> {
            consumer.accept(tags);
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0.5f, 0.5f).build());

    }

    @Override
    public void onReload() {
        this.tags = entries.items();
        this.addButton.setActive(!toTagId(tagEditBox.getValue()).isEmpty());
        this.deleteButton.setActive(entries.hasSelected());
        this.clearButton.setActive(!entries.items().isEmpty());
    }

    private static String toTagId(String text) {
        var id = text.trim().toLowerCase().replaceFirst("^#", "");
        if (!id.isEmpty() && !id.contains(":")) {
            id = "minecraft:" + id;
        }
        return id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") ? id : "";
    }

}
