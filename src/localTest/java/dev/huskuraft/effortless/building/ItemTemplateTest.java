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

    private World world(ItemStack loads) {
        return fake(World.class, "world", Map.of(
                "saveItemStack", args -> data,
                "loadItemStack", args -> loads));
    }

    /** A plain stack keeps no data, so any stack of the item will do; nothing is saved. */
    @Test
    void plainStackKeepsNoData() {
        var template = ItemTemplate.of(world(one), inventoryStack(true));
        assertSame(item, template.item());
        assertNull(template.data());
        assertFalse(template.hasData());
        assertFalse(calls.contains("world.saveItemStack"));
    }

    /** A stack with data (a filled box) keeps it, saved as one item, not as the whole stack. */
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

    /** Data that no longer loads (an item from a removed mod) gives the plain item, not nothing. */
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

}
