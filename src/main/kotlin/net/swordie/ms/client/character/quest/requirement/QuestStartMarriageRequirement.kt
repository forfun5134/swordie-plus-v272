package net.swordie.ms.client.character.quest.requirement

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import java.io.RandomAccessFile

/**
 * Created on 3/2/2018.
 *
 * A quest only a married character can start. The requirement carries no data of its own, so it writes nothing and
 * reads back as a fresh instance.
 */
class QuestStartMarriageRequirement : QuestStartRequirement {

    override fun hasRequirements(chr: Char): Boolean = chr.isMarried()

    override fun write(dos: RandomAccessFile) {
    }

    override fun load(dis: RandomAccessFile): DatSerializable = QuestStartMarriageRequirement()
}
