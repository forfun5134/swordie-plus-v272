package net.swordie.ms.loaders.containerclasses.mobcollection

/** One Monster Collection session: its groups, and the reward the session hands out. */
class MobCollectionSession {

    var sessionId: Int = 0

    var recordId: Int = 0

    var rewardId: Int = 0

    var rewardCount: Int = 0

    var mobCollectionGroups: MutableMap<Int, MobCollectionGroup> = HashMap()

    fun addGroup(group: MobCollectionGroup) {
        mobCollectionGroups[group.getGroupId()] = group
    }

    fun gerGroup(group: Int): MobCollectionGroup? = mobCollectionGroups[group]

    override fun toString(): String =
        "MobCollectionSession{" +
            "sessionId=" + sessionId +
            ", recordId=" + recordId +
            ", rewardId=" + rewardId +
            '}'
}
