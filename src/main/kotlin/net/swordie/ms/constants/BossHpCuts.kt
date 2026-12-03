package net.swordie.ms.constants

import net.swordie.ms.loaders.DataTable
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.function.Supplier

/**
 * The boss HP cuts of the v272 patch notes (resources/data/boss-hp-cuts.tsv): a boss and difficulty with a percent
 * takes that percent off our old HP number. A boss without a row keeps its number.
 */
object BossHpCuts {

    private data class Data(val percents: Map<String, BigDecimal>, val mobs: Map<Int, String>)

    private val DATA: Supplier<Data> = DataTable.cached("boss-hp-cuts") { t: DataTable ->
        val percents = HashMap<String, BigDecimal>()
        val mobs = HashMap<Int, String>()
        for (r in t.rows()) {
            val key = key(r.str("boss").trim(), r.str("difficulty").trim())
            percents[key] = BigDecimal(r.str("percent").trim())
            for (mob in r.ints("mobs")) {
                mobs[mob] = key
            }
        }
        Data(percents, mobs)
    }

    private fun key(boss: String, difficulty: String): String = "$boss|$difficulty"

    private fun take(percent: BigDecimal, old: Long): Long =
        BigDecimal(old).multiply(BigDecimal.valueOf(100).subtract(percent))
            .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP).longValueExact()

    /** @return the old HP less the cut of this boss and difficulty, or the old HP when the table has no row */
    @JvmStatic
    fun cut(boss: String, difficulty: String, old: Long): Long {
        val percent = DATA.get().percents[key(boss, difficulty)] ?: return old
        return take(percent, old)
    }

    /** @return the HP of a Mob.wz mob the table lists by template id, cut; any other mob's HP unchanged */
    @JvmStatic
    fun cutMob(templateId: Int, hp: Long): Long {
        val key = DATA.get().mobs[templateId] ?: return hp
        return take(DATA.get().percents.getValue(key), hp)
    }

    /** @return one boss's HP per difficulty (the array order follows the names), each cut */
    @JvmStatic
    fun cut(boss: String, difficulties: Array<String>, old: LongArray): LongArray {
        val res = LongArray(old.size)
        for (i in old.indices) {
            res[i] = cut(boss, difficulties[i], old[i])
        }
        return res
    }

    /** @return one row of HP values per difficulty (the row order follows the names), each cut */
    @JvmStatic
    fun cut(boss: String, difficulties: Array<String>, old: Array<LongArray>): Array<LongArray> {
        val res = Array(old.size) { LongArray(0) }
        for (i in old.indices) {
            res[i] = LongArray(old[i].size)
            for (j in old[i].indices) {
                res[i][j] = cut(boss, difficulties[i], old[i][j])
            }
        }
        return res
    }
}
