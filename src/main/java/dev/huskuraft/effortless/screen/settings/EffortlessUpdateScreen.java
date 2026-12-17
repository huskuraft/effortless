package dev.huskuraft.effortless.screen.settings;

import dev.huskuraft.effortless.Effortless;
import dev.huskuraft.effortless.EffortlessClient;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.gui.text.MessageTextWidget;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.platform.ModUpdate;
import dev.huskuraft.universal.api.platform.ModUpdater;
import dev.huskuraft.universal.api.text.Text;

public class EffortlessUpdateScreen extends AbstractPanelScreen {

    private static final int MESSAGE_HEIGHT = 56;

    private final ModUpdate update;
    private boolean downloading;
    // written by the download thread
    private volatile double progress;
    private Button updateButton;

    public EffortlessUpdateScreen(Entrance entrance, ModUpdate update) {
        super(entrance, Text.translate("effortless.update.title"), PANEL_WIDTH_60, PANEL_TITLE_HEIGHT_1 + MESSAGE_HEIGHT + PANEL_BUTTON_ROW_HEIGHT_1);
        this.update = update;
    }

    @Override
    protected EffortlessClient getEntrance() {
        return (EffortlessClient) super.getEntrance();
    }

    @Override
    public void onCreate() {
        addWidget(new TextWidget(getEntrance(), getLeft() + getWidth() / 2, getTop() + PANEL_TITLE_HEIGHT_1 - 10, getScreenTitle().withColor(AbstractPanelScreen.TITLE_COLOR), TextWidget.Gravity.CENTER));
        addWidget(new MessageTextWidget(getEntrance(), getLeft() + PADDINGS_H, getTop() + PANEL_TITLE_HEIGHT_1, getWidth() - PADDINGS_H * 2, MESSAGE_HEIGHT - 4, Text.translate("effortless.update.description", update.version()), MessageTextWidget.Gravity.CENTER));

        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.cancel"), button -> {
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0f, 0.5f).build());
        this.updateButton = addWidget(Button.builder(getEntrance(), Text.translate("effortless.update.notice.update"), button -> {
            download();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0.5f, 0.5f).build());
    }

    @Override
    public void onReload() {
        if (downloading) {
            updateButton.setMessage(Text.translate("effortless.update.downloading", (int) (progress * 100) + "%"));
        }
        updateButton.setActive(!downloading);
    }

    private void download() {
        this.downloading = true;
        ModUpdater.update(Effortless.MOD_ID, Effortless.MODRINTH_PROJECT_ID, update.version(), value -> this.progress = value)
                .thenAccept(status -> getEntrance().getClient().execute(() -> onDownloaded(status)));
    }

    private void onDownloaded(ModUpdater.Status status) {
        detach();
        var message = switch (status) {
            case READY -> Text.translate("effortless.update.message.ready", update.version());
            case UNAVAILABLE -> Text.translate("effortless.update.message.unavailable", update.version(), update.homepage());
            case FAILED -> Text.translate("effortless.update.message.failed");
        };
        var player = getEntrance().getClient().getPlayer();
        if (player != null) {
            player.sendMessage(Effortless.getSystemMessage(message));
        }
    }

}
