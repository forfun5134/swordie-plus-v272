package net.swordie.ms.enums

/**
 * The Maple Planner's tabs: the quest-ex record GMS keeps each tab's choices in ("scheduled=&lt;flags&gt;" and
 * "typeOrder=&lt;types&gt;"), the Etc.wz MapleScheduler.img/contents tab with its rows, and the tab whose rows have
 * quests the planner can start (none for bosses).
 */
enum class MaplePlannerTab(
    internal val v: Int,
    internal val recordId: Int,
    internal val rowsTab: String,
    internal val schedulerTab: String?
) {

    Daily(1, 39395, "daily", "daily"),
    Weekly(2, 39396, "weekly", "weekly"),
    Boss(3, 39397, "boss", null);

    fun getVal(): Int = v
    fun getRecordId(): Int = recordId
    fun getRowsTab(): String = rowsTab
    fun getSchedulerTab(): String? = schedulerTab

    companion object {
        @JvmStatic
        fun getByVal(value: Int): MaplePlannerTab? = values().firstOrNull { it.v == value }
    }
}
