package net.swordie.ms.client.character.quest.requirement

import net.swordie.ms.client.character.BossUiAccess
import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import org.apache.logging.log4j.LogManager
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Created on 3/2/2018.
 */
class QuestStartCompletionRequirement : QuestStartRequirement {

    private var questID: Int = 0
    private var questStatus: Byte = 0

    constructor()

    constructor(questID: Int, questStatus: Byte) {
        this.questID = questID
        this.questStatus = questStatus
    }

    fun getQuestID(): Int = questID

    fun getQuestStatus(): Byte = questStatus

    fun setQuestID(questID: Int) {
        this.questID = questID
    }

    fun setQuestStatus(questStatus: Byte) {
        this.questStatus = questStatus
    }

    /**
     * Checks the state of another quest, as required by Quest.wz/Check.img/[id]/[0|1]/quest/[n].
     * The WZ "state" value follows the client's quest states:
     * 0 = not started, 1 = in progress, 2 = completed.
     */
    override fun hasRequirements(chr: Char): Boolean {
        val qm = chr.getQuestManager()
        return when (getQuestStatus().toInt()) {
            // A boss window prerequisite the client was shown as completed (BossUiAccess) counts as completed
            // here too, so the server accepts the follow-up quests the client offers
            0 -> // Not started
                !qm.hasQuestInProgress(getQuestID()) && !qm.hasQuestCompleted(getQuestID()) &&
                    !BossUiAccess.isShownCompleted(chr, getQuestID())
            1 -> // In progress
                qm.hasQuestInProgress(getQuestID())
            2 -> // Completed
                qm.hasQuestCompleted(getQuestID()) || BossUiAccess.isShownCompleted(chr, getQuestID())
            else -> {
                log.debug(
                    String.format(
                        "Unknown quest state %d in requirement for quest %d.",
                        getQuestStatus(), getQuestID()
                    )
                )
                true
            }
        }
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getQuestID())
        dos.writeByte(getQuestStatus().toInt())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val qscr = QuestStartCompletionRequirement()
        qscr.setQuestID(dis.readInt())
        qscr.setQuestStatus(dis.readByte())
        return qscr
    }

    companion object {
        private val log = LogManager.getRootLogger()
    }
}
