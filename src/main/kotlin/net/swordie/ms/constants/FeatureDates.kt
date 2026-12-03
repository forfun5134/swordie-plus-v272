package net.swordie.ms.constants

import net.swordie.ms.constants.ServerFeatures.Feature
import java.time.DateTimeException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Settings that hold a date (a whole number yyyyMMdd), and the rule the Winter Countdown dates keep together. */
object FeatureDates {

    const val FIRST: Int = 20000101
    const val LAST: Int = 20991231

    /** The dates the client's Winter Countdown window has in its picture and its own conditions. */
    const val WINTER_CLIENT_START: Int = 20261007
    const val WINTER_CLIENT_DDAY: Int = 20261111
    const val WINTER_CLIENT_END: Int = 20261124

    /** Winter Gifts 1-14 fall on the days from the D-day. */
    const val WINTER_GIFT_DAYS: Int = 14

    /** The Special Mission ends five days before the D-day: the countdown needs at least a day of it. */
    const val WINTER_MIN_DAYS_TO_DDAY: Int = 6

    /** The three Winter Countdown dates, as the client names them. Used as a method reference by WorldFeatureStore. */
    @JvmField
    val WINTER_DATES: Set<Feature> = setOf(Feature.WINTER_START, Feature.WINTER_DDAY, Feature.WINTER_END)

    private val SHOWN: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.ROOT)

    /** Why a world's settings can't be saved, and the one setting it is about. */
    @JvmRecord
    data class Refusal(val feature: Feature, val message: String)

    /** @return the yyyyMMdd number as a date, or null when it isn't one */
    @JvmStatic
    fun date(yyyyMMdd: Int): LocalDate? {
        if (yyyyMMdd < FIRST || yyyyMMdd > LAST) {
            return null
        }
        return try {
            LocalDate.parse(yyyyMMdd.toString(), DateTimeFormatter.BASIC_ISO_DATE)
        } catch (e: DateTimeException) {
            null
        }
    }

    /** @return why these Winter Countdown dates can't be a world's, naming the setting, or null when they can */
    @JvmStatic
    fun winterRefusal(values: FeatureValues): Refusal? {
        for (f in arrayOf(Feature.WINTER_START, Feature.WINTER_DDAY, Feature.WINTER_END)) {
            if (date(values.getInt(f)) == null) {
                return Refusal(f, "${f.label} (${values.getInt(f)}) isn't a date. Nothing was saved.")
            }
        }
        val start = date(values.getInt(Feature.WINTER_START))!!
        val dday = date(values.getInt(Feature.WINTER_DDAY))!!
        val end = date(values.getInt(Feature.WINTER_END))!!
        if (dday.isBefore(start.plusDays(WINTER_MIN_DAYS_TO_DDAY.toLong()))) {
            return Refusal(
                Feature.WINTER_DDAY,
                String.format(
                    "%s (%s) must be at least %d days after %s (%s), " +
                        "so the Special Mission has a day before it ends. Nothing was saved.",
                    Feature.WINTER_DDAY.label, dday.format(SHOWN), WINTER_MIN_DAYS_TO_DDAY,
                    Feature.WINTER_START.label, start.format(SHOWN),
                ),
            )
        }
        if (end.isBefore(dday.plusDays((WINTER_GIFT_DAYS - 1).toLong()))) {
            return Refusal(
                Feature.WINTER_END,
                String.format(
                    "%s (%s) must be at least %d days after %s (%s), so " +
                        "the %d Winter Gift days fit. Nothing was saved.",
                    Feature.WINTER_END.label, end.format(SHOWN), WINTER_GIFT_DAYS - 1,
                    Feature.WINTER_DDAY.label, dday.format(SHOWN), WINTER_GIFT_DAYS,
                ),
            )
        }
        return null
    }
}
