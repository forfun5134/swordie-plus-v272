package net.swordie.ms.constants

import net.swordie.ms.loaders.containerclasses.MonsterCollectionMobInfo
import java.util.TreeSet

/** One region of the Monster Collection: its sessions by number, the medals claimed, and its reward. */
class MonsterCollectionRegion {

    private var monsterCollectionSessions: MutableMap<Int, MonsterCollectionSession> = HashMap()
    private var claimedReward = false
    private val claimedMedals: MutableSet<Int> = TreeSet<Int>()

    fun getMonsterCollectionSessions(): MutableMap<Int, MonsterCollectionSession> = monsterCollectionSessions

    fun setMonsterCollectionSessions(monsterCollectionSessions: MutableMap<Int, MonsterCollectionSession>) {
        this.monsterCollectionSessions = monsterCollectionSessions
    }

    fun addMob(mcmi: MonsterCollectionMobInfo) {
        val session = mcmi.session
        monsterCollectionSessions.getOrPut(session) { MonsterCollectionSession() }.addMob(mcmi)
    }

    fun getRegisteredCount(): Int = monsterCollectionSessions.values.sumOf { it.getRegisteredCount() }

    fun getClaimedMedals(): MutableSet<Int> = claimedMedals

    fun isClaimedReward(): Boolean = claimedReward

    fun setClaimedReward(claimedReward: Boolean) {
        this.claimedReward = claimedReward
    }
}
