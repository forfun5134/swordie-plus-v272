package net.swordie.ms.loaders.containerclasses.mobcollection

import net.swordie.ms.util.container.Tuple

class MobCollectionGroup {

    private var groupId: Int = 0
    private var recordId: Int = 0
    private var rewardId: Int = 0
    private var explorationCycle: Int = 0
    private var explorationReward: Int = 0
    private var mobs: MutableList<MobCollectionMob> = ArrayList()
    private var rewardCount: Int = 0

    fun getGroupId(): Int = groupId

    fun setGroupId(groupId: Int) {
        this.groupId = groupId
    }

    fun getRecordId(): Int = recordId

    fun setRecordId(recordId: Int) {
        this.recordId = recordId
    }

    fun getRewardId(): Int = rewardId

    fun setRewardId(rewardId: Int) {
        this.rewardId = rewardId
    }

    fun getExplorationCycle(): Int = explorationCycle

    fun setExplorationCycle(explorationCycle: Int) {
        this.explorationCycle = explorationCycle
    }

    fun getExplorationReward(): Int = explorationReward

    fun setExplorationReward(explorationReward: Int) {
        this.explorationReward = explorationReward
    }

    fun getMobSlots(): MutableList<MobCollectionMob> = mobs

    fun addMob(mobTemplateId: Int, type: Int, regionPosition: Int) {
        mobs.add(MobCollectionMob(mobs.size, regionPosition, mobTemplateId, type))
    }

    /** @return how many mobs complete the group: the slots a monster can fill */
    fun getMobCount(): Int = mobs.count { !it.isPlaceholder }

    fun setRewardCount(rewardCount: Int) {
        this.rewardCount = rewardCount
    }

    fun getRewardCount(): Int = rewardCount

    fun getRewardInfo(): Tuple<Int, Int> = Tuple(getRewardId(), getRewardCount())

    override fun toString(): String =
        "MobCollectionGroup{" +
            "groupId=" + groupId +
            ", recordId=" + recordId +
            ", rewardId=" + rewardId +
            '}'

    companion object {
        private const val MOB_PER_GROUP = 5
    }
}
