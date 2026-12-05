package dev.huskuraft.effortless.building.interceptor;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Map;

final class Fakes {

    private Fakes() {
    }

    /**
     * An implementation of a (large) API interface that answers only the methods named in
     * {@code answers}, runs default methods as written, and fails loudly on anything else, so a test
     * notices when the code under test starts depending on more than it fakes.
     */
    @SuppressWarnings("unchecked")
    static <T> T of(Class<T> type, Map<String, Object> answers) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (answers.containsKey(method.getName())) {
                return answers.get(method.getName());
            }
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> type.getSimpleName() + "@fake";
                };
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            throw new UnsupportedOperationException(type.getSimpleName() + "." + method.getName() + " is not faked");
        });
    }

}
