package net.swordie.ms.client.character.quest.reward

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.quest.QuestManager
import net.swordie.ms.connection.packet.WvsContext
import net.swordie.ms.connection.packet.model.MessagePacket
import net.swordie.ms.constants.QuestConstants
import net.swordie.ms.loaders.DatSerializable
import net.swordie.ms.loaders.QuestData
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Quest record reward. Covers two Act.img actions:
 *
 *  * `info`: sets the quest record value of the quest itself (`key` is empty)
 *  * `setEx/[n]` (qrID, key, value): sets `key=value` in the record-ex of quest qrID
 */
class QuestRecordReward : QuestReward {

    private var status: Int = 0
    private var questID: Int = 0
    private var key: String = ""
    private var value: String = ""

    constructor()

    constructor(status: Int, questID: Int, key: String?, value: String?) {
        this.status = status
        this.questID = questID
        this.key = key ?: ""
        this.value = value ?: ""
    }

    override fun getStatus(): Int = status

    fun getQuestID(): Int = questID

    fun getKey(): String = key

    fun getValue(): String = value

    fun isExRecord(): Boolean = getKey().isNotEmpty()

    override fun giveReward(chr: Char) {
        val qm: QuestManager = chr.getQuestManager()
        val existing = qm.getQuestById(getQuestID())
        // as in the Java source, a null from createQuestFromId is added (as a no-op) and then dereferenced
        val quest = existing ?: QuestData.createQuestFromId(getQuestID()).also { qm.addCustomQuest(it) }!!
        if (isExRecord()) {
            // key=value records live in the quest's normal record here (that's what is saved, and what the ex record
            // packet sends), except for the quests that really keep two records
            if (QuestConstants.is2QrQuest(getQuestID())) {
                quest.setPropertyEx(getKey(), getValue())
            } else {
                quest.setProperty(getKey(), getValue())
            }
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)))
        } else {
            if (quest.getMobReqs().isNotEmpty()) {
                // the record of quests with mob requirements holds the kill counts, don't overwrite them
                return
            }
            quest.setQrValue(getValue())
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)))
        }
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getStatus())
        dos.writeInt(getQuestID())
        dos.writeUTF(getKey())
        dos.writeUTF(getValue())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable =
        QuestRecordReward(dis.readInt(), dis.readInt(), dis.readUTF(), dis.readUTF())
}
