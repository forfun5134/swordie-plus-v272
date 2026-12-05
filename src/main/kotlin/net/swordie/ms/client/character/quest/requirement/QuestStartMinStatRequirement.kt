package net.swordie.ms.client.character.quest.requirement

import net.swordie.ms.client.character.Char
import net.swordie.ms.enums.Stat
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Created on 3/2/2018.
 *
 * A quest that needs this much of one stat, checked against [Char.getStat] (which the client's stat window shows).
 */
class QuestStartMinStatRequirement : QuestStartRequirement {

    private var stat: Stat? = null
    private var reqAmount: Short = 0

    constructor(stat: Stat?, reqAmount: Short) {
        this.reqAmount = reqAmount
        this.stat = stat
    }

    constructor()

    private fun setReqAmount(reqAmount: Short) {
        this.reqAmount = reqAmount
    }

    fun getReqAmount(): Short = reqAmount

    fun getStat(): Stat? = stat

    override fun hasRequirements(chr: Char): Boolean {
        val s = stat ?: return false
        return chr.getStat(s) >= getReqAmount()
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt((stat?.getVal() ?: 0L).toInt())
        dos.writeShort(getReqAmount().toInt())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable =
        QuestStartMinStatRequirement(Stat.getByVal(dis.readInt()), dis.readShort())
}
