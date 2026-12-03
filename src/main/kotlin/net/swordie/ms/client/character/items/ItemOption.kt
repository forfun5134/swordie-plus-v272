package net.swordie.ms.client.character.items

import net.swordie.ms.enums.BaseStat
import net.swordie.ms.enums.ItemGrade

/**
 * Created on 1/26/2018.
 *
 * One potential line of an item's bonus stats: what it gives, at which levels, and how it reads in the tooltip.
 */
class ItemOption {

    private var optionType: Int = 0
    private var weight: Int = 0
    private var id: Int = 0
    private var reqLevel: Int = 0

    private val statValuesPerLevel: MutableMap<Int, MutableMap<BaseStat, Double>> = HashMap()

    private var string: String? = null

    private val miscValuesPerLevel: MutableMap<Int, MutableMap<ItemOptionType, Int>> = HashMap()

    fun getWeight(): Int = weight

    fun setWeight(weight: Int) {
        this.weight = weight
    }

    fun getOptionType(): Int = optionType

    fun setOptionType(optionType: Int) {
        this.optionType = optionType
    }

    fun getId(): Int = id

    fun setId(id: Int) {
        this.id = id
    }

    override fun toString(): String =
        "id: " + getId() + ", optionType: " + getOptionType() + ", weight: " + getWeight()

    fun hasMatchingGrade(itemState: Short): Boolean =
        ItemGrade.isMatching(itemState, ItemGrade.getGradeByOption(getId()).getVal())

    fun getFamiliarGrade(): Int = getId() / 10000

    fun isFamiliarBuffOption(): Boolean = getMiscValuesByLevel(1).containsKey(ItemOptionType.familiarBuff)

    fun isBonus(): Boolean = getId() >= 2000 && getId() / 1000 % 10 == 2

    fun setReqLevel(reqLevel: Int) {
        this.reqLevel = reqLevel
    }

    fun getReqLevel(): Int = reqLevel

    fun getStatValuesPerLevel(): MutableMap<Int, MutableMap<BaseStat, Double>> = statValuesPerLevel

    fun addStatValue(level: Int, baseStat: BaseStat, value: Double) {
        val valMap = getStatValuesPerLevel().getOrPut(level) { HashMap() }
        if (value != 0.0) {
            valMap[baseStat] = value
            getStatValuesPerLevel()[level] = valMap
        }
    }

    fun getMiscValuesPerLevel(): MutableMap<Int, MutableMap<ItemOptionType, Int>> = miscValuesPerLevel

    fun addMiscValue(level: Int, type: ItemOptionType, value: Int) {
        val valMap = getMiscValuesPerLevel().getOrPut(level) { HashMap() }
        if (value != 0) {
            valMap[type] = value
            getMiscValuesPerLevel()[level] = valMap
        }
    }

    fun getStatValuesByLevel(levelIn: Int): MutableMap<BaseStat, Double> {
        var level = levelIn
        if (level == 0) {
            level = 1
        }

        return getStatValuesPerLevel().getOrPut(level) { HashMap() }
    }

    fun getMiscValuesByLevel(levelIn: Int): MutableMap<ItemOptionType, Int> {
        var level = levelIn
        if (level == 0) {
            level = 1
        }

        return getMiscValuesPerLevel().getOrPut(level) { HashMap() }
    }

    fun isAppliedFromFan(): Boolean {
        val stats = arrayOf(
            BaseStat.pad,
            BaseStat.padLv,
            BaseStat.padR,
            BaseStat.mad,
            BaseStat.madLv,
            BaseStat.madR,
            BaseStat.allStat,
            BaseStat.allStatR,
            BaseStat.str,
            BaseStat.strLv,
            BaseStat.strR,
            BaseStat.dex,
            BaseStat.dexLv,
            BaseStat.dexR,
            BaseStat.inte,
            BaseStat.intLv,
            BaseStat.intR,
            BaseStat.luk,
            BaseStat.lukLv,
            BaseStat.lukR,
        )

        for (bs in stats) {
            if (getStatValuesByLevel(1).containsKey(bs)) {
                return true
            }
        }

        return false
    }

    fun setString(string: String?) {
        this.string = string
    }

    /** The tooltip text at this item level (the Java `getString(int)`), or null when no string was set. */
    fun getString(levelIn: Int): String? {
        var level = levelIn / 10
        val str = getString() ?: return null
        val split = str.split("#".toRegex()).toTypedArray()

        if (split.size == 1) {
            return str
        }

        val split2 = split[1].split("[% ]".toRegex()).toTypedArray()
        val opt = split2[0]
        var value = -1
        for (e in getMiscValuesByLevel(level)) {
            value = e.value
        }
        for (e in getStatValuesByLevel(level)) {
            value = e.value.toInt()
        }
        return str.replace("#$opt", value.toString())
    }

    fun getString(): String? = string

    enum class ItemOptionType {
        prop,
        face,
        hpRecoveryOnHit,
        mpRecoveryOnHit,
        attackType,
        level,
        ignoreDam,
        damReflect,
        time,
        familiarBuff,
    }
}
