package net.swordie.ms.client.character.familiar

/** Who a familiar's passive skill item affects (the item's familiarPassiveSkillTarget spec). */
enum class FamiliarSkillTarget(private val v: Int) {
    Self(0),

    /** The party members in the map, and the user. */
    Party(1),

    /** Everyone near the familiar. */
    Nearby(2);

    fun getVal(): Int = v

    companion object {
        /** @return the target with this number, or null */
        @JvmStatic
        fun getByVal(`val`: Int): FamiliarSkillTarget? = entries.firstOrNull { it.getVal() == `val` }
    }
}
