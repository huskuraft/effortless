package dev.huskuraft.effortless.screen.clipboard;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import dev.huskuraft.effortless.Effortless;
import dev.huskuraft.effortless.EffortlessClient;
import dev.huskuraft.effortless.building.clipboard.LitematicReader;
import dev.huskuraft.effortless.building.clipboard.Snapshot;
import dev.huskuraft.effortless.building.pattern.randomize.ItemRandomizer;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.gui.input.EditBox;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.platform.Platform;
import dev.huskuraft.universal.api.platform.SearchTree;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.universal.api.text.Text;

// the schematics folder Litematica saves to
public class EffortlessLitematicFilesScreen extends AbstractPanelScreen {

    private final Consumer<Snapshot> consumer;
    private final Path dir;
    private final List<String> files;
    // read once per screen, null when unreadable; the list is rebuilt on every search
    private final Map<String, RecordTag> tags = new HashMap<>();
    private final Map<String, Snapshot> snapshots = new HashMap<>();
    private TextWidget titleTextWidget;
    private SchematicPreviewList<String> entries;
    private EditBox searchEditBox;
    private Button selectButton;
    private Button cancelButton;

    public EffortlessLitematicFilesScreen(Entrance entrance, Consumer<Snapshot> consumer) {
        super(entrance, Text.translate("effortless.structure.import.litematic.title"), PANEL_WIDTH_60, PANEL_HEIGHT_FULL);
        this.consumer = consumer;
        this.dir = Platform.getInstance().getGameDir().resolve("schematics");
        this.files = findFiles(dir);
    }

    @Override
    protected EffortlessClient getEntrance() {
        return (EffortlessClient) super.getEntrance();
    }

    @Override
    public void onCreate() {

        this.titleTextWidget = addWidget(new TextWidget(getEntrance(), getLeft() + getWidth() / 2, getTop() + PANEL_TITLE_HEIGHT_1 - 10, getScreenTitle().withColor(AbstractPanelScreen.TITLE_COLOR), TextWidget.Gravity.CENTER));

        this.searchEditBox = addWidget(
                new EditBox(getEntrance(), getLeft() + PADDINGS_H, getTop() + PANEL_TITLE_HEIGHT_1, getWidth() - PADDINGS_H * 2, PANEL_TITLE_HEIGHT_2 - Button.COMPAT_SPACING_V, Text.translate("effortless.item.picker.search"))
        );
        this.searchEditBox.setMaxLength(ItemRandomizer.MAX_NAME_LENGTH);
        this.searchEditBox.setHint(Text.translate("effortless.structure.import.litematic.search_hint"));
        this.searchEditBox.setResponder(text -> {
            setSearchResult(text);
        });

        this.cancelButton = addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.cancel"), button -> {
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0f, 0.5f).build());
        this.selectButton = addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.select"), button -> {
            detach();
            importSelected();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0.5f, 0.5f).build());

        this.entries = addWidget(new SchematicPreviewList<String>(getEntrance(), getLeft() + PADDINGS_H, getTop() + PANEL_TITLE_HEIGHT_1 + PANEL_TITLE_HEIGHT_2, getWidth() - PADDINGS_H * 2 - 8, getHeight() - PANEL_TITLE_HEIGHT_1 - PANEL_TITLE_HEIGHT_2 - PANEL_BUTTON_ROW_HEIGHT_1,
                this::getSnapshot,
                file -> getSnapshot(file) == null ? Text.text(file) : Text.text(getSnapshot(file).name()),
                file -> getRegionCount(file) > 1 ? Text.translate("effortless.structure.import.litematic.file_regions", file, getRegionCount(file)) : Text.text(file)));
        this.entries.setAlwaysShowScrollbar(true);
        this.entries.reset(files);
    }

    @Override
    public void onReload() {
        selectButton.setActive(entries.hasSelected() && getSnapshot(entries.getSelected().getItem()) != null);
        if (entries.consumeDoubleClick() && entries.hasSelected()) {
            detach();
            importSelected();
        }
    }

    private RecordTag getTag(String file) {
        if (!tags.containsKey(file)) {
            try {
                tags.put(file, LitematicReader.readTag(dir.resolve(file).toFile()));
            } catch (Exception e) {
                Effortless.LOGGER.warn("Cannot read {}", dir.resolve(file), e);
                tags.put(file, null);
            }
        }
        return tags.get(file);
    }

    private Snapshot getSnapshot(String file) {
        if (!snapshots.containsKey(file)) {
            var tag = getTag(file);
            try {
                snapshots.put(file, tag == null ? null : LitematicReader.read(tag, LitematicReader.getDefaultName(dir.resolve(file).toFile()), LitematicReader.getRegionNames(tag)));
            } catch (Exception e) {
                Effortless.LOGGER.warn("Cannot import {}", dir.resolve(file), e);
                snapshots.put(file, null);
            }
        }
        return snapshots.get(file);
    }

    private int getRegionCount(String file) {
        var tag = getTag(file);
        return tag == null ? 0 : LitematicReader.getRegionNames(tag).size();
    }

    private void importSelected() {
        var file = entries.getSelected().getItem();
        var snapshot = getSnapshot(file);
        if (snapshot == null) {
            getEntrance().getClient().getPlayer().sendMessage(Effortless.getSystemMessage(Text.translate("effortless.message.clipboard.client.cannot_import_snapshot", Path.of(file).getFileName().toString())));
            return;
        }
        if (getRegionCount(file) > 1) {
            new EffortlessLitematicRegionsScreen(getEntrance(), getTag(file), LitematicReader.getDefaultName(dir.resolve(file).toFile()), consumer).attach();
            return;
        }
        consumer.accept(snapshot);
    }

    private void setSearchResult(String string) {
        entries.reset(SearchTree.of(files, file -> Stream.of(file, getSnapshot(file) == null ? "" : getSnapshot(file).name())).search(string));
        entries.setSelected(null);
        entries.setScrollAmount(0);
    }

    private static List<String> findFiles(Path dir) {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (var paths = Files.walk(dir)) {
            return paths.filter(path -> path.getFileName().toString().endsWith(LitematicReader.EXTENSION)).filter(Files::isRegularFile).map(path -> dir.relativize(path).toString()).sorted().toList();
        } catch (IOException e) {
            Effortless.LOGGER.warn("Cannot list {}", dir, e);
            return List.of();
        }
    }

}
