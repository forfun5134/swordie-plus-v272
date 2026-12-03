package net.swordie.ms.client.dailies

import net.swordie.ms.connection.db.TrackedObject
import net.swordie.ms.enums.DailyEntry
import net.swordie.ms.util.FileTime
import net.swordie.ms.util.ResetClock
import java.time.LocalDate
import java.util.Objects
import java.util.concurrent.TimeUnit

/** When a daily/weekly content last reset for a character: the day its period started. */
class ContentReset : TrackedObject {

    private var id: Long = 0

    var dailyEntry: DailyEntry? = null

    var startDate: FileTime? = null

    constructor()

    constructor(dailyEntry: DailyEntry) {
        this.dailyEntry = dailyEntry
        periodDay = periodStart(ResetClock.today(), dailyEntry.getDaysPerReset())
    }

    /** @return the first day of the period this reset was made for (saved 10 minutes before that day's reset) */
    var periodDay: LocalDate
        get() = ResetClock.dayOf(startDate!!.toMillis() + TimeUnit.HOURS.toMillis(1))
        set(day) {
            startDate = FileTime.fromEpochMillis(ResetClock.startOfDay(day) - TimeUnit.MINUTES.toMillis(10))
        }

    override fun getId(): Long = id

    override fun setId(id: Long) {
        this.id = id
    }

    override fun getTransactionalHash(): Int = Objects.hash(dailyEntry, startDate)

    companion object {
        /** Periods count from Friday 2022-04-22 (with the SSB rotation), so weekly ones turn on Fridays. */
        private val ANCHOR: LocalDate = LocalDate.of(2022, 4, 22)

        /** @return the first day of the period of [days] days that holds [day] */
        @JvmStatic
        fun periodStart(day: LocalDate, days: Int): LocalDate =
            day.minusDays(Math.floorMod(day.toEpochDay() - ANCHOR.toEpochDay(), Math.max(1, days)).toLong())
    }
}
