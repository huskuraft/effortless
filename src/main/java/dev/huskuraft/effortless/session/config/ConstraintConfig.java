package dev.huskuraft.effortless.session.config;

import java.util.List;

import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.ResourceLocation;

public record ConstraintConfig(
        Boolean useCommands,
        Boolean allowUseMod,
        Boolean allowBreakBlocks,
        Boolean allowPlaceBlocks,
        Boolean allowInteractBlocks,
        Boolean allowCopyPasteStructures,
        Boolean useProperToolsOnly,
        Integer maxReachDistance,
        Integer maxBlockBreakVolume,
        Integer maxBlockPlaceVolume,
        Integer maxBlockInteractVolume,
        Integer maxStructureCopyPasteVolume,
        List<ResourceLocation> whitelistedItems,
        List<ResourceLocation> blacklistedItems,
        Boolean creativeModeOnly,
        Boolean allowUndoRedo,
        Boolean useVanillaReachDistance,
        List<ResourceLocation> whitelistedTags,
        List<ResourceLocation> blacklistedTags,
        Integer itemPickupDistance,
        Boolean useVanillaPickupDistance
) {

    public static final boolean USE_COMMANDS_DEFAULT = false;
    public static final boolean ALLOW_USE_MOD_DEFAULT = true;
    public static final boolean ALLOW_BREAK_BLOCKS_DEFAULT = true;
    public static final boolean ALLOW_PLACE_BLOCKS_DEFAULT = true;
    public static final boolean ALLOW_INTERACT_BLOCKS_DEFAULT = true;
    public static final boolean ALLOW_COPY_PASTE_STRUCTURES_DEFAULT = true;
    public static final boolean USE_PROPER_TOOLS_ONLY_DEFAULT = true;

    public static final int MAX_REACH_DISTANCE_DEFAULT = 128;
    public static final int MAX_REACH_DISTANCE_RANGE_START = 0;
    public static final int MAX_REACH_DISTANCE_RANGE_END = 1024;

    public static final int MAX_BLOCK_BREAK_VOLUME_DEFAULT = 10 * 1000;
    public static final int MAX_BLOCK_BREAK_VOLUME_RANGE_START = 0;
    public static final int MAX_BLOCK_BREAK_VOLUME_RANGE_END = 1000 * 1000;

    public static final int MAX_BLOCK_PLACE_VOLUME_DEFAULT = 10 * 1000;
    public static final int MAX_BLOCK_PLACE_VOLUME_RANGE_START = 0;
    public static final int MAX_BLOCK_PLACE_VOLUME_RANGE_END = 1000 * 1000;

    public static final int MAX_BLOCK_INTERACT_VOLUME_DEFAULT = 10 * 1000;
    public static final int MAX_BLOCK_INTERACT_VOLUME_RANGE_START = 0;
    public static final int MAX_BLOCK_INTERACT_VOLUME_RANGE_END = 1000 * 1000;

    public static final int MAX_STRUCTURE_COPY_PASTE_VOLUME_DEFAULT = 10 * 1000;
    public static final int MAX_STRUCTURE_COPY_PASTE_VOLUME_RANGE_START = 0;
    public static final int MAX_STRUCTURE_COPY_PASTE_VOLUME_RANGE_END = 1000 * 1000;

    public static final List<ResourceLocation> WHITELISTED_ITEMS_DEFAULT = List.of();
    public static final List<ResourceLocation> BLACKLISTED_ITEMS_DEFAULT = List.of();

    public static final boolean CREATIVE_MODE_ONLY_DEFAULT = false;
    public static final boolean ALLOW_UNDO_REDO_DEFAULT = true;
    public static final boolean USE_VANILLA_REACH_DISTANCE_DEFAULT = false;
    public static final List<ResourceLocation> WHITELISTED_TAGS_DEFAULT = List.of();
    public static final List<ResourceLocation> BLACKLISTED_TAGS_DEFAULT = List.of();

    public static final int ITEM_PICKUP_DISTANCE_DEFAULT = 16;
    public static final int ITEM_PICKUP_DISTANCE_RANGE_START = 1;
    public static final int ITEM_PICKUP_DISTANCE_RANGE_END = 128;
    public static final boolean USE_VANILLA_PICKUP_DISTANCE_DEFAULT = true;

    public static final ConstraintConfig DEFAULT = new ConstraintConfig(
            USE_COMMANDS_DEFAULT,
            ALLOW_USE_MOD_DEFAULT,
            ALLOW_BREAK_BLOCKS_DEFAULT,
            ALLOW_PLACE_BLOCKS_DEFAULT,
            ALLOW_INTERACT_BLOCKS_DEFAULT,
            ALLOW_COPY_PASTE_STRUCTURES_DEFAULT,
            USE_PROPER_TOOLS_ONLY_DEFAULT,
            MAX_REACH_DISTANCE_DEFAULT,
            MAX_BLOCK_BREAK_VOLUME_DEFAULT,
            MAX_BLOCK_PLACE_VOLUME_DEFAULT,
            MAX_BLOCK_INTERACT_VOLUME_DEFAULT,
            MAX_STRUCTURE_COPY_PASTE_VOLUME_DEFAULT,
            WHITELISTED_ITEMS_DEFAULT,
            BLACKLISTED_ITEMS_DEFAULT,
            CREATIVE_MODE_ONLY_DEFAULT,
            ALLOW_UNDO_REDO_DEFAULT,
            USE_VANILLA_REACH_DISTANCE_DEFAULT,
            WHITELISTED_TAGS_DEFAULT,
            BLACKLISTED_TAGS_DEFAULT,
            ITEM_PICKUP_DISTANCE_DEFAULT,
            USE_VANILLA_PICKUP_DISTANCE_DEFAULT
    );

    public static final ConstraintConfig EMPTY = new ConstraintConfig(
            false,
            false,
            false,
            false,
            false,
            false,
            false,
            0,
            0,
            0,
            0,
            0,
            List.of(),
            List.of(),
            false,
            false,
            false,
            List.of(),
            List.of(),
            ITEM_PICKUP_DISTANCE_DEFAULT,
            true
    );

    public static final ConstraintConfig NULL = new ConstraintConfig(
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null
    );

    public boolean hasWhitelist() {
        return !whitelistedItems.isEmpty() || !whitelistedTags.isEmpty();
    }

    public boolean isWhitelisted(Item item) {
        return !whitelistedItems.isEmpty() && whitelistedItems.contains(item.getId()) || whitelistedTags.stream().anyMatch(item::isIn);
    }

    public boolean isBlacklisted(Item item) {
        return !blacklistedItems.isEmpty() && blacklistedItems.contains(item.getId()) || blacklistedTags.stream().anyMatch(item::isIn);
    }
}
