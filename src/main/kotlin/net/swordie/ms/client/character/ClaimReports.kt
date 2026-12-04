package net.swordie.ms.client.character

import net.swordie.ms.constants.GameConstants
import net.swordie.ms.util.ResetClock
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** How many player reports a character made today, kept in a server-only record as "date,count". */
object ClaimReports {

    const val PER_DAY: Int = 15

    @JvmStatic
    fun usedToday(chr: Char): Int {
        val rec = chr.getQuestManager().getHiddenRecord(GameConstants.CLAIM_REPORTS_QR)
        if (rec == null || rec.isEmpty()) {
            return 0
        }
        val v = rec.split(",")
        try {
            if (v.size == 2 && LocalDate.parse(v[0]) == ResetClock.today()) {
                return v[1].toInt()
            }
        } catch (e: DateTimeParseException) {
            return 0
        } catch (e: NumberFormatException) {
            return 0
        }
        return 0
    }

    @JvmStatic
    fun canReport(chr: Char): Boolean = usedToday(chr) < PER_DAY

    /** @return the reports made today, this one included */
    @JvmStatic
    fun add(chr: Char): Int {
        val used = usedToday(chr) + 1
        chr.getQuestManager().setHiddenRecord(GameConstants.CLAIM_REPORTS_QR, ResetClock.today().toString() + "," + used)
        return used
    }
}
