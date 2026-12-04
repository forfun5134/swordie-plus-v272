package net.swordie.ms.enums

/**
 * The short that starts DEATH_PENALTY.
 */
enum class DeathPenaltyType(private val v: Int) {

    Set(0),
    Update(1),
    Clear(2);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): DeathPenaltyType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
