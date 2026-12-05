package dev.huskuraft.effortless.testing;

import java.lang.reflect.Proxy;
import java.util.Optional;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.core.Stat;
import dev.huskuraft.universal.api.core.StatType;
import dev.huskuraft.universal.api.core.StatTypes;
import dev.huskuraft.universal.api.core.fluid.Fluid;
import dev.huskuraft.universal.api.core.fluid.Fluids;
import dev.huskuraft.universal.api.platform.ContentFactory;
import dev.huskuraft.universal.api.platform.OperatingSystem;
import dev.huskuraft.universal.api.platform.PlatformReference;
import dev.huskuraft.universal.api.sound.Sound;
import dev.huskuraft.universal.api.sound.Sounds;
import dev.huskuraft.universal.api.tag.InputStreamTagReader;
import dev.huskuraft.universal.api.tag.OutputStreamTagWriter;
import dev.huskuraft.universal.api.text.Text;

/**
 * The effortless tests' {@link ContentFactory}: statistics only, which block placement records
 * ({@code StatTypes.ITEM_USED}). Its package carries no loader marker, so {@code PlatformLoader}
 * takes it as a vanilla implementation.
 */
@AutoService(ContentFactory.class)
public final class TestContentFactory implements ContentFactory {

    @Override
    @SuppressWarnings("unchecked")
    public <T extends PlatformReference> StatType<T> getStatType(StatTypes statTypes) {
        return (StatType<T>) Proxy.newProxyInstance(StatType.class.getClassLoader(), new Class<?>[]{StatType.class}, (proxy, method, args) -> switch (method.getName()) {
            case "get" -> Proxy.newProxyInstance(Stat.class.getClassLoader(), new Class<?>[]{Stat.class}, (stat, statMethod, statArgs) -> switch (statMethod.getName()) {
                case "toString" -> "Stat(" + statTypes + ")";
                case "hashCode" -> System.identityHashCode(stat);
                case "equals" -> stat == statArgs[0];
                default -> null;
            });
            case "toString" -> "StatType(" + statTypes + ")";
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            default -> null;
        });
    }

    @Override
    public Text newText() {
        throw unsupported();
    }

    @Override
    public Text newText(String text) {
        throw unsupported();
    }

    @Override
    public Text newTranslatableText(String text) {
        throw unsupported();
    }

    @Override
    public Text newTranslatableText(String text, Object... args) {
        throw unsupported();
    }

    @Override
    public ResourceLocation newResourceLocation(String namespace, String path) {
        throw unsupported();
    }

    @Override
    public Optional<Item> newOptionalItem(ResourceLocation location) {
        throw unsupported();
    }

    /** {@code ItemStack.empty()}: Storage remembers it for an item that ran out. */
    @Override
    public ItemStack newItemStack() {
        return (ItemStack) Proxy.newProxyInstance(ItemStack.class.getClassLoader(), new Class<?>[]{ItemStack.class}, (proxy, method, args) -> switch (method.getName()) {
            case "isEmpty" -> true;
            case "getCount" -> 0;
            case "equals" -> proxy == args[0];
            case "hashCode" -> System.identityHashCode(proxy);
            case "toString" -> "ItemStack.EMPTY";
            default -> throw unsupported();
        });
    }

    @Override
    public ItemStack newItemStack(Item item, int count) {
        throw unsupported();
    }

    @Override
    public InputStreamTagReader getInputStreamTagReader() {
        throw unsupported();
    }

    @Override
    public OutputStreamTagWriter getOutputStreamTagWriter() {
        throw unsupported();
    }

    @Override
    public OperatingSystem getOperatingSystem() {
        throw unsupported();
    }

    @Override
    public Sound getSound(Sounds sounds) {
        throw unsupported();
    }

    @Override
    public Fluid getFluid(Fluids fluids) {
        throw unsupported();
    }

    private static UnsupportedOperationException unsupported() {
        return new UnsupportedOperationException("not available in effortless unit tests");
    }

}
