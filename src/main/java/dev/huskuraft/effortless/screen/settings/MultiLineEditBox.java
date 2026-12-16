package dev.huskuraft.effortless.screen.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import dev.huskuraft.universal.api.gui.input.EditBox;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.universal.api.text.Text;

// EditBox's look and keys over several wrapped lines; an EditBox, so 26.3+ turns text input on while it is focused
// key codes are GLFW's, which the API passes on every version
public class MultiLineEditBox extends EditBox {

    private static final int BORDER_COLOR_FOCUSED = 0xffffffff;
    private static final int BORDER_COLOR = 0xffa0a0a0;
    private static final int BACKGROUND_COLOR = 0xff000000;
    private static final int TEXT_COLOR = 0xffe0e0e0;
    private static final int HINT_COLOR = 0xff707070;
    private static final int PADDING = 4;

    private static final int KEY_ENTER = 257;
    private static final int KEY_BACKSPACE = 259;
    private static final int KEY_DELETE = 261;
    private static final int KEY_RIGHT = 262;
    private static final int KEY_LEFT = 263;
    private static final int KEY_DOWN = 264;
    private static final int KEY_UP = 265;
    private static final int KEY_HOME = 268;
    private static final int KEY_END = 269;
    private static final int KEY_KP_ENTER = 335;

    private String value = "";
    private int cursor;
    private int maxLength = Integer.MAX_VALUE;
    private int scroll;
    private int frame;
    private Text hint;
    private Consumer<String> responder = value -> {
    };

    public MultiLineEditBox(Entrance entrance, int x, int y, int width, int height, Text message) {
        super(entrance, x, y, width, height, message);
    }

    @Override
    public String getValue() {
        return value;
    }

    @Override
    public void setValue(String value) {
        this.value = value.length() > maxLength ? value.substring(0, maxLength) : value;
        this.cursor = this.value.length();
    }

    @Override
    public void setMaxLength(int maxLength) {
        this.maxLength = maxLength;
    }

    @Override
    public void setHint(Text hint) {
        this.hint = hint;
    }

    @Override
    public void setResponder(Consumer<String> responder) {
        this.responder = responder;
    }

    @Override
    public void onTick() {
        super.onTick();
        this.frame++;
    }

    @Override
    public boolean canConsumeInput() {
        return isVisible() && isFocused() && isActive();
    }

    private void insert(String text) {
        var filtered = new StringBuilder();
        for (var character : text.toCharArray()) {
            if (character == '\n' || character >= ' ' && character != 127) {
                filtered.append(character);
            }
        }
        var room = maxLength - value.length();
        var inserted = filtered.length() > room ? filtered.substring(0, Math.max(0, room)) : filtered.toString();
        this.value = value.substring(0, cursor) + inserted + value.substring(cursor);
        this.cursor += inserted.length();
        responder.accept(value);
    }

    private void delete(int amount) {
        var from = Math.max(0, Math.min(cursor, cursor + amount));
        var to = Math.min(value.length(), Math.max(cursor, cursor + amount));
        if (from == to) {
            return;
        }
        this.value = value.substring(0, from) + value.substring(to);
        this.cursor = from;
        responder.accept(value);
    }

    // start and end of each wrapped line, breaking at the last space that fits
    private List<int[]> getLines() {
        var lines = new ArrayList<int[]>();
        var width = getWidth() - PADDING * 2;
        var start = 0;
        while (true) {
            var newline = value.indexOf('\n', start);
            var end = newline < 0 ? value.length() : newline;
            var lineStart = start;
            while (getTypeface().measureWidth(value.substring(lineStart, end)) > width) {
                var fitting = getTypeface().subtractByWidth(value.substring(lineStart, end), width, false);
                var space = fitting.lastIndexOf(' ');
                var length = space > 0 ? space + 1 : Math.max(1, fitting.length());
                lines.add(new int[]{lineStart, lineStart + length});
                lineStart += length;
            }
            lines.add(new int[]{lineStart, end});
            if (newline < 0) {
                return lines;
            }
            start = newline + 1;
        }
    }

    private int getCursorLine(List<int[]> lines) {
        for (var i = lines.size() - 1; i >= 0; i--) {
            if (cursor >= lines.get(i)[0]) {
                return i;
            }
        }
        return 0;
    }

