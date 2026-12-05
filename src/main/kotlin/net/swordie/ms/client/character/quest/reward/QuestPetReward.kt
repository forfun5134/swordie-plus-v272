package net.swordie.ms.client.character.quest.reward

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.items.PetItem
import net.swordie.ms.connection.packet.WvsContext
import net.swordie.ms.enums.InventoryOperation
import net.swordie.ms.life.pet.PetSkill
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Act.img pet rewards for the summoned pet: "pettameness" (closeness) and "petskill" (a pet skill flag, in the old
 * numbering: 128 = recall with /petcome, 256 = talking by itself).
 */
class QuestPetReward : QuestReward {

    private var status: Int = 1
    private var tameness: Int = 0
    private var skillFlag: Int = 0

    constructor()

    constructor(status: Int, tameness: Int, skillFlag: Int) {
        this.status = status
        this.tameness = tameness
        this.skillFlag = skillFlag
    }

    override fun getStatus(): Int = status

    override fun giveReward(chr: Char) {
        val pet = chr.getPetByIdx(0)
        if (pet == null || pet.getItem() == null) {
            return
        }
        val pi = pet.getItem()!!
        if (tameness > 0) {
            val closeness = Math.min(CLOSENESS[CLOSENESS.size - 1], pi.getTameness() + tameness)
            pi.setTameness(closeness.toShort())
            var level = 1
            for (need in CLOSENESS) {
                if (closeness >= need) {
                    level++
                }
            }
            if (level > pi.getLevel()) {
                pi.setLevel(Math.min(30, level).toByte())
            }
        }
        val skill = skillByOldFlag(skillFlag)
        if (skill != null) {
            pi.addPetSkill(skill)
        }
        chr.write(
            WvsContext.inventoryOperation(
                true, false, InventoryOperation.Add, pi.getBagIndex().toShort(),
                0, 0, pi
            )
        )
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(status)
        dos.writeInt(tameness)
        dos.writeInt(skillFlag)
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable =
        QuestPetReward(dis.readInt(), dis.readInt(), dis.readInt())

    companion object {
        // closeness needed for each pet level (level 1 at 0)
        private val CLOSENESS = intArrayOf(
            1, 3, 6, 14, 31, 60, 108, 181, 287, 434, 632, 891, 1224, 1642, 2161,
            2793, 3557, 4467, 5542, 6801, 8263, 9950, 11882, 14084, 16578, 19391, 22547, 26074, 30000
        )

        private fun skillByOldFlag(flag: Int): PetSkill? = when (flag) {
            128 -> PetSkill.RECALL
            256 -> PetSkill.AUTO_SPEAKING
            else -> null
        }
    }
}
