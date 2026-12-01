package net.swordie.ms.connection.netty;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.handlers.header.OutHeader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.AccessDeniedException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The field widths of the packets the server sends, for checking them against what the client reads: one token per
 * encode call (1, 2, 4, 8, d double, S string, c compact int, A{n}; bytes). On only while debug/out-shapes.on exists
 * at start. logs/out-shapes.tsv (opcode, name, count, shape) is rewritten every two minutes, at most
 * {@link #MAX_SHAPES} shapes per opcode.
 */
public final class OutShapeLog {

    private static final Logger log = LogManager.getLogger(OutShapeLog.class);
    public static final boolean ON = Files.isRegularFile(Path.of(ServerConstants.DIR, "debug", "out-shapes.on"));
    private static final Path FILE = Path.of(ServerConstants.DIR, "logs", "out-shapes.tsv");
    private static final int MAX_SHAPES = 12;
    private static final int MAX_SHAPE_LENGTH = 200_000;
    private static final long DUMP_MS = 120_000;
    private static final long REPLACE_RETRY_MS = 250;
    private static final int REPLACE_TRIES = 5;
    private static final int UNMAPPED = Short.toUnsignedInt(ServerConstants.UNVERIFIED_OP);
    private static final Map<Key, Map<String, AtomicLong>> shapes = new ConcurrentHashMap<>();
    private static final Map<Key, AtomicLong> overflow = new ConcurrentHashMap<>();
    private static volatile boolean started;

    /** Headers with no v272 opcode all go out as 65535: those are kept apart by the header's name. */
    record Key(int op, String name) implements Comparable<Key> {
        @Override
        public int compareTo(Key o) {
            int c = Integer.compare(op, o.op);
            return c != 0 ? c : String.valueOf(name).compareTo(String.valueOf(o.name));
        }
    }

    private OutShapeLog() {
    }

    public static void record(Packet packet) {
        if (!ON || !(packet instanceof OutPacket out)) {
            return;
        }
        String shape = out.takeShape();
        if (shape == null) {
            return;
        }
        if (shape.length() > MAX_SHAPE_LENGTH) {
            shape = shape.substring(0, MAX_SHAPE_LENGTH) + "+";
        }
        int op = Short.toUnsignedInt((short) out.getHeader());
        Key key = new Key(op, op == UNMAPPED ? out.getHeaderName() : null);
        Map<String, AtomicLong> byShape = shapes.computeIfAbsent(key, k -> new ConcurrentHashMap<>());
        AtomicLong count = byShape.get(shape);
        if (count == null) {
            if (byShape.size() >= MAX_SHAPES) {
                overflow.computeIfAbsent(key, k -> new AtomicLong()).incrementAndGet();
                return;
            }
            count = byShape.computeIfAbsent(shape, k -> new AtomicLong());
        }
        count.incrementAndGet();
        startDumper();
    }

    private static void startDumper() {
        if (started) {
            return;
        }
        synchronized (OutShapeLog.class) {
            if (started) {
                return;
            }
            started = true;
            Thread t = new Thread(() -> {
                while (true) {
                    try {
                        Thread.sleep(DUMP_MS);
                        dump();
                    } catch (InterruptedException e) {
                        return;
                    } catch (RuntimeException e) {
                        log.debug("out-shapes dump failed", e);
                    }
                }
            }, "out-shapes");
            t.setDaemon(true);
            t.start();
        }
    }

    /** Windows refuses the move while a reader has the file open: try again a few times before giving up this dump. */
    private static void replace(Path tmp) throws IOException {
        for (int i = 0; ; i++) {
            try {
                Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                return;
            } catch (AccessDeniedException e) {
                if (i >= REPLACE_TRIES - 1) {
                    throw e;
                }
                try {
                    Thread.sleep(REPLACE_RETRY_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }

    static void dump() {
        Path tmp = FILE.resolveSibling("out-shapes.tsv.tmp");
        try {
            Files.createDirectories(FILE.getParent());
            try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(tmp, StandardCharsets.UTF_8))) {
                pw.println("opcode\tname\tcount\tshape");
                for (var e : new TreeMap<>(shapes).entrySet()) {
                    Key key = e.getKey();
                    String name = key.name();
                    if (name == null) {
                        OutHeader header = OutHeader.getOutHeaderByOp(key.op());
                        name = header == null ? "?" : header.name();
                    }
                    for (var s : e.getValue().entrySet()) {
                        pw.println(key.op() + "\t" + name + "\t" + s.getValue().get() + "\t" + s.getKey());
                    }
                    AtomicLong more = overflow.get(key);
                    if (more != null) {
                        pw.println(key.op() + "\t" + name + "\t" + more.get() + "\t(more shapes)");
                    }
                }
            }
            replace(tmp);
        } catch (IOException e) {
            log.debug("Could not write " + FILE, e);
        }
    }
}
