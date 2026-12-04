package net.swordie.ms.life.drop

import net.swordie.ms.loaders.DataTable
import java.util.function.Supplier

/**
 * Monster drops that go to every class even where equips drop only for the killer's class
 * (resources/data/equip-drop-all-classes.tsv: the Showa and Ninja Castle items documented as such in Heroic).
 */
object AllClassDrops {

    private val TABLE: Supplier<Set<Long>> = DataTable.cached("equip-drop-all-classes") { t: DataTable ->
        val keys = HashSet<Long>()
        for (r in t.rows()) {
            keys.add(key(r.i("mob"), r.i("item")))
        }
        keys.toSet()
    }

    private fun key(mob: Int, item: Int): Long = (mob.toLong() shl Int.SIZE_BITS) or (item.toLong() and 0xFFFFFFFFL)

    @JvmStatic
    fun allows(mobTemplateId: Int, itemId: Int): Boolean = TABLE.get().contains(key(mobTemplateId, itemId))
}
