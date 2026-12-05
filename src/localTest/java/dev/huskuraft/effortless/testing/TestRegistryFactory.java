package dev.huskuraft.effortless.testing;

import java.lang.reflect.Proxy;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.core.Registry;
import dev.huskuraft.universal.api.platform.PlatformReference;
import dev.huskuraft.universal.api.platform.RegistryFactory;

/**
 * The tests' {@link RegistryFactory}. {@code Item} and {@code BlockState} look their registry up in
 * a static field, so a fake of either needs one to exist; the tests never use it.
 */
@AutoService(RegistryFactory.class)
public final class TestRegistryFactory implements RegistryFactory {

    @Override
    @SuppressWarnings("unchecked")
    public <T extends PlatformReference> Registry<T> getRegistry(Class<T> clazz) {
        return (Registry<T>) Proxy.newProxyInstance(Registry.class.getClassLoader(), new Class<?>[]{Registry.class}, (proxy, method, args) -> switch (method.getName()) {
            case "toString" -> "Registry(" + clazz.getSimpleName() + ")";
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            default -> throw new UnsupportedOperationException("registries are not available in unit tests");
        });
    }

}
