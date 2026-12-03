package net.swordie.ms.client.character.commerce.vessel

/** The commerce voyage ships. */
enum class VesselType(private val v: Int) {
    CargoSkiff(0),
    SailBoat(1),
    Dreadnought(2);

    fun getVal(): Int = v

    companion object {
        /** @return the ship with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): VesselType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
