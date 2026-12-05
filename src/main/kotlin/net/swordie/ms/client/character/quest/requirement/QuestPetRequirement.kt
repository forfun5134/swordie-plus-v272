package net.swordie.ms.client.character.quest.requirement

import net.swordie.ms.client.character.Char
import net.swordie.ms.life.pet.Pet
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Each Check.img pet row lists one pet and its alterPet variants. An ordinary pet check accepts any matching
 * summoned pet. A petEquipAll check needs a different summoned pet for each row.
 */
class QuestPetRequirement : QuestStartRequirement {

    private val groups: List<Set<Int>>
    private val minTameness: Int
    private val requireAll: Boolean

    constructor() : this(emptyList(), 0, false)

    constructor(groups: List<Set<Int>>, minTameness: Int, requireAll: Boolean) {
        this.groups = groups.map { it.toSet() }
        this.minTameness = minTameness
        this.requireAll = requireAll
    }

    fun getGroups(): List<Set<Int>> = groups

    fun requiresAll(): Boolean = requireAll

    override fun hasRequirements(chr: Char): Boolean {
        val pets = chr.getPets() ?: return false
        val available: List<Pet> = pets.filterNotNull()
            .filter { (it.getItem()?.getTameness()?.toInt() ?: 0) >= minTameness }
            .distinct()
        if (requireAll) {
            return groups.isNotEmpty() && groups.size <= available.size &&
                matchesEveryGroup(available, 0, BooleanArray(available.size))
        }
        return available.any { pet ->
            groups.isEmpty() || groups.any { group -> group.contains(pet.getTemplateId()) }
        }
    }

    private fun matchesEveryGroup(pets: List<Pet>, groupIndex: Int, used: BooleanArray): Boolean {
        if (groupIndex == groups.size) {
            return true
        }
        val ids = groups[groupIndex]
        for (index in pets.indices) {
            if (!used[index] && ids.contains(pets[index].getTemplateId())) {
                used[index] = true
                if (matchesEveryGroup(pets, groupIndex + 1, used)) {
                    return true
                }
                used[index] = false
            }
        }
        return false
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeBoolean(requireAll)
        dos.writeInt(minTameness)
        dos.writeShort(groups.size)
        for (group in groups) {
            dos.writeShort(group.size)
            for (id in group) {
                dos.writeInt(id)
            }
        }
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val all = dis.readBoolean()
        val tameness = dis.readInt()
        val groupCount = dis.readUnsignedShort()
        val loaded = ArrayList<Set<Int>>(groupCount)
        for (group in 0 until groupCount) {
            val size = dis.readUnsignedShort()
            val ids = HashSet<Int>()
            for (i in 0 until size) {
                ids.add(dis.readInt())
            }
            loaded.add(ids)
        }
        return QuestPetRequirement(loaded, tameness, all)
    }
}
