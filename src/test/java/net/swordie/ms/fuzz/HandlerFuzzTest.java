package net.swordie.ms.fuzz;

import com.sun.management.ThreadMXBean;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.netty.ChannelHandler;
import net.swordie.ms.handlers.header.InHeader;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.management.ManagementFactory;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.ConcurrentModificationException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.Assert.assertTrue;

/**
 * Feeds mutated client requests to the packet handlers of the most used headers: nothing may throw an Error, hang,
 * take long or allocate from a length or count the packet only claims. Seeds are the bodies of real requests with
 * their text replaced.
 */
public class HandlerFuzzTest {

    private static final int ITERATIONS = Integer.getInteger("fuzz.iterations", 120);
    private static final long SEED = Long.getLong("fuzz.seed", 271L);
    private static final int HEADERS = Integer.getInteger("fuzz.headers", 30);
    private static final long SLOW_MS = 1000;
    private static final long HARD_STOP_MS = 10_000;
    private static final long ALLOC_LIMIT = 64L << 20;
    private static final int EXTRA_MAX = 64;
    private static final int[] BIG_INTS = {Integer.MAX_VALUE, Integer.MIN_VALUE, -1, 0x00FFFFFF, 0x10000, 0xFFFF, 0x7FFF};
    private static final int MOCK_REUSE = 200;
    private static final int DESCRIBE_MAX = 200;

