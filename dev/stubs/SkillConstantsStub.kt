// Signature-only stand-in for net.swordie.ms.constants.SkillConstants, which reaches the whole job tree.
//
// SkillInfo only asks it two things (a cooldown lookup and the missing-base-stat fill), so the check for the packages
// that merely touch a SkillInfo does not have to drag the game tree in. The parameters are declared as Any because the
// stub jar carries none of this project's types; the real class wins in the build.
package net.swordie.ms.constants

object SkillConstants {
    @JvmStatic
    fun getCooldownBySkillId(skillId: Int): Int = 0

    @JvmStatic
    fun putMissingBaseStatsBySkill(stats: Any?, si: Any?, slv: Int) {}
}
