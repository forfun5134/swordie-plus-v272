package net.swordie.ms.util

import com.sun.management.GarbageCollectionNotificationInfo
import net.swordie.ms.ServerConstants
import net.swordie.ms.handlers.executors.EventManager
import org.apache.logging.log4j.LogManager
import java.io.FileWriter
import java.io.IOException
import java.lang.management.GarbageCollectorMXBean
import java.lang.management.ManagementFactory
import java.lang.management.MemoryUsage
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.TreeSet
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.LongAdder

/**
 * Timing of server work, by kind:
 *
 *  - `packet`: each packet handler, by packet name;
 *  - `timer`: each server timer task (`Server#safely`);
 *  - `field`: a single map inside a timer task, when it alone was slow (`Channel#forEachSafely`);
 *  - `db`: each database statement, by its first words (never the values);
 *  - `gc`: each garbage collection pause, by collector; every thread stops for it, so a slow one shows as slow
 *    packets, maps and bot ticks all at once.
 *
 * Anything over its threshold is logged as `[Perf] slow ...` (at most once a minute per name). Every
 * [REPORT_MINUTES] minutes the busiest names of each kind go to the server log and `logs/perf.log`, then the counters
 * reset. Toggled by [ServerConstants.PERF_LOG].
 */
object PerfLog {

    private val log = LogManager.getLogger()

    @JvmField
    val REPORT_MINUTES: Int = 10

    private const val TOP = 8

    private val SLOW_MS: Map<String, Long> = mapOf(
        "packet" to 50L, "timer" to 250L, "field" to 100L, "db" to 300L, "gc" to 500L,
    )

    private class Stat {
        val count = LongAdder()
        val total = LongAdder()
        val max = AtomicLong()
    }

    private val stats = ConcurrentHashMap<String, ConcurrentHashMap<String, Stat>>()
    private val lastSlowWarning = ConcurrentHashMap<String, Long>()

    @Volatile
    private var started = false

    private var gcWatched = -1

    /** @return `System.nanoTime()` when on, 0 when off (cheap to call everywhere) */
    @JvmStatic
    fun start(): Long = if (ServerConstants.PERF_LOG) System.nanoTime() else 0

    /** Records one run of something that began at [start] (does nothing when that was 0). */
    @JvmStatic
    fun end(kind: String, name: String, start: Long) {
        end(kind, name, start, null)
    }

    /** As [end] with three arguments; [detail] is added to the slow warning only (e.g. a map id). */
    @JvmStatic
    fun end(kind: String, name: String, start: Long, detail: String?) {
        if (start == 0L) {
            return
        }
        record(kind, name, System.nanoTime() - start, detail)
    }

    private fun record(kind: String, name: String, nanos: Long, detail: String?) {
        try {
            if (!started) {
                startReports()
            }
            val s = stats.computeIfAbsent(kind) { ConcurrentHashMap<String, Stat>() }
                .computeIfAbsent(name) { Stat() }
            s.count.increment()
            s.total.add(nanos)
            s.max.accumulateAndGet(nanos) { a, b -> maxOf(a, b) }
            val ms = nanos / 1_000_000
            val slow = SLOW_MS.getOrDefault(kind, 200L)
            if (ms >= slow) {
                val key = "$kind:$name"
                val now = System.currentTimeMillis()
                val last = lastSlowWarning[key]
                if (last == null || now - last > 60_000) {
                    lastSlowWarning[key] = now
                    log.warn(
                        String.format(
                            "[Perf] slow %s %s: %d ms%s", kind, name, ms,
                            if (detail == null) "" else " ($detail)",
                        )
                    )
                }
            }
        } catch (ignored: Exception) {
            // timing must never break what it times
        }
    }

    /** A short, value-free label for a SQL statement: its first words. */
    @JvmStatic
    fun sqlLabel(sql: String?): String {
        if (sql == null) {
            return "?"
        }
        val s = sql.replace(Regex("\\s+"), " ").trim()
        return if (s.length > 60) s.substring(0, 60) else s
    }

    @Synchronized
    private fun startReports() {
        if (started) {
            return
        }
        started = true
        watchGcPauses()
        EventManager.addFixedRateEvent(
            Runnable { report() }, REPORT_MINUTES.toLong(), REPORT_MINUTES.toLong(), TimeUnit.MINUTES,
        )
    }

    /** @return how many collectors are watched (the concurrent ones never stop the threads, so they are left out) */
    @JvmStatic
    @Synchronized
    fun watchGcPauses(): Int {
        if (gcWatched >= 0) {
            return gcWatched
        }
        gcWatched = 0
        for (gc: GarbageCollectorMXBean in ManagementFactory.getGarbageCollectorMXBeans()) {
            val emitter = gc as? javax.management.NotificationEmitter
            if (emitter == null || gc.name.contains("Concurrent") || gc.name.contains("Cycles")) {
                continue
            }
            emitter.addNotificationListener({ n, _ ->
                if (GarbageCollectionNotificationInfo.GARBAGE_COLLECTION_NOTIFICATION != n.type) {
                    return@addNotificationListener
                }
                val info = GarbageCollectionNotificationInfo.from(n.userData as javax.management.openmbean.CompositeData)
                var used = 0L
                for (u: MemoryUsage in info.gcInfo.memoryUsageAfterGc.values) {
                    used += u.used
                }
                record(
                    "gc", info.gcName, info.gcInfo.duration * 1_000_000L,
                    String.format(
                        "%s, heap %,d of %,d MB after", info.gcCause, used shr 20,
                        Runtime.getRuntime().maxMemory() shr 20,
                    ),
                )
            }, null, null)
            gcWatched++
        }
        return gcWatched
    }

    /** How many runs of this kind were recorded since the last report. */
    @JvmStatic
    fun runs(kind: String): Long {
        val byName = stats[kind] ?: return 0
        return byName.values.sumOf { it.count.sum() }
    }

    private fun report() {
        try {
            val sb = StringBuilder()
            sb.append("===== ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .append(" - the last ").append(REPORT_MINUTES).append(" minutes =====\r\n")
            for (kind in TreeSet(stats.keys)) {
                val byName = stats.remove(kind) ?: continue
                if (byName.isEmpty()) {
                    continue
                }
                val list = ArrayList(byName.entries)
                list.sortByDescending { it.value.total.sum() }
                val all = list.sumOf { it.value.total.sum() }
                sb.append(String.format("%s: %,d ms in total%n", kind, all / 1_000_000))
                for (e in list.subList(0, minOf(TOP, list.size))) {
                    val s = e.value
                    val n = maxOf(1L, s.count.sum())
                    sb.append(
                        String.format(
                            "  %-40s %,8d ms  %,8d times  avg %6.2f ms  max %,6d ms%n", e.key,
                            s.total.sum() / 1_000_000, s.count.sum(), s.total.sum() / 1e6 / n, s.max.get() / 1_000_000,
                        )
                    )
                }
            }
            val text = sb.toString()
            log.info("[Perf] summary\r\n$text")
            try {
                FileWriter(ServerConstants.LOG_DIR + "/perf.log", true).use { w ->
                    w.write(text)
                    w.write("\r\n")
                }
            } catch (e: IOException) {
                log.warn("[Perf] could not write logs/perf.log: ${e.message}")
            }
        } catch (e: Exception) {
            log.error("[Perf] report failed", e)
        }
    }
}