    private static final ThreadMXBean THREADS = (ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static final Map<String, Integer> OUTCOMES = new ConcurrentSkipListMap<>();
    private static Map<InHeader, Method> handlers;
    private static final Map<InHeader, byte[]> seeds = new LinkedHashMap<>();

    @BeforeClass
    @SuppressWarnings("unchecked")
    public static void load() throws Exception {
        ChannelHandler.initHandlers(true);
        var f = ChannelHandler.class.getDeclaredField("handlers");
        f.setAccessible(true);
        handlers = (Map<InHeader, Method>) f.get(null);
        try (var in = new BufferedReader(new InputStreamReader(
                HandlerFuzzTest.class.getResourceAsStream("/fuzz/seeds.tsv"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null && seeds.size() < HEADERS) {
                String[] p = line.split("\t");
                InHeader h = InHeader.valueOf(p[0]);
                if (handlers.containsKey(h)) {
                    seeds.put(h, hex(p.length > 1 ? p[1] : ""));
                }
            }
        }
    }

    private static byte[] hex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        }
        return b;
    }

    static byte[] mutate(byte[] seed, Random r) {
        byte[] b = seed.clone();
        switch (r.nextInt(8)) {
            case 0:
                return Arrays.copyOf(b, r.nextInt(b.length + 1));
            case 1:
                for (int n = 1 + r.nextInt(4); n > 0 && b.length > 0; n--) {
                    b[r.nextInt(b.length)] ^= (byte) (0x01 << r.nextInt(8));
                }
                return b;
            case 2:
                byte[] ext = Arrays.copyOf(b, b.length + 1 + r.nextInt(EXTRA_MAX));
                for (int i = b.length; i < ext.length; i++) {
                    ext[i] = (byte) r.nextInt();
                }
                return ext;
            case 3:
                for (int n = 1 + r.nextInt(3); n > 0 && b.length >= 4; n--) {
                    int at = r.nextInt(b.length - 3);
                    int v = BIG_INTS[r.nextInt(BIG_INTS.length)];
                    for (int i = 0; i < 4; i++) {
                        b[at + i] = (byte) (v >>> (8 * i));
                    }
                }
                return b;
            case 4:
                for (int n = 1 + r.nextInt(3); n > 0 && b.length >= 2; n--) {
                    int at = r.nextInt(b.length - 1);
                    b[at] = (byte) 0xFF;
                    b[at + 1] = (byte) (r.nextBoolean() ? 0xFF : 0x7F);
                }
                return b;
            case 5:
                Arrays.fill(b, (byte) 0xFF);
                return b;
            case 6:
                byte[] rnd = new byte[r.nextInt(2 * b.length + 8)];
                r.nextBytes(rnd);
                return rnd;
            default:
                return new byte[r.nextInt(3)];
        }
    }

    private static Object mock(Class<?> type) {
        return Mockito.mock(type, Mockito.withSettings().stubOnly().defaultAnswer(Mockito.RETURNS_DEEP_STUBS));
    }

    private static String describe(InHeader h, byte[] body) {
        StringBuilder sb = new StringBuilder(h.name()).append(" body=");
        for (int i = 0; i < Math.min(body.length, DESCRIBE_MAX); i++) {
            sb.append(String.format("%02x", body[i]));
        }
        return sb.append(body.length > DESCRIBE_MAX ? "..." : "").toString();
    }

    /** The expected outcomes of a bad packet: the decode layer's own refusals, or a null the mocks left. */
    private static boolean ordinary(Throwable t) {
        return t instanceof IndexOutOfBoundsException || t instanceof IllegalArgumentException
                || t instanceof NullPointerException || t instanceof ClassCastException
                || t instanceof IllegalStateException || t instanceof ArithmeticException
                || t instanceof UnsupportedOperationException || t instanceof NoSuchElementException
                || t instanceof ConcurrentModificationException;
    }

    /** What is wrong with one handler call, or null; a header's first call may load classes, so it isn't timed. */
    private static String call(ExecutorService pool, InHeader h, Method m, Object chr, Object client, byte[] body,
                               boolean warm) {
        long[] allocated = new long[1];
        long[] millis = new long[1];
        Future<Throwable> run = pool.submit(() -> {
            long id = Thread.currentThread().getId();
            long before = THREADS.getThreadAllocatedBytes(id);
            long t0 = System.nanoTime();
            Throwable out = null;
            try {
                InPacket in = new InPacket(body);
                Object who = m.getParameterTypes()[0] == Client.class ? client : chr;
                if (m.getParameterCount() == 3) {
                    m.invoke(null, who, in, h);
                } else {
                    m.invoke(null, who, in);
                }
            } catch (InvocationTargetException e) {
                out = e.getCause() == null ? e : e.getCause();
            } catch (Throwable t) {
                out = t;
            }
            allocated[0] = THREADS.getThreadAllocatedBytes(id) - before;
            millis[0] = (System.nanoTime() - t0) / 1_000_000;
            return out;
        });
        Throwable t;
        try {
            t = run.get(HARD_STOP_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            run.cancel(true);
            return "hung for " + HARD_STOP_MS + " ms";
        } catch (InterruptedException | ExecutionException e) {
            return "harness " + e;
        }
        if (warm && millis[0] >= SLOW_MS) {
            return "took " + millis[0] + " ms";
        }
        if (warm && allocated[0] > ALLOC_LIMIT) {
            return "allocated " + (allocated[0] >> 20) + " MB";
        }
        OUTCOMES.merge(h + " " + (t == null ? "ok" : t.getClass().getSimpleName()), 1, Integer::sum);
        if (t == null || ordinary(t)) {
            return null;
        }
        return t.getClass().getName() + ": " + t.getMessage();
    }

    @Test
    public void mutatedRequestsNeverCrashHangOrBalloon() {
        assertTrue("no seeded handlers found", !seeds.isEmpty());
        Random r = new Random(SEED);
        ExecutorService pool = Executors.newCachedThreadPool(run -> {
            Thread t = new Thread(run, "fuzz");
            t.setDaemon(true);
            return t;
        });
        List<String> failures = new ArrayList<>();
        Map<String, Integer> seen = new TreeMap<>();
        try {
            for (Map.Entry<InHeader, byte[]> e : seeds.entrySet()) {
                InHeader h = e.getKey();
                Method m = handlers.get(h);
                Object chr = null;
                Object client = null;
                for (int i = 0; i < ITERATIONS; i++) {
                    if (i % MOCK_REUSE == 0) {
                        chr = mock(Char.class);
                        client = mock(Client.class);
                    }
                    byte[] body = i == 0 ? e.getValue() : mutate(e.getValue(), r);
                    String problem = call(pool, h, m, chr, client, body, i > 0);
                    if (problem != null && seen.merge(h + " " + problem.replaceAll("\\d+", "N"), 1, Integer::sum) == 1) {
                        failures.add(problem + "  " + describe(h, body));
                    }
                }
            }
        } finally {
            pool.shutdownNow();
            System.out.println("FUZZ outcomes " + OUTCOMES);
        }
        assertTrue(failures.size() + " problems:\n" + String.join("\n", failures), failures.isEmpty());
    }
}
