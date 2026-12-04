package dev.huskuraft.effortless.building.pattern.randomize;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import dev.huskuraft.universal.api.core.BlockItem;
import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.Items;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.effortless.building.BuildStage;
import dev.huskuraft.effortless.building.BuildState;
import dev.huskuraft.effortless.building.operation.Operation;
import dev.huskuraft.effortless.building.operation.batch.DeferredBatchOperation;
import dev.huskuraft.effortless.building.ItemTemplate;
import dev.huskuraft.effortless.building.pattern.RefactorContext;
import dev.huskuraft.effortless.building.pattern.Transformers;

public record ItemRandomizer(UUID id, Text name, Order order, Target target, Source source, Collection<Chance<ItemTemplate>> chances) implements Randomizer<ItemTemplate> {

    public static final int MAX_CHANCE_SIZE = 36; // Inventory.INVENTORY_SIZE // FIXME: 23/10/23 move

    public static final ItemRandomizer RANDOM_INVENTORY = ItemRandomizer.create(Text.translate("effortless.transformer.randomizer.item.random_inventory"), Order.RANDOM, Target.SINGLE,  Source.INVENTORY, Collections.emptyList());
    public static final ItemRandomizer RANDOM_HOTBAR = ItemRandomizer.create(Text.translate("effortless.transformer.randomizer.item.random_hotbar"), Order.RANDOM, Target.SINGLE,  Source.HOTBAR, Collections.emptyList());
    public static final ItemRandomizer RANDOM_HANDS = ItemRandomizer.create(Text.translate("effortless.transformer.randomizer.item.random_hands"), Order.RANDOM, Target.SINGLE,  Source.HANDS, Collections.emptyList());

    public static final ItemRandomizer SEQUENCE_INVENTORY = ItemRandomizer.create(Text.translate("effortless.transformer.randomizer.item.sequence_inventory"), Order.SEQUENCE, Target.SINGLE,  Source.INVENTORY, Collections.emptyList());
    public static final ItemRandomizer SEQUENCE_HOTBAR = ItemRandomizer.create(Text.translate("effortless.transformer.randomizer.item.sequence_hotbar"), Order.SEQUENCE, Target.SINGLE,  Source.HOTBAR, Collections.emptyList());
    public static final ItemRandomizer SEQUENCE_HANDS = ItemRandomizer.create(Text.translate("effortless.transformer.randomizer.item.sequence_hands"), Order.SEQUENCE, Target.SINGLE,  Source.HANDS, Collections.emptyList());

    public static final ItemRandomizer EMPTY = ItemRandomizer.create(Text.empty(), Order.SEQUENCE, Target.SINGLE,  Source.CUSTOMIZE, Collections.emptyList());

    public static ItemRandomizer customize(Text name, Order order, Target target, Collection<Chance<ItemTemplate>> chances) {
        return create(name, order, target, Source.CUSTOMIZE, chances);
    }

    public static ItemRandomizer single(Text name, Item content) {
        return single(name, ItemTemplate.of(content));
    }

    public static ItemRandomizer single(Text name, ItemTemplate content) {
        return customize(name, Order.SEQUENCE, Target.SINGLE, List.of(Chance.of(content)));
    }

    public static ItemRandomizer create(Text name, Order order, Target target, Source source, Collection<Chance<ItemTemplate>> chances) {
        var filtered = chances.stream().filter(chance -> chance.content() != null && chance.content().item() instanceof BlockItem).toList();
        return new ItemRandomizer(UUID.randomUUID(), name, order, target, source, filtered);
    }

    private static Text name(String key) {
        return Text.translate("effortless.transformer.randomizer.item.example.%s".formatted(key));
    }

