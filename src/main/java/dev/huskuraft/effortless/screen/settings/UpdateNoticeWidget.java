package dev.huskuraft.effortless.screen.settings;

import dev.huskuraft.effortless.building.structure.BuildMode;
import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.AbstractWidget;
import dev.huskuraft.universal.api.gui.Dimens;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.platform.ModUpdate;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.universal.api.text.Text;

public class UpdateNoticeWidget extends AbstractWidget {

    public static final int HEIGHT = 32;
    public static final int BUTTON_WIDTH = 60;
    private static final ResourceLocation ICON = BuildMode.SINGLE.getIcon();
    private static final int ICON_SIZE = 16;
    private static final int ICON_BOX_SIZE = 20;
    // the background of an entry list
    private static final int ICON_BOX_COLOR = 0xdc000000;
    private static final int TITLE_COLOR = 0xff404040;
    private static final int TEXT_COLOR = 0xff707070;

    private final ModUpdate update;

    public UpdateNoticeWidget(Entrance entrance, int x, int y, int width, ModUpdate update) {
        super(entrance, x, y, width, HEIGHT, Text.translate("effortless.update.notice.title"));
        this.update = update;
    }

    @Override
    public void renderWidget(Renderer renderer, int mouseX, int mouseY, float deltaTick) {
        renderer.renderSprite(AbstractPanelScreen.DEMO_BACKGROUND_SPRITE, getX(), getY(), getWidth(), getHeight());
        var padding = getPadding();
        var boxX = getX() + padding;
        var boxY = getY() + padding;
        renderer.renderRect(boxX, boxY, boxX + ICON_BOX_SIZE, boxY + ICON_BOX_SIZE, ICON_BOX_COLOR);
        var iconOffset = (ICON_BOX_SIZE - ICON_SIZE) / 2;
        renderer.renderTexture(ICON, boxX + iconOffset, boxY + iconOffset, ICON_SIZE, ICON_SIZE, 0f, 0f, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
        var textX = getX() + padding * 2 + ICON_BOX_SIZE;
        var lineHeight = getTypeface().getLineHeight();
        var textY = getY() + (getHeight() - lineHeight * 2 - 2) / 2;
        renderer.renderTextFromStart(getTypeface(), Text.text(update.version()), textX, textY, TITLE_COLOR, false);
        renderer.renderTextFromStart(getTypeface(), Text.translate("effortless.update.notice.title"), textX, textY + lineHeight + 2, TEXT_COLOR, false);
    }

    public int getButtonX() {
        return getX() + getWidth() - getPadding() - BUTTON_WIDTH;
    }

    public int getButtonY() {
        return getY() + (getHeight() - Dimens.Buttons.HEIGHT) / 2;
    }

    // its own bounds: isMouseOver asks the screen, which asks this
    public boolean contains(double mouseX, double mouseY) {
        return mouseX >= getX() && mouseY >= getY() && mouseX < getX() + getWidth() && mouseY < getY() + getHeight();
    }

    private int getPadding() {
        return (getHeight() - ICON_BOX_SIZE) / 2;
    }
}
