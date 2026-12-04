package net.swordie.ms.client.character

import net.swordie.ms.loaders.DataTable
import java.util.function.Supplier

/** How often a map's entry repeats the death count after the window (resources/data/death-count-shown-once.tsv). */
object DeathCountMaps {

    private const val ENTRY_COUNTS = 2
    private const val ENTRY_COUNTS_ONCE = 1

    private val SHOWN_ONCE: Supplier<Set<Int>> = DataTable.cached("death-count-shown-once") { t: DataTable ->
        t.rows().stream().map { r -> r.i("field") }.collect(java.util.stream.Collectors.toUnmodifiableSet())
    }

    @JvmStatic
    fun entryCounts(fieldId: Int): Int = if (SHOWN_ONCE.get().contains(fieldId)) ENTRY_COUNTS_ONCE else ENTRY_COUNTS
}
