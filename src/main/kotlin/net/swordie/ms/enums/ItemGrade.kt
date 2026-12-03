package net.swordie.ms.enums

/**
 * Created on 1/26/2018.
 */
enum class ItemGrade(
    internal var v: Int
) {

    LegendaryBonusHidden(-12),
    UniqueBonusHidden(-13),
    EpicBonusHidden(-14),
    RareBonusHidden(-15),
    HiddenLegendary(4),
    HiddenUnique(3),
    HiddenEpic(2),
    HiddenRare(1),
    Hidden(-1),
    None(0),
    RareSecondary(16),
    Rare(17),
    Epic(18),
    Unique(19),
    Legendary(20);

    fun getVal(): Short = v.toShort()
    fun isHidden(): Boolean = when (this) {
        Hidden, HiddenRare, HiddenEpic, HiddenUnique, HiddenLegendary -> true
        else -> false
    }

    companion object {
        @JvmStatic
        fun getHiddenBonusGradeByBaseGrade(gradeByVal: ItemGrade): ItemGrade = when (gradeByVal) {
            HiddenRare, Rare -> RareBonusHidden
            HiddenEpic, Epic -> EpicBonusHidden
            HiddenUnique, Unique -> UniqueBonusHidden
            HiddenLegendary, Legendary -> LegendaryBonusHidden
            else -> None
        }
        @JvmStatic
        fun getGradeByVal(grade: Int): ItemGrade? = values().firstOrNull { it.v == grade }
        @JvmStatic
        fun getGradeByOption(option: Int): ItemGrade {
        var itemGrade = None
        if (option < 0) {
            itemGrade = values().firstOrNull { it.v == Math.abs(option) } ?: None ?: None ?: None ?: None ?: None ?: None ?: None
        }
        if ((option > 0 && option < 10000)) {
            itemGrade = RareSecondary
        } else if (option > 0 && option < 20000) {
            itemGrade = Rare
        } else if (option > 20000 && option < 30000) {
            itemGrade = Epic
        } else if (option > 30000 && option < 40000) {
            itemGrade = Unique
        } else if (option > 40000 && option < 50000) {
            itemGrade = Legendary
        }
        return itemGrade
        }
        @JvmStatic
        fun isMatching(first: Short, second: Short): Boolean {
        var firstGrade = getGradeByVal(first.toInt())
        var other = getGradeByVal(second.toInt())
        when (firstGrade) {
                ItemGrade.None -> return other == None
                ItemGrade.RareSecondary -> return other == RareSecondary
                ItemGrade.HiddenRare -> return other == HiddenRare || other == Rare
                ItemGrade.HiddenEpic -> return other == HiddenEpic || other == Epic
                ItemGrade.HiddenUnique -> return other == HiddenUnique || other == Unique
                ItemGrade.HiddenLegendary -> return other == HiddenLegendary || other == Legendary
                else -> return false
        }
        }
        @JvmStatic
        fun getHiddenGradeByVal(value: Short): ItemGrade {
        var ig = None
        var arg = getGradeByVal(value.toInt())
        when (arg) {
                ItemGrade.Rare -> ig = HiddenRare
                ItemGrade.Epic -> ig = HiddenEpic
                ItemGrade.Unique -> ig = HiddenUnique
                ItemGrade.Legendary -> ig = HiddenLegendary
                else -> Unit
        }
        return ig
        }
        @JvmStatic
        fun getOneTierLower(value: Short): ItemGrade {
        var ig = None
        var arg = getGradeByVal(value.toInt())
        when (arg) {
                ItemGrade.Rare -> ig = HiddenRare
                ItemGrade.Epic -> ig = Rare
                ItemGrade.HiddenRare -> ig = HiddenRare
                ItemGrade.Unique -> ig = Epic
                ItemGrade.HiddenUnique -> ig = HiddenEpic
                ItemGrade.Legendary -> ig = Unique
                ItemGrade.HiddenLegendary -> ig = HiddenUnique
                else -> Unit
        }
        return ig
        }
    }
}
