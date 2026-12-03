package net.swordie.ms.enums

import net.swordie.ms.client.character.skills.Option
import net.swordie.ms.client.character.skills.info.ToBaseStat
import net.swordie.ms.client.character.Char as CChar
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat

/**
 * Created on 5/4/2018.
 */
enum class BaseStat(
) {

    unk,
    str,
    strR,
    dex,
    dexR,
    inte,
    intR,
    luk,
    lukR,
    mdf,
    pad,
    padR,
    mad,
    madR,
    pdd,
    pddR,
    mdd,
    mddR,
    mhp,
    mhpR,
    mmp,
    mmpR,
    cr,
    addCrOnBoss,
    crDmg,
    fd,
    damR,
    bd,
    nbd,
    ied,
    asr,
    ter,
    eleAttrResistance,
    acc,
    accR,
    eva,
    evaR,
    jump,
    speed,
    expR,
    comboKillOrbExpR,
    dropR,
    dropRMulti,
    mesoR,
    mesoG,
    mesoRMulti,
    booster,
    stance,
    mastery,
    damageOver,
    allStat,
    allStatR,
    hpRecovery,
    mpRecovery,
    incAllSkill,
    strLv,
    dexLv,
    intLv,
    lukLv,
    summonTimeR,
    buffTimeR,
    dotBuffTimeR,
    runeBuffTimerR,
    noCoolProp,
    reduceCooltimeR,
    reduceCooltime,
    costhpR,
    costmpR,
    costForceR,
    hpDrain,
    mpDrain,
    onHitHpRecoveryR,
    onHitMpRecoveryR,
    recoveryUp,
    mpconReduce,
    padLv,
    madLv,
    mhpLv,
    mmpLv,
    dmgReduce,
    dmgReduce_fixDmg,
    magicGuard,
    invincibleAfterRevive,
    shopDiscountR,
    pqShopDiscountR,
    ozBoostR,
    protectiveShield,
    deathPenaltyDurationDecR,
    arc,
    authForce;

    fun getRateVar(): BaseStat? = when (this) {
        str -> strR
        dex -> dexR
        inte -> intR
        luk -> lukR
        pad -> padR
        mad -> madR
        pdd -> pddR
        mdd -> mddR
        mhp -> mhpR
        mmp -> mmpR
        acc -> accR
        eva -> evaR
        else -> null
    }
    fun getLevelVar(): BaseStat? = when (this) {
        str -> strLv
        dex -> dexLv
        inte -> intLv
        luk -> lukLv
        pad -> padLv
        mad -> madLv
        mhp -> mhpLv
        mmp -> mmpLv
        else -> null
    }
    fun toStat(): Stat? = when (this) {
        str -> Stat.str
        dex -> Stat.dex
        inte -> Stat.inte
        luk -> Stat.luk
        mhp -> Stat.mhp
        mmp -> Stat.mmp
        else -> null
    }
    fun getAllStatVar(): BaseStat? = when (this) {
        str, dex, inte, luk -> allStat
        strR, dexR, intR, lukR -> allStatR
        else -> null
    }
    fun isNonAdditiveStat(): Boolean = this == fd || this == ied
    fun isLevelStat(): Boolean = this == strLv || this == dexLv || this == intLv || this == lukLv || this == padLv || this == madLv || this == mhpLv || this == mmpLv
    fun getMaxByEquips(chr: CChar): Int = 0

    companion object {
        @JvmStatic
        fun getFromStat(s: Stat): BaseStat = when (s) {
            Stat.str -> str
            Stat.dex -> dex
            Stat.inte -> inte
            Stat.luk -> luk
            Stat.mhp -> mhp
            Stat.mmp -> mmp
            else -> unk
        }
        @JvmStatic
        fun getFromCTS(chr: CChar, ctsArg: CharacterTemporaryStat, o: Option): Map<BaseStat, Int> {
        val stats = mutableMapOf<BaseStat, Int>()
        when (ctsArg) {
                CharacterTemporaryStat.IndiePAD, CharacterTemporaryStat.PyramidBonusDamageBuff -> stats[pad] = o.nOption
                CharacterTemporaryStat.EPAD, CharacterTemporaryStat.PAD, CharacterTemporaryStat.BlessingArmorIncPAD, CharacterTemporaryStat.HayatoPAD -> stats[pad] = o.nOption
                CharacterTemporaryStat.IndieMAD, CharacterTemporaryStat.BlessOfDarkness -> stats[mad] = o.nOption
                CharacterTemporaryStat.MAD, CharacterTemporaryStat.EMAD, CharacterTemporaryStat.HakuBlessing -> stats[mad] = o.nOption
                CharacterTemporaryStat.IndieDEF -> stats[pdd] = o.nOption
                CharacterTemporaryStat.DEF, CharacterTemporaryStat.EPDD -> stats[pdd] = o.nOption
                CharacterTemporaryStat.HowlingAttackDamage, CharacterTemporaryStat.BeastFormDamageUp -> stats[padR] = o.nOption
                CharacterTemporaryStat.IndiePADR -> stats[padR] = o.nOption
                CharacterTemporaryStat.IndieMADR -> stats[madR] = o.nOption
                CharacterTemporaryStat.IndiePDDR -> stats[pddR] = o.nOption
                CharacterTemporaryStat.IndieMHP -> stats[mhp] = o.nOption
                CharacterTemporaryStat.IndieMHPR, CharacterTemporaryStat.MaxHP, CharacterTemporaryStat.IncMaxHP, CharacterTemporaryStat.BeastFormMaxHP, CharacterTemporaryStat.HayatoHPR -> stats[mhpR] = o.nOption
                CharacterTemporaryStat.IndieMMP -> stats[mmp] = o.nOption
                CharacterTemporaryStat.MaxMP, CharacterTemporaryStat.IncMaxMP -> stats[mmpR] = o.nOption
                CharacterTemporaryStat.IndieMMPR -> stats[mmpR] = o.nOption
                CharacterTemporaryStat.IndieACC -> stats[acc] = o.nOption
                CharacterTemporaryStat.ACC -> stats[acc] = o.nOption
                CharacterTemporaryStat.ACCR -> stats[accR] = o.nOption
                CharacterTemporaryStat.IndieEVA -> stats[eva] = o.nOption
                CharacterTemporaryStat.EVA -> stats[eva] = o.nOption
                CharacterTemporaryStat.IndieEVAR -> stats[evaR] = o.nOption
                CharacterTemporaryStat.EVAR, CharacterTemporaryStat.RWMovingEvar -> stats[evaR] = o.nOption
                CharacterTemporaryStat.Speed -> stats[speed] = o.nOption
                CharacterTemporaryStat.IndieSpeed -> stats[speed] = o.nOption
                CharacterTemporaryStat.IndieJump -> stats[jump] = o.nOption
                CharacterTemporaryStat.Jump -> stats[jump] = o.nOption
                CharacterTemporaryStat.IndieAllStat -> stats[str] = o.nOption
                CharacterTemporaryStat.IndieDodgeCriticalTime, CharacterTemporaryStat.IndieCr -> stats[cr] = o.nOption
                CharacterTemporaryStat.CriticalGrowing -> stats[crDmg] = o.xOption
                CharacterTemporaryStat.EnrageCr, CharacterTemporaryStat.CriticalBuff, CharacterTemporaryStat.ItemCritical, CharacterTemporaryStat.HayatoCr -> stats[cr] = o.nOption
                CharacterTemporaryStat.SharpEyes -> stats[cr] = o.xOption
                CharacterTemporaryStat.Enrage -> stats[fd] = o.xOption
                CharacterTemporaryStat.EnrageCrDamMin, CharacterTemporaryStat.SoulGazeCriDamR, CharacterTemporaryStat.BullsEye, CharacterTemporaryStat.IndieCrDmg -> stats[crDmg] = o.nOption
                CharacterTemporaryStat.HolySymbol -> stats[dropR] = o.sOption
                CharacterTemporaryStat.ExpBuffRate -> stats[expR] = (if (o.rOption < 0 && o.nOption >= 100) o.nOption - 100 else o.nOption)
                CharacterTemporaryStat.CarnivalExp, CharacterTemporaryStat.PlusExpRate, CharacterTemporaryStat.IndieEXP, CharacterTemporaryStat.IndieRelaxEXP -> stats[expR] = o.nOption
                CharacterTemporaryStat.IndieBooster, CharacterTemporaryStat.Booster, CharacterTemporaryStat.PartyBooster, CharacterTemporaryStat.HayatoBooster -> stats[booster] = o.nOption
                CharacterTemporaryStat.STR -> stats[str] = o.nOption
                CharacterTemporaryStat.IndieSTR -> stats[str] = o.nOption
                CharacterTemporaryStat.IndieDEX -> stats[dex] = o.nOption
                CharacterTemporaryStat.IndieINT -> stats[inte] = o.nOption
                CharacterTemporaryStat.IndieLUK -> stats[luk] = o.nOption
                CharacterTemporaryStat.BasicStatUp, CharacterTemporaryStat.IndieStatR, CharacterTemporaryStat.IndieAllStatR -> stats[strR] = o.nOption
                CharacterTemporaryStat.DEXR -> stats[dexR] = o.nOption
                CharacterTemporaryStat.IndieDamR -> stats[damR] = o.nOption
                CharacterTemporaryStat.DamR, CharacterTemporaryStat.BattoujutsuAdvance -> stats[damR] = o.nOption
                CharacterTemporaryStat.IndieMDF -> stats[mdf] = o.nOption
                CharacterTemporaryStat.IndiePMdR -> stats[fd] = o.nOption
                CharacterTemporaryStat.IndieAsrR -> stats[asr] = o.nOption
                CharacterTemporaryStat.AsrR, CharacterTemporaryStat.AsrRByItem, CharacterTemporaryStat.IncAsrR -> stats[asr] = o.nOption
                CharacterTemporaryStat.IndieTerR -> stats[ter] = o.nOption
                CharacterTemporaryStat.TerR, CharacterTemporaryStat.IncTerR -> stats[ter] = o.nOption
                CharacterTemporaryStat.IndieNBDR -> stats[nbd] = o.nOption
                CharacterTemporaryStat.HayatoBoss, CharacterTemporaryStat.IndieBDR, CharacterTemporaryStat.Preparation, CharacterTemporaryStat.BdR -> stats[bd] = o.nOption
                CharacterTemporaryStat.Stance, CharacterTemporaryStat.IndieStance -> stats[stance] = o.nOption
                CharacterTemporaryStat.IndieIgnoreMobpdpR -> stats[ied] = o.nOption
                CharacterTemporaryStat.AdvancedBless -> stats[pad] = o.nOption
                CharacterTemporaryStat.DropRIncrease, CharacterTemporaryStat.DropRate, CharacterTemporaryStat.IndiePartyDrop, CharacterTemporaryStat.IndieDropPer, CharacterTemporaryStat.ItemUpByItem -> stats[dropR] = o.nOption
                CharacterTemporaryStat.MesoUp, CharacterTemporaryStat.MesoUpByItem -> stats[mesoR] = o.nOption
                CharacterTemporaryStat.EMHP -> stats[mhp] = o.nOption
                CharacterTemporaryStat.EMMP -> stats[mmp] = o.nOption
                CharacterTemporaryStat.IndieScriptBuff -> stats[buffTimeR] = o.nOption
                CharacterTemporaryStat.RhoAias, CharacterTemporaryStat.DamageReduce, CharacterTemporaryStat.DamAbsorbShield, CharacterTemporaryStat.Jinsoku, CharacterTemporaryStat.AngelicBursterSoulResonance -> stats[dmgReduce] = o.nOption
                CharacterTemporaryStat.IndieHitDamageInclHPR -> stats[dmgReduce_fixDmg] = -o.nOption
                CharacterTemporaryStat.IndieDamReduceR -> stats[dmgReduce] = o.nOption
                CharacterTemporaryStat.IndieDrainHP -> stats[hpDrain] = o.nOption
                CharacterTemporaryStat.ComboDrain -> stats[hpDrain] = o.nOption
                CharacterTemporaryStat.ManaReflection -> stats[costmpR] = o.xOption
                CharacterTemporaryStat.MagicGuard -> stats[magicGuard] = o.nOption
                CharacterTemporaryStat.ElementalReset -> stats[eleAttrResistance] = o.nOption
                CharacterTemporaryStat.IndieCooltimeReduce -> stats[reduceCooltimeR] = o.nOption
                CharacterTemporaryStat.ComboCounter -> ToBaseStat.comboCounter(chr, o, stats)
                CharacterTemporaryStat.BowMasterConcentration -> ToBaseStat.focusedFury(chr, o, stats)
                CharacterTemporaryStat.IndieArcaneForce -> stats[arc] = o.nOption
                CharacterTemporaryStat.PowerTransferGauge -> ToBaseStat.transferPowerGauge(chr, o, stats)
                CharacterTemporaryStat.ElementalCharge -> stats[damR] = o.zOption
                CharacterTemporaryStat.BlessingArmor -> stats[dmgReduce_fixDmg] = o.yOption
                CharacterTemporaryStat.UnityOfPower -> stats[crDmg] = o.nOption * 10
                CharacterTemporaryStat.KillingPoint -> stats[pad] = o.nOption * 10
                CharacterTemporaryStat.ProtectiveShield, CharacterTemporaryStat.BlitzShield, CharacterTemporaryStat.IndieProtectiveShield -> stats[protectiveShield] = o.nOption
                CharacterTemporaryStat.Dice -> ToBaseStat.rollDice(chr, o, stats)
                CharacterTemporaryStat.FinalCut -> stats[fd] = o.nOption - 100
                CharacterTemporaryStat.AddAttackCount -> ToBaseStat.ignisRoar(chr, o, stats)
                CharacterTemporaryStat.BlessEnsenble -> ToBaseStat.blessEnsemble(chr, o, stats)
                CharacterTemporaryStat.DotBasedBuff -> ToBaseStat.elementalDrain(chr, o, stats)
                else -> Unit
        }
        return stats
        }
        @JvmStatic
        fun getBaseStatByName(statName: String): BaseStat? = when (statName) {
            else -> null
        }
        @JvmField
        val mainStats: List<BaseStat> = listOf(str, dex, inte, luk)

        @JvmStatic
        fun getMainStats(): List<BaseStat> = mainStats
        @JvmField
        val mainStatsR: List<BaseStat> = listOf(strR, dexR, intR, lukR)

        @JvmStatic
        fun getMainStatsPerc(): List<BaseStat> = mainStatsR
    }
}
