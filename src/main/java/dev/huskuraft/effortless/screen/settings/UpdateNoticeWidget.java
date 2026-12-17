package dev.huskuraft.effortless.screen.settings;

import dev.huskuraft.effortless.Effortless;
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
    private static final ResourceLocation ICON = ResourceLocation.of(Effortless.MOD_ID, "icon.png");
    private static final int ICON_SIZE = 20;
    private static final int ICON_TEXTURE_SIZE = 128;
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
        renderer.renderTexture(ICON, getX() + padding, getY() + padding, ICON_SIZE, ICON_SIZE, 0f, 0f, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE);
        var textX = getX() + padding * 2 + ICON_SIZE;
        var lineHeight = getTypeface().getLineHeight();
        var textY = getY() + (getHeight() - lineHeight * 2 - 2) / 2;
        renderer.renderTextFromStart(getTypeface(), Text.translate("effortless.update.notice.title"), textX, textY, TITLE_COLOR, false);
        renderer.renderTextFromStart(getTypeface(), Text.text(update.version()), textX, textY + lineHeight + 2, TEXT_COLOR, false);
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
        return (getHeight() - ICON_SIZE) / 2;
    }
}
