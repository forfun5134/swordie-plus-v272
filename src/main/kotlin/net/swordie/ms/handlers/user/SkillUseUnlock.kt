package net.swordie.ms.handlers.user

import net.swordie.ms.loaders.DataTable
import java.util.function.Supplier

/**
 * Whether GMS unlocks the client after a skill cast that went through (resources/data/skill-use-unlock.tsv). The client
 * locks only for some skills' senders, and GMS answers exactly those with the empty excl stat change.
 */
object SkillUseUnlock {

    private val UNLOCKS: Supplier<Map<Int, Boolean>> = DataTable.cached("skill-use-unlock") { t: DataTable ->
        t.rows().stream().collect(
            java.util.stream.Collectors.toUnmodifiableMap(
                { r -> r.i("skill") },
                { r -> r.b("unlock") }
            )
        )
    }

    /** A skill in no GMS keeps the unlock: a missing one leaves the client locked. */
    @JvmStatic
    fun unlocksAfterCast(skillId: Int): Boolean = UNLOCKS.get()[skillId] ?: true
}
