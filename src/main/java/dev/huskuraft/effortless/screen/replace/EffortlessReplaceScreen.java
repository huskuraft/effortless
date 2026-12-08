package dev.huskuraft.effortless.screen.replace;

import java.util.Arrays;
import java.util.function.Consumer;

import dev.huskuraft.effortless.EffortlessClient;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.ChatFormatting;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.effortless.building.replace.Replace;
import dev.huskuraft.effortless.building.replace.ReplaceStrategy;
import dev.huskuraft.effortless.screen.settings.SettingOptionsList;

public class EffortlessReplaceScreen extends AbstractPanelScreen {

    private final Consumer<Replace> consumer;
    private Replace replace;

    public EffortlessReplaceScreen(Entrance entrance) {
        super(entrance, Text.translate("effortless.option.replace"), PANEL_WIDTH_60, PANEL_TITLE_HEIGHT_1 + PANEL_BUTTON_ROW_HEIGHT_2N + PANEL_BUTTON_ROW_HEIGHT_1);
        this.consumer = replace -> {
            getEntrance().getStructureBuilder().setReplace(getEntrance().getClient().getPlayer(), this.replace);
        };
        this.replace = getEntrance().getStructureBuilder().getContext(getEntrance().getClient().getPlayer()).replace();
    }

    @Override
    protected EffortlessClient getEntrance() {
        return (EffortlessClient) super.getEntrance();
    }

    @Override
    public void onCreate() {
        addWidget(new TextWidget(getEntrance(), getLeft() + getWidth() / 2, getTop() + PANEL_TITLE_HEIGHT_1 - 10, getScreenTitle().withColor(AbstractPanelScreen.TITLE_COLOR), TextWidget.Gravity.CENTER));

        var entries = addWidget(new SettingOptionsList(getEntrance(), getLeft() + PADDINGS_H, getTop() + PANEL_TITLE_HEIGHT_1, getWidth() - PADDINGS_H * 2 - 8, getHeight() - PANEL_TITLE_HEIGHT_1 - PANEL_BUTTON_ROW_HEIGHT_1, false, false));

        var replaceStrategyDescription = Text.empty();
        for (var replaceStrategy : ReplaceStrategy.values()) {
            if (replaceStrategy.ordinal() > 0) {
                replaceStrategyDescription = replaceStrategyDescription.append("\n");
            }
            replaceStrategyDescription = replaceStrategyDescription.append(replaceStrategy.getNameText().withStyle(ChatFormatting.WHITE)).append(": ").append(replaceStrategy.getTooltipText());
        }

        entries.addSelectorEntry(Text.translate("effortless.option.replace_strategy"), null, Arrays.stream(ReplaceStrategy.values()).map(ReplaceStrategy::getNameText).toList(), Arrays.stream(ReplaceStrategy.values()).toList(), replace.replaceStrategy(), value -> {
            this.replace = replace.withReplaceStrategy(value);
        }).setDescription(replaceStrategyDescription);

        entries.addSwitchEntry(Text.translate("effortless.option.quick_replace"), null, replace.isQuick(), value -> {
            this.replace = replace.withQuick(value);
        }).setDescription(Text.translate("effortless.action.replace_mode_quick.tooltip"));

        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.done"), button -> {
            detachAll();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0f, 1f).build());
    }

    @Override
    public void onReload() {
        this.consumer.accept(this.replace);
    }
}
