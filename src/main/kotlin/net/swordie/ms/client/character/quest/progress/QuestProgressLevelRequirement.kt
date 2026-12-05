package net.swordie.ms.client.character.quest.progress

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile
import java.util.Objects

/**
 * Created on 3/2/2018.
 */
class QuestProgressLevelRequirement : QuestProgressRequirement {

    private var level: Int = 0

    constructor() : super()

    constructor(level: Int) : super() {
        this.level = level
    }

    override fun hashCode(): Int = Objects.hash(level)

    override fun getTransactionalHash(): Int = hashCode()

    override fun isComplete(chr: Char): Boolean = chr.getLevel() >= getLevel()

    override fun getProgressType(): String = PROGRESS_TYPE

    override fun getUnitId(): Int? = null

    override fun getCurrentCount(): Int? = null

    override fun getRequiredCount(): Int? = getLevel()

    override fun deepCopy(): QuestProgressRequirement {
        val qplr = QuestProgressLevelRequirement()
        qplr.setLevel(getLevel())
        qplr.setOrder(getOrder())
        return qplr
    }

    fun getLevel(): Int = level

    fun setLevel(level: Int) {
        this.level = level
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getLevel())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable = QuestProgressLevelRequirement(dis.readInt())

    companion object {
        const val PROGRESS_TYPE: String = "level"
    }
}
