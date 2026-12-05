package net.swordie.ms.client.character.quest.reward

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile
import java.util.TreeMap

/**
 * EXP that depends on the character's level: Act.img "expTable" names a table in Quest.wz/ChangeableQExpTable.img
 * (level -> EXP). Below the table's first level the first entry is used, above its last level the last one.
 */
class QuestExpTableReward : QuestReward {

    private var status: Int = 1
    private var table: TreeMap<Int, Long> = TreeMap()

    constructor()

    constructor(status: Int, table: Map<Int, Long>) {
        this.status = status
        this.table = TreeMap(table)
    }

    override fun getStatus(): Int = status

    fun getExpForLevel(level: Int): Long {
        if (table.isEmpty()) {
            return 0
        }
        val e = table.floorEntry(level)
        return e?.value ?: table.firstEntry().value
    }

    override fun giveReward(chr: Char) {
        val exp = getExpForLevel(chr.getLevel().toInt())
        if (exp > 0) {
            chr.addQuestExp(exp)
        }
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(status)
        dos.writeShort(table.size.toShort().toInt())
        for ((level, exp) in table.entries) {
            dos.writeInt(level)
            dos.writeLong(exp)
        }
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val st = dis.readInt()
        val size = dis.readShort().toInt()
        val t = TreeMap<Int, Long>()
        for (i in 0 until size) {
            t[dis.readInt()] = dis.readLong()
        }
        return QuestExpTableReward(st, t)
    }
}
