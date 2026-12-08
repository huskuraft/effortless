package dev.huskuraft.effortless.screen.clipboard;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import dev.huskuraft.effortless.Effortless;
import dev.huskuraft.effortless.EffortlessClient;
import dev.huskuraft.effortless.building.clipboard.EffortlessStructureFile;
import dev.huskuraft.effortless.building.clipboard.LitematicReader;
import dev.huskuraft.effortless.building.clipboard.Snapshot;
import dev.huskuraft.effortless.building.pattern.Transformer;
import dev.huskuraft.effortless.building.pattern.randomize.ItemRandomizer;
import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.Items;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.gui.input.EditBox;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.platform.Platform;
import dev.huskuraft.universal.api.platform.SearchTree;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.universal.api.text.ChatFormatting;
import dev.huskuraft.universal.api.text.Text;

// browses folders one at a time, starting in the schematics folder Litematica saves to; rows are absolute paths.
// importing lists one kind of file and shows the picked one; saving adds a file name and writes .effortless
public class EffortlessStructureFilesScreen extends AbstractPanelScreen {

    // where the last import or save was browsed to, for the next time the screen opens
    private static Path lastFolder;
    private static final int EXTENSION_WIDTH = 72;

    private final String extension;
    private final Consumer<Snapshot> consumer;
    private final Snapshot saving;
    private final Path gameDir;
    private Path folder;
    private String parent;
    private List<String> rows;
    // read once per screen when picked, null when unreadable
    private final Map<String, RecordTag> tags = new HashMap<>();
    private final Map<String, Snapshot> snapshots = new HashMap<>();
    private SchematicFileList entries;
    private EditBox searchEditBox;
    private EditBox fileNameEditBox;
    private String fileName;
    private Button selectButton;

    private EffortlessStructureFilesScreen(Entrance entrance, Text title, String extension, Snapshot saving, Consumer<Snapshot> consumer) {
        super(entrance, title, StructureSnapshotList.PANEL_WIDTH, PANEL_HEIGHT_FULL);
        this.extension = extension;
        this.saving = saving;
        this.consumer = consumer;
        this.gameDir = Platform.getInstance().getGameDir().toAbsolutePath().normalize();
        var schematics = gameDir.resolve("schematics");
        this.folder = lastFolder != null && Files.isDirectory(lastFolder) ? lastFolder : Files.isDirectory(schematics) ? schematics : gameDir;
        this.fileName = UUID.randomUUID().toString();
    }

    public static EffortlessStructureFilesScreen forLitematic(Entrance entrance, Consumer<Snapshot> consumer) {
        return new EffortlessStructureFilesScreen(entrance, Text.translate("effortless.structure.import.litematic.title"), LitematicReader.EXTENSION, null, consumer);
    }

    public static EffortlessStructureFilesScreen forEffortless(Entrance entrance, Consumer<Snapshot> consumer) {
        return new EffortlessStructureFilesScreen(entrance, Text.translate("effortless.structure.import.effortless.title"), EffortlessStructureFile.EXTENSION, null, consumer);
    }

    public static EffortlessStructureFilesScreen forSaving(Entrance entrance, Snapshot snapshot, Consumer<Snapshot> consumer) {
        return new EffortlessStructureFilesScreen(entrance, Text.translate("effortless.structure.save.title"), EffortlessStructureFile.EXTENSION, snapshot, consumer);
    }

    @Override
    protected EffortlessClient getEntrance() {
        return (EffortlessClient) super.getEntrance();
    }

    private boolean isSaving() {
        return saving != null;
    }

