package net.swordie.ms.client.character

import net.swordie.ms.util.ResetClock

/**
 * [Monster Park] Daily Medal Challenge (15196): while it's in progress, each Monster Park clear counts toward that
 * day of the week's medal (15181 Monday ... 15187 Sunday). Their Quest.wz Check/1 reads record 15179: key "0"
 * (Sunday) to "6" (Saturday) for Monster Park clears, at least 30, or "ex0" to "ex6" for Monster Park Extreme
 * clears, at least 3 ("Clear Monster Park 30 times or Monster Park Extreme 3 times on Monday").
 */
object MonsterParkMedals {

    const val CHALLENGE_QUEST: Int = 15196

    const val COUNT_RECORD: Int = 15179

    /** A clear at the final exit (counted, so rewarded); extreme for Monster Park Extreme. */
    @JvmStatic
    fun onClear(chr: Char?, extreme: Boolean) {
        if (chr == null || chr.getQuestManager() == null ||
            !chr.getQuestManager()!!.hasQuestInProgress(CHALLENGE_QUEST)
        ) {
            return
        }
        val day = ResetClock.today().getDayOfWeek().value % 7 // Sunday 0 ... Saturday 6
        val key = (if (extreme) "ex" else "") + day
        val sm = chr.getScriptManager()
        val count = try {
            sm.getQRValue(COUNT_RECORD, key).toInt()
        } catch (e: NumberFormatException) {
            0
        } catch (e: NullPointerException) {
            0
        }
        sm.setQRValue(COUNT_RECORD, key, (count + 1).toString())
    }
}
