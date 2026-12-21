package dev.huskuraft.effortless.screen.clipboard;

import java.util.function.Consumer;

import dev.huskuraft.effortless.EffortlessClient;
import dev.huskuraft.effortless.building.clipboard.Snapshot;
import dev.huskuraft.effortless.networking.packets.player.PlayerSnapshotSharePacket;
import dev.huskuraft.effortless.screen.player.EffortlessOnlinePlayersScreen;
import dev.huskuraft.effortless.screen.settings.EffortlessSessionStatusScreen;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.Text;

// a structure sent to an online player, or saved to a file; the consumer gets it back as saved
public class EffortlessStructureExportScreen extends AbstractPanelScreen {

    private final Snapshot snapshot;
    private final Consumer<Snapshot> onSaved;

    public EffortlessStructureExportScreen(Entrance entrance, Snapshot snapshot, Consumer<Snapshot> onSaved) {
        super(entrance, Text.translate("effortless.structure.export.title"), PANEL_WIDTH_42, PANEL_TITLE_HEIGHT_1 + PANEL_BUTTON_ROW_HEIGHT_3);
        this.snapshot = snapshot;
        this.onSaved = onSaved;
    }

    @Override
    protected EffortlessClient getEntrance() {
        return (EffortlessClient) super.getEntrance();
    }

    @Override
    public void onCreate() {
        addWidget(new TextWidget(getEntrance(), getLeft() + getWidth() / 2, getTop() + PANEL_TITLE_HEIGHT_1 - 10, getScreenTitle().withColor(AbstractPanelScreen.TITLE_COLOR), TextWidget.Gravity.CENTER));

        addWidget(Button.builder(getEntrance(), Text.translate("effortless.structure.export.send_to_player"), button -> {
            detach();
            if (!getEntrance().getSessionManager().isSessionValid()) {
                new EffortlessSessionStatusScreen(getEntrance()).attach();
            } else {
                new EffortlessOnlinePlayersScreen(getEntrance(), playerInfo -> {
                    var player = getEntrance().getClient().getPlayer();
                    getEntrance().getChannel().sendPacket(new PlayerSnapshotSharePacket(player.getId(), playerInfo.getId(), snapshot));
                }).attach();
            }
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 2f, 0f, 1f).build());
        addWidget(Button.builder(getEntrance(), Text.translate("effortless.structure.export.save_to_file"), button -> {
            detach();
            EffortlessStructureFilesScreen.forSaving(getEntrance(), snapshot, onSaved).attach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 1f, 0f, 1f).build());

        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.cancel"), button -> {
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0f, 1f).build());
    }

    @Override
    public void onReload() {
    }

}
