package net.swordie.ms.client.character.quest.reward

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Created on 3/2/2018.
 */
class QuestMoneyReward : QuestReward {

    private var money: Long = 0

    private var status: Int = 1 // 0 = given when the quest is started, 1 = when it is completed

    constructor()

    constructor(money: Long) {
        this.money = money
    }

    constructor(money: Long, status: Int) {
        this.money = money
        this.status = status
    }

    override fun getStatus(): Int = status

    fun getMoney(): Long = money

    fun setMoney(money: Long) {
        this.money = money
    }

    override fun giveReward(chr: Char) {
        chr.addMoney(money)
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeLong(getMoney())
        dos.writeInt(getStatus()) // quests.dat version 5
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val value = dis.readLong()
        return QuestMoneyReward(value, dis.readInt())
    }
}
