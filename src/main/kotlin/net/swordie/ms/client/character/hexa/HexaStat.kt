package net.swordie.ms.client.character.hexa

import net.swordie.ms.connection.db.TrackedObject
import java.util.Arrays
import java.util.Objects

/**
 * A HEXA Stat node: three stat types (main + two additional, type ids 0-6, -1 = none) and their levels, in the main
 * slot (the one enhanced, reset and changed) and in the sub slot a save copies it to. The slot in use gives the stats.
 */
class HexaStat : TrackedObject {

    private var id: Long = 0L
    private var coreId: Int = 0
    private val types: IntArray = intArrayOf(-1, -1, -1)
    private val levels: IntArray = IntArray(3)
    private val subTypes: IntArray = intArrayOf(-1, -1, -1)
    private val subLevels: IntArray = IntArray(3)
    private var subSaved: Boolean = false
    private var usingSlot: Int = MAIN_SLOT

    constructor()

    constructor(coreId: Int) {
        this.coreId = coreId
    }

    fun getTotalLevel(): Int = levels[0] + levels[1] + levels[2]

    override fun getTransactionalHash(): Int = Objects.hash(
        coreId, Arrays.hashCode(types), Arrays.hashCode(levels), Arrays.hashCode(subTypes),
        Arrays.hashCode(subLevels), subSaved, usingSlot
    )

    /** The main slot's lines become the sub slot's */
    fun saveToSubSlot() {
        System.arraycopy(types, 0, subTypes, 0, 3)
        System.arraycopy(levels, 0, subLevels, 0, 3)
        subSaved = true
    }

    /** @return whether the slot can be used: the main one always, the sub one once saved */
    fun canUse(slot: Int): Boolean = slot == MAIN_SLOT || slot == SUB_SLOT && subSaved

    /** The type of a line of the slot in use */
    fun getActiveType(index: Int): Int = if (usingSlot == SUB_SLOT) subTypes[index] else types[index]

    /** The level of a line of the slot in use */
    fun getActiveLevel(index: Int): Int = if (usingSlot == SUB_SLOT) subLevels[index] else levels[index]

    override fun getId(): Long = id

    override fun setId(id: Long) {
        this.id = id
    }

    fun getCoreId(): Int = coreId

    fun setCoreId(coreId: Int) {
        this.coreId = coreId
    }

    fun getType(index: Int): Int = types[index]

    fun setType(index: Int, type: Int) {
        types[index] = type
    }

    fun getLevel(index: Int): Int = levels[index]

    fun setLevel(index: Int, level: Int) {
        levels[index] = level
    }

    fun getSubType(index: Int): Int = subTypes[index]

    fun setSubType(index: Int, type: Int) {
        subTypes[index] = type
    }

    fun getSubLevel(index: Int): Int = subLevels[index]

    fun setSubLevel(index: Int, level: Int) {
        subLevels[index] = level
    }

    fun isSubSaved(): Boolean = subSaved

    fun setSubSaved(subSaved: Boolean) {
        this.subSaved = subSaved
    }

    fun getUsingSlot(): Int = usingSlot

    fun setUsingSlot(usingSlot: Int) {
        this.usingSlot = usingSlot
    }

    companion object {
        const val MAIN_SLOT: Int = 0
        const val SUB_SLOT: Int = 1
    }
}
