package net.swordie.ms.constants

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.packet.WvsContext
import net.swordie.ms.connection.packet.model.MessagePacket
import net.swordie.ms.loaders.containerclasses.MonsterCollectionMobInfo
import java.math.BigInteger

/**
 * One Monster Collection session of a character: the groups of mobs it holds, which of its slots are registered and
 * the reward that is waiting to be claimed.
 */
class MonsterCollectionSession {

    private var monsterCollectionGroups: MutableMap<Int, MonsterCollectionGroup> = HashMap()
    private val registeredSlots: MutableSet<Int> = HashSet()
    private var rewardClaimed = false
    private var reward = 0
    private var rewardQuantity = 0

    fun getReward(): Int = reward

    fun setReward(reward: Int) {
        this.reward = reward
    }

    fun getMonsterCollectionGroups(): MutableMap<Int, MonsterCollectionGroup> = monsterCollectionGroups

    fun setMonsterCollectionGroups(monsterCollectionGroups: MutableMap<Int, MonsterCollectionGroup>) {
        this.monsterCollectionGroups = monsterCollectionGroups
    }

    fun isRewardClaimed(): Boolean = rewardClaimed

    fun setRewardClaimed(rewardClaimed: Boolean) {
        this.rewardClaimed = rewardClaimed
    }

    fun addMob(mcmi: MonsterCollectionMobInfo) {
        val group = mcmi.groupId
        if (!monsterCollectionGroups.containsKey(group)) {
            monsterCollectionGroups[group] = MonsterCollectionGroup()
        }
        monsterCollectionGroups.getValue(group).addMob(mcmi.groupPosition, mcmi.mobID)
        registeredSlots.add(mcmi.regionPosition)
    }

    fun getRegisteredCount(): Int = registeredSlots.size

    fun setRewardQuantity(rewardQuantity: Int) {
        this.rewardQuantity = rewardQuantity
    }

    fun getRewardQuantity(): Int = rewardQuantity

    /**
     * @return the record value: "session=" and the registered mobs as one hex number, 3 bits per mob in the order of
     * their Etc.wz mobCollection slot numbers (a group's slots need not follow its number: Omega Sector's 1st is 20-24)
     */
    fun recordValue(session: Int): String {
        val bits = StringBuilder()
        for (i in 0 until GameConstants.MOBS_PER_PAGE) {
            bits.append(if (registeredSlots.contains(i)) REGISTERED_FIELD else EMPTY_FIELD)
        }
        bits.append("0".repeat(RECORD_BITS - bits.length))
        val hex = BigInteger(bits.toString(), 2).toString(16)
        return "$session=" + "0".repeat(RECORD_BITS / 4 - hex.length) + hex
    }

    fun sendCompletionInfo(chr: Char, sessionKey: Int) {
        chr.write(
            WvsContext.message(
                MessagePacket.collectionRecordMessage(
                    sessionKey,
                    recordValue(sessionKey % RECORD_REGION_STEP)
                )
            )
        )
    }

    companion object {
        private const val RECORD_BASE = 100000
        private const val RECORD_REGION_STEP = 100
        private const val RECORD_BITS = 192
        private const val REGISTERED_FIELD = "100"
        private const val EMPTY_FIELD = "000"

        /** @return the quest-ex record id that holds a session's registered mobs */
        @JvmStatic
        fun recordKey(region: Int, session: Int): Int = RECORD_BASE + region * RECORD_REGION_STEP + session
    }
}
