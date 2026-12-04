package dev.huskuraft.effortless.building.operation.block;

import static dev.huskuraft.effortless.building.operation.block.Recorder.answers;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import dev.huskuraft.effortless.building.BuildState;
import dev.huskuraft.effortless.building.BuildType;
import dev.huskuraft.effortless.building.Context;
import dev.huskuraft.effortless.building.ItemTemplate;
import dev.huskuraft.effortless.building.Storage;
import dev.huskuraft.effortless.building.session.Session;
import dev.huskuraft.universal.api.core.Block;
import dev.huskuraft.universal.api.core.BlockInteraction;
import dev.huskuraft.universal.api.core.BlockItem;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.BlockState;
import dev.huskuraft.universal.api.core.Direction;
import dev.huskuraft.universal.api.core.GameMode;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.ResourceKey;
import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.core.WorldBorder;

/**
 * #210: a block placed by a build must get what its item carries (a package's contents, a filled
 * shulker box), as vanilla's {@code BlockItem#place} gives it, or the data is lost with the
 * consumed item. These tests pin where effortless does that and where it must not.
 */
class BlockPlacementItemDataTest {

    private static final BlockPosition POSITION = new BlockPosition(3, 64, -7);
    /** The data version the fake world runs (1.20.1). */
    private static final int CURRENT = 3465;

    /** One build of one block, with every fake it touches recorded in {@link #recorder}. */
    private static final class Scene {

        final Recorder recorder = new Recorder();
        final ResourceLocation dimension = recorder.fake(ResourceLocation.class, "dimension", answers());
        final Block block = recorder.fake(Block.class, "block", answers("place", null, "destroyStart", null, "destroy", null, "destroyEnd", null));
        final boolean blockSet;
        final BlockItem item;
        /** The stack the build takes from the inventory: the one whose data must reach the block. */
        final ItemStack stack;
        /** What the player holds, deliberately a different stack. */
        final ItemStack hand;
        final BlockState placed;
        final BlockState inWorld;
        final World world;
        final Player player;
        final Storage storage;
        /** The storage fake's answers; a test may replace one before {@link #build}. */
        final java.util.Map<String, java.util.function.Function<Object[], Object>> storageAnswers;
        /** What {@code item.getDefaultStack()} gives: the plain stack a pick without data looks for. */
        final ItemStack plain;
        /** What a world loads a picked template's data into. */
        final ItemStack wanted;
        /** The data version the picked data was saved in; above {@link #CURRENT} a newer Minecraft saved it. */
        int savedIn = CURRENT;

        Scene(GameMode gameMode, boolean blockSet, boolean worldHasBlock) {
            this.blockSet = blockSet;
            this.plain = recorder.fake(ItemStack.class, "plain", answers("isEmpty", false));
            this.wanted = recorder.fake(ItemStack.class, "wanted", answers("isEmpty", false));
            this.item = recorder.fake(BlockItem.class, "item", answers("getBlock", block, "setBlockOnly", blockSet, "applyItemData", true, "getDefaultStack", plain));
            this.stack = recorder.fake(ItemStack.class, "stack", answers("getItem", item, "isEmpty", false, "getCount", 1));
            this.hand = recorder.fake(ItemStack.class, "hand", answers("isEmpty", false, "copy", (Object) null));
            this.placed = recorder.fake(BlockState.class, "placed", answers("isAir", false, "getItem", item, "getRequiredItemCount", 1, "getBlock", block));
            var air = recorder.fake(BlockState.class, "air", answers("isAir", true, "canBeReplaced", true));
            var stone = recorder.fake(BlockState.class, "stone", answers("isAir", false, "isReplaceable", false, "getBlock", block, "getItem", item));
            this.inWorld = worldHasBlock ? stone : air;
            var border = recorder.fake(WorldBorder.class, "border", answers("isInBounds", true));
            var dimensionKey = recorder.fake(ResourceKey.class, "dimensionKey", answers("location", dimension));
            this.world = recorder.fake(World.class, "world", answers(
                    "getDimensionId", dimensionKey,
                    "getBlockState", inWorld,
                    "getBlockEntity", (Object) null,
                    "getWorldBorder", border,
                    "getMinBuildHeight", -64,
                    "getMaxBuildHeight", 320,
                    "removeBlock", true,
                    "isClient", false,
                    "getDataVersion", (java.util.function.Function<Object[], Object>) args -> args.length == 0 ? CURRENT : savedIn,
                    "canLoadItemStack", (java.util.function.Function<Object[], Object>) args -> savedIn <= CURRENT,
                    "loadItemStack", wanted));
            this.player = recorder.fake(Player.class, "player", answers(
                    "getGameMode", gameMode,
                    "getItemStack", hand,
                    "setItemStack", null,
                    "awardStat", null));
            this.storageAnswers = answers(
                    "searchTag", Optional.of(stack),
                    "search", Optional.of(stack),
                    "getCount", 64,
                    "consume", (java.util.function.Function<Object[], Object>) args -> args.length == 2 ? args[1] : Boolean.TRUE,
                    "contents", List.of());
            this.storage = recorder.fake(Storage.class, "storage", storageAnswers);
        }

