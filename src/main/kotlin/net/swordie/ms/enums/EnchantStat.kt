package net.swordie.ms.enums

/**
 * Created on 1/25/2018.
 */
enum class EnchantStat(
    private val v: Int
) {

    PAD(0x1),
    MAD(0x2),
    STR(0x4),
    DEX(0x8),
    INT(0x10),
    LUK(0x20),
    DEF(0x40),
    MHP(0x100),
    MMP(0x200),
    JUMP(0x1000),
    SPEED(0x2000);

    fun getVal(): Int = v
    fun getEquipBaseStat(): EquipBaseStat? = when (this) {
        PAD -> EquipBaseStat.iPAD
        MAD -> EquipBaseStat.iMAD
        STR -> EquipBaseStat.iStr
        DEX -> EquipBaseStat.iDex
        INT -> EquipBaseStat.iInt
        LUK -> EquipBaseStat.iLuk
        DEF -> EquipBaseStat.iDEF
        MHP -> EquipBaseStat.iMaxHP
        MMP -> EquipBaseStat.iMaxMP
        JUMP -> EquipBaseStat.iJump
        SPEED -> EquipBaseStat.iSpeed
        else -> null
    }
    fun toUserString(): String = when (this) {
        PAD -> "W. ATT"
        MAD -> "M. ATT"
        STR -> "STR"
        DEX -> "DEX"
        INT -> "INT"
        LUK -> "LUK"
        DEF -> "DEF"
        MHP -> "HP"
        MMP -> "MP"
        JUMP -> "Jump"
        SPEED -> "Speed"
        else -> "what is this"
    }
    fun isAttackType(): Boolean = this == PAD || this == MAD
    fun isHpOrMp(): Boolean = this == MHP || this == MMP

    companion object {
        @JvmStatic
        fun getByEquipBaseStat(ebs: EquipBaseStat): EnchantStat? = when (ebs) {
            EquipBaseStat.iPAD -> PAD
            EquipBaseStat.iMAD -> MAD
            EquipBaseStat.iStr -> STR
            EquipBaseStat.iDex -> DEX
            EquipBaseStat.iInt -> INT
            EquipBaseStat.iLuk -> LUK
            EquipBaseStat.iDEF -> DEF
            EquipBaseStat.iMaxHP -> MHP
            EquipBaseStat.iMaxMP -> MMP
            EquipBaseStat.iJump -> JUMP
            EquipBaseStat.iSpeed -> SPEED
            else -> null
        }
    }
}
