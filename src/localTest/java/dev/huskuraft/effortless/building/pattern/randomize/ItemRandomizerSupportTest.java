package dev.huskuraft.effortless.building.pattern.randomize;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import dev.huskuraft.effortless.building.BuildStage;
import dev.huskuraft.effortless.building.ItemTemplate;
import dev.huskuraft.universal.api.core.BlockItem;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.universal.api.text.Text;

/**
 * One entry this game cannot read (saved by a newer Minecraft) makes the whole randomizer
 * unsupported: builds skip it like a disabled one rather than drawing from the other entries, and
 * the preset keeps every entry as saved.
 */
class ItemRandomizerSupportTest {

    /** The data version the fake world runs (1.20.1). */
    private static final int CURRENT = 3465;

    @SuppressWarnings("unchecked")
    private static <T> T fake(Class<T> type, String label, Map<String, Function<Object[], Object>> answers) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (answers.containsKey(method.getName())) {
                return answers.get(method.getName()).apply(args == null ? new Object[0] : args);
            }
            return switch (method.getName()) {
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                case "toString" -> label;
                default -> throw new UnsupportedOperationException(label + "." + method.getName());
            };
        });
    }

    private final ItemStack plain = fake(ItemStack.class, "plain", Map.of("isEmpty", args -> false));
    private final BlockItem item = fake(BlockItem.class, "item", Map.of("getDefaultStack", args -> plain));
    private final RecordTag current = fake(RecordTag.class, "current", Map.of());
    private final RecordTag older = fake(RecordTag.class, "older", Map.of());
    private final RecordTag newer = fake(RecordTag.class, "newer", Map.of());
    private final RecordTag resaved = fake(RecordTag.class, "resaved", Map.of());
    private final Map<RecordTag, Integer> savedIn = Map.of(current, CURRENT, older, CURRENT - 100, newer, CURRENT + 1, resaved, CURRENT);

    private final ItemStack loaded = fake(ItemStack.class, "loaded", Map.of(
            "isEmpty", args -> false,
            "getItem", args -> item,
            "isSameItemSameData", args -> false,
            "withCount", args -> this.loaded()));

    private ItemStack loaded() {
        return loaded;
    }

    private final World world = fake(World.class, "world", Map.of(
            "getDataVersion", args -> args.length == 0 ? CURRENT : savedIn.get((RecordTag) args[0]),
            "canLoadItemStack", args -> savedIn.get((RecordTag) args[0]) <= CURRENT,
            "loadItemStack", args -> loaded,
            "saveItemStack", args -> resaved));
    private final Player player = fake(Player.class, "player", Map.of("getWorld", args -> world));

    private ItemRandomizer randomizer(RecordTag... data) {
        var chances = new java.util.ArrayList<Chance<ItemTemplate>>();
        chances.add(Chance.item(item, 2));
        for (var tag : data) {
            chances.add(Chance.of(new ItemTemplate(item, tag), 1));
        }
        return ItemRandomizer.create(Text.text("test"), ItemRandomizer.Order.RANDOM, ItemRandomizer.Target.SINGLE, ItemRandomizer.Source.CUSTOMIZE, chances);
    }

    @Test
    void entriesThisGameReadsAreSupportedAndUsedAsTheyAre() {
        var randomizer = randomizer(current);
        assertTrue(randomizer.isSupported(world));
        assertSame(randomizer, randomizer.finalize(player, BuildStage.TICK));
    }

    /** One entry from a newer Minecraft: the whole randomizer is unsupported, and builds skip it. */
    @Test
    void oneEntryFromANewerVersionMakesTheWholeRandomizerUnsupported() {
        var randomizer = randomizer(current, newer);
        assertFalse(randomizer.isSupported(world));
        var built = randomizer.finalize(player, BuildStage.TICK);
        assertTrue(built.getChances().isEmpty(), "builds draw nothing, not the other entries");
        assertFalse(built.isValid(), "so the build skips it, like a disabled randomizer");
    }

    /** The preset itself keeps every entry, so the version that saved it still has it. */
    @Test
    void unsupportedPresetKeepsEveryEntry() {
        var randomizer = randomizer(current, newer);
        randomizer.finalize(player, BuildStage.TICK);
        assertEquals(3, randomizer.getChances().size());
        assertTrue(randomizer.getChances().stream().anyMatch(chance -> chance.content().data() == newer));
    }

    /** Older data is upgraded for the build once; the randomizer stays supported. */
    @Test
    void entryFromAnOlderVersionIsUpgradedForBuilds() {
        var randomizer = randomizer(older);
        assertTrue(randomizer.isSupported(world));
        var built = randomizer.finalize(player, BuildStage.TICK);
        assertEquals(List.of(2, 1), built.getChances().stream().map(Chance::chance).toList(), "every entry, chances kept");
        assertTrue(built.getChances().stream().anyMatch(chance -> chance.content().data() == resaved), "saved again in this game's format");
        assertTrue(randomizer.getChances().stream().anyMatch(chance -> chance.content().data() == older), "the preset is untouched");
    }

}
