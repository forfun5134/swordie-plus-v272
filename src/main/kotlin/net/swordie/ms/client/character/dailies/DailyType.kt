package net.swordie.ms.client.character.dailies

/** The repeatable contents the daily reset tracks. */
enum class DailyType(private val v: Int) {
    CommerceVoyage(0),
    OzTower(1);

    fun getVal(): Int = v

    companion object {
        /** @return the type with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): DailyType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
