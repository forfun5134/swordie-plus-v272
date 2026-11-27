package net.swordie.ms.connection.netty;

import net.swordie.ms.handlers.header.OutHeader;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

/** The last packets sent to one login, kept across its sessions so a client report that arrives on the next login can be read against them. */
public final class SendTrail {
    public static final int CAPACITY = 40;

    private static final int HEADER_BITS = 16;
    private static final long HEADER_MASK = (1L << HEADER_BITS) - 1;
    private static final int NEW_CONNECTION = -1;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault());

    private final long[] times = new long[CAPACITY];
    private final long[] fieldsAndHeaders = new long[CAPACITY];
    private final int[] lengths = new int[CAPACITY];
    private final AtomicInteger count = new AtomicInteger();
    private long lastMillis;
    private volatile boolean dropped;

    public void record(int header, int length, int fieldId, long millis) {
        int slot = Math.floorMod(count.getAndIncrement(), CAPACITY);
        times[slot] = millis;
        fieldsAndHeaders[slot] = ((long) fieldId << HEADER_BITS) | (header & HEADER_MASK);
        lengths[slot] = length;
        lastMillis = millis;
    }

    /** Marks where a new connection of the account starts, so the report shows which packets the old session ended on. */
    public void markConnection(long millis) {
        record(0, NEW_CONNECTION, 0, millis);
    }

    public long getLastMillis() {
        return lastMillis;
    }

    void drop() {
        dropped = true;
    }

    public boolean isDropped() {
        return dropped;
    }

    /** One line per packet, oldest first, with the time it went out and how long before {@code now}; empties the trail. */
    public synchronized String drain(long now) {
        int end = count.getAndSet(0);
        int start = Math.max(0, end - CAPACITY);
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < end; i++) {
            int slot = i % CAPACITY;
            long packed = fieldsAndHeaders[slot];
            long at = times[slot];
            sb.append("\n  ").append(CLOCK.format(Instant.ofEpochMilli(at))).append(" (-").append(now - at).append(" ms) ");
            if (lengths[slot] == NEW_CONNECTION) {
                sb.append("-- new connection --");
                continue;
            }
            int op = (int) (packed & HEADER_MASK);
            OutHeader header = OutHeader.getOutHeaderByOp(op);
            sb.append(header == null ? "?" : header.name()).append(String.format(" %d/0x%X", op, op))
                    .append(" len ").append(lengths[slot]).append(" field ").append(packed >> HEADER_BITS);
        }
        return sb.toString();
    }
}
