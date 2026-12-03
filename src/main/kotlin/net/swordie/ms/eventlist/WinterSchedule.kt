package net.swordie.ms.eventlist

import net.swordie.ms.constants.FeatureDates
import net.swordie.ms.constants.FeatureValues
import net.swordie.ms.constants.ServerFeatures.Feature
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * A world's Winter Countdown dates (its settings, in the server's time zone) and the phases they make. Each part ends
 * at a midnight, exclusive: the countdown runs from the start to the D-day, Winter Gifts 1 to 14 are one a day from
 * the D-day, the Special Mission runs until four days before the D-day and its rewards are claimed until the D-day.
 *
 * Kept as a plain class with `start()`/`dday()`/`end()` accessors and `equals`/`hashCode`/`toString` overrides rather
 * than a Kotlin `data class`: the Java call sites and tests use the record's accessor names, and [CLIENT] is compared
 * with `equals`.
 */
class WinterSchedule(start: LocalDate, dday: LocalDate, end: LocalDate) {

    private val startDate: LocalDate = start
    private val ddayDate: LocalDate = dday
    private val endDate: LocalDate = end

    fun start(): LocalDate = startDate

    fun dday(): LocalDate = ddayDate

    fun end(): LocalDate = endDate

    override fun equals(other: Any?): Boolean =
        other is WinterSchedule && other.startDate == startDate && other.ddayDate == ddayDate && other.endDate == endDate

    override fun hashCode(): Int = (startDate.hashCode() * 31 + ddayDate.hashCode()) * 31 + endDate.hashCode()

    override fun toString(): String = "WinterSchedule[start=$startDate, dday=$ddayDate, end=$endDate]"

    fun startsAt(): LocalDateTime = startDate.atStartOfDay()

    fun endsBefore(): LocalDateTime = endDate.plusDays(1).atStartOfDay()

    /** the first moment the Special Mission no longer counts kills or offers Fill */
    fun missionEndsBefore(): LocalDateTime = ddayDate.minusDays(MISSION_ENDS_DAYS_BEFORE_DDAY.toLong()).atStartOfDay()

    fun specialGiftsFrom(): LocalDateTime = ddayDate.minusDays(SPECIAL_GIFT_DAYS_BEFORE_DDAY.toLong()).atStartOfDay()

    /** check-ins, Countdown Gifts and the mission's rewards end here */
    fun countdownEndsBefore(): LocalDateTime = ddayDate.atStartOfDay()

    fun winterGiftsFrom(): LocalDateTime = ddayDate.atStartOfDay()

    fun lastCountdownDay(): LocalDate = ddayDate.minusDays(1)

    fun lastMissionDay(): LocalDate =
        ddayDate.minusDays((MISSION_ENDS_DAYS_BEFORE_DDAY + 1).toLong())

    fun inside(now: LocalDateTime): Boolean = !now.isBefore(startsAt()) && now.isBefore(endsBefore())

    fun missionOpen(now: LocalDateTime): Boolean = now.isBefore(missionEndsBefore())

    fun countdownOpen(now: LocalDateTime): Boolean = now.isBefore(countdownEndsBefore())

    fun phase(now: LocalDateTime): Phase {
        if (now.isBefore(startsAt())) {
            return Phase.BEFORE
        }
        if (!now.isBefore(endsBefore())) {
            return Phase.ENDED
        }
        return if (countdownOpen(now)) Phase.COUNTDOWN else Phase.WINTER_GIFTS
    }

    /** @return the calendar's Winter Gift for that day (1-14) */
    fun giftDay(today: LocalDate): Int {
        val n = ChronoUnit.DAYS.between(ddayDate, today) + 1
        return maxOf(1L, minOf(WINTER_DAYS.toLong(), n)).toInt()
    }

    /** @return the days left until the D-day, 0 from then on */
    fun daysToDday(today: LocalDate): Long = maxOf(0L, ChronoUnit.DAYS.between(today, ddayDate))

    /** @return whether the world's dates aren't the ones the client's window shows and checks itself */
    fun differsFromClient(): Boolean = this != CLIENT

    /** @return the stamp an account's row carries for this run of the event: its start and D-day */
    fun stamp(): Long = number(startDate) * 100_000_000L + number(ddayDate)

    enum class Phase { BEFORE, COUNTDOWN, WINTER_GIFTS, ENDED }

    companion object {
        const val WINTER_DAYS: Int = FeatureDates.WINTER_GIFT_DAYS

        const val MISSION_ENDS_DAYS_BEFORE_DDAY: Int = 4
        const val SPECIAL_GIFT_DAYS_BEFORE_DDAY: Int = 4

        @JvmField
        val WIRE: DateTimeFormatter = DateTimeFormatter.BASIC_ISO_DATE

        @JvmField
        val CLIENT: WinterSchedule = WinterSchedule(
            FeatureDates.date(FeatureDates.WINTER_CLIENT_START),
            FeatureDates.date(FeatureDates.WINTER_CLIENT_DDAY),
            FeatureDates.date(FeatureDates.WINTER_CLIENT_END),
        )

        @JvmStatic
        fun number(date: LocalDate): Int = date.format(WIRE).toInt()

        /** @return the world's schedule, or null when its dates break the rule (an edit in the database) */
        @JvmStatic
        fun of(values: FeatureValues): WinterSchedule? = if (FeatureDates.winterRefusal(values) != null) {
            null
        } else {
            WinterSchedule(
                FeatureDates.date(values.getInt(Feature.WINTER_START)),
                FeatureDates.date(values.getInt(Feature.WINTER_DDAY)),
                FeatureDates.date(values.getInt(Feature.WINTER_END)),
            )
        }
    }
}
