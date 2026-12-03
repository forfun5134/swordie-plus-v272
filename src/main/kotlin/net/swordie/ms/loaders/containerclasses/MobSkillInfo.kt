package net.swordie.ms.loaders.containerclasses

import net.swordie.ms.life.mob.skill.MobSkillStat
import net.swordie.ms.util.Position
import net.swordie.ms.util.Rect

/** One level of a mob skill, as MobSkill.img writes it. */
class MobSkillInfo {

    var skillId: Short = 0
    var level: Short = 0
    var mobSkillStats: MutableMap<MobSkillStat, String> = HashMap()
    var rb: Position? = null
    var lt: Position? = null
    var lt2: Position? = null
    var rb2: Position? = null
    var ints: MutableList<Int> = ArrayList()
    var lt3: Position? = null
    var rb3: Position? = null
    var otherSkillID: Int = 0
    var otherSkillLev: Int = 0
    var affectedOtherSkillID: Int = 0
    var affectedOtherSkillLev: Int = 0

    /** Every skill the area applies to what stands in it, {id, level}. */
    var affectedOtherSkills: MutableList<IntArray> = ArrayList()

    var mobGroups: MutableList<List<Int>> = ArrayList()

    fun putMobSkillStat(mss: MobSkillStat, value: String) {
        mobSkillStats[mss] = value
    }

    fun getSkillStatIntValue(mobSkillStat: MobSkillStat): Int {
        val value = mobSkillStats[mobSkillStat] ?: return 0
        return value.trim().toInt()
    }

    fun getSkillStat(mobSkillStat: MobSkillStat): String? = mobSkillStats[mobSkillStat]

    fun addIntToList(value: Int) {
        ints.add(value)
    }

    fun addAffectedOtherSkill(id: Int, level: Int) {
        if (id > 0 && level > 0) {
            affectedOtherSkills.add(intArrayOf(id, level))
            if (affectedOtherSkillID == 0) {
                affectedOtherSkillID = id
                affectedOtherSkillLev = level
            }
        }
    }

    fun hasRect(): Boolean = rect != null

    // The Java version read the two corners straight into Rect: the top-left is checked for null, the bottom-right
    // isn't, so a half-filled info fails there and must fail here too.
    val rect: Rect?
        get() {
            val lt = lt ?: return null
            return Rect(lt, rb!!)
        }

    val rect2: Rect?
        get() {
            val lt2 = lt2 ?: return null
            return Rect(lt2, rb2!!)
        }

    val rect3: Rect?
        get() {
            val lt3 = lt3 ?: return null
            return Rect(lt3, rb3!!)
        }

    fun addMobGroup(mobGroup: List<Int>) {
        mobGroups.add(mobGroup)
    }
}
