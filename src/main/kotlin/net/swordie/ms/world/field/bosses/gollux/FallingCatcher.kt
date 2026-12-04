package net.swordie.ms.world.field.bosses.gollux

import net.swordie.ms.util.Position

/** A Gollux falling catcher (Effect/DebuffEffect.img): the effect to show, its hp percent and where. */
class FallingCatcher(
    @JvmField var templateStr: String?,
    @JvmField var hpR: Int,
    @JvmField var positions: MutableList<Position>,
) {

    fun addPosition(position: Position) {
        positions.add(position)
    }
}
