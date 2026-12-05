package net.swordie.ms.client.character.quest.progress

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile
import java.util.Objects

/**
 * Created on 3/2/2018.
 */
class QuestProgressMoneyRequirement : QuestProgressRequirement {

    private var money: Int = 0

    constructor() : super()

    constructor(money: Int) : super() {
        this.money = money
    }

    override fun isComplete(chr: Char): Boolean = chr.getMoney() >= getMoney()

    override fun getProgressType(): String = PROGRESS_TYPE

    override fun getUnitId(): Int? = null

    override fun getCurrentCount(): Int? = null

    override fun getRequiredCount(): Int? = getMoney()

    override fun deepCopy(): QuestProgressRequirement {
        val qpmr = QuestProgressMoneyRequirement()
        qpmr.setMoney(getMoney())
        qpmr.setOrder(getOrder())
        return qpmr
    }

    fun getMoney(): Int = money

    fun setMoney(money: Int) {
        this.money = money
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getMoney())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable = QuestProgressMoneyRequirement(dis.readInt())

    fun addMoney(money: Int) {
        setMoney(getMoney() + money)
    }

    override fun hashCode(): Int = Objects.hash(money)

    override fun getTransactionalHash(): Int = hashCode()

    companion object {
        const val PROGRESS_TYPE: String = "money"
    }
}
