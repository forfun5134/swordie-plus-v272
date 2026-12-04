package net.swordie.ms.life.drop

import net.swordie.ms.loaders.DataTable
import org.apache.logging.log4j.LogManager
import java.util.function.Supplier

/**
 * The items that land with the client's reward light and give their monster's reward burst
 * (resources/data/rare-drop-effect.tsv).
 */
object RareDropEffect {

    private val log = LogManager.getLogger(RareDropEffect::class.java)

    internal const val TABLE = "rare-drop-effect"

    private val ITEMS: Supplier<Set<Int>> = DataTable.cached(TABLE) { table: DataTable -> items(table) }

    /** @return every item id the table names; a row's to is inclusive, an empty to names from alone */
    internal fun items(table: DataTable): Set<Int> {
        val ids = HashSet<Int>()
        for (r in table.rows()) {
            val from = r.i("from")
            val to = if (r.has("to")) r.i("to") else from
            if (to < from) {
                log.error("{}.tsv line {}: to {} is below from {}", table.name(), r.line(), to, from)
                continue
            }
            for (id in from..to) {
                ids.add(id)
            }
        }
        return ids.toSet()
    }

    @JvmStatic
    fun shows(itemId: Int): Boolean = ITEMS.get().contains(itemId)
}
