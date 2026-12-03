package net.swordie.ms.constants

import net.swordie.ms.client.character.commerce.voyage.VoyageConstants
import net.swordie.ms.life.mob.ForcedMobStat
import net.swordie.ms.life.mob.Mob
import net.swordie.ms.life.mob.MobAppearType
import net.swordie.ms.loaders.MobData
import net.swordie.ms.util.container.Tuple
import net.swordie.ms.world.field.fieldevents.timedfieldevents.elitechampions.BlackCrescendoSlimeEvent
import java.util.concurrent.ConcurrentHashMap

/**
 * The monsters the server names to run a fight or a training ground: the Zakum and Vellum bodies, the bosses whose
 * skill delay is not the default, the ones that give the big boss NX, and the NX a kill is worth by level.
 */
object MobConstants {

    const val TAMABLE_JAGUAR_MOB = 9304000
    const val ANCIENT_MEGAGOO_MOB = 9601695

    const val QUEST_MOB_START = 9000000
    const val FAKE_STRAW_SCARECROW = 9305655 // the training dummy
    const val MOB_SKILL_DEFAULT_DELAY = 7500

    /** A mob animation as the client names it: "Mob/<template>.img/<action>". */
    @JvmStatic
    fun actionPath(templateId: Int, action: String): String = "Mob/$templateId.img/$action"

    // filled on mob deaths from any channel thread
    private val mobNxBaseAmounts: MutableMap<Tuple<Int, Boolean>, Int> = ConcurrentHashMap()

    @JvmStatic
    fun isZakumBody(templateId: Int): Boolean =
        templateId == BossConstants.EASY_ZAKUM_BODY || templateId == BossConstants.NORMAL_ZAKUM_BODY || templateId == BossConstants.HARD_ZAKUM_BODY

    /** Vellum and Zakum's body dive and resurface (a teleport); a stun mid-dive leaves them stuck above ground. */
    @JvmStatic
    fun isDivingBoss(templateId: Int): Boolean =
        templateId == BossConstants.VELLUM_NORMAL || templateId == BossConstants.VELLUM_CHAOS || isZakumBody(templateId)

    @JvmStatic
    fun isZakumArm(templateId: Int): Boolean {
        val ZAKUM_ARMS = 8
        return (templateId > BossConstants.EASY_ZAKUM_BODY && templateId <= BossConstants.EASY_ZAKUM_BODY + ZAKUM_ARMS) ||
                (templateId > BossConstants.NORMAL_ZAKUM_BODY && templateId <= BossConstants.NORMAL_ZAKUM_BODY + ZAKUM_ARMS) ||
                (templateId > BossConstants.HARD_ZAKUM_BODY && templateId <= BossConstants.HARD_ZAKUM_BODY + ZAKUM_ARMS)
    }

    @JvmStatic
    fun isChaosZakumArm(templateId: Int): Boolean {
        val ZAKUM_ARMS = 8
        return templateId > BossConstants.HARD_ZAKUM_BODY && templateId <= BossConstants.HARD_ZAKUM_BODY + ZAKUM_ARMS
    }

    @JvmStatic
    fun getSkillDelay(mobTemplateID: Int): Int = when (mobTemplateID) {
        BossConstants.VON_BON_CHAOS,
        BossConstants.VON_BON_NORMAL,
        BossConstants.CHAOS_CRIMSON_QUEEN_JOYOUS,
        BossConstants.CHAOS_CRIMSON_QUEEN_SIMMERING,
        BossConstants.CHAOS_CRIMSON_QUEEN_SORROWFUL,
        BossConstants.CHAOS_CRIMSON_QUEEN_WRATHFUL -> 2000

        else -> MOB_SKILL_DEFAULT_DELAY
    }

    @JvmStatic
    fun isZakumFlame(templateId: Int): Boolean = templateId == 8800117

    @JvmStatic
    fun isZakumArmRegen(templateId: Int): Boolean = templateId in 8800130..8800137

