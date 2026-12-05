package net.swordie.ms.client.character.quest

import net.swordie.ms.ServerConstants
import net.swordie.ms.client.character.home.HomeEpisodes
import net.swordie.ms.enums.QuestStatus
import net.swordie.ms.loaders.QuestData
import org.apache.logging.log4j.LogManager
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

/**
 * The quest record ids GMS v272 sends in a login's CharacterData (resources/data/gms-record-ids-272.tsv): the quest
 * ex records (F16) and the quests in progress (F9). A record this server keeps that GMS never sends stays on the
 * server and isn't put in the packet.
 */
object GmsRecordIds {

    private const val FILE = "gms-record-ids-272.tsv"

    private val EX = HashSet<Int>()
    private val QUEST = HashSet<Int>()

    /** Hyper Blink's World Inside the Hat: its mission quests (Quest.wz 102425-102449). */
    private const val HAT_MISSION_FIRST = 102425
    private const val HAT_MISSION_LAST = 102449

    init {
        try {
            for (line in Files.readAllLines(
                Path.of(ServerConstants.RESOURCES_DIR, "data", FILE),
                StandardCharsets.UTF_8
            )) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue
                }
                val c = line.split("\t")
                (if (c[0] == "ex") EX else QUEST).add(c[1].toInt())
            }
        } catch (e: IOException) {
            LogManager.getLogger(GmsRecordIds::class.java).error("Could not read " + FILE, e)
        }
    }

    /** @return whether a quest ex record of this id is one GMS sends (an empty file lets every record through) */
    @JvmStatic
    fun sendsAsQuestEx(id: Int): Boolean = EX.isEmpty() || EX.contains(id)

    /**
     * @return whether a login sends this record as quest-ex: the ids GMS sends, a quest in progress holding keys
     * a script set (setQuestEx, e.g. 65980's chk=1 or 36735's dir=end), and a record that shows a hidden quest NPC
     * (QuestNpcVisibility, e.g. Rondo's 36300 key 07). The client checks a hand-in's quest-ex condition (Check.img
     * infoex) and an NPC's Npc.wz condition against this list, so without it a relog loses the hand-in or hides the
     * NPC again. It is the value the live QUEST_RECORD_EX message already sent.
     */
    @JvmStatic
    fun sendsAtLogin(quest: Quest): Boolean {
        if (sendsAsQuestEx(quest.getQRKey())) {
            return true
        }
        val value = quest.exMessageValue()
        if (value.isNullOrEmpty()) {
            return false
        }
        return QuestNpcVisibility.isShowRecord(quest.getQRKey()) ||
            HomeEpisodes.isStepRecord(quest.getQRKey()) ||
            (quest.getStatus() == QuestStatus.Started && value.contains("="))
    }

    /** @return whether this id is a hidden record GMS carries in the quest ex list only, not among the quests in progress */
    @JvmStatic
    fun isQuestExOnly(id: Int): Boolean {
        if (EX.isEmpty() || !EX.contains(id) || QUEST.contains(id)) {
            return false
        }
        val qi = QuestData.getQuestInfoById(id)
        return qi == null || qi.isHiddenInQuestLog()
    }

    /** @return whether this started record belongs in quest-ex only rather than the quests-in-progress list */
    @JvmStatic
    fun isQuestExOnly(quest: Quest): Boolean =
        !quest.keepsExBesideRecord() && isQuestExOnly(quest.getQRKey())

    /**
     * @return whether a started quest goes among a login's quests in progress: all but the hidden quest-ex-only
     * records, and a self-start quest even when the sample logins only carried its extra data.
     */
    @JvmStatic
    fun sendsInProgressAtLogin(quest: Quest): Boolean {
        if (quest.getStatus() != QuestStatus.Started) {
            return false
        }
        if (!isQuestExOnly(quest)) {
            return true
        }
        val info = QuestData.getQuestInfoById(quest.getQRKey())
        if (info != null && !info.getStartScript().isNullOrEmpty() &&
            quest.getQRKey() >= HAT_MISSION_FIRST &&
            quest.getQRKey() <= HAT_MISSION_LAST
        ) {
            // the hat's missions are hidden from the quest log and the sample logins only had them done (quest ex),
            // but one in progress must reach the client as in progress, or after a relog the client offers it again
            // and the server answers "You're already on this quest" (102441)
            return true
        }
        return info != null && info.isSelfStart()
    }
}
