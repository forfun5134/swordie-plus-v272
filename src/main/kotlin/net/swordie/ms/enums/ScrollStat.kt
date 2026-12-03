package net.swordie.ms.enums

/**
 * Created on 1/9/2018.
 */
enum class ScrollStat(
) {

    success,
    incSTR,
    incDEX,
    incINT,
    incLUK,
    incPAD,
    incMAD,
    incPDD,
    incMDD,
    incACC,
    incEVA,
    incMHP,
    incMMP,
    incSpeed,
    incJump,
    incIUC,
    incPERIOD,
    incReqLevel,
    reqRUC,
    randOption,
    randStat,
    tuc,
    speed,
    forceUpgrade,
    cursed,
    maxSuperiorEqp,
    noNegative,
    incRandVol,
    reqEquipLevelMax,
    createType,
    optionType,
    recover,
    reset,
    perfectReset,
    incAllStat,
    incMHPr,
    incMMPr,
    nbdR;

    fun getEquipStat(): EquipBaseStat? = when (this) {
        incSTR -> EquipBaseStat.iStr
        incDEX -> EquipBaseStat.iDex
        incINT -> EquipBaseStat.iInt
        incLUK -> EquipBaseStat.iLuk
        incPAD -> EquipBaseStat.iPAD
        incMAD -> EquipBaseStat.iMAD
        incPDD -> EquipBaseStat.iDEF
        incMHP -> EquipBaseStat.iMaxHP
        incMMP -> EquipBaseStat.iMaxMP
        incSpeed, speed -> EquipBaseStat.iSpeed
        incJump -> EquipBaseStat.iJump
        incReqLevel -> EquipBaseStat.iReduceReq
        else -> null
    }
    fun getBaseStat(): BaseStat? = when (this) {
        incSTR -> BaseStat.str
        incDEX -> BaseStat.dex
        incINT -> BaseStat.inte
        incLUK -> BaseStat.luk
        incPAD -> BaseStat.pad
        incMAD -> BaseStat.mad
        incPDD -> BaseStat.pdd
        incMDD -> BaseStat.mdd
        incACC -> BaseStat.acc
        incEVA -> BaseStat.eva
        incMHP -> BaseStat.mhp
        incMMP -> BaseStat.mmp
        incSpeed -> BaseStat.speed
        incJump -> BaseStat.jump
        incAllStat -> BaseStat.allStat
        incMHPr -> BaseStat.mhpR
        incMMPr -> BaseStat.mmpR
        nbdR -> BaseStat.nbd
        else -> null
    }

    companion object {
        @JvmStatic
        fun getScrollStatByString(name: String): ScrollStat? = values().firstOrNull { it.name.equals(name, ignoreCase = true) }
        @JvmStatic
        fun getRandStats(): Array<EquipBaseStat> = arrayOf(
            EquipBaseStat.iStr, EquipBaseStat.iDex, EquipBaseStat.iInt, EquipBaseStat.iLuk,
            EquipBaseStat.iMaxHP, EquipBaseStat.iMaxMP, EquipBaseStat.iPAD, EquipBaseStat.iMAD, EquipBaseStat.iDEF,
        )
    }
}
