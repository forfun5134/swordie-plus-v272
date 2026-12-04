package net.swordie.ms.connection.packet.field.kaling

import net.swordie.ms.connection.OutPacket

/**
 * Kaling's black flames and shock-zone rules.
 * <ul>
 *     <li>Flames (client 0x142499880): 25-int config (attack delay, trigger delay, enhanced attack delay, enhanced
 *     trigger delay, unused, trigger/hit/enhanced trigger/enhanced hit boxes as lt.x lt.y rb.x rb.y, refMobID, attack,
 *     enhanced attack, an int the 272 client added, sent as 0), then {id, x, y, state, token} per flame.</li>
 *     <li>FlameStates (0x142499af0): {id, state}; 0 out, 3 lit, 0x11 lit enhanced.</li>
 *     <li>FlameAttack (0x142499930): id and the flame's new token.</li>
 *     <li>ZoneRules (0x14245fed0), 8 ints: ?, tick ms, ?, hits before the stun request, refMobID, attack, stun mob
 *     skill, its level.</li>
 * </ul>
 */
class KalingFlameEvent private constructor(private val type: KalingFlameEventType) {

    private var values: IntArray? = null
    private var rows: Array<IntArray>? = null
    private var id: Int = 0
    private var token: Int = 0

    companion object {
        @JvmStatic
        fun flames(config: IntArray, flames: Array<IntArray>): KalingFlameEvent {
            val e = KalingFlameEvent(KalingFlameEventType.Flames)
            e.values = config
            e.rows = flames
            return e
        }

        @JvmStatic
        fun states(states: Array<IntArray>): KalingFlameEvent {
            val e = KalingFlameEvent(KalingFlameEventType.FlameStates)
            e.rows = states
            return e
        }

        @JvmStatic
        fun attack(id: Int, token: Int): KalingFlameEvent {
            val e = KalingFlameEvent(KalingFlameEventType.FlameAttack)
            e.id = id
            e.token = token
            return e
        }

        @JvmStatic
        fun zoneRules(rules: IntArray): KalingFlameEvent {
            val e = KalingFlameEvent(KalingFlameEventType.ZoneRules)
            e.values = rules
            return e
        }

        @JvmStatic
        fun encodeInts(outPacket: OutPacket, values: IntArray) {
            for (v in values) {
                outPacket.encodeInt(v)
            }
        }
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(type.getVal())
        when (type) {
            KalingFlameEventType.Flames -> {
                encodeInts(outPacket, values!!)
                outPacket.encodeInt(rows!!.size)
                for (f in rows!!) {
                    encodeInts(outPacket, f)
                }
            }
            KalingFlameEventType.FlameStates -> {
                outPacket.encodeInt(rows!!.size)
                for (s in rows!!) {
                    outPacket.encodeInt(s[0])
                    outPacket.encodeInt(s[1])
                }
            }
            KalingFlameEventType.FlameAttack -> {
                outPacket.encodeInt(id)
                outPacket.encodeInt(token)
            }
            KalingFlameEventType.ZoneRules -> encodeInts(outPacket, values!!)
        }
    }
}
