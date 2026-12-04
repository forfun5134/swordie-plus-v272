package net.swordie.ms.loaders.containerclasses.mobcollection

/** One Monster Collection region: its sessions, the clear quests it hands out, and its reward. */
class MobCollectionRegion {

    var regionId: Int = 0

    var recordId: Int = 0

    var rewardId: Int = 0

    var rewardCount: Int = 0

    var mobCollectionSessions: MutableMap<Int, MobCollectionSession> = HashMap()

    var mobCollectionClearQuests: MutableList<MobCollectionClearQuest> = ArrayList()

    fun addClearQuest(clearQuest: MobCollectionClearQuest) {
        mobCollectionClearQuests.add(clearQuest)
    }

    fun addSession(session: MobCollectionSession) {
        mobCollectionSessions[session.sessionId] = session
    }

    fun getSession(session: Int): MobCollectionSession? = mobCollectionSessions[session]

    override fun toString(): String =
        "MobCollectionRegion{" +
            "regionId=" + regionId +
            ", recordId=" + recordId +
            ", rewardId=" + rewardId +
            '}'
}
