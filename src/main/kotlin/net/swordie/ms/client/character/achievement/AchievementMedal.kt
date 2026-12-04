package net.swordie.ms.client.character.achievement

import net.swordie.ms.util.FileTime

class AchievementMedal {

    private var id: Long = 0

    private var medalId: Int = 0
    private var state: AchievementMedalState? = null
    private var unlockTime: FileTime? = null

    fun getId(): Long = id

    fun setId(id: Long) {
        this.id = id
    }

    fun getMedalId(): Int = medalId

    fun setMedalId(medalId: Int) {
        this.medalId = medalId
    }

    fun getState(): AchievementMedalState? = state

    fun setState(state: AchievementMedalState?) {
        this.state = state
    }

    fun getUnlockTime(): FileTime? = unlockTime

    fun setUnlockTime(unlockTime: FileTime?) {
        this.unlockTime = unlockTime
    }
}
