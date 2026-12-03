package net.swordie.ms.constants

import net.swordie.ms.handlers.header.OutHeader
import java.util.EnumSet

/** Swordie Plus's own tweaks: the buffed-mob scale, the pet vac, the hidden-player packet filters and a few ids. */
object CustomConstants {

    /** Buffed mobs. Default scale is 100. */
    const val BUFFED_MOB_SCALE: Int = 120

    const val AUTO_AGGRO: Boolean = false
    const val PET_VAC: Int = 4030003

    /** In millis. */
    const val PET_VAC_DELAY: Int = 5000

    const val PET_VAC_SKILL_ID: Int = 899999990

    const val SSB_AUTOMATIC_ROTATION: Boolean = true

    /** Unused: crystal prices follow BossLootConstants.getPowerCrystalSellPrice. */
    const val BOSS_CRYSTAL_PRICE_INCREASE: Int = 0

    // GML & MLG Exchange
    /** 10%. */
    const val GML_TAX: Int = 10

    /** 20%. */
    const val MLG_TAX: Int = 20

    /** 1bil meso. */
    const val GML_WORTH: Int = 1_000_000_000

    /** 1mil cash. */
    const val MLG_WORTH: Int = 1_000_000

    /** Item ID. */
    const val GOLDEN_MAPLE_LEAF: Int = 4000313

    /** Item ID. */
    const val MAPLE_LEAF_GOLD: Int = 4430000

    // NodeStones Open QoL (Allow multiple nodestones to be opened in 1 go)
    const val MULTI_OPEN_NODESTONE_AMOUNT: Int = 100

    // Custom Combo Counter Skin
    /** skinType=X. */
    const val COMBO_COUNTER_SKIN_QUEST_ID: Int = 89999999

    const val LIE_DETECTOR_ENABLED: Boolean = false

    /** A hidden player's packets the others don't get: entering the map and the remote-user (CUserRemote) group. */
    private val HIDDEN_BLOCKED: MutableSet<OutHeader> = hiddenBlocked()

    private fun hiddenBlocked(): MutableSet<OutHeader> {
        val set = EnumSet.range(OutHeader.REMOTE_MOVE, OutHeader.REMOTE_THROW_GRENADE)
        set.add(OutHeader.USER_ENTER_FIELD)
        return set
    }

    @JvmStatic
    fun isHiddenBlockedOutPacket(outHeader: OutHeader?): Boolean =
        // unmapped opcode: the field gate decides
        outHeader != null && HIDDEN_BLOCKED.contains(outHeader)

    /**
     * @return whether the packet is another player's attack or skill effect, which players who use @effects don't
     * get: only drawn by the client (the server keeps the damage, monster HP and buffs), so skipping it is safe
     */
    @JvmStatic
    fun isOtherPlayerEffectPacket(outHeader: OutHeader?): Boolean = when (outHeader) {
        OutHeader.REMOTE_MELEE_ATTACK,
        OutHeader.REMOTE_SHOOT_ATTACK,
        OutHeader.REMOTE_MAGIC_ATTACK,
        OutHeader.REMOTE_BODY_ATTACK,
        OutHeader.REMOTE_SKILL_PREPARE,
        OutHeader.REMOTE_MOVING_SHOOT_ATTACK_PREPARE,
        OutHeader.REMOTE_SKILL_CANCEL,
        OutHeader.REMOTE_HIT,
        OutHeader.REMOTE_EFFECT,
        OutHeader.SUMMONED_ATTACK,
        -> true

        else -> false
    }

    /** Demon Slayer's Chaos Lock (DemonSlayer.CHAOS_LOCK); kept as a literal so this file needs no job classes. */
    private const val CHAOS_LOCK = 31101002

    @JvmStatic
    fun getCooldownForSkill(skillId: Int): Int = when (skillId) {
        CHAOS_LOCK -> 15000
        else -> 0
    }
}
