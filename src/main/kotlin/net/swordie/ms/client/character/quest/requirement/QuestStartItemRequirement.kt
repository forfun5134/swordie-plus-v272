package net.swordie.ms.client.character.quest.requirement

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Created on 3/2/2018.
 *
 * The item a quest wants the character to hold. A row without a count means the opposite: the character may not have
 * the item at all (a repeatable quest listing its own start item).
 */
class QuestStartItemRequirement : QuestStartRequirement {

    private var id: Int = 0
    private var quantity: Int = 0

    constructor()

    constructor(id: Int, quantity: Int) {
        this.id = id
        this.quantity = quantity
    }

    fun getId(): Int = id

    fun setId(id: Int) {
        this.id = id
    }

    fun getQuantity(): Int = quantity

    fun setQuantity(quantity: Int) {
        this.quantity = quantity
    }

    fun addReqItem(reqItem: Int, count: Int) {
        setId(reqItem)
        setQuantity(count)
    }

    override fun hasRequirements(chr: Char): Boolean {
        if (getQuantity() <= 0) {
            // an item listed without a count must NOT be held (e.g. the start item of a repeatable quest)
            return !chr.hasItem(getId())
        }
        return chr.hasItemCount(getId(), getQuantity())
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getId())
        dos.writeInt(getQuantity())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val qsir = QuestStartItemRequirement()
        qsir.setId(dis.readInt())
        qsir.setQuantity(dis.readInt())
        return qsir
    }
}
