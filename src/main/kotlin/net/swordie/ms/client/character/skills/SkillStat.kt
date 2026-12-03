package net.swordie.ms.client.character.skills

import net.swordie.ms.enums.BaseStat

/**
 * The stat keys a skill's level data can carry (`lv`, `pad`, `mhpR`, ...).
 *
 * [getBaseStat] folds the ones that mean a character stat into [BaseStat]; keys that feed none return null, which is
 * what the Java `switch` fell through to.
 */
enum class SkillStat {
    x,
    y,
    z,
    q,
    s,
    u,
    w,
    attackCount,
    damage,
    mpCon,
    mobCount,
    damAbsorbShieldR,
    pddX,
    mhpR,
    psdJump,
    speedMax,
    stanceProp,
    psdSpeed,
    lv2mhp,
    forceCon,
    cooltime,
    indieAsrR,
    indiePad,
    indieMad,
    indiePdd,
    indieMdd,
    indieTerR,
    indieEva,
    indieAcc,
    indieBooster,
    indieSpeed,
    indieJump,
    range,
    time,
    cooltimeMS,
    subTime,
    strX,
    padX,
    bdR,
    damR,
    ignoreMobpdpR,
    mobCountDamR, // damR added to skill for each target fewer than the skill's max targets
    actionSpeed,
    mastery,
    v,
    terR,
    mddX,
    asrR,
    MDF, // MP for non-MP jobs, (Zero, DS, Kanna)
    cr,
    prop,
    ballCount,
    t,
    dotInterval,
    dotTime,
    criticaldamageMin,
    criticaldamageMax,
    dot,
    ballDelay,
    ballDelay1,
    pdR,
    dexX,
    mmpR,
    madR,
    lukX,
    intX,
    hcProp,
    hcCooltime,
    hcTime,
    subProp,
    mp,
    hcHp,
    hp,
    indieCr,
    indieDamR,
    mhpX,
    targetPlus, // Multi-Mob Attacks get additional targets
    damPlus,
    ar,
    madX,
    selfDestruction,
    selfDestructionPlus,
    pddR,
    mddR,
    speed,
    evaX,
    accX,
    onActive,
    jump,
    summonCount,
    acc,
    eva,
    epdd,
    emdd,
    indieMmp,
    indieMhp,
    pdd,
    mdd,
    bulletCount,
    mdd2pdd,
    lv2mmp,
    indiePddR,
    epad,
    attackDelay,
    mdR,
    hcSubTime,
    mad,
    damageToBoss,
    coolTimeR,
    w2,
    u2,
    s2,
    q2,
    v2,
    mesoR,
    dropR,
    expR,
    indieExp,
    indiePadR,
    indieMadR,
    hcSummonHp,
    er,
    indieMhpR,
    indieBDR,
    ppRecovery,
    ballDelay0,
    ballDelay2,
    bulletConsume,
    ignoreMobDamR,
    indieStance,
    dotSuperpos,
    dotTickDamR,
    ppCon,
    ppReq,
    indiePMdR,
    bufftimeR,
    hpCon,
    areaDotCount,
    hcSubProp,
    costmpR,
    MDamageOver,
    variableRect, // null val
    attackPoint, // null val
    property, // null val
    emad,
    ballDelay3,
    emhp,
    mpConReduce,
    indieMmpR,
    indieIgnoreMobpdpR,
    gauge,
    fixdamage,
    hpRCon,
    padR,
    hcReflect,
    reduceForceR,
    timeRemainEffect,
    dex,
    killRecoveryR,
    accR,
    emmp,
    powerCon,
    mmpX,
    epCon,
    kp,
    a,
    ignoreCounter,
    action,
    evaR,
    damageTW3,
    damageTW2,
    damageTW4,
    pad,
    indieAllStat,
    indieSTR,
    indieDEX,
    indieINT,
    indieLUK,
    bulletSpeed,
    morph,
    itemConsume,
    nbdR, // Non-Boss Dmg Rate
    psdIncMaxDam,
    strFX,
    dexFX,
    lukFX,
    intFX,
    hpFX,
    pdd2mdd,
    acc2mp,
    eva2hp,
    str2dex,
    dex2str,
    int2luk,
    luk2int,
    luk2dex,
    dex2luk,
    lv2pad,
    lv2mad,
    tdR, // (Inner Ability) Damage to Towers
    minionDeathProp, // (Inner Ability) Insta-Kill on Mobs in Supply Mode
    abnormalDamR, // xtra damR on asr Targets
    acc2dam,
    pdd2dam,
    mdd2dam,
    pdd2mdx,
    mdd2pdx,
    nocoolProp, // chance to skip cooltimes
    passivePlus, // passive skills +1 level
    mpConEff,
    lv2damX,
    summonTimeR, // Summon Duration
    expLossReduceR,
    onHitHpRecoveryR,
    onHitMpRecoveryR,
    pdr,
    mhp2damX,
    mmp2damX,
    finalAttackDamR, // addition dmg from FA attacks
    guardProp,
    mob, // null val
    extendPrice,
    priceUnit,
    period,
    price,
    reqGuildLevel,
    mileage,
    disCountR,
    pqPointR,
    mesoG, // Bonus Meso (per monster drop)  (in mesos)
    itemUpgradeBonusR, // Reg Scroll & ST success rate +  %
    itemCursedProtectR, // Item Save chance  %
    itemTUCProtectR, // Upgrade Save Chance for reg scrolls & ST
    igpCon,
    gpCon,
    iceGageCon,
    PVPdamage,
    lv2str,
    lv2dex,
    lv2int,
    lv2luk,
    orbCount,
    dotHealHPPerSecondR,
    ballDelay6,
    ballDelay7,
    ballDelay4,
    ballDelay5,
    ballDamage,
    ballAttackCount,
    ballMobCount,
    delay,
    strR,
    dexR,
    intR,
    lukR,
    OnActive,
    PVPdamageX,
    indieMDF,
    soulmpCon,
    prob,
    indieMddR,
    indieDrainHP,
    trembling,
    incMobRateDummy,
    fixCoolTime,
    indieForceSpeed,
    indieForceJump,
    itemCon,
    itemConNo,
    criticalDamage,
    nS,
    cancelableTime,
    indieCooltimeReduce,
    indieEvaR,
    indieStatRBasic,
    indieCD,
    indieNotDamaged,
    indieDamReduceR,
    updatableTime,
    damR_5th,
    targetPlus_5th,
    mpRCon,
    cdPerM,
    expRPerM,
    mesoAmountUp,
    IncArcaneForce,
    arcX,
    indiePowerGuard,
    criticaldamage,
    atGauge1Con, // charm power cost
    atGauge2Con, // scroll power cost
    atGauge2Inc, // scroll power inc
    atSkillType, // Ho Young element
    ndTime, // invincibility/holding time in ms (v265 classes); last, so older skills.dat ordinals stay valid
    basicStatUp, // v265 Maple Warrior and the like: AP-invested stats +%
    w3,
    w4,
    s5,
    s3,
    dummyStr,
    dummyStr2,
    dummyStr3,
    dummyStr4,
    dummyStr5,
    dummyStr6,
    indieNBDR,
    unleashCooltime,

