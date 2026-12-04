package net.swordie.ms.world.mesomarket

/** GLOBAL_MESO_MARKET_REQUEST / _RESULT types (client 272 0x14241fd40 / 0x14242e8f0). */
enum class MesoMarketType(private val v: Int) {
    BUY(1), SELL(2), CANCEL(3), RECEIVE(4), MARKET(5), QUERY(6), REFRESH(7), CHECK(8), AUTH(9);

    fun getVal(): Int = v

    companion object {
        /** @return the type, or null for a number the window doesn't send */
        @JvmStatic
        fun getByVal(`val`: Int): MesoMarketType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
