package net.swordie.ms.client.character.quest.reward

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.quest.QuestManager
import net.swordie.ms.connection.packet.WvsContext
import net.swordie.ms.connection.packet.model.MessagePacket
import net.swordie.ms.enums.QuestStatus
import net.swordie.ms.loaders.DatSerializable
import net.swordie.ms.loaders.QuestData
import net.swordie.ms.util.FileTime
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Act.img "quest" list: starting or completing a quest changes other quests' states (e.g. starting 2101 completes
 * 2100). State 1 starts the other quest (if the Char doesn't have it), state 2 completes it without its rewards.
 */
class QuestStateReward : QuestReward {

    private var status: Int = 1
    private var questId: Int = 0
    private var state: Int = 0

    constructor()

    constructor(status: Int, questId: Int, state: Int) {
        this.status = status
        this.questId = questId
        this.state = state
    }

    override fun getStatus(): Int = status

    override fun giveReward(chr: Char) {
        val qm: QuestManager = chr.getQuestManager()
        val quest = qm.getQuestById(questId)
        if (state == 2) {
            if (quest == null) {
                // just the state: adding it the normal way would give its start rewards first
                val q = QuestData.createQuestFromId(questId)
                if (q == null) {
                    return
                }
                q.setStatus(QuestStatus.Completed)
                q.setCompletedTime(FileTime.currentTime())
                qm.addCustomQuest(q)
                chr.write(WvsContext.message(MessagePacket.questRecordMessage(q)))
            } else if (quest.getStatus() != QuestStatus.Completed) {
                qm.completeQuest(questId, false)
            }
        } else if (state == 1) {
            if (quest == null) {
                val q = QuestData.createQuestFromId(questId)
                if (q != null) {
                    qm.addQuest(q)
                }
            }
        }
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(status)
        dos.writeInt(questId)
        dos.writeInt(state)
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable =
        QuestStateReward(dis.readInt(), dis.readInt(), dis.readInt())
}
