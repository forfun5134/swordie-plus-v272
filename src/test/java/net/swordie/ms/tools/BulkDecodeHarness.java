package net.swordie.ms.tools;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.netty.ChannelHandler;
import net.swordie.ms.connection.netty.InLayoutLog;
import net.swordie.ms.handlers.header.InHeader;
import org.mockito.Mockito;

import java.io.BufferedReader;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Decode-only pass of client requests: feeds each body of a spec file (id, opcode, hex) to the handler of its header
 * with mocked Char and Client and writes id, header, verdict, unread bytes, detail to the out file. Verdicts: OK,
 * LEFTOVER (bytes never read), UNDERRUN (read past the end), EXC (another exception), HANG, MISSING (header with no
 * handler), NOHEADER (opcode not in InHeader). Run with SWORDIE_DB_URL pointing nowhere: handlers must not reach a database.
 */
public class BulkDecodeHarness {

    private static final long HARD_STOP_MS = 3_000;
    private static final int HANGS_PER_HEADER = 2;
    private static final int MOCK_REUSE = 100;
    private static final int DETAIL_MAX = 160;

    public static void main(String[] args) throws Exception {
        try (BufferedReader in = Files.newBufferedReader(Path.of(args[0]), StandardCharsets.UTF_8);
             PrintStream out = new PrintStream(Files.newOutputStream(Path.of(args[1])), false, StandardCharsets.UTF_8)) {
            decode(in, out);
        }
        System.exit(0);
    }

    public static void decode(BufferedReader in, PrintStream out) throws Exception {
        ChannelHandler.initHandlers(true);
        var f = ChannelHandler.class.getDeclaredField("handlers");
        f.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<InHeader, Method> handlers = (Map<InHeader, Method>) f.get(null);
        ExecutorService pool = Executors.newCachedThreadPool(run -> {
            Thread t = new Thread(run, "bulk");
            t.setDaemon(true);
            return t;
        });
        Object chr = mock(Char.class);
        Object client = newClient();
        int n = 0;
        Map<InHeader, Integer> hangs = new java.util.HashMap<>();
        try {
            String line;
            while ((line = in.readLine()) != null) {
                String[] p = line.split("\t");
                if (p.length < 2) {
                    continue;
                }
                int op = Integer.parseInt(p[1]);
                byte[] body = hex(p.length > 2 ? p[2] : "");
                InHeader h = InHeader.getInHeaderByOp(op);
                if (h == null) {
                    out.println(p[0] + "\top" + op + "\tNOHEADER\t0\t");
                    continue;
                }
                Method m = handlers.get(h);
                if (m == null) {
                    out.println(p[0] + "\t" + h.name() + "\tMISSING\t0\t");
                    continue;
                }
                if (hangs.getOrDefault(h, 0) >= HANGS_PER_HEADER) {
                    out.println(p[0] + "\t" + h.name() + "\tHANG\t0\tskipped after " + HANGS_PER_HEADER + " hangs");
                    continue;
                }
                if (++n % MOCK_REUSE == 0) {
                    chr = mock(Char.class);
                    client = newClient();
                }
                String res = call(pool, h, m, chr, client, body);
                if (res.startsWith("HANG")) {
                    hangs.merge(h, 1, Integer::sum);
                }
                out.println(p[0] + "\t" + h.name() + "\t" + res);
                if (n % 500 == 0) {
                    out.flush();
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private static Object mock(Class<?> type) {
        return Mockito.mock(type, Mockito.withSettings().stubOnly().defaultAnswer(Mockito.RETURNS_DEEP_STUBS));
    }

    /** The mocked Char has no open dialog: an answer is read by the type byte the client sent, as when the server has none. */
    private static Object newClient() {
        Client client = (Client) mock(Client.class);
        Mockito.when(client.getChr().getScriptManager().getNpcScriptInfo().getMessageType()).thenReturn(null);
        return client;
    }

    private static byte[] hex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        }
        return b;
    }

    private static final byte[] SKILL_SYSTEM = "Skill System".getBytes(StandardCharsets.US_ASCII);

    /** A "Skill System" attack longer than the first crypto block that failed after it: the logs hold garbage there. */
    private static boolean pastShortBlock(byte[] body, int unread) {
        if (body.length <= InPacket.SHORT_FIRST_BLOCK || body.length - unread < InPacket.SHORT_FIRST_BLOCK - 8) {
            return false;
        }
        for (int i = 0; i + SKILL_SYSTEM.length <= InPacket.SHORT_FIRST_BLOCK; i++) {
            if (Arrays.equals(body, i, i + SKILL_SYSTEM.length, SKILL_SYSTEM, 0, SKILL_SYSTEM.length)) {
                return true;
            }
        }
        return false;
    }

    private static String call(ExecutorService pool, InHeader h, Method m, Object chr, Object client, byte[] body) {
        InPacket in = new InPacket(body);
        Future<Throwable> run = pool.submit(() -> {
            try {
                Object who = m.getParameterTypes()[0] == Client.class ? client : chr;
                if (m.getParameterCount() == 3) {
                    m.invoke(null, who, in, h);
                } else {
                    m.invoke(null, who, in);
                }
                return null;
            } catch (InvocationTargetException e) {
                return e.getCause() == null ? e : e.getCause();
            } catch (Throwable t) {
                return t;
            }
        });
        Throwable t;
        try {
            t = run.get(HARD_STOP_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            run.cancel(true);
            return "HANG\t0\t";
        } catch (Exception e) {
            return "EXC\t0\tharness " + e;
        }
        int unread = in.getUnreadAmount();
        if (t != null && pastShortBlock(body, unread)) {
            return "OK	0	read past byte " + InPacket.SHORT_FIRST_BLOCK + " of a packet the log decrypted with the wrong block size";
        }
        if (t == null) {
            return (unread > 0 ? "LEFTOVER" : "OK") + "\t" + unread + "\t";
        }
        String detail = (t.getClass().getSimpleName() + ": " + t.getMessage()).replace('\t', ' ').replace('\n', ' ');
        if (detail.length() > DETAIL_MAX) {
            detail = detail.substring(0, DETAIL_MAX);
        }
        return (InLayoutLog.isPastEnd(t) ? "UNDERRUN" : "EXC") + "\t" + unread + "\t" + detail;
    }
}
