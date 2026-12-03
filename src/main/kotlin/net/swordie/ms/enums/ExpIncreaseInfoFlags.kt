package net.swordie.ms.enums

/**
 * Created on 1/25/2018.
 */
enum class ExpIncreaseInfoFlags(
    internal var v: Long
) {

    SelectedMobBonusExp(0x1L),
    PartyBonusPercentage(0x4L),
    PartyBonusExp(0x10L),
    WeddingBonusExp(0x20L),
    ItemBonusExp(0x40L),
    PremiumIPBonusExp(0x80L),
    RainbowWeekEventBonusExp(0x100L),
    BoomUpEventBonusExp(0x200L),
    PlusExpBuffBonusExp(0x400L),
    PsdBonusExpRate(0x800L),
    IndieBonusExp(0x1000L),
    RelaxBonusExp(0x2000L),
    InstallItemBonusExp(0x4000L),
    AswanWinnerBonusExp(0x8000L),
    ExpByIncExpR(0x10000L),
    ValuePackBonusExp(0x20000L),
    ExpByIncPQExpR(0x40000L),
    BaseAddExp(0x80000L),
    BloodAllianceBonusExp(0x100000L),
    FreezeHotEventBonusExp(0x200000L),
    RestField(0x400000L),
    UserHPRateBonusExp(0x800000L),
    FieldValueBonusExp(0x1000000L),
    MobKillBonusExp(0x2000000L),
    LiveEventBonusExp(0x4000000L),
    CantEncoding(0x8000000L),
    FieldBonusExp(0x10000000L),
    BigBangAttackBonusExp(0x20000000L),
    WorldGaugeBonusExp(0x40000000L),
    TestEverything((0x80000000UL).toLong()),
    GuildKnowhowBonusExp(0x100000000L),
    Empty(0x200000000L),
    SetItemBonusExp(0x400000000L),
    SetItemPartyBonusExp(0x800000000L),
    AbsoluteTasteBonusExp(0x1000000000L),
    SnowflakeRingBonusExp(0x2000000000L),
    AccumulatedHuntBonusExp(0x8000000000L);

    fun getVal(): Long = v
}