    @Override
    public void onCreate() {
        this.parent = folder.getParent() == null ? null : folder.getParent().toString();
        this.rows = listRows();

        addWidget(new TextWidget(getEntrance(), getLeft() + getWidth() / 2, getTop() + PANEL_TITLE_HEIGHT_1 - 10, getScreenTitle().withColor(AbstractPanelScreen.TITLE_COLOR), TextWidget.Gravity.CENTER));

        this.searchEditBox = addWidget(
                new EditBox(getEntrance(), getLeft() + PADDINGS_H, getTop() + PANEL_TITLE_HEIGHT_1, getWidth() - PADDINGS_H * 2, PANEL_TITLE_HEIGHT_2 - Button.COMPAT_SPACING_V, Text.translate("effortless.item.picker.search"))
        );
        this.searchEditBox.setMaxLength(ItemRandomizer.MAX_NAME_LENGTH);
        this.searchEditBox.setHint(Text.translate("effortless.structure.import.litematic.search_hint"));
        this.searchEditBox.setResponder(text -> {
            setSearchResult(text);
        });

        var nameHeight = isSaving() ? PANEL_TITLE_HEIGHT_2 : 0;
        var listTop = getTop() + PANEL_TITLE_HEIGHT_1 + PANEL_TITLE_HEIGHT_2;
        var listHeight = getHeight() - PANEL_TITLE_HEIGHT_1 - PANEL_TITLE_HEIGHT_2 - nameHeight - PANEL_BUTTON_ROW_HEIGHT_1;
        if (isSaving()) {
            var nameTop = listTop + listHeight + Button.COMPAT_SPACING_V;
            var nameWidth = getWidth() - PADDINGS_H * 2 - EXTENSION_WIDTH - Button.COMPAT_SPACING_V;
            this.fileNameEditBox = addWidget(new EditBox(getEntrance(), getLeft() + PADDINGS_H, nameTop, nameWidth, PANEL_TITLE_HEIGHT_2 - Button.COMPAT_SPACING_V, Text.translate("effortless.structure.save.file_name_hint")));
            // the extension is always added, shown beside the name
            var extensionButton = addWidget(Button.builder(getEntrance(), Text.text(extension), button -> {
            }).setBounds(getRight() - PADDINGS_H - EXTENSION_WIDTH, nameTop, EXTENSION_WIDTH, PANEL_TITLE_HEIGHT_2 - Button.COMPAT_SPACING_V).build());
            extensionButton.setActive(false);
            this.fileNameEditBox.setMaxLength(Transformer.MAX_NAME_LENGTH);
            this.fileNameEditBox.setHint(Text.translate("effortless.structure.save.file_name_hint"));
            this.fileNameEditBox.setValue(fileName);
            this.fileNameEditBox.setResponder(text -> {
                this.fileName = text;
            });
        }

        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.cancel"), button -> {
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0f, 0.5f).build());
        this.selectButton = addWidget(Button.builder(getEntrance(), Text.translate(isSaving() ? "effortless.button.save" : "effortless.button.select"), button -> {
            if (isSaving()) {
                save();
            } else {
                openSelected();
            }
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0.5f, 0.5f).build());

        this.entries = addWidget(new SchematicFileList(getEntrance(), getLeft() + PADDINGS_H, listTop, getWidth() - PADDINGS_H * 2 - 8, listHeight,
                this::getIcon,
                this::getTitle));
        this.entries.setAlwaysShowScrollbar(true);
        this.entries.reset(rows);
    }

    @Override
    public void onReload() {
        selectButton.setActive(isSaving() ? !getCleanFileName().isEmpty() : entries.hasSelected());
        if (entries.consumeDoubleClick() && entries.hasSelected()) {
            openSelected();
        }
        // saving: picking a file takes its name, to save over it
        if (isSaving() && entries.hasSelected() && !isFolder(entries.getSelected().getItem())) {
            var name = getBaseName(entries.getSelected().getItem());
            if (!name.equals(fileName)) {
                fileNameEditBox.setValue(name);
            }
            entries.setSelected(null);
        }
    }

    private void openSelected() {
        var row = entries.getSelected().getItem();
        if (isFolder(row)) {
            this.folder = Path.of(row);
            lastFolder = folder;
            recreate();
            return;
        }
        if (!isSaving()) {
            showFile(row);
        }
    }

    private List<String> listRows() {
        var rows = new ArrayList<String>();
        if (parent != null) {
            rows.add(parent);
        }
        try (var paths = Files.list(folder)) {
            var children = paths.filter(path -> !path.getFileName().toString().startsWith(".")).sorted().toList();
            children.stream().filter(Files::isDirectory).map(Path::toString).forEach(rows::add);
            children.stream().filter(Files::isRegularFile).filter(path -> path.getFileName().toString().endsWith(extension)).map(Path::toString).forEach(rows::add);
        } catch (IOException e) {
            Effortless.LOGGER.warn("Cannot list {}", folder, e);
        }
        return rows;
    }

    private static boolean isFolder(String row) {
        return Files.isDirectory(Path.of(row));
    }

    private Item getIcon(String row) {
        return isFolder(row) ? Items.CHEST.item() : Items.PAPER.item();
    }

    private Text getTitle(String row) {
        if (row.equals(parent)) {
            return Text.text("..");
        }
        if (isFolder(row)) {
            return Text.text(getFileName(row)).append(Text.text("  " + countFiles(row)).withStyle(ChatFormatting.GRAY));
        }
        return Text.text(getFileName(row));
    }

    private static String getFileName(String row) {
        var fileName = Path.of(row).getFileName();
        return fileName == null ? row : fileName.toString();
    }

    private String getBaseName(String row) {
        var name = getFileName(row);
        return name.substring(0, name.length() - extension.length());
    }

    // only the files right in it: walking every folder below one like the home folder takes too long
    private long countFiles(String row) {
        try (var paths = Files.list(Path.of(row))) {
            return paths.filter(path -> path.getFileName().toString().endsWith(extension)).filter(Files::isRegularFile).count();
        } catch (IOException e) {
            return 0;
        }
    }

    private boolean isLitematic() {
        return extension.equals(LitematicReader.EXTENSION);
    }

    private RecordTag getTag(String row) {
        if (!tags.containsKey(row)) {
            try {
                tags.put(row, LitematicReader.readTag(Path.of(row).toFile()));
            } catch (Exception e) {
                Effortless.LOGGER.warn("Cannot read {}", row, e);
                tags.put(row, null);
            }
        }
        return tags.get(row);
    }

    private Snapshot getSnapshot(String row) {
        if (!snapshots.containsKey(row)) {
            var file = Path.of(row).toFile();
            try {
                if (isLitematic()) {
                    var tag = getTag(row);
                    snapshots.put(row, tag == null ? null : LitematicReader.read(tag, LitematicReader.getDefaultName(file), LitematicReader.getRegionNames(tag)));
                } else {
                    snapshots.put(row, EffortlessStructureFile.read(file));
                }
            } catch (Exception e) {
                Effortless.LOGGER.warn("Cannot import {}", file, e);
                snapshots.put(row, null);
            }
        }
        return snapshots.get(row);
    }

    private int getRegionCount(String row) {
        if (!isLitematic()) {
            return 1;
        }
        var tag = getTag(row);
        return tag == null ? 0 : LitematicReader.getRegionNames(tag).size();
    }

    // the details first; importing one with several regions asks which, and either way closes this screen
    private void showFile(String row) {
        var snapshot = getSnapshot(row);
        if (snapshot == null) {
            getEntrance().getClient().getPlayer().sendMessage(Effortless.getSystemMessage(Text.translate("effortless.message.clipboard.client.cannot_import_snapshot", getFileName(row))));
            return;
        }
        new EffortlessStructureDetailsScreen(getEntrance(), snapshot, () -> {
            if (getRegionCount(row) > 1) {
                new EffortlessLitematicRegionsScreen(getEntrance(), getTag(row), LitematicReader.getDefaultName(Path.of(row).toFile()), this::finish).attach();
                return;
            }
            finish(snapshot);
        }).attach();
    }

    private void finish(Snapshot snapshot) {
        detach();
        consumer.accept(snapshot);
    }

    // no folders or characters a file system refuses in a file name
    private static String clean(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|]", "").trim();
    }

    private String getCleanFileName() {
        var name = clean(fileName);
        return name.endsWith(extension) ? name.substring(0, name.length() - extension.length()).trim() : name;
    }

    // inside the game folder as a relative path, like schematics/house.effortless
    private String getShownPath(Path path) {
        return path.startsWith(gameDir) ? gameDir.relativize(path).toString() : path.toString();
    }

    // written over any file of that name
    private void save() {
        var file = folder.resolve(getCleanFileName() + extension).toFile();
        try {
            EffortlessStructureFile.write(file, saving);
            getEntrance().getClient().getPlayer().sendMessage(Effortless.getSystemMessage(Text.translate("effortless.message.clipboard.client.snapshot_saved", getShownPath(file.toPath()))));
            finish(saving);
        } catch (Exception e) {
            Effortless.LOGGER.warn("Cannot save {}", file, e);
            getEntrance().getClient().getPlayer().sendMessage(Effortless.getSystemMessage(Text.translate("effortless.message.clipboard.client.cannot_save_snapshot", file.getName())));
        }
    }

    // the folder's own rows by name; ".." stays on top
    private void setSearchResult(String string) {
        var found = SearchTree.of(rows.stream().filter(row -> !row.equals(parent)).toList(), row -> Stream.of(getFileName(row))).search(string);
        var result = new ArrayList<String>();
        if (parent != null && string.isEmpty()) {
            result.add(parent);
        }
        result.addAll(found);
        entries.reset(result);
        entries.setSelected(null);
        entries.setScrollAmount(0);
    }

}
