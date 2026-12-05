package net.swordie.ms.client.character.quest.requirement

import net.swordie.ms.client.Account
import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/** A quest that needs this much union level on the character's account. */
class QuestStartUnionLevelRequirement : QuestStartRequirement {

    private var level: Int = 0

    constructor(level: Int) {
        this.level = level
    }

    constructor()

    fun getLevel(): Int = level

    override fun hasRequirements(chr: Char): Boolean = meets(chr.getAccount())

    fun meets(acc: Account?): Boolean {
        val union = acc?.getUnion()
        return acc != null && union != null && union.getUnionLevel() >= level
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(level)
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable =
        QuestStartUnionLevelRequirement(dis.readInt())
}
