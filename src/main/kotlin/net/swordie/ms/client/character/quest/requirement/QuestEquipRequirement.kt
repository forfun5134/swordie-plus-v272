package net.swordie.ms.client.character.quest.requirement

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.items.Item
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Equipped-item requirement. Built from:
 *
 *  * `equipAllNeed`: every listed item must be equipped (one group per item)
 *  * `equipSelectNeed`: at least one listed item must be equipped (a single group)
 *  * `itemEquip`: completion requirement, entries sharing an `orGroup` form one group
 *
 * The requirement is met when every group has at least one of its items equipped.
 */
class QuestEquipRequirement : QuestStartRequirement {

    private var groups: MutableList<MutableList<Int>> = ArrayList()

    fun getGroups(): MutableList<MutableList<Int>> = groups

    fun addGroup(itemIDs: List<Int>?) {
        if (itemIDs != null && itemIDs.isNotEmpty()) {
            getGroups().add(ArrayList(itemIDs))
        }
    }

    override fun hasRequirements(chr: Char): Boolean {
        val inv = chr.getEquippedInventory()
        val equipped: List<Item> = if (inv == null) ArrayList() else inv.getItems()
        for (group in getGroups()) {
            var found = false
            for (item in equipped) {
                if (group.contains(item.getItemId())) {
                    found = true
                    break
                }
            }
            if (!found) {
                return false
            }
        }
        return true
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeShort(getGroups().size)
        for (group in getGroups()) {
            dos.writeShort(group.size)
            for (id in group) {
                dos.writeInt(id)
            }
        }
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val qer = QuestEquipRequirement()
        val size = dis.readShort().toInt()
        for (i in 0 until size) {
            val groupSize = dis.readShort().toInt()
            val group = ArrayList<Int>()
            for (j in 0 until groupSize) {
                group.add(dis.readInt())
            }
            qer.addGroup(group)
        }
        return qer
    }
}
