package net.swordie.ms.client.character

import net.swordie.ms.loaders.DataTable
import java.util.function.Supplier

/** Literal v271 row/page data. Type 8 cells are blank placeholders, never required monsters. */
object HeroicMonsterCollectionCatalog {

    @JvmRecord
    data class Cell(val position: Int, val mob: Int, val type: Int)

    @JvmRecord
    data class Reward(
        val region: Int,
        val page: Int,
        val group: Int,
        val record: Int,
        val item: Int,
        val quantity: Int,
        val period: Int,
        val minutes: Int,
        val tier: Int,
        val cells: List<Cell>,
        val required: Set<Int>
    ) {
        fun key(): String = "$region:$page:$group"

        fun property(): String = (if (group < 0) "S:" else "G:") + "$region:$page:" + Math.max(0, group) + ":0"
    }

    private val TABLE: Supplier<Map<String, Reward>> = DataTable.cached("heroic-monster-collection") { t: DataTable ->
        val out = LinkedHashMap<String, Reward>()
        for (r in t.rows()) {
            val cells = ArrayList<Cell>()
            val required = HashSet<Int>()
            if (!r.str("positions").isBlank()) {
                for (raw in r.str("positions").split(",")) {
                    val v = raw.split(":")
                    val cell = Cell(Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2]))
                    if (cell.position < 0 || cell.position >= 25 || cell.mob <= 0) {
                        throw IllegalArgumentException("Invalid collection cell")
                    }
                    cells.add(cell)
                    if (cell.type != 8) {
                        required.add(cell.mob)
                    }
                }
            }
            val reward = Reward(
                r.i("region"), r.i("page"), r.i("group"), r.i("record_id"), r.i("item_id"),
                r.i("quantity"), r.i("period_minutes"), r.i("cycle_minutes"), r.i("exploration_tier"),
                cells.toList(), required.toSet()
            )
            if (reward.region < 0 || reward.page < 0 || reward.group < -1 || reward.group > 4 ||
                reward.record <= 0 || reward.item <= 0 || reward.quantity <= 0 ||
                reward.period < 0 || reward.minutes < 0 || r.str("source_ref").isBlank() ||
                out.put(reward.key(), reward) != null
            ) {
                throw IllegalArgumentException("Invalid collection row")
            }
        }
        for (page in out.values.toList()) {
            if (page.group == -1) {
                val cells = ArrayList<Cell>()
                val required = HashSet<Int>()
                for (group in 0 until 5) {
                    val row = out["${page.region}:${page.page}:$group"]
                        ?: throw IllegalArgumentException("Missing collection row")
                    cells.addAll(row.cells)
                    required.addAll(row.required)
                }
                out[page.key()] = Reward(
                    page.region, page.page, -1, page.record, page.item, page.quantity,
                    page.period, 0, -1, cells.toList(), required.toSet()
                )
            }
        }
        java.util.Collections.unmodifiableMap(out)
    }

    @JvmStatic
    fun get(region: Int, page: Int, group: Int): Reward? = TABLE.get()["$region:$page:$group"]

    @JvmStatic
    fun all(): Collection<Reward> = TABLE.get().values

    @JvmStatic
    fun contains(mob: Int): Boolean = all().stream().anyMatch { r -> r.group == -1 && r.required.contains(mob) }
}
