package net.swordie.ms.world.mesomarket

import java.time.LocalDateTime

/**
 * What the market window shows: the average price, then per side (buying, selling) whether 1 / 10 / 100 units can
 * trade now and their price per 100M mesos.
 */
@JvmRecord
data class MesoMarketView(
    val average: Int,
    val buyOpen: BooleanArray,
    val buyPrice: IntArray,
    val sellOpen: BooleanArray,
    val sellPrice: IntArray,
    val time: LocalDateTime?,
) {
    companion object {
        /** the unit counts the window quotes */
        @JvmField
        val QUOTES: IntArray = intArrayOf(1, 10, 100)
    }
}