    @JvmStatic
    fun isMagnus(templateId: Int): Boolean = templateId == 8880000 || templateId == 8880002 || templateId == 8880010

    @JvmStatic
    fun isDamien(templateId: Int): Boolean = templateId in 8880100..8880131

    @JvmStatic
    fun getBuffMultiplierFromRegion(prefix: Int): Double {
        var multi = prefix / 100.0
        if (prefix == 410) {
            // end game grandis
            multi *= 2
        } else if (prefix >= 900) {
            // quest maps
            return 1.0
        }
        return 3 * multi
    }

    @JvmStatic
    fun isUnionRaidBoss(template: Int): Boolean = isUnionRaidNormalBoss(template) || isUnionRaidShieldBoss(template)

    @JvmStatic
    fun isUnionRaidShieldBoss(template: Int): Boolean = template in 9833101..9833105

    @JvmStatic
    fun isUnionRaidNormalBoss(template: Int): Boolean = template in 9833201..9833205

    @JvmStatic
    fun isInfernoWolf(templateId: Int): Boolean = templateId == 9101078

    @JvmStatic
    fun isPublicDropsMob(templateId: Int): Boolean = isInfernoWolf(templateId)

    @JvmStatic
    fun isWillBeholderEye(templateId: Int): Boolean =
        templateId == BossConstants.BEHOLDERS_EYE_BLUE || templateId == BossConstants.BEHOLDERS_EYE_PURPLE

    /**
     * Method used to remove invisible or additional mobs of a boss. For example invisible mobs in a boss.
     * @param templateId
     * @return
     */
    @JvmStatic
    fun getAttachedMobs(templateId: Int): IntArray = when (templateId) {
        VoyageConstants.GROSSO_POLPO -> intArrayOf(VoyageConstants.GROSSO_POLPO_ARMS)
        else -> IntArray(0)
    }

    /**
     * The default of the most NX a monster gives for one kill (shared by everyone who gets a part of it, setting
     * [ServerRates] `MAX_NX_PER_KILL`): what the strongest normal monster (level 274, Mob 8645205) gave with
     * the server's original NX formula, before any rate changes.
     */
    const val DEFAULT_MAX_NX_PER_KILL = 143_800

    /**
     * Steepness of the NX curve. 5.1 makes it follow the original formula's amounts by level closely (about 1,100 at
     * level 45, 7,200 at 120, 19,600 at 170, 46,000 at 215, 90,000 at 250).
     */
    private const val NX_CURVE = 5.1

    /** Level at which a monster gives the most NX. */
    private const val MAX_NX_LEVEL = 275

    /** Bosses give this many times the NX of a normal monster of their level (still at most the most NX per kill). */
    private const val BOSS_NX_MULTIPLIER = 3

    /** The most NX one boss clear gives (split between the attackers by damage), at [MAX_NX_LEVEL]. */
    const val MAX_BOSS_NX_PER_KILL = 50_000

    /** Steepness of the boss NX curve: about 3k NX at level 110, 14k at 180, 29k at 230, 50k at 275. */
    private const val BOSS_NX_CURVE = 3.0

    /**
     * Final bosses (or reward boxes) that are not in the power crystal list but still end a boss fight:
     * Gollux's and Lucid's reward boxes and Black Mage's last phase.
     */
    private val EXTRA_BOSS_NX_MOBS: Set<Int> = setOf(
        BossConstants.GOLLUX_REWARD_EASY, BossConstants.GOLLUX_REWARD_NORMAL,
        BossConstants.GOLLUX_REWARD_HARD, BossConstants.GOLLUX_REWARD_HELL,
        BossConstants.LUCID_REWARD_BOX_EASY, BossConstants.LUCID_REWARD_BOX_NORMAL, BossConstants.LUCID_REWARD_BOX_HARD,
        BossConstants.GUARDIAN_ANGEL_SLIME_NORMAL_CHEST, BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS_CHEST,
        8880504, // Black Mage, phase 4
        BossConstants.KAI_BASE[0] + BossConstants.KAI_CHEST, BossConstants.KAI_BASE[1] + BossConstants.KAI_CHEST
    )

