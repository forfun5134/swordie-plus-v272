package net.swordie.ms.world.shop

import net.swordie.ms.loaders.DataTable
import java.util.Collections
import java.util.function.Supplier

/**
 * Meso price per unit when a shop recharges throwing stars, bullets and capsules (resources/data/recharge-prices.tsv,
 * matches GMS). The shop window shows it and the recharge request charges it.
 */
object RechargePrices {

    /** items missing from the table: one meso per unit */
    private const val DEFAULT_UNIT_PRICE: Double = 1.0

    /** keeps 0.3 x 500 at 150 instead of 151 */
    private const val ROUNDING_SLACK: Double = 1e-9

    private val PRICES: Supplier<Map<Int, Double>> = DataTable.cached("recharge-prices") { t: DataTable ->
        val prices = HashMap<Int, Double>()
        for (row in t.rows()) {
            prices[row.i("item")] = row.d("unit_price")
        }
        Collections.unmodifiableMap(prices)
    }

    @JvmStatic
    fun unitPrice(itemId: Int): Double = PRICES.get().getOrDefault(itemId, DEFAULT_UNIT_PRICE)

    /** mesos to refill count units, rounded up like the client's shop window */
    @JvmStatic
    fun cost(itemId: Int, count: Int): Long =
        if (count <= 0) 0L else Math.ceil(unitPrice(itemId) * count - ROUNDING_SLACK).toLong()
}
