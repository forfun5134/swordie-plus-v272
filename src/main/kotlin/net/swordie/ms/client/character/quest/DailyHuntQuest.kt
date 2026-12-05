package net.swordie.ms.client.character.quest

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DataTable
import net.swordie.ms.loaders.QuestData
import net.swordie.ms.util.ResetClock
import java.util.function.Supplier

/** The hunt assignments shared by the Daily Planner and the individual quest NPCs (resources/data/daily-hunts.tsv). */
object DailyHuntQuest {

    private data class Hunt(
        val reducedTo100: IntArray,
        val reducedTo300: IntArray,
        val direct: Boolean,
        val startFirst: Boolean,
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Hunt) return false
            return reducedTo100.contentEquals(other.reducedTo100) &&
                reducedTo300.contentEquals(other.reducedTo300) &&
                direct == other.direct && startFirst == other.startFirst
        }

        override fun hashCode(): Int {
            var result = reducedTo100.contentHashCode()
            result = 31 * result + reducedTo300.contentHashCode()
            result = 31 * result + direct.hashCode()
            result = 31 * result + startFirst.hashCode()
            return result
        }
    }

    private const val REDUCED_KILLS = 100
    private const val HALF_KILLS = 300
    private const val FULL_KILLS = 500
    private const val MISSIONS = 3
    private const val DATE_KEY = "date"

    private val HUNTS: Supplier<Map<Int, Hunt>> = DataTable.cached("daily-hunts") { t ->
        val m = HashMap<Int, Hunt>()
        for (r in t.rows()) {
            m[r.i("quest")] = Hunt(r.ints("to100"), r.ints("to300"), r.b("direct"), r.b("startFirst"))
        }
        m
    }

    @JvmStatic
    fun hasAssignment(questId: Int): Boolean = HUNTS.get().containsKey(questId)

    @JvmStatic
    fun killCount(chr: Char, questId: Int): Int {
        val hunt = HUNTS.get()[questId] ?: return 0
        val qm = chr.getQuestManager()
        if (hunt.direct || hunt.reducedTo100.any { qm.hasQuestCompleted(it) }) {
            return REDUCED_KILLS
        }
        return if (hunt.reducedTo300.any { qm.hasQuestCompleted(it) }) HALF_KILLS else FULL_KILLS
    }

    /** @return the mission that started, or 0 if the player could not take the assignment. */
    @JvmStatic
    fun accept(chr: Char, questId: Int): Int {
        synchronized(chr) {
            val qm = chr.getQuestManager()
            val today = ResetClock.todayYYMMDD()
            val existing = qm.getQuestById(questId)
            val hunt = HUNTS.get()[questId]
            if (hunt == null || QuestData.getQuestInfoById(questId) == null ||
                (existing != null && today == existing.getProperty(DATE_KEY)) || !qm.canStartQuest(questId)
            ) {
                return 0
            }
            if (hunt.direct) {
                qm.addQuest(QuestData.createQuestFromId(questId))
                if (!qm.hasQuestInProgress(questId)) {
                    return 0
                }
                chr.getScriptManager().setQRValue(questId, DATE_KEY, today)
                return questId
            }

            val missionId = questId + when (killCount(chr, questId)) {
                REDUCED_KILLS -> 1
                HALF_KILLS -> 2
                else -> MISSIONS
            }
            for (mission in questId + 1..questId + MISSIONS) {
                if (qm.hasQuestInProgress(mission)) {
                    return 0
                }
            }
            if (QuestData.getQuestInfoById(missionId) == null || !qm.canStartQuestFromScript(missionId)) {
                return 0
            }
            if (hunt.startFirst) {
                qm.addQuest(QuestData.createQuestFromId(questId))
                if (!qm.isComplete(questId)) {
                    return 0
                }
            }
            if (!qm.completeQuest(questId)) {
                return 0
            }
            chr.getScriptManager().setQRValue(questId, DATE_KEY, today)
            qm.addQuest(QuestData.createQuestFromId(missionId))
            return if (qm.hasQuestInProgress(missionId)) missionId else 0
        }
    }
}
