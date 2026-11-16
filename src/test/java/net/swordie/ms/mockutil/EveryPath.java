package net.swordie.ms.mockutil;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.util.FileTime;
import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Stand-ins for a pin test that tries every path: every call on them is written down, each yes/no and each String
 * they are asked for is taken from the path being tried (no / "" first, then yes / "s_" + the method), and explore runs
 * a request down every path its answers open, each line into one digest.
 */
public final class EveryPath implements Answer<Object> {

    /** What special answers to let the usual answer stand. */
    public static final Object USUAL = new Object();

    /** One run of the code under test on the stand-ins. */
    public interface Run {
        void run() throws Exception;
    }

    private final Map<Class<?>, Object> made = new HashMap<>();
    private final StringBuilder log = new StringBuilder();
    private final Function<InvocationOnMock, Object> special;
    private List<Boolean> plan = List.of();
    private int asked;

    /** @param special an answer for some calls (it may decide()), or USUAL */
    public EveryPath(Function<InvocationOnMock, Object> special) {
        this.special = special;
    }

    public boolean decide() {
        boolean yes = asked < plan.size() && plan.get(asked);
        asked++;
        return yes;
    }

    @Override
    public Object answer(InvocationOnMock invocation) {
        var method = invocation.getMethod();
        String name = method.getName();
        log.append(method.getDeclaringClass().getSimpleName()).append('.').append(name)
                .append(Arrays.stream(invocation.getArguments()).map(EveryPath::arg)
                        .collect(Collectors.joining(",", "(", ")"))).append(' ');
        Object answer = special.apply(invocation);
        if (answer != USUAL) {
            return answer;
        }
        Class<?> type = method.getReturnType();
        if (type == boolean.class || type == Boolean.class) {
            return decide();
        }
        if (type == String.class) {
            return decide() ? "s_" + name : "";
        }
        return valueOf(type);
    }

    /** Zero, an empty collection, or the one quiet stand-in of the type. */
    public Object valueOf(Class<?> type) {
        if (type == void.class) {
            return null;
        }
        if (type.isPrimitive()) {
            if (type == long.class) {
                return 0L;
            }
            if (type == double.class) {
                return 0D;
            }
            if (type == float.class) {
                return 0F;
            }
            if (type == short.class) {
                return (short) 0;
            }
            if (type == byte.class) {
                return (byte) 0;
            }
            if (type == char.class) {
                return (char) 0;
            }
            return 0;
        }
        if (type == Optional.class) {
            return Optional.empty();
        }
        if (List.class.isAssignableFrom(type) || type == Collection.class || type == Iterable.class) {
            return new ArrayList<>();
        }
        if (Set.class.isAssignableFrom(type)) {
            return new HashSet<>();
        }
        if (Map.class.isAssignableFrom(type)) {
            return new HashMap<>();
        }
        if (Stream.class.isAssignableFrom(type)) {
            return Stream.empty();
        }
        if (type.isArray() || type.isEnum() || Number.class.isAssignableFrom(type)) {
            return null;
        }
        if (!made.containsKey(type)) {
            Object m;
            try {
                m = Mockito.mock(type, Mockito.withSettings().stubOnly().defaultAnswer(this));
            } catch (RuntimeException e) {
                m = null;
            }
            made.put(type, m);
        }
        return made.get(type);
    }

    public static String arg(Object a) {
        if (a instanceof OutPacket p) {
            return Arrays.toString(p.getData());
        }
        if (a == null) {
            return "null";
        }
        if (a instanceof FileTime) {
            return "FileTime";
        }
        if (a instanceof Option o) {
            return "opt(n" + o.nOption + " r" + o.rOption + " t" + o.tOption + " w" + o.wOption + " x" + o.xOption + ")";
        }
        if (Mockito.mockingDetails(a).isMock()) {
            return "stand-in";
        }
        if (a instanceof Map<?, ?> m) {
            return new TreeMap<>(m.entrySet().stream().collect(Collectors.toMap(e -> String.valueOf(e.getKey()),
                    e -> arg(e.getValue())))).toString();
        }
        if (a.getClass().isArray()) {
            return a.getClass().getSimpleName();
        }
        String text = String.valueOf(a);
        return text.matches("(?s).*@[0-9a-f]+$") ? a.getClass().getSimpleName() : text;
    }

    /**
     * Runs the request down every path (at most maxPaths), each run after beforeEach, and puts "label plan result: calls"
     * into the digest (and the dump, when there is one). Returns the number of runs.
     */
    public int explore(String label, int maxPaths, Runnable beforeEach, Run run, MessageDigest digest,
                       StringBuilder dump) {
        List<List<Boolean>> todo = new ArrayList<>();
        todo.add(List.of());
        int tried = 0;
        while (!todo.isEmpty() && tried < maxPaths) {
            List<Boolean> path = todo.remove(todo.size() - 1);
            beforeEach.run();
            plan = path;
            asked = 0;
            log.setLength(0);
            String result = "ok";
            try {
                run.run();
            } catch (Exception e) {
                result = e.getClass().getSimpleName();
            }
            String line = label + " " + path + " " + result + ": " + log;
            digest.update(line.getBytes(StandardCharsets.UTF_8));
            if (dump != null) {
                dump.append(line).append('\n');
            }
            for (int i = asked - 1; i >= path.size(); i--) {
                List<Boolean> next = new ArrayList<>(path);
                while (next.size() < i) {
                    next.add(false);
                }
                next.add(true);
                todo.add(next);
            }
            tried++;
        }
        return tried;
    }
}
