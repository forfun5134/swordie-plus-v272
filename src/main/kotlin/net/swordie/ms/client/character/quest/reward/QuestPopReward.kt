package net.swordie.ms.client.character.quest.reward

import net.swordie.ms.client.character.Char
import net.swordie.ms.enums.Stat
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Created on 3/6/2018.
 */
class QuestPopReward : QuestReward {

    private var pop: Int = 0

    private var status: Int = 1 // 0 = given when the quest is started, 1 = when it is completed

    constructor()

    constructor(pop: Int) {
        this.pop = pop
    }

    constructor(pop: Int, status: Int) {
        this.pop = pop
        this.status = status
    }

    override fun getStatus(): Int = status

    fun getPop(): Int = pop

    fun setPop(pop: Int) {
        this.pop = pop
    }

    override fun giveReward(chr: Char) {
        chr.addStat(Stat.pop, getPop())
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getPop())
        dos.writeInt(getStatus()) // quests.dat version 5
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val value = dis.readInt()
        return QuestPopReward(value, dis.readInt())
    }
}
