package net.swordie.ms.life.drop

import net.swordie.ms.constants.ItemConstants
import net.swordie.ms.loaders.DataTable
import java.util.TreeMap
import java.util.function.Supplier

/** The Spell Trace ordinary monsters drop, one per kill, at a chance that depends on the monster's level. */
object SpellTraceDrops {

    /** The Spell Trace scroll and Star Force enhancements spend (4000999 is an old one that only sells for mesos). */
    @JvmField
    val ITEM_ID: Int = ItemConstants.SPELL_TRACE_ID

    private val CHANCES: Supplier<TreeMap<Int, Int>> = DataTable.cached("spell-trace-drop") { t: DataTable ->
        val m = TreeMap<Int, Int>()
        for (r in t.rows()) {
            m[r.i("minLevel")] = r.i("chance")
        }
        m
    }

    /** @return the chance out of 10000 for a monster of this level, 0 when it drops none */
    @JvmStatic
    fun chanceFor(mobLevel: Int): Int {
        val e = CHANCES.get().floorEntry(mobLevel) ?: return 0
        return e.value
    }

    /** Adds this kill's Spell Trace row for ordinary monsters; bosses and boss-fight adds use their own rows. */
    @JvmStatic
    fun add(drops: MutableSet<DropInfo>, templateId: Int, mobLevel: Int, boss: Boolean, bossFightAdd: Boolean) {
        val chance = chanceFor(mobLevel)
        if (chance > 0 && CubeDrops.rolls(templateId, boss, bossFightAdd)) {
            drops.add(DropInfo(ITEM_ID, chance, 1, 1))
        }
    }
}