    ;

    /** Whether the value is a percentage-per-mille rather than a flat number. */
    fun isPerM(): Boolean = when (this) {
        cdPerM, expRPerM -> true
        else -> false
    }

    /** The character stat this key feeds, or null when it feeds none. */
    fun getBaseStat(): BaseStat? = when (this) {
            pddX, mdd2pdd, pdd, epdd,
            indiePdd,
            -> BaseStat.pdd
            pddR, indiePddR,
            -> BaseStat.pddR
            mddX, pdd2mdd, emdd, mdd,
            indieMdd,
            -> BaseStat.mdd
            mddR, indieMddR,
            -> BaseStat.mddR
            lv2mhp,
            -> BaseStat.mhpLv
            mhpX, emhp, indieMhp, hcHp,
            eva2hp, hpFX,
            -> BaseStat.mhp
            mhpR, indieMhpR,
            -> BaseStat.mhpR
            lv2mmp,
            -> BaseStat.mmpLv
            mmpX, indieMmp, emmp,
            -> BaseStat.mmp
            mmpR, indieMmpR,
            -> BaseStat.mmpR
            psdSpeed, speed, indieForceSpeed, indieSpeed,
            -> BaseStat.speed
            psdJump, indieForceJump, indieJump, jump,
            -> BaseStat.jump
            stanceProp, indieStance,
            -> BaseStat.stance
            asrR, indieAsrR,
            -> BaseStat.asr
            pad, padX, indiePad, epad,
            -> BaseStat.pad
            lv2pad,
            -> BaseStat.padLv
            padR, indiePadR,
            -> BaseStat.padR
            indieMad, mad, madX, emad,
            -> BaseStat.mad
            lv2mad,
            -> BaseStat.madLv
            madR, indieMadR,
            -> BaseStat.madR
            indieTerR, terR,
            -> BaseStat.ter
            indieEva, eva,
            -> BaseStat.eva
            er, evaR, indieEvaR,
            -> BaseStat.evaR
            indieBooster, actionSpeed,
            -> BaseStat.booster
            mastery,
            -> BaseStat.mastery
            strFX, strX, dex2str, indieSTR,
            -> BaseStat.str
            lv2str,
            -> BaseStat.strLv
            strR,
            -> BaseStat.strR
            dex, dexFX, dexX, luk2dex,
            str2dex, indieDEX,
            -> BaseStat.dex
            lv2dex,
            -> BaseStat.dexLv
            dexR,
            -> BaseStat.dexR
            intFX, intX, luk2int, indieINT,
            -> BaseStat.inte
            lv2int,
            -> BaseStat.intLv
            intR,
            -> BaseStat.intR
            lukFX, lukX, dex2luk, int2luk,
            indieLUK,
            -> BaseStat.luk
            lv2luk,
            -> BaseStat.lukLv
            lukR,
            -> BaseStat.lukR
            indiePMdR, pdR, mdR,
            -> BaseStat.fd
            indieDamR, damR,
            -> BaseStat.damR
            bdR, indieBDR,
            -> BaseStat.bd
            ignoreMobpdpR, indieIgnoreMobpdpR,
            -> BaseStat.ied
            indieAllStat,
            -> BaseStat.allStat
            criticaldamageMin, criticaldamageMax, criticaldamage, cdPerM,
            -> BaseStat.crDmg
            cr, indieCr, criticalDamage,
            -> BaseStat.cr
            expR, indieExp, expRPerM,
            -> BaseStat.expR
            dropR,
            -> BaseStat.dropR
            mesoR,
            -> BaseStat.mesoR
            mesoG,
            -> BaseStat.mesoG
            hp,
            -> BaseStat.hpRecovery
            mp,
            -> BaseStat.mpRecovery
            bufftimeR,
            -> BaseStat.buffTimeR
            summonTimeR,
            -> BaseStat.summonTimeR
            indieCooltimeReduce, coolTimeR,
            -> BaseStat.reduceCooltimeR
            damAbsorbShieldR, ignoreMobDamR, indiePowerGuard,
            -> BaseStat.dmgReduce
            costmpR,
            -> BaseStat.costmpR
            reduceForceR,
            -> BaseStat.costForceR
            nbdR,
            -> BaseStat.nbd
            disCountR,
            -> BaseStat.shopDiscountR
            pqPointR,
            -> BaseStat.pqShopDiscountR
            nocoolProp,
            -> BaseStat.noCoolProp
            onHitHpRecoveryR,
            -> BaseStat.onHitHpRecoveryR
            onHitMpRecoveryR,
            -> BaseStat.onHitMpRecoveryR
            expLossReduceR,
            -> BaseStat.deathPenaltyDurationDecR
        else -> null
    }

    companion object {
        @JvmStatic
        fun getSkillStatByString(s: String?): SkillStat? = entries.firstOrNull { it.toString() == s }
    }
}
