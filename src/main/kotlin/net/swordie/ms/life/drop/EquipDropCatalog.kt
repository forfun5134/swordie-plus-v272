package net.swordie.ms.life.drop

import net.swordie.ms.loaders.DataTable
import java.util.Locale
import java.util.function.Supplier

/**
 * The equipment ordinary monsters drop (resources/data/equip-drop-catalog.tsv): armor and weapons by their nominal
 * tier. A monster drops the tiers within [BRACKET_RANGE] levels of its own, to a killer of any level.
 */
object EquipDropCatalog {

    const val BRACKET_RANGE: Int = 10

    enum class Kind {
        ARMOR, WEAPON
    }

    /** @param job the item's required-job flags (0 = every class) */
    @JvmRecord
    data class Entry(val item: Int, val kind: Kind, val tier: Int, val job: Int)

    private val TABLE: Supplier<List<Entry>> = DataTable.cached("equip-drop-catalog") { t: DataTable ->
        val rows = ArrayList<Entry>()
        for (r in t.rows()) {
            rows.add(
                Entry(
                    r.i("item"),
                    Kind.valueOf(r.str("kind").trim().uppercase(Locale.ROOT)),
                    r.i("tier"),
                    r.i("job")
                )
            )
        }
        rows.toList()
    }

    @JvmStatic
    fun all(): List<Entry> = TABLE.get()

    /**
     * @return the entries a monster of this level drops: its level ±10, and the top tier for every monster above it
     * (GMS: a level 168 Official Knight and a level 219 Patriarch Crilia drop the level 140 Pensalir and Utgard gear)
     */
    @JvmStatic
    fun bracket(entries: List<Entry>, mobLevel: Int): List<Entry> {
        val lowest = Math.min(mobLevel - BRACKET_RANGE, topTier(entries))
        val highest = mobLevel + BRACKET_RANGE
        val res = ArrayList<Entry>()
        for (e in entries) {
            if (e.tier >= lowest && e.tier <= highest) {
                res.add(e)
            }
        }
        return res
    }

    @JvmStatic
    fun topTier(): Int = topTier(all())

    @JvmStatic
    fun topTier(entries: List<Entry>): Int {
        var top = 0
        for (e in entries) {
            top = Math.max(top, e.tier)
        }
        return top
    }
}
