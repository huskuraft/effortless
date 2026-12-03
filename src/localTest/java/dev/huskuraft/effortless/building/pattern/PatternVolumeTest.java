package dev.huskuraft.effortless.building.pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.List;

import org.junit.jupiter.api.Test;

class PatternVolumeTest {

    /** A transformer that copies the structure {@code count} times, valid or not. */
    private static Transformer transformer(float count, boolean valid) {
        return (Transformer) Proxy.newProxyInstance(Transformer.class.getClassLoader(), new Class<?>[]{Transformer.class}, (proxy, method, args) -> switch (method.getName()) {
            case "volumeMultiplier" -> count;
            case "isValid" -> valid;
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            case "toString" -> "Transformer(" + count + ")";
            default -> throw new UnsupportedOperationException(method.getName());
        });
    }

    @Test
    void enabledPatternMultipliesItsTransformers() {
        assertEquals(24f, new Pattern(true, List.of(transformer(4, true), transformer(6, true))).volumeMultiplier());
    }

    /** #227: a disabled pattern builds nothing extra, so it must not count toward the block limit. */
    @Test
    void disabledPatternCountsOnce() {
        assertEquals(1f, new Pattern(false, List.of(transformer(4, true), transformer(6, true))).volumeMultiplier());
    }

    /** The build skips invalid transformers, so the count skips them too. */
    @Test
    void invalidTransformersAreNotCounted() {
        assertEquals(4f, new Pattern(true, List.of(transformer(4, true), transformer(6, false))).volumeMultiplier());
    }

}
