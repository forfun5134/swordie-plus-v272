package net.swordie.ms.life.mob

import net.swordie.ms.loaders.DataTable
import java.util.function.Supplier

/**
 * Boss entrance effects (resources/data/boss-appear.tsv): the appear type and option GMS sends the first time a boss
 * template enters a fight's map. The appear type is an Effect.wz Summon.img index.
 */
object BossAppear {

    @JvmRecord
    data class Appear(val type: Int, val option: Int)

    /** resources/data/boss-appear.tsv: template, appearType, option, tag */
    private val APPEARS: Supplier<Map<Int, Appear>> = DataTable.cached("boss-appear") { t: DataTable ->
        val m = HashMap<Int, Appear>()
        for (r in t.rows()) {
            m[r.i("template")] = Appear(r.i("appearType"), r.i("option"))
        }
        m
    }

    /** @return the GMS entrance for this template, or null */
    @JvmStatic
    fun get(templateId: Int): Appear? = APPEARS.get()[templateId]
}