        BlockOperationResultType build(BuildType buildType, boolean breaking) {
            return build(buildType, breaking, null);
        }

        BlockOperationResultType build(BuildType buildType, boolean breaking, ItemTemplate template) {
            var session = recorder.fake(Session.class, "session", answers("getWorld", world, "getPlayer", player, "getInterceptors", List.of()));
            var context = Context.defaultSet()
                    .withBuildState(breaking ? BuildState.BREAK_BLOCK : BuildState.PLACE_BLOCK)
                    .withBuildType(buildType)
                    .withExtras(new Context.Extras(dimension, null, player.getGameMode(), 0L, null));
            var interaction = new BlockInteraction(POSITION.getCenter(), Direction.UP, POSITION, false);
            var target = breaking ? recorder.fake(BlockState.class, "target", answers("isAir", true)) : placed;
            return new BlockStateUpdateOperation(session, context, storage, interaction, target, null, null, template).updateBlock();
        }
    }

    @Test
    void survivalBuildCopiesTheItemDataIntoTheBlock() {
        var scene = new Scene(GameMode.SURVIVAL, true, false);
        scene.build(BuildType.BUILD, false);
        var applied = scene.recorder.named("item.applyItemData");
        assertEquals(1, applied.size());
        assertSame(scene.world, applied.get(0).args()[0]);
        assertSame(scene.player, applied.get(0).args()[1], "the player decides op-only data");
        assertEquals(POSITION, applied.get(0).args()[2]);
    }

    /** The data comes from the stack the build consumes, not from what the player holds. */
    @Test
    void itemDataComesFromTheStackThatIsPlaced() {
        var scene = new Scene(GameMode.SURVIVAL, true, false);
        scene.build(BuildType.BUILD, false);
        assertSame(scene.stack, scene.recorder.named("item.applyItemData").get(0).args()[3]);
    }

    /** Vanilla's order: the block exists, then its data, then setPlacedBy, then the item is used up. */
    @Test
    void itemDataIsAppliedAfterTheBlockIsSetAndBeforeSetPlacedBy() {
        var scene = new Scene(GameMode.SURVIVAL, true, false);
        scene.build(BuildType.BUILD, false);
        var set = scene.recorder.indexOf("item.setBlockOnly");
        var applied = scene.recorder.indexOf("item.applyItemData");
        var placedBy = scene.recorder.indexOf("block.place");
        var consumed = scene.recorder.indexOf("storage.consume");
        assertTrue(set >= 0 && set < applied, "block set first");
        assertTrue(applied < placedBy, "data before setPlacedBy");
        assertTrue(placedBy < consumed, "item consumed last");
    }

    /** As in vanilla creative: the block gets the data and nothing is taken from the inventory. */
    @Test
    void creativeBuildCopiesTheItemDataWithoutConsuming() {
        var scene = new Scene(GameMode.CREATIVE, true, false);
        scene.build(BuildType.BUILD, false);
        assertEquals(1, scene.recorder.named("item.applyItemData").size());
        assertEquals(0, scene.recorder.named("storage.consume").size());
    }

    /** Previews and the client's own build only simulate: nothing may reach a world. */
    @Test
    void previewsAndClientBuildsApplyNothing() {
        for (var buildType : List.of(BuildType.PREVIEW, BuildType.BUILD_CLIENT)) {
            var scene = new Scene(GameMode.SURVIVAL, true, false);
            assertEquals(BlockOperationResultType.CONSUME, scene.build(buildType, false), buildType.name());
            assertEquals(0, scene.recorder.named("item.setBlockOnly").size(), buildType.name());
            assertEquals(0, scene.recorder.named("item.applyItemData").size(), buildType.name());
        }
    }

    /** No block, no data: nothing applied, setPlacedBy not called, item kept. */
    @Test
    void failedPlacementAppliesNothing() {
        var scene = new Scene(GameMode.SURVIVAL, false, false);
        assertEquals(BlockOperationResultType.FAIL_UNKNOWN, scene.build(BuildType.BUILD, false));
        assertEquals(0, scene.recorder.named("item.applyItemData").size());
        assertEquals(0, scene.recorder.named("block.place").size());
        assertEquals(0, scene.recorder.named("storage.consume").size());
    }

