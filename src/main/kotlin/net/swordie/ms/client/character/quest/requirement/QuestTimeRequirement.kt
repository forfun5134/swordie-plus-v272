package net.swordie.ms.client.character.quest.requirement

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import net.swordie.ms.util.ResetClock
import java.io.IOException
import java.io.RandomAccessFile
import java.time.DayOfWeek

/**
 * Day-of-week / hour-of-day window from Quest.wz/Check.img/[id]/[0|1]/dayOfWeek and hourOfDay.
 * Uses the reset time zone (ResetClock; the client's clock runs in it too).
 */
class QuestTimeRequirement : QuestStartRequirement {

    private var days: MutableSet<DayOfWeek> = HashSet()
    private var hours: MutableSet<Int> = HashSet()

    fun getDays(): MutableSet<DayOfWeek> = days

    fun getHours(): MutableSet<Int> = hours

    fun addDay(day: DayOfWeek) {
        getDays().add(day)
    }

    fun addHour(hour: Int) {
        getHours().add(hour)
    }

    fun isEmpty(): Boolean = getDays().isEmpty() && getHours().isEmpty()

    override fun hasRequirements(chr: Char): Boolean {
        val now = ResetClock.now()
        if (!getDays().isEmpty() && !getDays().contains(now.dayOfWeek)) {
            return false
        }
        return getHours().isEmpty() || getHours().contains(now.hour)
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeByte(getDays().size)
        for (day in getDays()) {
            dos.writeByte(day.value)
        }
        dos.writeByte(getHours().size)
        for (hour in getHours()) {
            dos.writeByte(hour)
        }
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val qtr = QuestTimeRequirement()
        var size = dis.readByte().toInt()
        for (i in 0 until size) {
            qtr.addDay(DayOfWeek.of(dis.readByte().toInt()))
        }
        size = dis.readByte().toInt()
        for (i in 0 until size) {
            qtr.addHour(dis.readByte().toInt())
        }
        return qtr
    }

    companion object {
        /**
         * Converts the WZ day names (sun, mon, tue, wed, thu, fri, sat) to a [DayOfWeek].
         */
        @JvmStatic
        fun dayByWzName(name: String?): DayOfWeek? = when (name?.lowercase()) {
            "sun" -> DayOfWeek.SUNDAY
            "mon" -> DayOfWeek.MONDAY
            "tue" -> DayOfWeek.TUESDAY
            "wed" -> DayOfWeek.WEDNESDAY
            "thu" -> DayOfWeek.THURSDAY
            "fri" -> DayOfWeek.FRIDAY
            "sat" -> DayOfWeek.SATURDAY
            else -> null
        }
    }
}
