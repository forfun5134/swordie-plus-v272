package net.swordie.ms.client.character.quest.requirement

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * World requirement from Quest.wz/Check.img/[id]/[0|1]/worldmin and worldmax.
 */
class QuestWorldRequirement : QuestStartRequirement {

    private var minWorld: Int = 0
    private var maxWorld: Int = 0

    constructor()

    constructor(minWorld: Int, maxWorld: Int) {
        this.minWorld = minWorld
        this.maxWorld = maxWorld
    }

    fun getMinWorld(): Int = minWorld

    fun getMaxWorld(): Int = maxWorld

    override fun hasRequirements(chr: Char): Boolean {
        val world = chr.getWorld()
        val worldId = world?.getWorldId()
        // can't determine the world (e.g. offline), don't block
        if (world == null || worldId == null) {
            return true
        }
        val worldID = worldId.getVal()
        return worldID >= getMinWorld() && worldID <= getMaxWorld()
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getMinWorld())
        dos.writeInt(getMaxWorld())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable =
        QuestWorldRequirement(dis.readInt(), dis.readInt())
}
