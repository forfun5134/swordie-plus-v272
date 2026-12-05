package net.swordie.ms.client.character.quest.progress

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile
import java.util.Objects

/**
 * Created on 3/2/2018.
 */
class QuestProgressItemRequirement : QuestProgressRequirement {

    constructor() : super()

    private var itemID: Int = 0
    private var requiredCount: Int = 0

    override fun hashCode(): Int = Objects.hash(itemID, requiredCount)

    fun getItemID(): Int = itemID

    fun setItemID(itemID: Int) {
        this.itemID = itemID
    }

    override fun getRequiredCount(): Int? = requiredCount

    fun setRequiredCount(requiredCount: Int) {
        this.requiredCount = requiredCount
    }

    override fun isComplete(chr: Char): Boolean =
        chr.hasItemCount(getItemID(), getRequiredCount() ?: 0)

    override fun getProgressType(): String = PROGRESS_TYPE

    override fun getUnitId(): Int? = getItemID()

    override fun getCurrentCount(): Int? = null

    override fun deepCopy(): QuestProgressRequirement {
        val qpir = QuestProgressItemRequirement()
        qpir.setItemID(getItemID())
        qpir.setRequiredCount(getRequiredCount() ?: 0)
        qpir.setOrder(getOrder())
        return qpir
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getItemID())
        dos.writeInt(getRequiredCount() ?: 0)
        dos.writeInt(getOrder())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val qpir = QuestProgressItemRequirement()
        qpir.setItemID(dis.readInt())
        qpir.setRequiredCount(dis.readInt())
        qpir.setOrder(dis.readInt())
        return qpir
    }

    override fun getTransactionalHash(): Int = hashCode()

    companion object {
        const val PROGRESS_TYPE: String = "item"
    }
}