    public static List<ItemRandomizer> getDefaultItemRandomizers() {

        var variantCobblestone = ItemRandomizer.customize(
                name("variant_cobblestone"), Order.RANDOM, Target.SINGLE,
                List.of(
                        Chance.item(Items.COBBLESTONE.item(), 1),
                        Chance.item(Items.MOSSY_COBBLESTONE.item(), 1)));
        var variantStoneBrick = ItemRandomizer.customize(
                name("variant_stone_brick"), Order.RANDOM, Target.SINGLE,
                List.of(
                        Chance.item(Items.STONE_BRICKS.item(), 1),
                        Chance.item(Items.MOSSY_STONE_BRICKS.item(), 1),
                        Chance.item(Items.CRACKED_STONE_BRICKS.item(), 1)));
        var allOres = ItemRandomizer.customize(
                name("all_ores"), Order.RANDOM, Target.SINGLE,
                List.of(
                        Chance.item(Items.COAL_ORE.item(), 1),
                        Chance.item(Items.COPPER_ORE.item(), 1),
                        Chance.item(Items.LAPIS_ORE.item(), 1),
                        Chance.item(Items.IRON_ORE.item(), 1),
                        Chance.item(Items.REDSTONE_ORE.item(), 1),
                        Chance.item(Items.GOLD_ORE.item(), 1),
                        Chance.item(Items.DIAMOND_ORE.item(), 1),
                        Chance.item(Items.EMERALD_ORE.item(), 1)));
        var allDeepslateOres = ItemRandomizer.customize(
                name("all_deepslate_ores"), Order.RANDOM, Target.SINGLE,
                List.of(
                        Chance.item(Items.DEEPSLATE_COAL_ORE.item(), 1),
                        Chance.item(Items.DEEPSLATE_COPPER_ORE.item(), 1),
                        Chance.item(Items.DEEPSLATE_LAPIS_ORE.item(), 1),
                        Chance.item(Items.DEEPSLATE_IRON_ORE.item(), 1),
                        Chance.item(Items.DEEPSLATE_REDSTONE_ORE.item(), 1),
                        Chance.item(Items.DEEPSLATE_GOLD_ORE.item(), 1),
                        Chance.item(Items.DEEPSLATE_DIAMOND_ORE.item(), 1),
                        Chance.item(Items.DEEPSLATE_EMERALD_ORE.item(), 1)));
        var colorfulCarpet = ItemRandomizer.customize(
                name("colorful_carpet"), Order.SEQUENCE, Target.SINGLE,
                List.of(
                        Chance.item(Items.WHITE_CARPET.item(), 1),
                        Chance.item(Items.LIGHT_GRAY_CARPET.item(), 1),
                        Chance.item(Items.GRAY_CARPET.item(), 1),
                        Chance.item(Items.BLACK_CARPET.item(), 1),
                        Chance.item(Items.BROWN_CARPET.item(), 1),
                        Chance.item(Items.RED_CARPET.item(), 1),
                        Chance.item(Items.ORANGE_CARPET.item(), 1),
                        Chance.item(Items.YELLOW_CARPET.item(), 1),
                        Chance.item(Items.LIME_CARPET.item(), 1),
                        Chance.item(Items.GREEN_CARPET.item(), 1),
                        Chance.item(Items.CYAN_CARPET.item(), 1),
                        Chance.item(Items.LIGHT_BLUE_CARPET.item(), 1),
                        Chance.item(Items.BLUE_CARPET.item(), 1),
                        Chance.item(Items.PURPLE_CARPET.item(), 1),
                        Chance.item(Items.MAGENTA_CARPET.item(), 1),
                        Chance.item(Items.PINK_CARPET.item(), 1)));
        var colorfulConcrete = ItemRandomizer.customize(
                name("colorful_concrete"), Order.SEQUENCE, Target.SINGLE,
                List.of(
                        Chance.item(Items.WHITE_CONCRETE.item(), 1),
                        Chance.item(Items.LIGHT_GRAY_CONCRETE.item(), 1),
                        Chance.item(Items.GRAY_CONCRETE.item(), 1),
                        Chance.item(Items.BLACK_CONCRETE.item(), 1),
                        Chance.item(Items.BROWN_CONCRETE.item(), 1),
                        Chance.item(Items.RED_CONCRETE.item(), 1),
                        Chance.item(Items.ORANGE_CONCRETE.item(), 1),
                        Chance.item(Items.YELLOW_CONCRETE.item(), 1),
                        Chance.item(Items.LIME_CONCRETE.item(), 1),
                        Chance.item(Items.GREEN_CONCRETE.item(), 1),
                        Chance.item(Items.CYAN_CONCRETE.item(), 1),
                        Chance.item(Items.LIGHT_BLUE_CONCRETE.item(), 1),
                        Chance.item(Items.BLUE_CONCRETE.item(), 1),
                        Chance.item(Items.PURPLE_CONCRETE.item(), 1),
                        Chance.item(Items.MAGENTA_CONCRETE.item(), 1),
                        Chance.item(Items.PINK_CONCRETE.item(), 1)));
        var colorfulConcretePowder = ItemRandomizer.customize(
                name("colorful_concrete_powder"), Order.SEQUENCE, Target.SINGLE,
                List.of(
                        Chance.item(Items.WHITE_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.LIGHT_GRAY_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.GRAY_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.BLACK_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.BROWN_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.RED_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.ORANGE_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.YELLOW_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.LIME_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.GREEN_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.CYAN_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.LIGHT_BLUE_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.BLUE_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.PURPLE_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.MAGENTA_CONCRETE_POWDER.item(), 1),
                        Chance.item(Items.PINK_CONCRETE_POWDER.item(), 1)));
        var colorfulWool = ItemRandomizer.customize(
                name("colorful_wool"), Order.SEQUENCE, Target.SINGLE,
                List.of(
                        Chance.item(Items.WHITE_WOOL.item(), 1),
                        Chance.item(Items.LIGHT_GRAY_WOOL.item(), 1),
                        Chance.item(Items.GRAY_WOOL.item(), 1),
                        Chance.item(Items.BLACK_WOOL.item(), 1),
                        Chance.item(Items.BROWN_WOOL.item(), 1),
                        Chance.item(Items.RED_WOOL.item(), 1),
                        Chance.item(Items.ORANGE_WOOL.item(), 1),
                        Chance.item(Items.YELLOW_WOOL.item(), 1),
                        Chance.item(Items.LIME_WOOL.item(), 1),
                        Chance.item(Items.GREEN_WOOL.item(), 1),
                        Chance.item(Items.CYAN_WOOL.item(), 1),
                        Chance.item(Items.LIGHT_BLUE_WOOL.item(), 1),
                        Chance.item(Items.BLUE_WOOL.item(), 1),
                        Chance.item(Items.PURPLE_WOOL.item(), 1),
                        Chance.item(Items.MAGENTA_WOOL.item(), 1),
                        Chance.item(Items.PINK_WOOL.item(), 1)));
        var colorfulStainedGlass = ItemRandomizer.customize(
                name("colorful_stained_glass"), Order.SEQUENCE, Target.SINGLE,
                List.of(
                        Chance.item(Items.WHITE_STAINED_GLASS.item(), 1),
                        Chance.item(Items.LIGHT_GRAY_STAINED_GLASS.item(), 1),
                        Chance.item(Items.GRAY_STAINED_GLASS.item(), 1),
                        Chance.item(Items.BLACK_STAINED_GLASS.item(), 1),
                        Chance.item(Items.BROWN_STAINED_GLASS.item(), 1),
                        Chance.item(Items.RED_STAINED_GLASS.item(), 1),
                        Chance.item(Items.ORANGE_STAINED_GLASS.item(), 1),
                        Chance.item(Items.YELLOW_STAINED_GLASS.item(), 1),
                        Chance.item(Items.LIME_STAINED_GLASS.item(), 1),
                        Chance.item(Items.GREEN_STAINED_GLASS.item(), 1),
                        Chance.item(Items.CYAN_STAINED_GLASS.item(), 1),
                        Chance.item(Items.LIGHT_BLUE_STAINED_GLASS.item(), 1),
                        Chance.item(Items.BLUE_STAINED_GLASS.item(), 1),
                        Chance.item(Items.PURPLE_STAINED_GLASS.item(), 1),
                        Chance.item(Items.MAGENTA_STAINED_GLASS.item(), 1),
                        Chance.item(Items.PINK_STAINED_GLASS.item(), 1)));
        var colorfulStainedGlassPane = ItemRandomizer.customize(
                name("colorful_stained_glass_pane"), Order.SEQUENCE, Target.SINGLE,
                List.of(
                        Chance.item(Items.WHITE_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.LIGHT_GRAY_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.GRAY_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.BLACK_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.BROWN_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.RED_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.ORANGE_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.YELLOW_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.LIME_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.GREEN_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.CYAN_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.LIGHT_BLUE_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.BLUE_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.PURPLE_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.MAGENTA_STAINED_GLASS_PANE.item(), 1),
                        Chance.item(Items.PINK_STAINED_GLASS_PANE.item(), 1)));
        var colorfulTerracotta = ItemRandomizer.customize(
                name("colorful_terracotta"), Order.SEQUENCE, Target.SINGLE,
                List.of(
                        Chance.item(Items.WHITE_TERRACOTTA.item(), 1),
                        Chance.item(Items.LIGHT_GRAY_TERRACOTTA.item(), 1),
                        Chance.item(Items.GRAY_TERRACOTTA.item(), 1),
                        Chance.item(Items.BLACK_TERRACOTTA.item(), 1),
                        Chance.item(Items.BROWN_TERRACOTTA.item(), 1),
                        Chance.item(Items.RED_TERRACOTTA.item(), 1),
                        Chance.item(Items.ORANGE_TERRACOTTA.item(), 1),
                        Chance.item(Items.YELLOW_TERRACOTTA.item(), 1),
                        Chance.item(Items.LIME_TERRACOTTA.item(), 1),
                        Chance.item(Items.GREEN_TERRACOTTA.item(), 1),
                        Chance.item(Items.CYAN_TERRACOTTA.item(), 1),
                        Chance.item(Items.LIGHT_BLUE_TERRACOTTA.item(), 1),
                        Chance.item(Items.BLUE_TERRACOTTA.item(), 1),
                        Chance.item(Items.PURPLE_TERRACOTTA.item(), 1),
                        Chance.item(Items.MAGENTA_TERRACOTTA.item(), 1),
                        Chance.item(Items.PINK_TERRACOTTA.item(), 1)));
        var colorfulGlazedTerracotta = ItemRandomizer.customize(
                name("colorful_glazed_terracotta"), Order.SEQUENCE, Target.SINGLE,
                List.of(
                        Chance.item(Items.WHITE_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.LIGHT_GRAY_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.GRAY_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.BLACK_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.BROWN_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.RED_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.ORANGE_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.YELLOW_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.LIME_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.GREEN_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.CYAN_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.LIGHT_BLUE_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.BLUE_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.PURPLE_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.MAGENTA_GLAZED_TERRACOTTA.item(), 1),
                        Chance.item(Items.PINK_GLAZED_TERRACOTTA.item(), 1)));
        var colorfulShulkerBox = ItemRandomizer.customize(
                name("colorful_shulker_box"), Order.SEQUENCE, Target.SINGLE,
                List.of(
                        Chance.item(Items.WHITE_SHULKER_BOX.item(), 1),
                        Chance.item(Items.LIGHT_GRAY_SHULKER_BOX.item(), 1),
                        Chance.item(Items.GRAY_SHULKER_BOX.item(), 1),
                        Chance.item(Items.BLACK_SHULKER_BOX.item(), 1),
                        Chance.item(Items.BROWN_SHULKER_BOX.item(), 1),
                        Chance.item(Items.RED_SHULKER_BOX.item(), 1),
                        Chance.item(Items.ORANGE_SHULKER_BOX.item(), 1),
                        Chance.item(Items.YELLOW_SHULKER_BOX.item(), 1),
                        Chance.item(Items.LIME_SHULKER_BOX.item(), 1),
                        Chance.item(Items.GREEN_SHULKER_BOX.item(), 1),
                        Chance.item(Items.CYAN_SHULKER_BOX.item(), 1),
                        Chance.item(Items.LIGHT_BLUE_SHULKER_BOX.item(), 1),
                        Chance.item(Items.BLUE_SHULKER_BOX.item(), 1),
                        Chance.item(Items.PURPLE_SHULKER_BOX.item(), 1),
                        Chance.item(Items.MAGENTA_SHULKER_BOX.item(), 1),
                        Chance.item(Items.PINK_SHULKER_BOX.item(), 1)));
        var colorfulBed = ItemRandomizer.customize(
                name("colorful_bed"), Order.SEQUENCE, Target.SINGLE,
                List.of(
                        Chance.item(Items.WHITE_BED.item(), 1),
                        Chance.item(Items.LIGHT_GRAY_BED.item(), 1),
                        Chance.item(Items.GRAY_BED.item(), 1),
                        Chance.item(Items.BLACK_BED.item(), 1),
                        Chance.item(Items.BROWN_BED.item(), 1),
                        Chance.item(Items.RED_BED.item(), 1),
                        Chance.item(Items.ORANGE_BED.item(), 1),
                        Chance.item(Items.YELLOW_BED.item(), 1),
                        Chance.item(Items.LIME_BED.item(), 1),
                        Chance.item(Items.GREEN_BED.item(), 1),
                        Chance.item(Items.CYAN_BED.item(), 1),
                        Chance.item(Items.LIGHT_BLUE_BED.item(), 1),
                        Chance.item(Items.BLUE_BED.item(), 1),
                        Chance.item(Items.PURPLE_BED.item(), 1),
                        Chance.item(Items.MAGENTA_BED.item(), 1),
                        Chance.item(Items.PINK_BED.item(), 1)));
        var colorfulBanner = ItemRandomizer.customize(
                name("colorful_banner"), Order.SEQUENCE, Target.SINGLE,
                List.of(
                        Chance.item(Items.WHITE_BANNER.item(), 1),
                        Chance.item(Items.LIGHT_GRAY_BANNER.item(), 1),
                        Chance.item(Items.GRAY_BANNER.item(), 1),
                        Chance.item(Items.BLACK_BANNER.item(), 1),
                        Chance.item(Items.BROWN_BANNER.item(), 1),
                        Chance.item(Items.RED_BANNER.item(), 1),
                        Chance.item(Items.ORANGE_BANNER.item(), 1),
                        Chance.item(Items.YELLOW_BANNER.item(), 1),
                        Chance.item(Items.LIME_BANNER.item(), 1),
                        Chance.item(Items.GREEN_BANNER.item(), 1),
                        Chance.item(Items.CYAN_BANNER.item(), 1),
                        Chance.item(Items.LIGHT_BLUE_BANNER.item(), 1),
                        Chance.item(Items.BLUE_BANNER.item(), 1),
                        Chance.item(Items.PURPLE_BANNER.item(), 1),
                        Chance.item(Items.MAGENTA_BANNER.item(), 1),
                        Chance.item(Items.PINK_BANNER.item(), 1)));

        return Stream.of(
                ItemRandomizer.EMPTY,
                ItemRandomizer.RANDOM_INVENTORY,
                ItemRandomizer.RANDOM_HOTBAR,
                ItemRandomizer.RANDOM_HANDS,
                variantCobblestone,
                variantStoneBrick,

                allOres,
                allDeepslateOres,

                colorfulCarpet,
                colorfulConcrete,
                colorfulConcretePowder,
                colorfulWool,
                colorfulStainedGlass,
                colorfulStainedGlassPane,
                colorfulTerracotta,
                colorfulGlazedTerracotta,
                colorfulShulkerBox,
                colorfulBed,
                colorfulBanner
        ).collect(Collectors.toList());
    }

