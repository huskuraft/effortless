package dev.huskuraft.effortless.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;

import org.junit.jupiter.api.Test;

import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.ItemStack;

/**
 * A build copies the data of the stack {@link Storage#search} finds into the placed block (#210),
 * then takes the item with {@link Storage#consume(Item, int)}. Both must mean the same stack, or a
 * survival build could copy one shulker box's contents and use up another: a duplication.
 */
class StorageTest {

    private static final Item SHULKER_BOX = (Item) Proxy.newProxyInstance(Item.class.getClassLoader(), new Class<?>[]{Item.class}, (proxy, method, args) -> switch (method.getName()) {
        case "equals" -> proxy == args[0];
        case "hashCode" -> System.identityHashCode(proxy);
        case "toString" -> "shulker_box";
        default -> throw new UnsupportedOperationException(method.getName());
    });

    /** An inventory stack with its own count, standing for one item that carries its own data. */
    private static ItemStack stack(String name, Item item, int count) {
        var state = new int[]{count};
        return (ItemStack) Proxy.newProxyInstance(ItemStack.class.getClassLoader(), new Class<?>[]{ItemStack.class}, (proxy, method, args) -> switch (method.getName()) {
            case "getItem" -> item;
            case "getCount" -> state[0];
            case "setCount" -> {
                state[0] = (int) args[0];
                yield null;
            }
            case "isEmpty" -> state[0] <= 0;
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
    }

    @Test
    void theStackWhoseDataIsPlacedIsTheOneUsedUp() {
        var full = stack("full", SHULKER_BOX, 1);
        var other = stack("other", SHULKER_BOX, 1);
        var storage = Storage.create(List.of(full, other), false);

        assertSame(full, storage.search(SHULKER_BOX).orElseThrow(), "the build copies this one's data");
        assertEquals(1, storage.consume(SHULKER_BOX, 1));
        assertEquals(0, full.getCount(), "and this one is used up");
        assertEquals(1, other.getCount(), "the other box is untouched");
    }

    /** The next block of the same build takes the next box, with its own data. */
    @Test
    void theNextBlockTakesTheNextStack() {
        var first = stack("first", SHULKER_BOX, 1);
        var second = stack("second", SHULKER_BOX, 1);
        var storage = Storage.create(List.of(first, second), false);

        storage.search(SHULKER_BOX);
        storage.consume(SHULKER_BOX, 1);
        assertSame(second, storage.search(SHULKER_BOX).orElseThrow());
        storage.consume(SHULKER_BOX, 1);
        assertTrue(storage.search(SHULKER_BOX).isEmpty(), "nothing left to place, so no copy without an item");
    }

}
