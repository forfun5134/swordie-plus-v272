package net.swordie.ms.client.character.quest.reward

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Created on 3/2/2018.
 */
class QuestExpReward : QuestReward {

    private var exp: Long = 0

    private var status: Int = 1 // 0 = given when the quest is started, 1 = when it is completed

    constructor()

    constructor(exp: Long) {
        this.exp = exp
    }

    constructor(exp: Long, status: Int) {
        this.exp = exp
        this.status = status
    }

    override fun getStatus(): Int = status

    fun setExp(exp: Long) {
        this.exp = exp
    }

    fun getExp(): Long = exp

    override fun giveReward(chr: Char) {
        chr.addQuestExp(getExp())
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeLong(getExp())
        dos.writeInt(getStatus()) // quests.dat version 5
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val value = dis.readLong()
        return QuestExpReward(value, dis.readInt())
    }
}
