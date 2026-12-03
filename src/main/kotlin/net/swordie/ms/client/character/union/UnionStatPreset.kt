package net.swordie.ms.client.character.union

import net.swordie.ms.connection.OutPacket

/** One Legion stat preset: a level for each Legion stat (1 Legion Point a level) and its name. */
class UnionStatPreset {

    private val levels: ByteArray = ByteArray(STAT_COUNT)

    private var name: String = ""

    /** The level of one stat, or 0 for an index off the preset. */
    fun getLevel(stat: Int): Int = if (stat >= 0 && stat < STAT_COUNT) levels[stat].toInt() and 0xFF else 0

    fun getLevels(): ByteArray = levels.clone()

    fun setLevels(newLevels: ByteArray?) {
        levels.fill(0)
        if (newLevels != null) {
            System.arraycopy(newLevels, 0, levels, 0, minOf(STAT_COUNT, newLevels.size))
        }
    }

    fun clear() {
        levels.fill(0)
    }

    fun getPointsUsed(): Int {
        var sum = 0
        for (stat in 0 until STAT_COUNT) {
            sum += getLevel(stat)
        }
        return sum
    }

    fun getName(): String = name

    fun setName(name: String?) {
        this.name = name ?: ""
    }

    fun encodeLevels(outPacket: OutPacket) {
        outPacket.encodeArr(levels)
    }

    fun levelList(): MutableList<Int> {
        val list = ArrayList<Int>(STAT_COUNT)
        for (stat in 0 until STAT_COUNT) {
            list.add(getLevel(stat))
        }
        return list
    }

    fun setLevelList(list: List<Int>?) {
        clear()
        if (list != null) {
            for (stat in 0 until minOf(STAT_COUNT, list.size)) {
                levels[stat] = maxOf(0, minOf(0xFF, list[stat])).toByte()
            }
        }
    }

    companion object {
        /** The client reads and sends 16 levels per preset (0x1410ca890, 0x1410ca840). */
        const val STAT_COUNT: Int = 16

        /** UI.wz UIMapleUnion.img mapleUnion/presetNameEdit/edit:presetName maxlen. */
        const val MAX_NAME_LENGTH: Int = 16
    }
}