    private int getVisibleLines() {
        return Math.max(1, (getHeight() - PADDING * 2) / getTypeface().getLineHeight());
    }

    private void moveCursorToLine(List<int[]> lines, int line, int x) {
        var target = lines.get(Math.max(0, Math.min(lines.size() - 1, line)));
        var text = value.substring(target[0], target[1]);
        this.cursor = target[0] + getTypeface().subtractByWidth(text, x, false).length();
    }

    @Override
    public boolean onKeyPressed(int keyCode, int scanCode, int modifiers) {
        if (!canConsumeInput()) {
            return false;
        }
        var window = getEntrance().getClient().getWindow();
        if (window.isPaste(keyCode)) {
            insert(getEntrance().getClient().getClipboard());
            return true;
        }
        var lines = getLines();
        var line = getCursorLine(lines);
        var x = getTypeface().measureWidth(value.substring(lines.get(line)[0], cursor));
        switch (keyCode) {
            case KEY_ENTER, KEY_KP_ENTER -> insert("\n");
            case KEY_BACKSPACE -> delete(-1);
            case KEY_DELETE -> delete(1);
            case KEY_LEFT -> this.cursor = Math.max(0, cursor - 1);
            case KEY_RIGHT -> this.cursor = Math.min(value.length(), cursor + 1);
            case KEY_UP -> moveCursorToLine(lines, line - 1, x);
            case KEY_DOWN -> moveCursorToLine(lines, line + 1, x);
            case KEY_HOME -> this.cursor = lines.get(line)[0];
            case KEY_END -> this.cursor = lines.get(line)[1];
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean onCharTyped(char character, int modifiers) {
        if (!canConsumeInput() || character < ' ' || character == 127) {
            return false;
        }
        insert(Character.toString(character));
        return true;
    }

    @Override
    public boolean onMouseClicked(double mouseX, double mouseY, int button) {
        if (!isVisible() || !isActive()) {
            setFocused(false);
            return false;
        }
        var isMouseOver = isMouseOver(mouseX, mouseY);
        if (isMouseOver && !isFocused()) {
            getEntrance().getClient().getSoundManager().playButtonClickSound();
        }
        setFocused(isMouseOver);
        if (isMouseOver && button == 0) {
            var line = scroll + (int) (mouseY - getY() - PADDING) / getTypeface().getLineHeight();
            moveCursorToLine(getLines(), line, (int) (mouseX - getX() - PADDING));
        }
        return isMouseOver;
    }

    @Override
    public boolean onMouseScrolled(double mouseX, double mouseY, double amountX, double amountY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        this.scroll = Math.max(0, Math.min(getLines().size() - getVisibleLines(), scroll - (int) Math.signum(amountY)));
        return true;
    }

    @Override
    public void renderWidget(Renderer renderer, int mouseX, int mouseY, float deltaTick) {
        renderer.renderRect(getX(), getY(), getX() + getWidth(), getY() + getHeight(), isFocused() ? BORDER_COLOR_FOCUSED : BORDER_COLOR);
        renderer.renderRect(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1, BACKGROUND_COLOR);

        var lineHeight = getTypeface().getLineHeight();
        if (value.isEmpty() && !isFocused() && hint != null) {
            renderer.renderTextFromStart(getTypeface(), hint, getX() + PADDING, getY() + PADDING, HINT_COLOR, true);
            return;
        }
        var lines = getLines();
        var cursorLine = getCursorLine(lines);
        var visibleLines = getVisibleLines();
        if (cursorLine < scroll) {
            this.scroll = cursorLine;
        } else if (cursorLine >= scroll + visibleLines) {
            this.scroll = cursorLine - visibleLines + 1;
        }
        for (var i = scroll; i < Math.min(lines.size(), scroll + visibleLines); i++) {
            var y = getY() + PADDING + (i - scroll) * lineHeight;
            renderer.renderTextFromStart(getTypeface(), value.substring(lines.get(i)[0], lines.get(i)[1]), getX() + PADDING, y, TEXT_COLOR, true);
            if (i == cursorLine && isFocused() && frame / 6 % 2 == 0) {
                var x = getX() + PADDING + getTypeface().measureWidth(value.substring(lines.get(i)[0], cursor));
                renderer.renderRect(x, y - 1, x + 1, y + lineHeight - 1, TEXT_COLOR);
            }
        }
    }
}
