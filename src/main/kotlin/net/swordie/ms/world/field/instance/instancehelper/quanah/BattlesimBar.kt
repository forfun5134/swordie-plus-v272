package net.swordie.ms.world.field.instance.instancehelper.quanah

import net.swordie.ms.connection.packet.BattlesimPacket
import java.util.TreeMap

/**
 * The bar's skills a run shows besides the lobby's (Programs taken, the floor's effects), updated as GMS v272 does:
 * each change lists every shown skill in id order with its state, the changed one included, a hidden one a last time
 * with 0.
 */
internal class BattlesimBar {

    private val shown: MutableMap<Int, Int> = TreeMap()

    fun set(skill: Int, state: Int): List<BattlesimPacket.BarSkill> {
        val listed: MutableMap<Int, Int> = TreeMap(shown)
        listed[skill] = maxOf(HIDDEN, state)
        if (state > HIDDEN) {
            shown[skill] = state
        } else {
            shown.remove(skill)
        }
        val out = ArrayList<BattlesimPacket.BarSkill>()
        listed.forEach { (s, st) -> out.add(BattlesimPacket.BarSkill(s, st, 0, 0, false)) }
        return out
    }

    fun state(skill: Int): Int = shown.getOrDefault(skill, HIDDEN)

    fun clear() {
        shown.clear()
    }

    companion object {
        private const val HIDDEN = 0
    }
}
