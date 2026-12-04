package dev.huskuraft.effortless.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.tag.RecordTag;

class ItemTemplateTest {

    private final List<String> calls = new ArrayList<>();

    @SuppressWarnings("unchecked")
    private <T> T fake(Class<T> type, String label, Map<String, Function<Object[], Object>> answers) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (answers.containsKey(method.getName())) {
                calls.add(label + "." + method.getName());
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

    private final ItemStack defaultStack = fake(ItemStack.class, "default", Map.of("isEmpty", args -> false));
    private final Item item = fake(Item.class, "item", Map.of("getDefaultStack", args -> defaultStack));
    private final RecordTag data = fake(RecordTag.class, "data", Map.of());
    private final ItemStack one = fake(ItemStack.class, "one", Map.of("getItem", args -> item, "isEmpty", args -> false));

    private ItemStack inventoryStack(boolean plain) {
        return fake(ItemStack.class, "inventory", Map.of(
                "getItem", args -> item,
                "isSameItemSameData", args -> plain,
                "withCount", args -> one));
    }

    // 1.20.1
    private static final int CURRENT = 3465;

    private World world(ItemStack loads) {
        return world(loads, CURRENT);
    }

    // above CURRENT, a newer Minecraft saved it
    private World world(ItemStack loads, int savedIn) {
        return fake(World.class, "world", Map.of(
                "saveItemStack", args -> data,
                "loadItemStack", args -> loads,
                "getDataVersion", args -> args.length == 0 ? CURRENT : savedIn,
                "canLoadItemStack", args -> savedIn <= CURRENT));
    }

    @Test
    void plainStackKeepsNoData() {
        var template = ItemTemplate.of(world(one), inventoryStack(true));
        assertSame(item, template.item());
        assertNull(template.data());
        assertFalse(template.hasData());
        assertFalse(calls.contains("world.saveItemStack"));
    }

    // saved as one item, not the whole stack
    @Test
    void stackWithDataKeepsItsData() {
        var template = ItemTemplate.of(world(one), inventoryStack(false));
        assertTrue(template.hasData());
        assertSame(data, template.data());
        assertTrue(calls.indexOf("inventory.withCount") < calls.indexOf("world.saveItemStack"), "count 1 saved");
    }

    @Test
    void dataLoadsBackIntoAStack() {
        assertSame(one, new ItemTemplate(item, data).toStack(world(one)));
    }

    // an item from a removed mod gives the plain item, not nothing
    @Test
    void unloadableDataGivesThePlainItem() {
        var empty = fake(ItemStack.class, "empty", Map.of("isEmpty", args -> true));
        assertSame(defaultStack, new ItemTemplate(item, data).toStack(world(empty)));
        assertSame(defaultStack, new ItemTemplate(item, data).toStack(world(null)));
    }

    @Test
    void plainTemplateIsTheDefaultStack() {
        assertSame(defaultStack, ItemTemplate.of(item).toStack(world(one)));
        assertEquals(0, calls.stream().filter(call -> call.equals("world.loadItemStack")).count());
    }

    // newer data is never parsed and shows as the plain item
    @Test
    void dataFromANewerVersionIsUnsupported() {
        var template = new ItemTemplate(item, data);
        var world = world(one, CURRENT + 1);
        assertTrue(template.isFromNewerVersion(world));
        assertFalse(template.isSupported(world));
        assertNull(template.loadStack(world));
        assertNull(template.forBuild(world), "a build skips it");
        assertSame(defaultStack, template.toStack(world), "shown as the plain item");
        assertFalse(calls.contains("world.loadItemStack"));
    }

    // so the config writes it back untouched
    @Test
    void dataFromANewerVersionIsKept() {
        var template = new ItemTemplate(item, data);
        template.isSupported(world(one, CURRENT + 1));
        assertSame(data, template.data());
        assertFalse(calls.contains("world.saveItemStack"));
    }

    // loaded through the fixer and saved again
    @Test
    void dataFromAnOlderVersionIsUpgradedForBuilds() {
        var old = fake(RecordTag.class, "old", Map.of());
        var upgraded = fake(ItemStack.class, "upgraded", Map.of(
                "isEmpty", args -> false,
                "getItem", args -> item,
                "isSameItemSameData", args -> false,
                "withCount", args -> one));
        var template = new ItemTemplate(item, old);
        var world = world(upgraded, CURRENT - 100);
        assertFalse(template.isFromNewerVersion(world));
        assertTrue(template.isSupported(world));
        var built = template.forBuild(world);
        assertSame(data, built.data(), "saved again in this game's format");
        assertSame(old, template.data(), "the preset itself is untouched");
    }

    // no load and save again for every build
    @Test
    void dataFromThisVersionIsUsedAsItIs() {
        var template = new ItemTemplate(item, data);
        assertSame(template, template.forBuild(world(one)));
        assertFalse(calls.contains("world.saveItemStack"));
    }

    @Test
    void unreadableDataIsUnsupportedButNotNewer() {
        var empty = fake(ItemStack.class, "empty", Map.of("isEmpty", args -> true));
        var template = new ItemTemplate(item, data);
        var world = world(empty);
        assertFalse(template.isFromNewerVersion(world));
        assertFalse(template.isSupported(world));
        assertNull(template.forBuild(world));
    }

    @Test
    void plainTemplateIsAlwaysSupported() {
        var template = ItemTemplate.of(item);
        var world = world(one, CURRENT + 1);
        assertTrue(template.isSupported(world));
        assertFalse(template.isFromNewerVersion(world));
        assertSame(template, template.forBuild(world));
        assertFalse(calls.contains("world.canLoadItemStack"));
    }

}