    public ItemRandomizer withOrder(Order order) {
        return new ItemRandomizer(id, name, order, target, source, chances);
    }

    public ItemRandomizer withTarget(Target target) {
        return new ItemRandomizer(id, name, order, target, source, chances);
    }

    public ItemRandomizer withSource(Source source) {
        return new ItemRandomizer(id, name, order, target, source, chances);
    }

    @Override
    public Text getName() {
        if (!name().getString().isEmpty()) {
            return name();
        }
        switch (getSource()) {
            case INVENTORY -> {
                switch (getOrder()) {
                    case SEQUENCE -> {
                        return Text.translate("effortless.transformer.randomizer.item.sequence_inventory");
                    }
                    case RANDOM -> {
                        return Text.translate("effortless.transformer.randomizer.item.random_inventory");
                    }
                }
            }
            case HOTBAR -> {
                switch (getOrder()) {
                    case SEQUENCE -> {
                        return Text.translate("effortless.transformer.randomizer.item.sequence_hotbar");
                    }
                    case RANDOM -> {
                        return Text.translate("effortless.transformer.randomizer.item.random_hotbar");
                    }
                }
            }
            case HANDS -> {
                switch (getOrder()) {
                    case SEQUENCE -> {
                        return Text.translate("effortless.transformer.randomizer.item.sequence_hands");
                    }
                    case RANDOM -> {
                        return Text.translate("effortless.transformer.randomizer.item.random_hands");
                    }
                }
            }
            case CUSTOMIZE -> {
                if (getChances().isEmpty()) {
                    return Text.translate("effortless.transformer.randomizer.item.empty");
                }
                switch (getOrder()) {
                    case SEQUENCE -> {
                        return Text.translate("effortless.transformer.randomizer.item.sequence_customized");
                    }
                    case RANDOM -> {
                        return Text.translate("effortless.transformer.randomizer.item.random_customized");
                    }
                }
            }
        }
        return name();
    }