    /**
     * @return whether killing this monster clears a boss fight and so gives the big boss NX
     * ([getBossClearNx]): the bosses that drop a power crystal (the last phase or reward box of each
     * fight) and a few others. Other boss parts and phases (Horntail's heads, Lotus phase 1, ...) use the
     * normal curve, so a fight pays the big amount once.
     */
    @JvmStatic
    fun isBossClearNxMob(templateId: Int): Boolean =
        BossLootConstants.isDropPowerCrystal(templateId) || EXTRA_BOSS_NX_MOBS.contains(templateId)

    /**
     * NX for clearing a boss of this level (see [isBossClearNxMob]): 1 + 49,999 * x^3 where x goes from 0
     * at level 1 to 1 at [MAX_NX_LEVEL], so up to [MAX_BOSS_NX_PER_KILL]; never less than what a
     * normal boss of that level gives. The server's NX rate multiplies it, still capped.
     */
    @JvmStatic
    fun getBossClearNx(level: Int, nxRate: Double): Int {
        if (nxRate <= 0) {
            return 0
        }
        val x = (maxOf(1, minOf(MAX_NX_LEVEL, level)) - 1).toDouble() / (MAX_NX_LEVEL - 1)
        val nx = (1 + (MAX_BOSS_NX_PER_KILL - 1) * Math.pow(x, BOSS_NX_CURVE)) * nxRate
        val bossClear = Math.max(1.0, Math.min(MAX_BOSS_NX_PER_KILL.toDouble(), Math.round(nx).toDouble())).toInt()
        return maxOf(bossClear, getNxPerKill(level, true, nxRate, ServerRates.getMaxNxPerKill()))
    }

    /**
     * NX for one kill of a monster of this level: a smooth curve from 1 NX at level 1 up to maxNx at level 275 and
     * above (with the default 143,800: about 160 at level 10, 4,700 at 100, 35,000 at 200 and 90,000 at 250).
     * Bosses give 3x, still capped. The server's NX rate (server_rates) multiplies it, also capped at maxNx.
     */
    @JvmStatic
    fun getNxPerKill(level: Int, boss: Boolean, nxRate: Double, maxNx: Int): Int {
        if (nxRate <= 0) {
            return 0
        }
        val x = (maxOf(1, minOf(MAX_NX_LEVEL, level)) - 1).toDouble() / (MAX_NX_LEVEL - 1)
        var nx = 1 + (maxNx - 1) * (Math.exp(NX_CURVE * x) - 1) / (Math.exp(NX_CURVE) - 1)
        if (boss) {
            nx *= BOSS_NX_MULTIPLIER
        }
        nx *= nxRate
        return Math.max(1.0, Math.min(maxNx.toDouble(), Math.round(nx).toDouble())).toInt()
    }

    @JvmStatic
    fun getBaseNxDropAmount(mob: Mob): Int {
        // NX stays what it was when every channel was buffed (3 x the region on the monster's HP, and no tenth
        // for ordinary monsters), whether or not the channel is buffed now; outside the channels (instances) as before
        val channel = mob.getField() != null && mob.getField().isChannelField()
        val key = Tuple(mob.getTemplateId(), mob.isBuffed() || channel)
        if (mobNxBaseAmounts.containsKey(key)) {
            return mobNxBaseAmounts.getValue(key)
        }

        // yuno
//        if (getExp() == 0) {
//            return 0;
//        }
//        int base = (int) ((Math.sqrt(getMaxHp() / 100D)) * ((double) getMaxHp() / (getExp() * getLevel())));
//        return Util.getRandom(base, (base + base / 10)); // base + 10% random

        var base = 0
        if (mob.getTemplateId() == FAKE_STRAW_SCARECROW) {
            // dummy
        } else {
            // sjonnie
            var hp = mob.getMaxHp()
            val fms: ForcedMobStat = mob.getForcedMobStat()
            val boss = mob.getMobInfo().isBoss()
            if (channel && !boss && mob.getMobInfo().getForcedMobStat() != null) {
                hp = (mob.getMobInfo().getForcedMobStat().getMaxHP()
                        * getBuffMultiplierFromRegion(mob.getField().getId() / 1000000)).toLong()
            }
            base = (fms.getLevel() / 2.0 * Math.pow(hp.toDouble(), 1 / 5.0)).toInt()
            if (!mob.isBuffed() && !channel && !boss) {
                base /= 10
            }
        }

        mobNxBaseAmounts[key] = base

        return base // base + 10% random
    }

