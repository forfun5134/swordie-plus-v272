package net.swordie.ms.life.mob

import net.swordie.ms.loaders.DataTable
import java.util.function.Supplier

/**
 * What GMS sends with each monster entering a map (MOB_ENTER_FIELD) that the WZ data does not hold: the name before it,
 * per map (resources/data/mob-enter-tags.tsv), and the templates the client aims at their controller
 * (resources/data/mob-controller-target.tsv).
 */
object MobEnterTags {

    private val TAGS: Supplier<Map<Int, String>> = DataTable.cached("mob-enter-tags") { t: DataTable ->
        t.rows().stream().collect(
            java.util.stream.Collectors.toUnmodifiableMap(
                { r -> r.i("field") },
                { r -> r.str("tag").trim() }
            )
        )
    }

    private val CONTROLLER_TARGETS: Supplier<Set<Int>> = DataTable.cached("mob-controller-target") { t: DataTable ->
        t.rows().stream().map { r -> r.i("template") }.collect(java.util.stream.Collectors.toUnmodifiableSet())
    }

    @JvmStatic
    fun forField(fieldId: Int): String = TAGS.get()[fieldId] ?: ""

    @JvmStatic
    fun targetsController(templateId: Int): Boolean = CONTROLLER_TARGETS.get().contains(templateId)
}
