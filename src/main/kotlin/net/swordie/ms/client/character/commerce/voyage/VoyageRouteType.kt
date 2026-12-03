package net.swordie.ms.client.character.commerce.voyage

/** The commerce voyage routes. */
enum class VoyageRouteType(private val v: Int) {
    Dolce(0),
    Luna(1),
    Rosa(2),
    HerbTown(3),
    Rien(4),
    LithHarbor(5);

    fun getVal(): Int = v

    companion object {
        /** @return the route with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): VoyageRouteType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
