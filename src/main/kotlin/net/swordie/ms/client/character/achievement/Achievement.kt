package net.swordie.ms.client.character.achievement

import net.swordie.ms.util.FileTime

class Achievement {

    private var id: Long = 0

    private var achievementId: Int = 0
    private var completedSubMissions: IntArray? = null
    private var state: AchievementState? = null
    private var completionTime: FileTime? = null
    private var count: Int = 0
    private var rewardClaimed: Boolean = false

    fun getId(): Long = id

    fun setId(id: Long) {
        this.id = id
    }

    fun getAchievementId(): Int = achievementId

    fun setAchievementId(achievementId: Int) {
        this.achievementId = achievementId
    }

    fun getCompletedSubMissions(): IntArray? = completedSubMissions

    fun setCompletedSubMissions(completedSubMissions: IntArray?) {
        this.completedSubMissions = completedSubMissions
    }

    fun getState(): AchievementState? = state

    fun setState(state: AchievementState?) {
        this.state = state
    }

    fun getCompletionTime(): FileTime? = completionTime

    fun setCompletionTime(completionTime: FileTime?) {
        this.completionTime = completionTime
    }

    fun isRewardClaimed(): Boolean = rewardClaimed

    fun setRewardClaimed(rewardClaimed: Boolean) {
        this.rewardClaimed = rewardClaimed
    }

    fun getCount(): Int = count

    fun setCount(count: Int) {
        this.count = count
    }
}
