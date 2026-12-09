package dev.huskuraft.effortless.screen.general;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import dev.huskuraft.effortless.EffortlessClient;
import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.PlayerInfo;
import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.AbstractWidget;
import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.ChatFormatting;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.effortless.screen.item.EffortlessItemsScreen;
import dev.huskuraft.effortless.screen.item.EffortlessTagsScreen;
import dev.huskuraft.effortless.screen.player.PlayerInfoList;
import dev.huskuraft.effortless.screen.settings.SettingOptionsList;
import dev.huskuraft.effortless.session.config.ConstraintConfig;

public class EffortlessPlayerGeneralSettingsScreen extends AbstractPanelScreen {

    private final PlayerInfo playerInfo;
    private final BiConsumer<PlayerInfo, ConstraintConfig> consumer;
    private ConstraintConfig defaultConfig;
    private ConstraintConfig originalConfig;
    private ConstraintConfig config;
    private ConstraintConfig globalConfig;
    private final Map<SettingOptionsList.SettingsEntry<?>, Supplier<?>> playerGetters = new LinkedHashMap<>();
    private SettingOptionsList.SettingsEntry<Boolean> allowUseModEntry;
    private SettingOptionsList.SettingsEntry<Boolean> useProperToolsEntry;
    private SettingOptionsList.SettingsEntry<Integer> maxBlockBreakVolumeEntry;
    private SettingOptionsList.SettingsEntry<Integer> maxBlockPlaceVolumeEntry;
    private SettingOptionsList.SettingsEntry<Integer> maxBlockInteractVolumeEntry;
    private SettingOptionsList.SettingsEntry<Integer> maxStructureCopyPasteVolumeEntry;
    private SettingOptionsList.SettingsEntry<Integer> maxReachDistanceEntry;
    private SettingOptionsList.SettingsEntry<Integer> itemPickupDistanceEntry;
    private AbstractWidget resetButton;
    private AbstractWidget saveButton;

    public EffortlessPlayerGeneralSettingsScreen(Entrance entrance, PlayerInfo playerInfo, ConstraintConfig config, BiConsumer<PlayerInfo, ConstraintConfig> consumer) {
        super(entrance, Text.translate("effortless.general_settings.title"), PANEL_WIDTH_60, PANEL_HEIGHT_FULL);
        this.playerInfo = playerInfo;
        this.defaultConfig = ConstraintConfig.NULL;
        this.originalConfig = config;
        this.config = config;
        this.globalConfig = getEntrance().getSessionManager().getServerSessionConfigOrEmpty().getGlobalConfig();
        this.consumer = consumer;
    }

