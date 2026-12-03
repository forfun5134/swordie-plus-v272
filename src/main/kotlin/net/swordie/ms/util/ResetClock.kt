package net.swordie.ms.util

import net.swordie.ms.constants.ServerFeatures
import org.apache.logging.log4j.LogManager
import java.io.Reader
import java.io.Writer
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Properties

/**
 * The server's day. Every daily, weekly and monthly reset and every day or week key turns at midnight in one time
 * zone: the `reset_time_zone` setting (read at start). The client's clock runs in the same zone ([FileTime]), so the
 * day the client shows turns with the server's resets.
 *
 * When the zone changes, the day never goes back and never repeats. Times before the change keep the old zone's date;
 * from the change until the first midnight in the new zone at which the new zone's date has caught up, the day is the
 * later of the two dates. Moving west (to a later midnight) the current day runs on until midnight in the new zone;
 * moving east the next day starts at the restart. The change is remembered in `control/reset-clock.txt`.
 *
 * Loading the class does no work: the state is in the companion's field initialisers, which cannot throw.
 *
 * The members are `@JvmStatic` and the two zone constants are `@JvmField`s: the server and ~140 tests call
 * `ResetClock.today()`, `ResetClock.DEFAULT_ZONE` and `ResetClock.useForTest(...)` as plain statics.
 */
class ResetClock private constructor() {

    companion object {
        @JvmField
        val DEFAULT_ZONE_ID: String = "America/Los_Angeles"

        @JvmField
        val DEFAULT_ZONE: ZoneId = ZoneId.of(DEFAULT_ZONE_ID)

        private val log = LogManager.getLogger()

        /** zone in effect; previous zone and change time while a change is remembered (previous null otherwise) */
        private data class State(val zone: ZoneId, val previous: ZoneId?, val changedAt: Long, val transitionEnd: Long)

        @Volatile
        private var state = State(DEFAULT_ZONE, null, 0, 0)

        /** the time source: the system clock, or a fixed one in tools/ResetSim and the tests */
        @Volatile
        private var clock: Clock = Clock.systemUTC()

        private val STATE_FILE: Path = Path.of("control", "reset-clock.txt")
        private val YYMMDD: DateTimeFormatter = DateTimeFormatter.ofPattern("yy/MM/dd")

        /** Offline simulation only (`net.swordie.ms.tools.ResetSim`) and the tests: a zone and a fake clock, no state file. */
        @JvmStatic
        fun useForTest(zone: ZoneId, fake: Clock) {
            state = State(zone, null, 0, 0)
            clock = fake
        }

        /** @return now in milliseconds by the reset clock's time source */
        @JvmStatic
        fun millis(): Long = clock.millis()

        // --- reading -----------------------------------------------------------------------------------------------

        /** @return the zone resets turn in (also the client's clock zone) */
        @JvmStatic
        fun zone(): ZoneId = state.zone

        /** @return now as wall time in the reset zone, for hours and weekdays of timed windows */
        @JvmStatic
        fun now(): ZonedDateTime = ZonedDateTime.now(clock.withZone(state.zone))

        /** @return the wall time of an instant in the reset zone */
        @JvmStatic
        fun wallTime(millis: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), state.zone)

        /** @return the current reset day */
        @JvmStatic
        fun today(): LocalDate = dayOf(clock.millis())

        /** @return today as `yy/MM/dd`, the form quest records keep their dates in */
        @JvmStatic
        fun todayYYMMDD(): String = today().format(YYMMDD)

        /** @return today in the given pattern */
        @JvmStatic
        fun today(pattern: String): String = today().format(DateTimeFormatter.ofPattern(pattern))

        /** @return the reset day an instant belongs to */
        @JvmStatic
        fun dayOf(millis: Long): LocalDate {
            val s = state
            val t = Instant.ofEpochMilli(millis)
            val d = LocalDate.ofInstant(t, s.zone)
            val previous = s.previous
            if (previous == null || millis >= s.transitionEnd) {
                return d
            }
            val p = LocalDate.ofInstant(t, previous)
            if (millis < s.changedAt) {
                return p
            }
            return if (p.isAfter(d)) p else d
        }

        /** @return the reset day of a FileTime (null for null) */
        @JvmStatic
        fun dayOf(ft: FileTime?): LocalDate? = if (ft == null) null else dayOf(ft.toMillis())

        @JvmStatic
        fun isToday(millis: Long): Boolean = dayOf(millis) == today()

        /** @return the first day of the current week, for weeks that start on the given weekday */
        @JvmStatic
        fun weekStart(first: DayOfWeek): LocalDate = weekStart(today(), first)

        @JvmStatic
        fun weekStart(day: LocalDate, first: DayOfWeek): LocalDate = day.with(TemporalAdjusters.previousOrSame(first))

        /** @return the instant a reset day begins (its reset) */
        @JvmStatic
        fun startOfDay(day: LocalDate): Long {
            val s = state
            val n = day.atStartOfDay(s.zone).toInstant().toEpochMilli()
            val previous = s.previous
            if (previous == null) {
                return n
            }
            // the day changes only at a midnight of either zone, at the change or at the end of the transition
            var best = Long.MAX_VALUE
            val candidates = longArrayOf(
                day.atStartOfDay(previous).toInstant().toEpochMilli(), n, s.changedAt, s.transitionEnd,
            )
            for (c in candidates) {
                if (c < best && !dayOf(c).isBefore(day)) {
                    best = c
                }
            }
            return if (best == Long.MAX_VALUE) n else best
        }

