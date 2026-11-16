package net.swordie.ms.connection.netty;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAccumulator;
import java.util.concurrent.atomic.LongAdder;

/** Running per-header numbers for received and sent packets: counts, handling time and handler failures. */
public final class PacketMetrics {

    public static final PacketMetrics INSTANCE = new PacketMetrics();

    private static final double NANOS_PER_MS = 1_000_000.0;
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;

    public record Failure(String type, String message, long time) {
    }

    private static final class Stat {
        final LongAdder count = new LongAdder();
        final LongAdder totalNanos = new LongAdder();
        final LongAccumulator maxNanos = new LongAccumulator(Math::max, 0);
        final LongAdder failures = new LongAdder();
        volatile Failure lastFailure;
    }

    private final Map<String, Stat> received = new ConcurrentHashMap<>();
    private final Map<String, Stat> sent = new ConcurrentHashMap<>();

    public void received(String header, long nanos) {
        Stat s = received.computeIfAbsent(header, k -> new Stat());
        s.count.increment();
        s.totalNanos.add(nanos);
        s.maxNanos.accumulate(nanos);
    }

    public void failed(String header, Throwable cause) {
        Stat s = received.computeIfAbsent(header, k -> new Stat());
        s.failures.increment();
        s.lastFailure = new Failure(cause.getClass().getName(), cause.getMessage(), System.currentTimeMillis());
    }

    public void sent(String header) {
        sent.computeIfAbsent(header, k -> new Stat()).count.increment();
    }

    public void reset() {
        received.clear();
        sent.clear();
    }

    /** Received headers, slowest total time first, at most {@code top} (0 = all). */
    public List<Map<String, Object>> receivedRows(int top) {
        List<Map.Entry<String, Stat>> rows = new ArrayList<>(received.entrySet());
        rows.sort(Comparator.comparingLong((Map.Entry<String, Stat> e) -> e.getValue().totalNanos.sum()).reversed());
        List<Map<String, Object>> out = new ArrayList<>();
        for (var e : rows) {
            if (top > 0 && out.size() >= top) {
                break;
            }
            Stat s = e.getValue();
            long count = s.count.sum();
            double totalMs = s.totalNanos.sum() / NANOS_PER_MS;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("header", e.getKey());
            row.put("count", count);
            row.put("totalMs", totalMs);
            row.put("avgMs", count == 0 ? 0.0 : totalMs / count);
            row.put("maxMs", s.maxNanos.get() / NANOS_PER_MS);
            row.put("failures", s.failures.sum());
            Failure f = s.lastFailure;
            if (f != null) {
                row.put("lastFailure", Map.of("type", f.type(), "message", String.valueOf(f.message()), "time", f.time()));
            }
            out.add(row);
        }
        return out;
    }

    /** Sent headers, most sent first, at most {@code top} (0 = all). */
    public List<Map<String, Object>> sentRows(int top) {
        List<Map.Entry<String, Stat>> rows = new ArrayList<>(sent.entrySet());
        rows.sort(Comparator.comparingLong((Map.Entry<String, Stat> e) -> e.getValue().count.sum()).reversed());
        List<Map<String, Object>> out = new ArrayList<>();
        for (var e : rows) {
            if (top > 0 && out.size() >= top) {
                break;
            }
            out.add(Map.of("header", e.getKey(), "count", e.getValue().count.sum()));
        }
        return out;
    }

    public String prometheus() {
        StringBuilder sb = new StringBuilder();
        sb.append("# TYPE packet_in_total counter\n# TYPE packet_in_seconds_total counter\n")
                .append("# TYPE packet_in_failures_total counter\n# TYPE packet_out_total counter\n");
        received.forEach((h, s) -> {
            sb.append("packet_in_total{header=\"").append(h).append("\"} ").append(s.count.sum()).append('\n');
            sb.append("packet_in_seconds_total{header=\"").append(h).append("\"} ")
                    .append(s.totalNanos.sum() / NANOS_PER_SECOND).append('\n');
            sb.append("packet_in_failures_total{header=\"").append(h).append("\"} ").append(s.failures.sum()).append('\n');
        });
        sent.forEach((h, s) -> sb.append("packet_out_total{header=\"").append(h).append("\"} ")
                .append(s.count.sum()).append('\n'));
        return sb.toString();
    }
}
