package dev.huskuraft.effortless.screen.settings;

import java.util.ArrayList;
import java.util.List;

import dev.huskuraft.effortless.Effortless;
import dev.huskuraft.effortless.EffortlessClient;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.gui.input.EditBox;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.gui.tooltip.TooltipHelper;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.platform.ModReport;
import dev.huskuraft.universal.api.platform.ModReporter;
import dev.huskuraft.universal.api.text.ChatFormatting;
import dev.huskuraft.universal.api.text.Text;

public class EffortlessReportScreen extends AbstractPanelScreen {

    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MAX_DESCRIPTION_LENGTH = 2000;
    private static final int MAX_CONTACT_LENGTH = 100;
    private static final int INPUT_HEIGHT = 20;
    private static final int INPUT_SPACING = 4;

    private String title = "";
    private String description = "";
    private String contact = "";
    private boolean includeDetails = true;
    private boolean sending;
    private Button detailsButton;
    private Button sendButton;

    public EffortlessReportScreen(Entrance entrance) {
        super(entrance, Text.translate("effortless.feedback.title"), PANEL_WIDTH_60, PANEL_HEIGHT_FULL);
    }

    @Override
    protected EffortlessClient getEntrance() {
        return (EffortlessClient) super.getEntrance();
    }

    @Override
    public void onCreate() {
        addWidget(new TextWidget(getEntrance(), getLeft() + getWidth() / 2, getTop() + PANEL_TITLE_HEIGHT_1 - 10, getScreenTitle().withColor(AbstractPanelScreen.TITLE_COLOR), TextWidget.Gravity.CENTER));

        var left = getLeft() + PADDINGS_H;
        var width = getWidth() - PADDINGS_H * 2;
        var titleY = getTop() + PANEL_TITLE_HEIGHT_1;
        var contactY = getTop() + getHeight() - PANEL_BUTTON_ROW_HEIGHT_2 - INPUT_HEIGHT;
        var descriptionY = titleY + INPUT_HEIGHT + INPUT_SPACING;

        var titleBox = addWidget(new EditBox(getEntrance(), left, titleY, width, INPUT_HEIGHT, Text.translate("effortless.report.issue_title")));
        titleBox.setMaxLength(MAX_TITLE_LENGTH);
        titleBox.setHint(Text.translate("effortless.report.issue_title"));
        titleBox.setValue(title);
        titleBox.setResponder(value -> this.title = value);

        var descriptionBox = addWidget(new MultiLineEditBox(getEntrance(), left, descriptionY, width, contactY - INPUT_SPACING - descriptionY, Text.translate("effortless.report.description")));
        descriptionBox.setMaxLength(MAX_DESCRIPTION_LENGTH);
        descriptionBox.setHint(Text.translate("effortless.report.description"));
        descriptionBox.setValue(description);
        descriptionBox.setResponder(value -> this.description = value);

        var contactBox = addWidget(new EditBox(getEntrance(), left, contactY, width, INPUT_HEIGHT, Text.translate("effortless.report.contact")));
        contactBox.setMaxLength(MAX_CONTACT_LENGTH);
        contactBox.setHint(Text.translate("effortless.report.contact"));
        contactBox.setValue(contact);
        contactBox.setResponder(value -> this.contact = value);

        this.detailsButton = addWidget(Button.builder(getEntrance(), Text.empty(), button -> {
            this.includeDetails = !includeDetails;
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 1f, 0f, 1f).build());

        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.cancel"), button -> {
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0f, 0.5f).build());
        this.sendButton = addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.send"), button -> {
            send();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0.5f, 0.5f).build());
    }

    @Override
    public void onReload() {
        detailsButton.setMessage(Text.translate("effortless.report.include_details").append(": ").append(Text.translate(includeDetails ? "effortless.report.on" : "effortless.report.off")));
        var tooltip = new ArrayList<Text>(List.of(Text.translate("effortless.report.include_details").withStyle(ChatFormatting.WHITE), TooltipHelper.holdShiftForSummary()));
        if (TooltipHelper.isSummaryButtonDown()) {
            tooltip.add(Text.empty());
            tooltip.addAll(TooltipHelper.wrapLines(getTypeface(), Text.translate("effortless.report.include_details.tooltip").withStyle(ChatFormatting.GRAY)));
        }
        detailsButton.setTooltip(tooltip);
        sendButton.setActive(!sending && !title.isBlank());
    }

    private void send() {
        this.sending = true;
        var report = new ModReport(ModReport.Type.BUG, title.trim(), description.trim(), contact.trim(), includeDetails, includeDetails, includeDetails);
        ModReporter.send(Effortless.MOD_ID, report).thenAccept(id -> getEntrance().getClient().execute(() -> {
            this.sending = false;
            var player = getEntrance().getClient().getPlayer();
            if (id.isPresent()) {
                detach();
            }
            if (player != null) {
                // the first part of the id is enough to find the report
                var message = id.map(value -> Text.translate("effortless.message.report.client.sent", value.length() > 8 ? value.substring(0, 8) : value))
                        .orElse(Text.translate("effortless.message.report.client.cannot_send"));
                player.sendMessage(Effortless.getSystemMessage(message));
            }
        }));
    }

}
