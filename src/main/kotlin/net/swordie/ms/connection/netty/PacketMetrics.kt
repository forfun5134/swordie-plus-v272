package net.swordie.ms.connection.netty

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.LongAccumulator
import java.util.concurrent.atomic.LongAdder

/**
 * Running per-header numbers for received and sent packets: counts, handling time and handler failures.
 *
 * The rows are what the web API serialises as JSON, so they stay `Map<String, Any>`s with the same keys.
 */
class PacketMetrics {

    /** A handler failure as the metrics route shows it. */
    data class Failure(val type: String, val message: String?, val time: Long)

    private class Stat {
        val count = LongAdder()
        val totalNanos = LongAdder()
        val maxNanos = LongAccumulator(Math::max, 0)
        val failures = LongAdder()

        @Volatile
        var lastFailure: Failure? = null
    }

    private val received: MutableMap<String, Stat> = ConcurrentHashMap()
    private val sent: MutableMap<String, Stat> = ConcurrentHashMap()

    fun received(header: String, nanos: Long) {
        val stat = received.computeIfAbsent(header) { Stat() }
        stat.count.increment()
        stat.totalNanos.add(nanos)
        stat.maxNanos.accumulate(nanos)
    }

    fun failed(header: String, cause: Throwable) {
        val stat = received.computeIfAbsent(header) { Stat() }
        stat.failures.increment()
        stat.lastFailure = Failure(cause.javaClass.name, cause.message, System.currentTimeMillis())
    }

    fun sent(header: String) {
        sent.computeIfAbsent(header) { Stat() }.count.increment()
    }

    fun reset() {
        received.clear()
        sent.clear()
    }

    /** Received headers, slowest total time first, at most [top] rows (0 = all). */
    fun receivedRows(top: Int): List<Map<String, Any>> {
        val rows = received.entries.sortedByDescending { it.value.totalNanos.sum() }
        val out = ArrayList<Map<String, Any>>()
        for ((header, stat) in rows) {
            if (top > 0 && out.size >= top) {
                break
            }
            val count = stat.count.sum()
            val totalMs = stat.totalNanos.sum() / NANOS_PER_MS
            val row = LinkedHashMap<String, Any>()
            row["header"] = header
            row["count"] = count
            row["totalMs"] = totalMs
            row["avgMs"] = if (count == 0L) 0.0 else totalMs / count
            row["maxMs"] = stat.maxNanos.get() / NANOS_PER_MS
            row["failures"] = stat.failures.sum()
            stat.lastFailure?.let { failure ->
                row["lastFailure"] = mapOf(
                    "type" to failure.type,
                    "message" to failure.message.toString(),
                    "time" to failure.time,
                )
            }
            out.add(row)
        }
        return out
    }

    /** Sent headers, most sent first, at most [top] rows (0 = all). */
    fun sentRows(top: Int): List<Map<String, Any>> {
        val rows = sent.entries.sortedByDescending { it.value.count.sum() }
        val out = ArrayList<Map<String, Any>>()
        for ((header, stat) in rows) {
            if (top > 0 && out.size >= top) {
                break
            }
            out.add(mapOf("header" to header, "count" to stat.count.sum()))
        }
        return out
    }

    /** The same numbers in the Prometheus text format. */
    fun prometheus(): String {
        val sb = StringBuilder()
        sb.append("# TYPE packet_in_total counter\n# TYPE packet_in_seconds_total counter\n")
            .append("# TYPE packet_in_failures_total counter\n# TYPE packet_out_total counter\n")
        received.forEach { (header, stat) ->
            sb.append("packet_in_total{header=\"").append(header).append("\"} ").append(stat.count.sum()).append('\n')
            sb.append("packet_in_seconds_total{header=\"").append(header).append("\"} ")
                .append(stat.totalNanos.sum() / NANOS_PER_SECOND).append('\n')
            sb.append("packet_in_failures_total{header=\"").append(header).append("\"} ")
                .append(stat.failures.sum()).append('\n')
        }
        sent.forEach { (header, stat) ->
            sb.append("packet_out_total{header=\"").append(header).append("\"} ").append(stat.count.sum()).append('\n')
        }
        return sb.toString()
    }

    companion object {
        @JvmField
        val INSTANCE: PacketMetrics = PacketMetrics()

        private const val NANOS_PER_MS = 1_000_000.0
        private const val NANOS_PER_SECOND = 1_000_000_000.0
    }
}
