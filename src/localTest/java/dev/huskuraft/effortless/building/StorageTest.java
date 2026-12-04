package dev.huskuraft.effortless.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.junit.jupiter.api.Test;

import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.ItemStack;

/**
 * A build copies the data of the stack the storage finds into the placed block (#210), then uses
 * up a stack. Both must mean the same stack, or a survival build could copy one shulker box's
 * contents and use up another: a duplication.
 */
class StorageTest {

    private static final Item SHULKER_BOX = item("shulker_box");

    /** Each fake stack's data; stacks with equal data strings carry the same data. */
    private static final Map<Object, String> DATA = new IdentityHashMap<>();
    private static final Map<Object, Item> ITEMS = new IdentityHashMap<>();

    private static Item item(String name) {
        return (Item) Proxy.newProxyInstance(Item.class.getClassLoader(), new Class<?>[]{Item.class}, (proxy, method, args) -> switch (method.getName()) {
            case "equals" -> proxy == args[0];
            case "hashCode" -> System.identityHashCode(proxy);
            case "toString" -> name;
            default -> throw new UnsupportedOperationException(method.getName());
        });
    }

    /** An inventory stack with its own count and data ("" for none). */
    private static ItemStack stack(String name, Item item, int count, String data) {
        var state = new int[]{count};
        var stack = (ItemStack) Proxy.newProxyInstance(ItemStack.class.getClassLoader(), new Class<?>[]{ItemStack.class}, (proxy, method, args) -> switch (method.getName()) {
            case "getItem" -> item;
            case "getCount" -> state[0];
            case "setCount" -> {
                state[0] = (int) args[0];
                yield null;
            }
            case "isEmpty" -> state[0] <= 0;
            case "isSameItemSameData" -> ITEMS.get(args[0]) == item && Objects.equals(DATA.get(args[0]), data);
            case "copy" -> stack(name + "'", item, state[0], data);
            case "equals" -> proxy == args[0];
            case "hashCode" -> System.identityHashCode(proxy);
            case "toString" -> name + "x" + state[0];
            default -> {
                if (method.isDefault()) {
                    yield InvocationHandler.invokeDefault(proxy, method, args);
                }
                throw new UnsupportedOperationException(method.getName());
            }
        });
        DATA.put(stack, data);
        ITEMS.put(stack, item);
        return stack;
    }

    @Test
    void theStackWhoseDataIsPlacedIsTheOneUsedUp() {
        var full = stack("full", SHULKER_BOX, 1, "");
        var other = stack("other", SHULKER_BOX, 1, "");
        var storage = Storage.create(List.of(full, other), false);

        assertSame(full, storage.search(SHULKER_BOX).orElseThrow(), "the build copies this one's data");
        assertEquals(1, storage.consume(SHULKER_BOX, 1));
        assertEquals(0, full.getCount(), "and this one is used up");
        assertEquals(1, other.getCount(), "the other box is untouched");
    }

    /** The next block of the same build takes the next box, with its own data. */
    @Test
    void theNextBlockTakesTheNextStack() {
        var first = stack("first", SHULKER_BOX, 1, "");
        var second = stack("second", SHULKER_BOX, 1, "");
        var storage = Storage.create(List.of(first, second), false);

        storage.search(SHULKER_BOX);
        storage.consume(SHULKER_BOX, 1);
        assertSame(second, storage.search(SHULKER_BOX).orElseThrow());
        storage.consume(SHULKER_BOX, 1);
        assertTrue(storage.search(SHULKER_BOX).isEmpty(), "nothing left to place, so no copy without an item");
    }

    // ---- by data: a box picked from the inventory --------------------------------------------

    /** The picked box is found among boxes of the same item with other or no contents. */
    @Test
    void searchTagFindsTheStackCarryingThatData() {
        var plain = stack("plain", SHULKER_BOX, 1, "");
        var diamonds = stack("diamonds", SHULKER_BOX, 1, "diamonds");
        var dirt = stack("dirt", SHULKER_BOX, 1, "dirt");
        var storage = Storage.create(List.of(plain, diamonds, dirt), false);

        assertSame(dirt, storage.searchTag(stack("picked", SHULKER_BOX, 1, "dirt")).orElseThrow());
        assertSame(plain, storage.searchTag(stack("picked", SHULKER_BOX, 1, "")).orElseThrow(), "a plain pick finds the plain box");
        assertTrue(storage.searchTag(stack("picked", SHULKER_BOX, 1, "gold")).isEmpty(), "no box carries it");
    }

    @Test
    void countByDataCountsOnlyMatchingStacks() {
        var storage = Storage.create(List.of(
                stack("a", SHULKER_BOX, 1, "diamonds"),
                stack("b", SHULKER_BOX, 1, ""),
                stack("c", SHULKER_BOX, 1, "diamonds")), false);
        assertEquals(2, storage.getCount(stack("picked", SHULKER_BOX, 1, "diamonds")));
        assertEquals(1, storage.getCount(stack("picked", SHULKER_BOX, 1, "")));
    }

    /** Using up by data takes the box searchTag found, never a box carrying something else. */
    @Test
    void consumeByDataTakesTheFoundStackOnly() {
        var plain = stack("plain", SHULKER_BOX, 1, "");
        var diamonds = stack("diamonds", SHULKER_BOX, 1, "diamonds");
        var storage = Storage.create(List.of(plain, diamonds), false);

        var found = storage.searchTag(stack("picked", SHULKER_BOX, 1, "diamonds")).orElseThrow();
        assertEquals(1, storage.consume(found, 1));
        assertEquals(0, diamonds.getCount());
        assertEquals(1, plain.getCount(), "the plain box stays");
        assertEquals(0, storage.consume(found, 1), "and is not taken in its place");
    }

    /** Creative takes from an unlimited copy: the picked stack is placed and nothing is used up. */
    @Test
    void creativeStorageGivesCopiesOfThePickedStack() {
        var diamonds = stack("diamonds", SHULKER_BOX, 1, "diamonds");
        var storage = Storage.create(List.of(diamonds), true);

        var found = storage.searchTag(stack("picked", SHULKER_BOX, 1, "diamonds")).orElseThrow();
        assertTrue(found != diamonds && found.isSameItemSameData(diamonds), "a copy carrying the same data");
        assertEquals(1, storage.consume(found, 1));
        assertEquals(1, diamonds.getCount(), "nothing used up");
    }

}
