package net.swordie.ms.constants

/** One group of a Monster Collection session: where each of its mobs sits, and the reward for filling it. */
class MonsterCollectionGroup {

    private var mobs: MutableMap<Int, Int> = HashMap()
    private var rewardClaimed = false
    private var reward = 0
    private var rewardQuantity = 0

    fun getMobs(): MutableMap<Int, Int> = mobs

    fun setMobs(mobs: MutableMap<Int, Int>) {
        this.mobs = mobs
    }

    fun addMob(pos: Int, mob: Int) {
        getMobs()[pos] = mob
    }

    fun getReward(): Int = reward

    fun setReward(reward: Int) {
        this.reward = reward
    }

    fun isRewardClaimed(): Boolean = rewardClaimed

    fun setRewardClaimed(rewardClaimed: Boolean) {
        this.rewardClaimed = rewardClaimed
    }

    fun setRewardQuantity(rewardQuantity: Int) {
        this.rewardQuantity = rewardQuantity
    }

    fun getRewardQuantity(): Int = rewardQuantity
}
