package net.swordie.ms.enums

/**
 * The int that starts LINKED_SKILL_INFO: what happened to the link skills.
 */
enum class LinkedSkillInfoType(private val v: Int) {

    SetPreset(0),
    ApplyPreset(1),
    Add(2),
    Remove(3),
    Own(4);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): LinkedSkillInfoType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
