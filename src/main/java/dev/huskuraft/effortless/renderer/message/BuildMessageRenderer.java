package dev.huskuraft.effortless.renderer.message;

import java.util.List;

import dev.huskuraft.effortless.EffortlessClient;
import dev.huskuraft.universal.api.math.MathUtils;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.universal.api.utils.ColorUtils;

/**
 * The build message used to go through the vanilla action bar, which offers no say over its
 * position, its background or how many lines it gets. It is drawn here instead, as one panel with a
 * row per line, sitting below the line the action bar occupies so both can be on screen at once.
 */
public class BuildMessageRenderer {

    private static final int FADE_TICKS = 4;
    private static final int ALIVE_TICKS = 10;
    private static final int PADDING_X = 4;
    private static final int PADDING_Y = 3;
    private static final int ROW_SPACING = 1;
    /** Clears the action bar at height - 68 without reaching the experience bar. */
    private static final int OFFSET_Y = 34;
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final float BACKGROUND_OPACITY = 0.8f;

    private final Entrance entrance;

    private List<Text> rows = List.of();
    private int ticksAlive = 0;
    private int ticksTillRemoval = 0;

    public BuildMessageRenderer(Entrance entrance) {
        this.entrance = entrance;
    }

    public EffortlessClient getEntrance() {
        return (EffortlessClient) entrance;
    }

    /**
     * Has to be called every tick the message should stay up. Going quiet fades it out, so the
     * caller cannot leak a message by returning early.
     */
    public void showMessage(List<Text> rows) {
        this.rows = rows;
        this.ticksTillRemoval = ALIVE_TICKS;
    }

    public void clearMessage() {
        this.ticksTillRemoval = MathUtils.min(ticksTillRemoval, FADE_TICKS);
    }

    public void tick() {
        if (ticksTillRemoval > 0) {
            ticksTillRemoval--;
            ticksAlive++;
        } else {
            ticksAlive = 0;
            rows = List.of();
        }
    }

    private float getAlpha(float deltaTick) {
        var fadeOut = (ticksTillRemoval - deltaTick) / FADE_TICKS;
        var fadeIn = (ticksAlive + deltaTick) / FADE_TICKS;
        return MathUtils.clamp(MathUtils.min(fadeOut, fadeIn), 0f, 1f);
    }

    public void renderGuiOverlay(Renderer renderer, float deltaTick) {
        if (rows.isEmpty()) {
            return;
        }
        var alpha = getAlpha(deltaTick);
        if (alpha <= 0) {
            return;
        }

        var typeface = getEntrance().getClient().getTypeface();
        var rowHeight = typeface.getLineHeight() + ROW_SPACING;
        var width = rows.stream().mapToInt(typeface::measureWidth).max().orElse(0) + PADDING_X * 2;
        var height = rowHeight * rows.size() - ROW_SPACING + PADDING_Y * 2;

        var x = (renderer.getWindow().getGuiScaledWidth() - width) / 2;
        var y = renderer.getWindow().getGuiScaledHeight() - OFFSET_Y - height;

        renderer.renderRect(x, y, x + width, y + height, renderer.optionColor(BACKGROUND_OPACITY * alpha));

        var rowY = y + PADDING_Y;
        for (var row : rows) {
            renderer.renderTextFromCenter(typeface, row, x + width / 2, rowY, ColorUtils.setAlpha(TEXT_COLOR, (double) alpha), true);
            rowY += rowHeight;
        }
    }

}
