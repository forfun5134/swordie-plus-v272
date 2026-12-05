// Signature stand-in for the one MobSkillID constant the Verus Hilla field packet reads.
//
// The real MobSkillID is a 200-entry enum that imports CharacterTemporaryStat, which reaches the whole temporary-stat
// and Char tree, so compiling it for this check would drag all of that in. MobSkillID is already Java and already
// compiled by the build; all the packet needs is TrueHillaScreenSwipe's value.
//
// Keep this in step with src/main/java/net/swordie/ms/life/mob/skill/MobSkillID.java: a value that drifts shows up as
// a byte-level test failure, which is the point.
package net.swordie.ms.life.mob.skill

enum class MobSkillID(private val v: Int) {
    TrueHillaScreenSwipe(247);

    fun getVal(): Int = v
}