    @Override
    public void onCreate() {
        var titleTextWidget = addWidget(new TextWidget(getEntrance(), getLeft() + getWidth() / 2, getTop() + PANEL_TITLE_HEIGHT_1 - 10, getScreenTitle().withColor(AbstractPanelScreen.TITLE_COLOR), TextWidget.Gravity.CENTER));

        var playerEntries = addWidget(new PlayerInfoList(getEntrance(), getLeft() + PADDINGS_H, getTop() + PANEL_TITLE_HEIGHT_1, getWidth() - PADDINGS_H * 2, 36, true));
        playerEntries.setShowScrollBar(false);
        playerEntries.setRenderSelection(false);
        playerEntries.reset(List.of(playerInfo));

        var entries = addWidget(new SettingOptionsList(getEntrance(), getLeft() + PADDINGS_H, getTop() + PANEL_TITLE_HEIGHT_1 + playerEntries.getHeight() + INNER_PADDINGS_V, getWidth() - PADDINGS_H * 2 - 8, getHeight() - PANEL_TITLE_HEIGHT_1 - playerEntries.getHeight() - INNER_PADDINGS_V - PANEL_BUTTON_ROW_HEIGHT_1, false, true));
        entries.setAlwaysShowScrollbar(true);
//        bindEntry(
//                entries.addSwitchEntry(Text.translate("effortless.general_settings.use_commands"), null, null, null),
//                value -> {
//                    this.config = new ConstraintConfig(value, config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBoxSideLengthPerBreak(), config.maxBoxSideLengthPerPlace(), config.whitelistedItems(), config.blacklistedItems());
//                },
//                () -> globalConfig.useCommands(),
//                () -> config.useCommands()
//        );

        this.allowUseModEntry = entries.addSwitchEntry(Text.translate("effortless.general_settings.allow_use_mod"), null, null, null).setDescription(Text.translate("effortless.general_settings.allow_use_mod.tooltip"));
        bindEntry(
                allowUseModEntry,
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), value, config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.allowUseMod(),
                () -> config.allowUseMod()
        );
        bindEntry(
                entries.addSwitchEntry(Text.translate("effortless.general_settings.creative_mode_only"), null, null, null).setDescription(Text.translate("effortless.general_settings.creative_mode_only.tooltip")),
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), value, config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.creativeModeOnly(),
                () -> config.creativeModeOnly()
        );
        bindEntry(
                entries.addSwitchEntry(Text.translate("effortless.general_settings.allow_break_blocks"), null, null, null).setDescription(Text.translate("effortless.general_settings.allow_break_blocks.tooltip")),
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), value, config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.allowBreakBlocks(),
                () -> config.allowBreakBlocks()
        );
        this.maxBlockBreakVolumeEntry = entries.addIntegerEntry(Text.translate("effortless.general_settings.max_block_break_volume"), null, 0, ConstraintConfig.MAX_BLOCK_BREAK_VOLUME_RANGE_START, ConstraintConfig.MAX_BLOCK_BREAK_VOLUME_RANGE_END, 100, null).setDescription(Text.translate("effortless.general_settings.max_block_break_volume.tooltip"));
        bindEntry(
                maxBlockBreakVolumeEntry,
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), value, config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.maxBlockBreakVolume(),
                () -> config.maxBlockBreakVolume()
        );
        bindEntry(
                entries.addSwitchEntry(Text.translate("effortless.general_settings.allow_place_blocks"), null, null, null).setDescription(Text.translate("effortless.general_settings.allow_place_blocks.tooltip")),
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), value, config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.allowPlaceBlocks(),
                () -> config.allowPlaceBlocks()
        );
        this.maxBlockPlaceVolumeEntry = entries.addIntegerEntry(Text.translate("effortless.general_settings.max_block_place_volume"), null, 0, ConstraintConfig.MAX_BLOCK_PLACE_VOLUME_RANGE_START, ConstraintConfig.MAX_BLOCK_PLACE_VOLUME_RANGE_END, 100, null).setDescription(Text.translate("effortless.general_settings.max_block_place_volume.tooltip"));
        bindEntry(
                maxBlockPlaceVolumeEntry,
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), value, config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.maxBlockPlaceVolume(),
                () -> config.maxBlockPlaceVolume()
        );
        bindEntry(
                entries.addSwitchEntry(Text.translate("effortless.general_settings.allow_interact_blocks"), null, null, null).setDescription(Text.translate("effortless.general_settings.allow_interact_blocks.tooltip")),
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), value, config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.allowInteractBlocks(),
                () -> config.allowInteractBlocks()
        );
        this.maxBlockInteractVolumeEntry = entries.addIntegerEntry(Text.translate("effortless.general_settings.max_block_interact_volume"), null, 0, ConstraintConfig.MAX_BLOCK_INTERACT_VOLUME_RANGE_START, ConstraintConfig.MAX_BLOCK_INTERACT_VOLUME_RANGE_END, 100, null).setDescription(Text.translate("effortless.general_settings.max_block_interact_volume.tooltip"));
        bindEntry(
                maxBlockInteractVolumeEntry,
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), value, config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.maxBlockInteractVolume(),
                () -> config.maxBlockInteractVolume()
        );
        bindEntry(
                entries.addSwitchEntry(Text.translate("effortless.general_settings.allow_copy_paste_structures"), null, null, null).setDescription(Text.translate("effortless.general_settings.allow_copy_paste_structures.tooltip")),
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), value, config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.allowCopyPasteStructures(),
                () -> config.allowCopyPasteStructures()
        );
        this.maxStructureCopyPasteVolumeEntry = entries.addIntegerEntry(Text.translate("effortless.general_settings.max_structure_copy_paste_volume"), null, 0, ConstraintConfig.MAX_STRUCTURE_COPY_PASTE_VOLUME_RANGE_START, ConstraintConfig.MAX_STRUCTURE_COPY_PASTE_VOLUME_RANGE_END, 100, null).setDescription(Text.translate("effortless.general_settings.max_structure_copy_paste_volume.tooltip"));
        bindEntry(
                maxStructureCopyPasteVolumeEntry,
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), value, config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.maxStructureCopyPasteVolume(),
                () -> config.maxStructureCopyPasteVolume()
        );
        bindEntry(
                entries.addSwitchEntry(Text.translate("effortless.general_settings.allow_undo_redo"), null, null, null).setDescription(Text.translate("effortless.general_settings.allow_undo_redo.tooltip")),
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), value, config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.allowUndoRedo(),
                () -> config.allowUndoRedo()
        );
        this.useProperToolsEntry = entries.addSwitchEntry(Text.translate("effortless.general_settings.use_proper_tools"), null, null, null).setDescription(Text.translate("effortless.general_settings.use_proper_tools.tooltip"));
        bindEntry(
                useProperToolsEntry,
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), value, config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.useProperToolsOnly(),
                () -> config.useProperToolsOnly()
        );
        this.maxReachDistanceEntry = entries.addIntegerEntry(Text.translate("effortless.general_settings.max_reach_distance"), null, 0, ConstraintConfig.MAX_REACH_DISTANCE_RANGE_START, ConstraintConfig.MAX_REACH_DISTANCE_RANGE_END, 8, null).setDescription(Text.translate("effortless.general_settings.max_reach_distance.tooltip"));
        bindEntry(
                maxReachDistanceEntry,
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), value, config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.maxReachDistance(),
                () -> config.maxReachDistance()
        );
        bindEntry(
                entries.addSwitchEntry(Text.translate("effortless.general_settings.use_vanilla_reach_distance"), null, null, null).setDescription(Text.translate("effortless.general_settings.use_vanilla_reach_distance.tooltip")),
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), value, config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.useVanillaReachDistance(),
                () -> config.useVanillaReachDistance()
        );
        this.itemPickupDistanceEntry = entries.addIntegerEntry(Text.translate("effortless.general_settings.item_pickup_distance"), null, 0, ConstraintConfig.ITEM_PICKUP_DISTANCE_RANGE_START, ConstraintConfig.ITEM_PICKUP_DISTANCE_RANGE_END, 1, null).setDescription(Text.translate("effortless.general_settings.item_pickup_distance.tooltip"));
        bindEntry(
                itemPickupDistanceEntry,
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), value, config.useVanillaPickupDistance());
                },
                () -> globalConfig.itemPickupDistance(),
                () -> config.itemPickupDistance()
        );
        bindEntry(
                entries.addSwitchEntry(Text.translate("effortless.general_settings.use_vanilla_pickup_distance"), null, null, null).setDescription(Text.translate("effortless.general_settings.use_vanilla_pickup_distance.tooltip")),
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), value);
                },
                () -> globalConfig.useVanillaPickupDistance(),
                () -> config.useVanillaPickupDistance()
        );
        bindEntry(
                entries.<List<ResourceLocation>>addTab(Text.translate("effortless.general_settings.whitelisted_items"), null, null, null, (entry, value) -> {
                    entry.getButton().setOnPressListener(button1 -> {
                        new EffortlessItemsScreen(getEntrance(), Text.translate("effortless.general_settings.whitelisted_items"), value.stream().map(Item::fromId).toList(), (value1) -> {
                            entry.setItem(value1.stream().map(Item::getId).toList());
                        }).attach();
                    });
                    entry.getButton().setMessage(Text.translate("effortless.general_settings.items", value == null ? null : value.size()));
                }).setDescription(Text.translate("effortless.general_settings.whitelisted_items.tooltip")),
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), value, config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.whitelistedItems(),
                () -> config.whitelistedItems()

        );
        bindEntry(
                entries.<List<ResourceLocation>>addTab(Text.translate("effortless.general_settings.whitelisted_tags"), null, null, null, (entry, value) -> {
                    entry.getButton().setOnPressListener(button1 -> {
                        new EffortlessTagsScreen(getEntrance(), Text.translate("effortless.general_settings.whitelisted_tags"), value, (value1) -> {
                            entry.setItem(value1);
                        }).attach();
                    });
                    entry.getButton().setMessage(Text.translate("effortless.general_settings.tags", value == null ? null : value.size()));
                }).setDescription(Text.translate("effortless.general_settings.whitelisted_tags.tooltip")),
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), value, config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.whitelistedTags(),
                () -> config.whitelistedTags()
        );
        bindEntry(
                entries.<List<ResourceLocation>>addTab(Text.translate("effortless.general_settings.blacklisted_items"), null, null, null, (entry, value) -> {
                    entry.getButton().setOnPressListener(button1 -> {
                        new EffortlessItemsScreen(getEntrance(), Text.translate("effortless.general_settings.blacklisted_items"), value.stream().map(Item::fromId).toList(), (value1) -> {
                            entry.setItem(value1.stream().map(Item::getId).toList());
                        }).attach();
                    });
                    entry.getButton().setMessage(Text.translate("effortless.general_settings.items", value == null ? null : value.size()));
                }).setDescription(Text.translate("effortless.general_settings.blacklisted_items.tooltip")),
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), value, config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), config.blacklistedTags(), config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.blacklistedItems(),
                () -> config.blacklistedItems()
        );
        bindEntry(
                entries.<List<ResourceLocation>>addTab(Text.translate("effortless.general_settings.blacklisted_tags"), null, null, null, (entry, value) -> {
                    entry.getButton().setOnPressListener(button1 -> {
                        new EffortlessTagsScreen(getEntrance(), Text.translate("effortless.general_settings.blacklisted_tags"), value, (value1) -> {
                            entry.setItem(value1);
                        }).attach();
                    });
                    entry.getButton().setMessage(Text.translate("effortless.general_settings.tags", value == null ? null : value.size()));
                }).setDescription(Text.translate("effortless.general_settings.blacklisted_tags.tooltip")),
                (value) -> {
                    this.config = new ConstraintConfig(config.useCommands(), config.allowUseMod(), config.allowBreakBlocks(), config.allowPlaceBlocks(), config.allowInteractBlocks(), config.allowCopyPasteStructures(), config.useProperToolsOnly(), config.maxReachDistance(), config.maxBlockBreakVolume(), config.maxBlockPlaceVolume(), config.maxBlockInteractVolume(), config.maxStructureCopyPasteVolume(), config.whitelistedItems(), config.blacklistedItems(), config.creativeModeOnly(), config.allowUndoRedo(), config.useVanillaReachDistance(), config.whitelistedTags(), value, config.itemPickupDistance(), config.useVanillaPickupDistance());
                },
                () -> globalConfig.blacklistedTags(),
                () -> config.blacklistedTags()
        );

        addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.cancel"), button -> {
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 0f, 1 / 3f).build());

        this.resetButton = addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.reset"), button -> {
            config = defaultConfig;
            recreate();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 1 / 3f, 1 / 3f).build());

        this.saveButton = addWidget(Button.builder(getEntrance(), Text.translate("effortless.button.save"), button -> {
            consumer.accept(playerInfo, config);
            detach();
        }).setBoundsGrid(getLeft(), getTop(), getWidth(), getHeight(), 0f, 2 / 3f, 1 / 3f).build());

        this.resetButton.setActive(false);
    }

    @Override
    public void onReload() {
        this.resetButton.setActive(!config.equals(defaultConfig));
        var allowUseMod = isEnabled(config.allowUseMod(), globalConfig.allowUseMod());
        var allowBreakBlocks = isEnabled(config.allowBreakBlocks(), globalConfig.allowBreakBlocks());
        playerGetters.forEach((entry, playerGetter) -> setEntryActive(entry, playerGetter.get() != null, entry == allowUseModEntry || allowUseMod));
        setEntryActive(useProperToolsEntry, config.useProperToolsOnly() != null, allowUseMod && allowBreakBlocks);
        setEntryActive(maxBlockBreakVolumeEntry, config.maxBlockBreakVolume() != null, allowUseMod && allowBreakBlocks);
        setEntryActive(maxBlockPlaceVolumeEntry, config.maxBlockPlaceVolume() != null, allowUseMod && isEnabled(config.allowPlaceBlocks(), globalConfig.allowPlaceBlocks()));
        setEntryActive(maxBlockInteractVolumeEntry, config.maxBlockInteractVolume() != null, allowUseMod && isEnabled(config.allowInteractBlocks(), globalConfig.allowInteractBlocks()));
        setEntryActive(maxStructureCopyPasteVolumeEntry, config.maxStructureCopyPasteVolume() != null, allowUseMod && isEnabled(config.allowCopyPasteStructures(), globalConfig.allowCopyPasteStructures()));
        setEntryActive(maxReachDistanceEntry, config.maxReachDistance() != null, allowUseMod && !isEnabled(config.useVanillaReachDistance(), globalConfig.useVanillaReachDistance()));
        setEntryActive(itemPickupDistanceEntry, config.itemPickupDistance() != null, allowUseMod && !isEnabled(config.useVanillaPickupDistance(), globalConfig.useVanillaPickupDistance()));
    }

    private void setEntryActive(SettingOptionsList.SettingsEntry<?> entry, boolean overridden, boolean active) {
        entry.children().forEach(child -> child.setActive(active && overridden));
        entry.getAltButton().setActive(active);
        entry.getTitleTextWidget().setMessage(entry.getMessage().copy().withStyle(overridden ? ChatFormatting.RESET : ChatFormatting.ITALIC, active && overridden ? ChatFormatting.WHITE : ChatFormatting.GRAY));
    }

    private static boolean isEnabled(Boolean playerValue, Boolean globalValue) {
        return playerValue == null ? globalValue : playerValue;
    }

    @Override
    protected EffortlessClient getEntrance() {
        return (EffortlessClient) super.getEntrance();
    }

    private <T> void bindEntryState(SettingOptionsList.SettingsEntry<T> entry, Consumer<T> setter, Supplier<T> globalGetter, Supplier<T> playerGetter) {
        var isGlobal = playerGetter.get() == null;
        entry.children().forEach(child -> child.setActive(!isGlobal));
        entry.getAltButton().setActive(true);
        entry.getTitleTextWidget().setMessage(entry.getTitleTextWidget().getMessage().withStyle(isGlobal ? ChatFormatting.ITALIC : ChatFormatting.RESET, isGlobal ? ChatFormatting.GRAY : ChatFormatting.WHITE));
        entry.setConsumer(null);
        entry.setItem(isGlobal ? globalGetter.get() : playerGetter.get());
        entry.setConsumer(setter);
        entry.getAltButton().setMessage(isGlobal ? "O" : "X");
        entry.getAltButton().setTooltip(isGlobal ? "Click to Override" : "Click to Use Global");
    }

    private <T> void bindEntry(SettingOptionsList.SettingsEntry<T> entry, Consumer<T> setter, Supplier<T> globalGetter, Supplier<T> playerGetter) {
        this.playerGetters.put(entry, playerGetter);
        bindEntryState(entry, setter, globalGetter, playerGetter);

        entry.getAltButton().setOnPressListener(button -> {
            setter.accept(playerGetter.get() == null ? globalGetter.get() : null);
            bindEntryState(entry, setter, globalGetter, playerGetter);
        });


    }

}
