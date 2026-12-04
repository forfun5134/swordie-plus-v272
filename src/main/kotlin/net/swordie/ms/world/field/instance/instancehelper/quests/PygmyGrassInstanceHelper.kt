package net.swordie.ms.world.field.instance.instancehelper.quests

import java.util.function.LongSupplier

/**
 * elinia_2778_, Francois's Project (2778): look after Francois's Summoned Pigmy (9100019) in the Pygmy Grass Field
 * (910100150) for 3 minutes while the Curious Lupins prowl, then hand the quest in to Francois in Ellinia.
 * The Pigmy dying fails the attempt; the quest is then abandoned and started again, as its stop text says.
 */
class PygmyGrassInstanceHelper : HoldFieldInstanceHelper {

    constructor() : this(LongSupplier { System.nanoTime() })

    internal constructor(nanoTime: LongSupplier) : super(PYGMY_GRASS_FIELD, ELLINIA, QUEST, HOLD_SECONDS, SUMMONED_PIGMY, nanoTime)

    companion object {
        const val PYGMY_GRASS_FIELD: Int = 910100150

        internal const val ELLINIA: Int = 101000000

        internal const val QUEST: Int = 2778

        /** fieldsetkeeptime 3 (minutes) */
        internal const val HOLD_SECONDS: Int = 180

        internal const val SUMMONED_PIGMY: Int = 9100019
    }
}