    @JvmStatic
    fun getZakumArmNum(templateId: Int): Int {
        if (!isZakumArm(templateId)) {
            return -1
        }

        val ZAKUM_ARMS = 8

        if (templateId > BossConstants.EASY_ZAKUM_BODY && templateId <= BossConstants.EASY_ZAKUM_BODY + ZAKUM_ARMS) {
            return templateId - BossConstants.EASY_ZAKUM_BODY - 1
        }

        if (templateId > BossConstants.NORMAL_ZAKUM_BODY && templateId <= BossConstants.NORMAL_ZAKUM_BODY + ZAKUM_ARMS) {
            return templateId - BossConstants.NORMAL_ZAKUM_BODY - 1
        }

        if (templateId > BossConstants.HARD_ZAKUM_BODY && templateId <= BossConstants.HARD_ZAKUM_BODY + ZAKUM_ARMS) {
            return templateId - BossConstants.HARD_ZAKUM_BODY - 1
        }

        return -1
    }

    @JvmStatic
    fun alterMobRevive(mob: Mob): Mob {
        when (mob.getTemplateId()) {
            BossConstants.RANMARU_HARD_BODY_5 -> {
                // the only body 9421583 revives into: the data's finalmaxHP
                mob.setMaxHp(BossConstants.RANMARU_HARD_FINAL_HP.toLong())
                mob.setHp(BossConstants.RANMARU_HARD_FINAL_HP.toLong())
            }

            BossConstants.HORNTAIL_HARD -> {
                // the body takes its parts' damage, so it gets their total HP (the parts use finalmaxHP, the body has none)
                var hp = 0L
                for (part in BossConstants.CHAOS_HORNTAIL_HEAD_A..BossConstants.CHAOS_HORNTAIL_TAIL) {
                    hp += MobData.getMobInfoById(part).getForcedMobStat().getMaxHP()
                }
                mob.setMaxHp(hp)
                mob.setHp(hp)
            }
        }

        return mob
    }

    /**
     * The appear type a revive enters with: the dead mob's place (-3) as GMS v272 sends every revive, but for the
     * Chaos Horntail summon only Horntail itself takes it; its parts fade in (-2).
     */
    @JvmStatic
    fun reviveAppearType(deadTemplateId: Int, reviveTemplateId: Int): Byte =
        if (deadTemplateId == BossConstants.CHAOS_HORNTAIL_SUMMON && reviveTemplateId != BossConstants.HORNTAIL_HARD) {
            MobAppearType.REGEN
        } else {
            MobAppearType.REVIVED
        }

    @JvmStatic
    fun isDoNotReviveMob(templateId: Int): Boolean = templateId == BossConstants.RANMARU_HARD_DEAD_BODY ||
            templateId == BossConstants.RANMARU_NORMAL_DEAD_BODY ||
            // Handled in BlackCrescendoSlimeEvent
            templateId == BlackCrescendoSlimeEvent.BLACK_CRESCENDO_SLIME_1 ||
            templateId == BlackCrescendoSlimeEvent.BLACK_CRESCENDO_SLIME_2 ||
            templateId == BlackCrescendoSlimeEvent.BLACK_CRESCENDO_SLIME_3

    @JvmStatic
    fun isCantBuffMob(templateId: Int): Boolean = templateId == 9601709

    @JvmStatic
    fun isFriendlyMob(templateId: Int): Boolean = templateId == 9300902 //Spring Bunny for Moon Bunny PQ
}
