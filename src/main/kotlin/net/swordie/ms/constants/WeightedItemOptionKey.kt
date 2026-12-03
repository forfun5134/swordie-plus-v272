package net.swordie.ms.constants

import net.swordie.ms.enums.ItemGrade

/** The key a weighted item option is looked up by: the item, whether its option is a bonus one, and its grade. */
class WeightedItemOptionKey(
    private val itemId: Int,
    private val bonus: Boolean,
    private val grade: ItemGrade,
) {

    fun getItemId(): Int = itemId

    fun isBonus(): Boolean = bonus

    fun getGrade(): ItemGrade = grade

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is WeightedItemOptionKey) return false
        return itemId == other.itemId && bonus == other.bonus && grade == other.grade
    }

    override fun hashCode(): Int = java.util.Objects.hash(itemId, bonus, grade)
}
