package net.swordie.ms.client.character.quest.reward

import net.swordie.ms.client.character.Char
import net.swordie.ms.enums.Stat
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Trait EXP reward from Quest.wz/Act.img/[id]/[0|1]/(charismaEXP|insightEXP|willEXP|craftEXP|senseEXP|charmEXP).
 */
class QuestTraitExpReward : QuestReward {

    private var status: Int = 0
    private var trait: Stat? = null
    private var amount: Int = 0

    constructor()

    constructor(status: Int, trait: Stat?, amount: Int) {
        this.status = status
        this.trait = trait
        this.amount = amount
    }

    override fun getStatus(): Int = status

    fun getTrait(): Stat? = trait

    fun getAmount(): Int = amount

    override fun giveReward(chr: Char) {
        val t = getTrait()
        if (t != null && getAmount() > 0) {
            chr.addTraitExp(t, getAmount())
        }
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getStatus())
        dos.writeInt((getTrait()!!.getVal()).toInt())
        dos.writeInt(getAmount())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable =
        QuestTraitExpReward(dis.readInt(), Stat.getByVal(dis.readInt()), dis.readInt())

    companion object {
        /**
         * Maps an Act.img key to its trait stat, or null if the key isn't a trait EXP reward.
         */
        @JvmStatic
        fun getTraitByWzName(name: String?): Stat? = when (name) {
            "charismaEXP" -> Stat.charismaEXP
            "insightEXP" -> Stat.insightEXP
            "willEXP" -> Stat.willEXP
            "craftEXP" -> Stat.craftEXP
            "senseEXP" -> Stat.senseEXP
            "charmEXP" -> Stat.charmEXP
            else -> null
        }
    }
}
