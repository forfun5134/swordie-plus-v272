package net.swordie.ms.client.character.quest.requirement

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Created on 3/2/2018.
 *
 * A quest only a character at or below [level] can start.
 */
class QuestStartMaxLevelRequirement : QuestStartRequirement {

    private var level: Short = 0

    constructor(level: Short) {
        this.level = level
    }

    constructor()

    fun getLevel(): Short = level

    override fun hasRequirements(chr: Char): Boolean = chr.getLevel() <= getLevel()

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeShort(getLevel().toInt())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable =
        QuestStartMaxLevelRequirement(dis.readShort())
}
