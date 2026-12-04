package net.swordie.ms.world.field.instance.instancehelper.quests

import java.util.function.LongSupplier

/** Resi_23127_: survive the Park Corner, then hand the quest in normally. */
class ProtectSurlInstanceHelper : HoldFieldInstanceHelper {

    constructor() : this(LongSupplier { System.nanoTime() })

    internal constructor(nanoTime: LongSupplier) : super(PARK_CORNER, NEGLECTED_PARK, QUEST, HOLD_SECONDS, 0, nanoTime)

    companion object {
        const val PARK_CORNER: Int = 931000441

        internal const val NEGLECTED_PARK: Int = 931000440

        internal const val QUEST: Int = 23127

        internal const val HOLD_SECONDS: Int = 70
    }
}
