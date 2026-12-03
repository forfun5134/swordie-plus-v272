package net.swordie.ms.enums

/**
 * A Maple Planner row type as MAPLE_PLANNER_MODIFIED TypeOrder sends it, and its name in the tab's typeOrder.
 */
enum class MaplePlannerRowType(private val v: Int, private val rowName: String) {

    Contents(2, "contents"),
    Quest(3, "quest"),
    BossDaily(4, "bossDaily"),
    BossWeekly(5, "bossWeekly"),
    ;

    fun getVal(): Int = v

    fun getName(): String = rowName

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): MaplePlannerRowType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }
}