        /** @return the next daily reset after now */
        @JvmStatic
        fun nextDailyReset(): Long = startOfDay(today().plusDays(1))

        /** @return the next weekly reset after now, for weeks that start on the given weekday */
        @JvmStatic
        fun nextWeeklyReset(first: DayOfWeek): Long = startOfDay(today().with(TemporalAdjusters.next(first)))

        /** @return the next monthly reset after now (the 1st) */
        @JvmStatic
        fun nextMonthlyReset(): Long = startOfDay(today().withDayOfMonth(1).plusMonths(1))

        /**
         * @return the next time the reset zone's UTC offset changes (daylight saving), or 0 if it never does. The
         * client's clock is the zone's wall time, so it has to be sent again at that moment.
         */
        @JvmStatic
        fun nextOffsetChange(): Long {
            val t = zone().rules.nextTransition(clock.instant())
            return t?.instant?.toEpochMilli() ?: 0
        }

        // --- loading -----------------------------------------------------------------------------------------------

        /**
         * Puts the configured zone in effect, once while the server starts (after `ServerFeatures.load()`). A zone that
         * differs from the one the last start used starts a transition (see the class comment). Never throws.
         */
        @JvmStatic
        @Synchronized
        fun init() {
            try {
                val zone = configuredZone()
                val now = System.currentTimeMillis()
                val p = readState()
                val stored = if (p == null) null else parseZone(p.getProperty("zone"))
                var previous: ZoneId? = null
                var changedAt = 0L
                var write = true
                if (stored != null && stored != zone) {
                    previous = stored
                    changedAt = now
                } else if (stored != null) {
                    previous = parseZone(p!!.getProperty("previous"))
                    changedAt = parseLong(p.getProperty("changedAt"))
                    if (previous == null || changedAt <= 0) {
                        previous = null
                        changedAt = 0
                    }
                    write = false
                }
                val end = if (previous == null) 0 else transitionEnd(previous, zone, changedAt)
                state = State(zone, previous, changedAt, end)
                if (write) {
                    writeState(state)
                }
                if (previous != null && now < end) {
                    log.info(
                        "[Resets] Daily resets at midnight ${zone.id} (changed from ${previous.id}" +
                            "; today stays ${today()} until ${wallTime(end)})."
                    )
                } else {
                    log.info("[Resets] Daily resets at midnight ${zone.id}; next at ${wallTime(nextDailyReset())}.")
                }
            } catch (e: Exception) {
                log.warn("[Resets] Could not set the reset time zone ($e); using ${state.zone.id}.")
            }
        }

        private fun parseLong(s: String?): Long {
            return try {
                if (s == null) 0L else s.trim().toLong()
            } catch (e: NumberFormatException) {
                0L
            }
        }

        /** @return the zone a setting text names, or null if it names none */
        @JvmStatic
        fun parseZone(text: String?): ZoneId? {
            if (text.isNullOrBlank()) {
                return null
            }
            val t = text.trim()
            try {
                return ZoneId.of(t)
            } catch (ignored: Exception) {
            }
            for (id in ZoneId.getAvailableZoneIds()) {
                if (id.equals(t, ignoreCase = true)) {
                    return ZoneId.of(id)
                }
            }
            return null
        }

        private fun configuredZone(): ZoneId {
            val v = ServerFeatures.get(ServerFeatures.Feature.RESET_TIME_ZONE)
            val z = if (v is String) parseZone(v) else null
            return z ?: DEFAULT_ZONE
        }

        /** First midnight in the new zone after the change at which the new zone's date is not behind the old one's. */
        private fun transitionEnd(previous: ZoneId, zone: ZoneId, changedAt: Long): Long {
            var d = LocalDate.ofInstant(Instant.ofEpochMilli(changedAt), zone).plusDays(1)
            for (i in 0 until 3) {
                val m = d.atStartOfDay(zone).toInstant().toEpochMilli()
                if (!d.isBefore(LocalDate.ofInstant(Instant.ofEpochMilli(m), previous))) {
                    return m
                }
                d = d.plusDays(1)
            }
            return d.atStartOfDay(zone).toInstant().toEpochMilli()
        }

        private fun readState(): Properties? {
            if (!Files.isRegularFile(STATE_FILE)) {
                return null
            }
            try {
                Files.newBufferedReader(STATE_FILE, StandardCharsets.UTF_8).use { r: Reader ->
                    val p = Properties()
                    p.load(r)
                    return p
                }
            } catch (e: Exception) {
                log.warn("[Resets] Could not read $STATE_FILE: ${e.message}")
                return null
            }
        }

        private fun writeState(s: State) {
            try {
                val p = Properties()
                p.setProperty("zone", s.zone.id)
                val previous = s.previous
                if (previous != null) {
                    p.setProperty("previous", previous.id)
                    p.setProperty("changedAt", s.changedAt.toString())
                }
                val dir = STATE_FILE.toAbsolutePath().parent
                Files.createDirectories(dir)
                val tmp = Files.createTempFile(dir, "reset-clock", ".tmp")
                Files.newBufferedWriter(tmp, StandardCharsets.UTF_8).use { w: Writer ->
                    p.store(w, "Reset time zone the last start used (written by the server)")
                }
                Files.move(tmp, STATE_FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (e: Exception) {
                log.warn("[Resets] Could not write $STATE_FILE: ${e.message}")
            }
        }
    }
}
