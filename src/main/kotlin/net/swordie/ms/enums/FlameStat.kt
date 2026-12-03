package net.swordie.ms.enums

/**
 * Created on 28/8/2018.
 */
enum class FlameStat(
    internal var v: Int,
    internal var exGrade: Int
) {

    STR(0, 0),
    DEX(1, 1),
    INT(2, 2),
    LUK(3, 3),
    STRDEX(4, 4),
    STRINT(5, 5),
    STRLUK(6, 6),
    DEXINT(7, 7),
    DEXLUK(8, 8),
    INTLUK(9, 9),
    Attack(10, 17),
    MagicAttack(11, 18),
    Defense(12, 13),
    MaxHP(13, 10),
    MaxMP(14, 11),
    Speed(15, 19),
    Jump(16, 20),
    AllStats(17, 24),
    BossDamage(18, 21),
    Damage(19, 23),
    LevelReduction(20, 12);

    fun getVal(): Int = v
    fun getExGrade(): Int = exGrade

    companion object {
        @JvmStatic
        fun getByVal(value: Int): FlameStat? = values().firstOrNull { it.v == value }
        @JvmStatic
        fun getByExGrade(exGrade: Int): FlameStat? = values().firstOrNull { it.getExGrade() == exGrade }
    }
}