    /** The build lends the stack to the hand for the placement and gives the hand back after. */
    @Test
    void handIsGivenBackAfterPlacing() {
        var scene = new Scene(GameMode.SURVIVAL, true, false);
        scene.build(BuildType.BUILD, false);
        var handSets = scene.recorder.named("player.setItemStack");
        assertSame(scene.stack, handSets.get(0).args()[1], "placed from the inventory stack");
        assertSame(scene.hand, handSets.get(handSets.size() - 1).args()[1], "hand restored");
    }

    // ---- what is placed: a picked template's data, or a plain stack first ------------------------

    private static ItemTemplate pickedWithData(Scene scene) {
        return new ItemTemplate(scene.item, scene.recorder.fake(dev.huskuraft.universal.api.tag.RecordTag.class, "data", answers()));
    }

    /** A pick with data (a filled box from the inventory) places a stack carrying exactly that data. */
    @Test
    void pickWithDataLooksForThatData() {
        var scene = new Scene(GameMode.SURVIVAL, true, false);
        scene.build(BuildType.BUILD, false, pickedWithData(scene));
        var searched = scene.recorder.named("storage.searchTag");
        assertEquals(1, searched.size());
        assertSame(scene.wanted, searched.get(0).args()[0], "the template's data, loaded in this world");
        assertEquals(0, scene.recorder.named("storage.search").size(), "no other box of the item will do");
    }

    /** No stack carries the picked data: refused, not placed from a different box. */
    @Test
    void pickWithDataAndNoSuchStackIsInsufficient() {
        var scene = new Scene(GameMode.SURVIVAL, true, false);
        scene.storageAnswers.put("searchTag", args -> Optional.empty());
        assertEquals(BlockOperationResultType.FAIL_PLACE_ITEM_INSUFFICIENT, scene.build(BuildType.BUILD, false, pickedWithData(scene)));
        assertEquals(0, scene.recorder.named("item.setBlockOnly").size());
    }

    /**
     * A pick a newer Minecraft saved cannot be read here: refused, and never placed as the plain item
     * (an empty box), since nothing even looks for one.
     */
    @Test
    void pickFromANewerVersionIsRefusedNotPlacedPlain() {
        var scene = new Scene(GameMode.SURVIVAL, true, false);
        scene.savedIn = CURRENT + 1;
        assertEquals(BlockOperationResultType.FAIL_PLACE_ITEM_INSUFFICIENT, scene.build(BuildType.BUILD, false, pickedWithData(scene)));
        assertEquals(0, scene.recorder.named("world.loadItemStack").size(), "newer data is never parsed");
        assertEquals(0, scene.recorder.named("storage.searchTag").size());
        assertEquals(0, scene.recorder.named("storage.search").size());
        assertEquals(0, scene.recorder.named("item.setBlockOnly").size());
    }

    /** A plain pick takes a stack without data first, so it does not empty a filled box into the world. */
    @Test
    void plainPickPrefersAStackWithoutData() {
        var scene = new Scene(GameMode.SURVIVAL, true, false);
        scene.build(BuildType.BUILD, false);
        assertSame(scene.plain, scene.recorder.named("storage.searchTag").get(0).args()[0]);
        assertEquals(0, scene.recorder.named("storage.search").size());
    }

    /** Only stacks with data left: a plain pick still places one of them, as before. */
    @Test
    void plainPickFallsBackToAnyStackOfTheItem() {
        var scene = new Scene(GameMode.SURVIVAL, true, false);
        scene.storageAnswers.put("searchTag", args -> Optional.empty());
        scene.build(BuildType.BUILD, false);
        assertEquals(1, scene.recorder.named("storage.search").size());
        assertEquals(1, scene.recorder.named("item.applyItemData").size());
    }

    /** What is used up is the stack whose data was placed, counted by its data. */
    @Test
    void theStackPlacedIsTheStackUsedUp() {
        var scene = new Scene(GameMode.SURVIVAL, true, false);
        scene.build(BuildType.BUILD, false, pickedWithData(scene));
        assertSame(scene.stack, scene.recorder.named("storage.getCount").get(0).args()[0]);
        assertSame(scene.stack, scene.recorder.named("storage.consume").get(0).args()[0]);
    }

    @Test
    void breakingAppliesNoItemData() {
        var scene = new Scene(GameMode.CREATIVE, true, true);
        scene.build(BuildType.BUILD, true);
        assertEquals(0, scene.recorder.named("item.applyItemData").size());
    }

}
