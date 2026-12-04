package net.swordie.ms.client.character.challenger

import net.swordie.ms.ServerSettings
import net.swordie.ms.util.ResetClock
import org.apache.logging.log4j.LogManager
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

/** The Challenger World season: the event.challenger.* settings (UTC). */
@JvmRecord
data class ChallengerSeason(
    val number: Int,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val leapStart: LocalDateTime,
    val leapEnd: LocalDateTime,
    val maxCharacters: Int,
    val inventorySlots: Int,
) {

    fun isRunning(now: LocalDateTime): Boolean = !now.isBefore(start) && !now.isAfter(end)

    fun isLeapOpen(now: LocalDateTime): Boolean = !now.isBefore(leapStart) && !now.isAfter(leapEnd)

    companion object {
        private val log = LogManager.getLogger(ChallengerSeason::class.java)
        internal const val PREFIX = "event.challenger."

        /** @return the season the settings name, or null when one of them is missing or not a date */
        @JvmStatic
        fun current(): ChallengerSeason? = of { key ->
            // The Java called ServerSettings.getString(key, null); a blank default reads the same from a blank def.
            val value = ServerSettings.getString(key, "")
            if (value.isBlank()) null else value
        }

        internal fun of(settings: (String) -> String?): ChallengerSeason? {
            return try {
                ChallengerSeason(
                    need(settings, "season").toInt(),
                    date(settings, "start"),
                    date(settings, "end"),
                    date(settings, "leapStart"),
                    date(settings, "leapEnd"),
                    need(settings, "maxCharacters").toInt(),
                    need(settings, "inventorySlots").toInt()
                )
            } catch (e: IllegalArgumentException) {
                log.error("The Challenger World season settings ($PREFIX*) are missing or wrong: " + e.message)
                null
            } catch (e: DateTimeParseException) {
                log.error("The Challenger World season settings ($PREFIX*) are missing or wrong: " + e.message)
                null
            }
        }

        private fun need(settings: (String) -> String?, key: String): String {
            val value = settings(PREFIX + key)
            if (value == null || value.isBlank()) {
                throw IllegalArgumentException(PREFIX + key + " is not set")
            }
            return value.trim()
        }

        private fun date(settings: (String) -> String?, key: String): LocalDateTime =
            LocalDateTime.parse(need(settings, key))

        /** @return now in UTC, on the server's clock (ResetClock, which tests can pin) */
        @JvmStatic
        fun nowUtc(): LocalDateTime = LocalDateTime.ofInstant(ResetClock.now().toInstant(), ZoneOffset.UTC)
    }
}
