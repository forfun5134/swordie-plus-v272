package net.swordie.ms.loaders.containerclasses

/**
 * @author Sjonnie
 * Created on 10/1/2018.
 */
class VCoreInfo {

    private var skillID: Int = 0

    private var iconID: Int = 0

    private var maxLevel: Int = 0

    private var cooltime: Int = 0

    private var count: Int = 0

    private var type: String = ""

    private var validTime: Int = 0

    private var effectType: String = ""

    private var slv: Int = 0

    private var prop: Double = 0.0

    private var healR: Int = 0

    private var reduceR: Int = 0

    fun setSkillID(skillID: Int) {
        this.skillID = skillID
    }

    fun setIconID(iconID: Int) {
        this.iconID = iconID
    }

    fun setMaxLevel(maxLevel: Int) {
        this.maxLevel = maxLevel
    }

    fun setCooltime(cooltime: Int) {
        this.cooltime = cooltime
    }

    fun setCount(count: Int) {
        this.count = count
    }

    fun setType(type: String) {
        this.type = type
    }

    fun setValidTime(validTime: Int) {
        this.validTime = validTime
    }

    fun setEffectType(effectType: String) {
        this.effectType = effectType
    }

    fun setSlv(slv: Int) {
        this.slv = slv
    }

    fun setProp(prop: Double) {
        this.prop = prop
    }

    fun setHealR(healR: Int) {
        this.healR = healR
    }

    fun setReduceR(reduceR: Int) {
        this.reduceR = reduceR
    }

    fun getSkillID(): Int = skillID

    fun getIconID(): Int = iconID

    fun getMaxLevel(): Int = maxLevel

    fun getCooltime(): Int = cooltime

    fun getCount(): Int = count

    fun getType(): String = type

    fun getValidTime(): Int = validTime

    fun getEffectType(): String = effectType

    fun getSlv(): Int = slv

    fun getProp(): Double = prop

    fun getHealR(): Int = healR

    fun getReduceR(): Int = reduceR

    /** The master-level constructor: the third argument lands in [maxLevel]. */
    constructor(skillID: Int, iconID: Int, masterLevel: Int) {
        this.skillID = skillID
        this.iconID = iconID
        this.maxLevel = masterLevel
    }

    fun isSoloNode(): Boolean = !isEnforce()

    fun isSkill(): Boolean = getIconID() in 10000000 until 20000000

    fun isEnforce(): Boolean = getIconID() in 20000000 until 30000000

    fun isSpecial(): Boolean = isSpecialIcon(getIconID())

    companion object {
        @JvmStatic
        fun isSpecialIcon(iconId: Int): Boolean = iconId in 30000000 until 40000000
    }
}
