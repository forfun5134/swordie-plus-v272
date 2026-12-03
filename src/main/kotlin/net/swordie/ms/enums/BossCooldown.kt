package net.swordie.ms.enums

import net.swordie.ms.constants.BossConstants
import net.swordie.ms.constants.OzConstants
import net.swordie.ms.util.ResetClock
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters

enum class BossCooldown(
    private val limit: Limit,
    private val group: String?,
    @Suppress("UNUSED_PARAMETER") vararg templateIds: Int
) {

    ZakumEasy(Limit.DAILY, "Zakum", BossConstants.EASY_ZAKUM_BODY),
    HorntailEasy(Limit.DAILY, "Horntail", BossConstants.HORNTAIL_EASY),
    ScarlionTarga(Limit.DAILY, null, 9420544, 9420549),
    MagnusEasy(Limit.DAILY, "Magnus", BossConstants.EASY_MAGNUS_TEMPLATE),
    CygnusEasy(Limit.DAILY, "Cygnus"),
    VonLeonEasy(Limit.DAILY, "VonLeon", BossConstants.VON_LEON_EASY),
    ArkariumEasy(Limit.DAILY, "Arkarium", BossConstants.ARKARIUM_EASY),
    PapulatusEasy(Limit.DAILY, "Papulatus", BossConstants.PAPULATUS_EASY_P2),
    LucidEasy(Limit.WEEKLY, "Lucid", BossConstants.LUCID_REWARD_BOX_EASY),
    WillEasy(Limit.WEEKLY, "Will", BossConstants.EASY_WILL_P3, BossConstants.WILL_MIRROR[0]),
    Hilla(Limit.DAILY, null, 8870000),
    Horntail(Limit.DAILY, "Horntail", BossConstants.HORNTAIL_NORMAL),
    Zakum(Limit.DAILY, "Zakum", 8800002),
    VonLeon(Limit.DAILY, "VonLeon", BossConstants.VON_LEON_NORMAL),
    PinkBean(Limit.DAILY, null, BossConstants.PINK_BEAN + 1),
    Queen(Limit.DAILY, null, BossConstants.CRIMSON_QUEEN_NORMAL_BOX),
    Pierre(Limit.DAILY, null, BossConstants.PIERRE_NORMAL_BOX),
    VonBon(Limit.DAILY, null, BossConstants.VON_BON_NORMAL),
    Vellum(Limit.DAILY, null, BossConstants.VELLUM_NORMAL),
    Ranmaru(Limit.DAILY, "Ranmaru", BossConstants.RANMARU_NORMAL_BODY),
    Arkarium(Limit.DAILY, "Arkarium", 8860000),
    Magnus(Limit.DAILY, "Magnus", 8880002),
    Cygnus(Limit.DAILY, "Cygnus", 8850011),
    Gollux(Limit.DAILY, null, BossConstants.GOLLUX_REWARD_EASY, BossConstants.GOLLUX_REWARD_NORMAL, BossConstants.GOLLUX_REWARD_HARD, BossConstants.GOLLUX_REWARD_HELL),
    Papulatus(Limit.DAILY, "Papulatus", 8500012),
    Lotus(Limit.WEEKLY, "Lotus", 8950002, BossConstants.lotusV265Core(0)),
    Damien(Limit.WEEKLY, "Damien", 8880111),
    Lucid(Limit.WEEKLY, "Lucid", 8880167),
    Will(Limit.WEEKLY, "Will", BossConstants.WILL_P3, BossConstants.WILL_MIRROR[1]),
    VerusHilla(Limit.WEEKLY, "VerusHilla", BossConstants.VERUS_HILLA),
    Gloom(Limit.WEEKLY, "Gloom", 8644650),
    Darknell(Limit.WEEKLY, "Darknell", BossConstants.DARKNELL_NORMAL),
    OmniCln(Limit.DAILY, null, BossConstants.OMNI_CLN),
    ZakumHard(Limit.WEEKLY, null, 8800102),
    HillaHard(Limit.DAILY, null, 8870100),
    HorntailHard(Limit.DAILY, "Horntail", 8810118, 8810122),
    VonLeonHard(Limit.DAILY, "VonLeon", BossConstants.VON_LEON_HARD),
    PinkBeanHard(Limit.DAILY, null, BossConstants.CHAOS_PINK_BEAN_P2),
    QueenHard(Limit.WEEKLY, null, BossConstants.CRIMSON_QUEEN_CHAOS_BOX),
    PierreHard(Limit.WEEKLY, null, BossConstants.PIERRE_CHAOS_BOX),
    VonBonHard(Limit.WEEKLY, null, BossConstants.VON_BON_CHAOS),
    VellumHard(Limit.WEEKLY, null, BossConstants.VELLUM_CHAOS),
    RanmaruHard(Limit.DAILY, "Ranmaru", BossConstants.RANMARU_HARD_BODY_5),
    MagnusHard(Limit.WEEKLY, null, 8880000),
    PapulatusHard(Limit.WEEKLY, null, 8500022),
    LotusHard(Limit.WEEKLY, "Lotus", 8950102, BossConstants.lotusV265Core(1)),
    LotusExtreme(Limit.WEEKLY, "Lotus", BossConstants.lotusV265Core(2)),
    Dorothy(Limit.DAILY, null, OzConstants.DOROTHY),
    DamienHard(Limit.WEEKLY, "Damien", 8880101),
    LucidHard(Limit.WEEKLY, "Lucid", 8880177),
    WillHard(Limit.WEEKLY, "Will", BossConstants.HARD_WILL_P3, BossConstants.WILL_MIRROR[2]),
    VerusHillaHard(Limit.WEEKLY, "VerusHilla", BossConstants.VERUS_HILLA_HARD),
    GloomHard(Limit.WEEKLY, "Gloom", BossConstants.GLOOM_HARD),
    DarknellHard(Limit.WEEKLY, "Darknell", BossConstants.DARKNELL_HARD),
    BlackMage(Limit.MONTHLY, null),
    GuardianAngelSlime(Limit.WEEKLY, "GuardianAngelSlime", BossConstants.GUARDIAN_ANGEL_SLIME_NORMAL_MOB, BossConstants.GUARDIAN_ANGEL_SLIME_NORMAL_CHEST),
    GuardianAngelSlimeChaos(Limit.WEEKLY, "GuardianAngelSlime", BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS_MOB, BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS_CHEST),
    Seren(Limit.WEEKLY, "Seren", BossConstants.serenMob(0, BossConstants.SEREN_TREASURE_CHEST)),
    SerenHard(Limit.WEEKLY, "Seren", BossConstants.serenMob(1, BossConstants.SEREN_TREASURE_CHEST)),
    SerenExtreme(Limit.WEEKLY, "Seren", BossConstants.serenMob(2, BossConstants.SEREN_TREASURE_CHEST)),
    Akechi(Limit.WEEKLY, null, BossConstants.AKECHI),
    Kalos(Limit.WEEKLY, null, *BossConstants.KALOS_CHEST),
    Kaling(Limit.WEEKLY, null, *BossConstants.getKalingChests()),
    FirstAdversary(Limit.WEEKLY, null, *BossConstants.chestsOf(BossConstants.ADVERSARY_BASE, 15)),
    Limbo(Limit.WEEKLY, null, *BossConstants.chestsOf(BossConstants.LIMBO_BASE, 34)),
    Baldrix(Limit.WEEKLY, null, *BossConstants.chestsOf(BossConstants.BALDRIX_BASE, 24)),
    MaleficStar(Limit.WEEKLY, null, *BossConstants.chestsOf(BossConstants.MALEFIC_BASE, BossConstants.MALEFIC_CHEST)),
    Jupiter(Limit.WEEKLY, null, *BossConstants.chestsOf(BossConstants.JUPITER_BASE, BossConstants.JUPITER_CHEST)),
    Kai(Limit.WEEKLY, null, *BossConstants.chestsOf(BossConstants.KAI_BASE, BossConstants.KAI_CHEST)),
    Mayrin(Limit.WEEKLY, null, 8882110, 8882210);

    /** How often a clear counts: GMS resets daily at 00:00 UTC, weekly on Thursday 00:00 UTC, monthly on the 1st. */
    enum class Limit {
        DAILY, WEEKLY, MONTHLY;

        /** The longest a weekly or monthly boss fight runs (GMS v272). */
        @JvmField
        val WEEKLY_FIGHT_SECONDS: Int = 20 * 60

        /** The clock a fight of this kind runs on: a daily boss keeps its own, a weekly or monthly one is cut to WEEKLY_FIGHT_SECONDS. */
        fun fightSeconds(seconds: Int): Int =
            if (this == DAILY) seconds else Math.min(seconds, WEEKLY_FIGHT_SECONDS)
    }

    /** The template ids that count as a clear of this boss (the Java stores them in a Set). */
    val templateIdSet: Set<Int> = templateIds.toSet()

    fun getLimit(): Limit = limit

    /** The difficulties GMS counts as one clear share a group (a boss without one counts alone). */
    fun getGroup(): String = group ?: this.name

    fun sharesWith(other: BossCooldown?): Boolean = other != null && getGroup() == other.getGroup()

    /** When the clear made now stops counting: the next daily/weekly/monthly reset after [now]. */
    fun nextResetMillis(now: Long): Long {
        val t = ResetClock.dayOf(now)
        val next = when (limit) {
            Limit.DAILY -> t.plusDays(1)
            Limit.WEEKLY -> t.with(TemporalAdjusters.next(DayOfWeek.THURSDAY))
            Limit.MONTHLY -> t.withDayOfMonth(1).plusMonths(1)
        }
        return ResetClock.startOfDay(next)
    }

    fun getTemplateIds(): Set<Int> = templateIdSet

    companion object {
        @JvmStatic
        fun byTemplateId(templateId: Int): BossCooldown? = values().firstOrNull { templateId in it.templateIdSet }
    }
}
