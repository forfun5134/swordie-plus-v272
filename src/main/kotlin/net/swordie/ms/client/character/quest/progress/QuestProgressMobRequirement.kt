package net.swordie.ms.client.character.quest.progress

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile
import java.util.Objects

/**
 * Created on 3/2/2018.
 */
class QuestProgressMobRequirement : QuestProgressRequirement, QuestValueRequirement {

    constructor() : super()

    private var mobID: Int = 0
    private var requiredCount: Int = 0
    private var currentCount: Int = 0

    fun setMobID(mobID: Int) {
        this.mobID = mobID
    }

    fun getMobID(): Int = mobID

    override fun getRequiredCount(): Int? = requiredCount

    fun setRequiredCount(requiredCount: Int) {
        this.requiredCount = requiredCount
    }

    fun incCurrentCount(amount: Int) {
        currentCount += amount
        if (currentCount < 0) {
            currentCount = 0
        }
    }

    override fun getCurrentCount(): Int? = currentCount

    fun setCurrentCount(currentCount: Int) {
        this.currentCount = currentCount
    }

    override fun isComplete(chr: Char): Boolean =
        (getCurrentCount() ?: 0) >= (getRequiredCount() ?: 0)

    override fun getProgressType(): String = PROGRESS_TYPE

    override fun getUnitId(): Int? = getMobID()

    override fun deepCopy(): QuestProgressRequirement {
        val qpmr = QuestProgressMobRequirement()
        qpmr.setMobID(getMobID())
        qpmr.setRequiredCount(getRequiredCount() ?: 0)
        qpmr.setCurrentCount(getCurrentCount() ?: 0)
        qpmr.setOrder(getOrder())
        return qpmr
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getMobID())
        dos.writeInt(getRequiredCount() ?: 0)
        dos.writeInt(getOrder())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val qpmr = QuestProgressMobRequirement()
        qpmr.setMobID(dis.readInt())
        qpmr.setRequiredCount(dis.readInt())
        qpmr.setOrder(dis.readInt())
        return qpmr
    }

    override fun getValue(): String? = (getCurrentCount() ?: 0).toString()

    override fun hashCode(): Int = Objects.hash(mobID, requiredCount, currentCount)

    override fun getTransactionalHash(): Int = hashCode()

    companion object {
        const val PROGRESS_TYPE: String = "mob"
    }
}