    @Override
    public Order getOrder() {
        return order;
    }

    @Override
    public Target getTarget() {
        return target;
    }

    @Override
    public Category getCategory() {
        return Category.ITEM;
    }

    public Source getSource() {
        return source;
    }

    @Override
    public Collection<Chance<ItemTemplate>> getChances() {
        return chances;
    }

    @Override
    public Producer<ItemTemplate> asProducer(long seed, boolean limitedProducer) {
        return switch (order) {
            case SEQUENCE -> Producer.createSequence(this, seed, limitedProducer && getSource() != Source.CUSTOMIZE);
            case RANDOM -> Producer.createUnordered(this, seed, limitedProducer && getSource() != Source.CUSTOMIZE);
        };
    }

    @Override
    public Operation transform(Operation operation) {
        if (operation.getContext().buildState() != BuildState.PLACE_BLOCK) {
            return operation;
        }
        if (!isValid()) {
            return new DeferredBatchOperation(operation.getContext(), () -> Stream.of(operation));
        }
        var source = asProducer(operation.getContext().extras().seed(), operation.getContext().extras().gameMode().isSurvival());
        if (operation instanceof DeferredBatchOperation deferredBatchOperation) {
            return switch (target) {
                case SINGLE -> deferredBatchOperation.mapEach(o -> o.refactor(RefactorContext.of(source.next())));
                case GROUP -> deferredBatchOperation.map(o -> o.refactor(RefactorContext.of(source.next())));
            };
        } else {
            return new DeferredBatchOperation(operation.getContext(), () -> Stream.of(operation.refactor(RefactorContext.of(source.next()))));
        }
    }

