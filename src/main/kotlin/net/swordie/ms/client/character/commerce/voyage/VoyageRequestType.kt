package net.swordie.ms.client.character.commerce.voyage

/** What a commerce voyage request asks for. */
enum class VoyageRequestType(private val v: Int) {
    VesselUpgrade(0),
    EnterVoyage(1),
    UnlockVoyageRoute(4);

    fun getVal(): Int = v

    companion object {
        /** @return the request with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): VoyageRequestType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
