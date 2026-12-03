package net.swordie.ms.client.character.skills.vmatrix

/** The condition types a special core's data (VCore.img spCoreOption/cond/type) names. */
enum class SpecialNodeCondition(private val dataName: String) {
    KILL_COUNT("killCount"),
    ATTACK_COUNT("attackCount"),
    ATTACK_COUNT_MOB("attackCountMob"),
    HIT_COUNT("hitCount"),
    COMBO_KILL("combokill"),
    PROB("prob"),
    COOLTIME("cooltime"),
    RUNE("rune"),
    DIE("die");

    companion object {
        /** @return the condition of a data type name, null if the name is not known */
        @JvmStatic
        fun fromData(name: String?): SpecialNodeCondition? = entries.firstOrNull { it.dataName == name }
    }
}
