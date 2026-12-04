package net.swordie.ms.world.events

import java.util.Objects

/**
 * One reward of a run's track, named as the rule profile names it: a level milestone or the creation support. It
 * doesn't depend on any quest or UI id the client shows the reward with.
 *
 * @param milestone a level ("220"), [CREATE], a Tera Blink mission's start (`start:<n>`) or completion
 *                  (`mission:<n>`), or [COMPLETE]
 */
@JvmRecord
data class RewardKey(val track: Track, val milestone: String) {

    init {
        Objects.requireNonNull(track, "track")
        Objects.requireNonNull(milestone, "milestone")
        // a milestone the rules can't read is refused here, where the bad value is still at hand
        if (milestone.startsWith(MISSION)) {
            milestone.substring(MISSION.length).toInt()
        } else if (milestone.startsWith(START)) {
            milestone.substring(START.length).toInt()
        } else if (milestone != CREATE && milestone != COMPLETE) {
            milestone.toInt()
        }
    }

    /** @return whether it is a mission's or the final completion's reward, which belongs to the completing character */
    fun isMissionReward(): Boolean =
        milestone.startsWith(MISSION) || milestone.startsWith(START) || milestone == COMPLETE

    fun isCreation(): Boolean = milestone == CREATE

    /** @return the milestone's level; only for a level milestone */
    fun level(): Int {
        if (isCreation() || isMissionReward()) {
            throw IllegalStateException("$this has no level")
        }
        return milestone.toInt()
    }

    /**
     * @return the claim ledger's key: a level reward is the login's once per run and track, the creation reward is the
     * character's (a recreated character may claim it again)
     */
    fun claimKey(characterId: Int): String {
        if (isMissionReward()) {
            return milestone + ":" + characterId
        }
        return if (isCreation()) CREATE_CLAIM + characterId else LEVEL_CLAIM + milestone
    }

    override fun toString(): String = "$track/$milestone"

    companion object {
        const val CREATE: String = "create"

        /** finishing every mission of the track */
        const val COMPLETE: String = "complete"

        private const val MISSION = "mission:"

        /** what a mission hands out when it starts */
        private const val START = "start:"

        private const val LEVEL_CLAIM = "level:"

        private const val CREATE_CLAIM = "create:"

        @JvmStatic
        fun level(track: Track, level: Int): RewardKey = RewardKey(track, level.toString())

        @JvmStatic
        fun creation(track: Track): RewardKey = RewardKey(track, CREATE)

        @JvmStatic
        fun mission(track: Track, mission: Int): RewardKey = RewardKey(track, MISSION + mission)

        @JvmStatic
        fun start(track: Track, mission: Int): RewardKey = RewardKey(track, START + mission)

        @JvmStatic
        fun completion(track: Track): RewardKey = RewardKey(track, COMPLETE)
    }
}