    @Override
    public List<Text> getDescriptions() {
        var descriptions = new ArrayList<Text>();
//        descriptions.add(Text.text("Order ").append(order.getDisplayName()));
//        descriptions.add(Text.text("Target ").append(target.getDisplayName()));
//        descriptions.add(Text.text("Source ").append(source.getDisplayName()));
        for (var chance : chances) {
            descriptions.add(chance.content().item().getName().append(" x" + chance.chance()));
        }
        return descriptions;
    }

    @Override
    public Transformers getType() {
        return Transformers.RANDOMIZER;
    }

    @Override
    public Stream<Text> getSearchableTags() {
        return Stream.concat(
                Stream.of(
                        getName(),
                        order.getDisplayName(),
                        target.getDisplayName()),
                chances.stream().map(Chance::content).map(template -> template.item().getDefaultStack().getHoverName())
        );
    }

    @Override
    public boolean isValid() {
        return !getChances().isEmpty();
    }

    @Override
    public ItemRandomizer withRandomId() {
        return withId(UUID.randomUUID());
    }

    @Override
    public ItemRandomizer withName(Text name) {
        return new ItemRandomizer(id, name, order, target, source, chances);
    }

    @Override
    public ItemRandomizer withId(UUID id) {
        return new ItemRandomizer(id, name, order, target, source, chances);
    }

