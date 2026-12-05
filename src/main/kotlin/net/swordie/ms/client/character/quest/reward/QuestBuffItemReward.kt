package net.swordie.ms.client.character.quest.reward

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.items.ItemBuffs
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

class QuestBuffItemReward : QuestReward {

    private var buffItemID: Int = 0
    private var status: Int = 0

    constructor()

    constructor(buffItemID: Int, status: Int) {
        this.buffItemID = buffItemID
        this.status = status
    }

    fun getBuffItemID(): Int = buffItemID

    fun setBuffItemID(buffItemID: Int) {
        this.buffItemID = buffItemID
    }

    fun setStatus(status: Int) {
        this.status = status
    }

    override fun getStatus(): Int = status

    override fun giveReward(chr: Char) {
        ItemBuffs.giveItemBuffsFromItemID(chr, chr.getTemporaryStatManager(), getBuffItemID())
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getBuffItemID())
        dos.writeInt(getStatus())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable =
        QuestBuffItemReward(dis.readInt(), dis.readInt())
}
