package dev.huskuraft.effortless.building.operation.block;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Builds fakes of API interfaces that log every answered call, in order, so a test can check what
 * the code under test did to the world and in which order. A call nobody answered fails loudly,
 * so a test notices when the code starts depending on more than it fakes.
 */
final class Recorder {

    record Call(String target, String method, Object[] args) {

        String name() {
            return target + "." + method;
        }
    }

    final List<Call> calls = new ArrayList<>();

    /** A fake of {@code type} labelled {@code label}; {@code answers} map method names to results. */
    @SuppressWarnings("unchecked")
    <T> T fake(Class<T> type, String label, Map<String, Function<Object[], Object>> answers) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            var arguments = args == null ? new Object[0] : args;
            if (answers.containsKey(method.getName())) {
                calls.add(new Call(label, method.getName(), arguments));
                return answers.get(method.getName()).apply(arguments);
            }
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> proxy == arguments[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> label;
                };
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, arguments);
            }
            throw new UnsupportedOperationException(label + "." + method.getName() + " is not faked");
        });
    }

    /** The calls named {@code target.method}, in order. */
    List<Call> named(String name) {
        return calls.stream().filter(call -> call.name().equals(name)).toList();
    }

    /** Position of the first {@code target.method} call, or -1. */
    int indexOf(String name) {
        for (var i = 0; i < calls.size(); i++) {
            if (calls.get(i).name().equals(name)) {
                return i;
            }
        }
        return -1;
    }

    static Function<Object[], Object> returns(Object value) {
        return args -> value;
    }

    @SuppressWarnings("unchecked")
    static Map<String, Function<Object[], Object>> answers(Object... pairs) {
        var map = new HashMap<String, Function<Object[], Object>>();
        for (var i = 0; i < pairs.length; i += 2) {
            var value = pairs[i + 1];
            map.put((String) pairs[i], value instanceof Function<?, ?> function ? (Function<Object[], Object>) function : returns(value));
        }
        return map;
    }

}
