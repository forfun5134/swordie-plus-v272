package net.swordie.ms.client.character

import net.swordie.ms.constants.GameConstants

/** The hyper teleport rock's saved maps: a fixed list of field ids, with [GameConstants.NO_MAP_ID] as the empty slot. */
object HyperTPRock {

    @JvmStatic
    fun removeFieldId(chr: Char, fieldId: Int) {
        for (i in 0 until chr.getHyperRockFields().size) {
            if (getFieldIdByPosition(chr, i) != fieldId) {
                continue
            }
            chr.getHyperRockFields().set(i, GameConstants.NO_MAP_ID) // Removes the map
            chr.setHyperRockFields(chr.getHyperRockFields())
        }
    }

    @JvmStatic
    fun addFieldId(chr: Char, fieldId: Int) {
        chr.getHyperRockFields().set(getFirstEmptyFieldPositon(chr), fieldId)
        chr.setHyperRockFields(chr.getHyperRockFields())
    }

    @JvmStatic
    fun getFieldIdByPosition(chr: Char, position: Int): Int = chr.getHyperRockFields().get(position)

    /** @return the first position holding this field, or -1 */
    @JvmStatic
    fun getPositionByFieldID(chr: Char, fieldId: Int): Int {
        var position = -1 // Has to be initialised
        for (i in 0 until chr.getHyperRockFields().size) {
            if (getFieldIdByPosition(chr, i) != fieldId) {
                continue
            }
            position = i
            break // Ensures it returns the first match, not the last
        }
        return position
    }

    /** @return the first empty slot, or -1 when the list is full */
    @JvmStatic
    fun getFirstEmptyFieldPositon(chr: Char): Int {
        var position = -1 // Has to be initalised
        for (i in 0 until chr.getHyperRockFields().size) {
            if (getFieldIdByPosition(chr, i) != GameConstants.NO_MAP_ID) {
                continue
            }
            position = i
            break // Ensures it returns the first match, not the last
        }
        return position
    }
}
