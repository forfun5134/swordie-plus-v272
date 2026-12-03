package net.swordie.ms.loaders.containerclasses

/**
 * One Etc.wz MapleScheduler.img/contents entry (a Maple Planner row): its type ("quest", "contents", "blocked"), the
 * quest it starts and the linkQuests that carry the mission, the map the
 * entry moves a player to and its level.
 */
@JvmRecord
data class SchedulerContent(
    val type: String?,
    val quest: Int,
    val linkQuests: List<Int>,
    val field: Int,
    val level: Int,
    val completeQuest: Int,
    val completeKey: String?,
    val completeValue: Int,
) {
    fun isQuest(): Boolean = TYPE_QUEST == type && quest > 0

    /** The linkQuests, then the quest itself. */
    fun quests(): List<Int> {
        val all: MutableList<Int> = ArrayList(linkQuests)
        all.add(quest)
        return all
    }

    companion object {
        const val TYPE_QUEST: String = "quest"
    }
}