    public ItemRandomizer withChances(Collection<Chance<ItemTemplate>> items) {
        return new ItemRandomizer(id, name, order, target, source, items);
    }

    @Override
    public ItemRandomizer finalize(Player player, BuildStage stage) {

        switch (stage) {
            case TICK, SET_PATTERN, INTERACT -> {
                if (getSource() != Source.CUSTOMIZE) {
                    var itemStacks = switch (getSource()) {
                        case INVENTORY -> Stream.of(player.getInventory().getBagItems(), player.getInventory().getOffhandItems()).flatMap(List::stream).toList();
                        case HOTBAR -> player.getInventory().getHotbarItems();
                        case HANDS -> List.of(player.getInventory().getSelectedItem(), player.getInventory().getOffhandItem());
                        case CUSTOMIZE -> List.of(ItemStack.empty());
                    };
                    // Each stack as it is, data included: a filled shulker box stays that box (#210).
                    return withChances(itemStacks.stream().filter(itemStack -> itemStack.getItem() instanceof BlockItem).map(itemStack -> Chance.of(ItemTemplate.of(player.getWorld(), itemStack), itemStack.getCount())).toList());
                }
                return forBuild(player.getWorld());
            }
        }
        return this;
    }

    /**
     * Whether this game can use the randomizer: one entry it cannot read (saved by a newer Minecraft,
     * or its mod is gone) makes the whole randomizer unsupported, since drawing from the rest would
     * change what the preset places. Sources other than a customized list take what the inventory
     * holds now, which this game always reads.
     */
    public boolean isSupported(World world) {
        return getSource() != Source.CUSTOMIZE || getChances().stream().allMatch(chance -> chance.content().isSupported(world));
    }

    /**
     * The randomizer a build in this world uses: without chances when it is unsupported, so the build
     * skips it like a disabled one, never placing an unreadable entry as the plain item; otherwise
     * with data an older Minecraft saved upgraded once here. Only the build's copy changes; the
     * preset in the config keeps every entry as saved.
     */
    private ItemRandomizer forBuild(World world) {
        var chances = new ArrayList<Chance<ItemTemplate>>();
        var changed = false;
        for (var chance : getChances()) {
            var template = chance.content().forBuild(world);
            if (template == null) {
                return withChances(List.of());
            }
            if (template == chance.content()) {
                chances.add(chance);
                continue;
            }
            changed = true;
            chances.add(Chance.of(template, chance.chance()));
        }
        return changed ? withChances(chances) : this;
    }

    public enum Source {
        INVENTORY("inventory"),
        HOTBAR("hotbar"),
        HANDS("hands"),
        CUSTOMIZE("customize"),;

        private final String name;

        Source(String name) {
            this.name = name;
        }

        public Text getDisplayName() {
            return Text.translate("effortless.transformer.randomizer.source.%s".formatted(name));
        }

        public String getName() {
            return name;
        }
    }


}
