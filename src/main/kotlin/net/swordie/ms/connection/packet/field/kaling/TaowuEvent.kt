package net.swordie.ms.connection.packet.field.kaling

import net.swordie.ms.connection.OutPacket

/**
 * Taowu's map: tesla coils, currents, mini coils and shock zones.
 * <ul>
 *     <li>TeslaCoils: Taowu's template id, coils {x, y, ?, active}, links {a, b, ?}, triangles {a, b, c, active},
 *     an int passed to every mini coil's layer, mini coils {key, x, y, used}.</li>
 *     <li>Attack: byte normal, int attack 0-3 (or the special attack value), [byte facing when normal]; the client
 *     answers with KALING_ELECTRIC_REQUEST 2.</li>
 *     <li>ZonesAdd (0x142463580): {id, type 0-2, x, y}; ZonesEnd (0x1424637e0): the ids, or all.</li>
 *     <li>ZoneAck: accepts the zones a client reported under the key; Timer: client timer ms; TimerResult: the
 *     answer to request 12.</li>
 * </ul>
 */
class TaowuEvent private constructor(private val type: TaowuEventType) {

    private var arg: Int = 0
    private var flag: Boolean = false
    private var facing: Boolean = false
    private var ids: IntArray? = null
    private var rows: Array<IntArray>? = null
    private var links: Array<IntArray>? = null
    private var triangles: Array<IntArray>? = null
    private var miniCoils: Array<IntArray>? = null
    private var miniCoilParam: Int = 0

    companion object {
        private fun of(type: TaowuEventType, arg: Int): TaowuEvent {
            val e = TaowuEvent(type)
            e.arg = arg
            return e
        }

        @JvmStatic
        fun teslaCoils(
            taowuTemplateId: Int,
            coils: Array<IntArray>,
            links: Array<IntArray>,
            triangles: Array<IntArray>,
            miniCoilParam: Int,
            miniCoils: Array<IntArray>,
        ): TaowuEvent {
            val e = of(TaowuEventType.TeslaCoils, taowuTemplateId)
            e.rows = coils
            e.links = links
            e.triangles = triangles
            e.miniCoilParam = miniCoilParam
            e.miniCoils = miniCoils
            return e
        }

        @JvmStatic
        fun coilStates(on: Boolean, coils: IntArray): TaowuEvent {
            val e = TaowuEvent(TaowuEventType.CoilStates)
            e.flag = on
            e.ids = coils
            return e
        }

        @JvmStatic
        fun attack(normal: Boolean, value: Int, facing: Boolean): TaowuEvent {
            val e = of(TaowuEventType.Attack, value)
            e.flag = normal
            e.facing = facing
            return e
        }

        @JvmStatic
        fun current(triangle: Int, active: Boolean): TaowuEvent {
            val e = of(TaowuEventType.Current, triangle)
            e.flag = active
            return e
        }

        @JvmStatic
        fun inCurrent(`in`: Boolean): TaowuEvent {
            val e = TaowuEvent(TaowuEventType.InCurrent)
            e.flag = `in`
            return e
        }

        @JvmStatic
        fun miniCoilUsed(key: Int, zoneIds: IntArray): TaowuEvent {
            val e = of(TaowuEventType.MiniCoilUsed, key)
            e.ids = zoneIds
            return e
        }

        @JvmStatic
        fun miniCoilReady(key: Int): TaowuEvent = of(TaowuEventType.MiniCoilReady, key)

        @JvmStatic
        fun zoneAck(key: Int): TaowuEvent = of(TaowuEventType.ZoneAck, key)

        @JvmStatic
        fun zonesAdd(zones: Array<IntArray>): TaowuEvent {
            val e = TaowuEvent(TaowuEventType.ZonesAdd)
            e.rows = zones
            return e
        }

        /** @param ids the zones that fade, or null for all */
        @JvmStatic
        fun zonesEnd(ids: IntArray?): TaowuEvent {
            val e = TaowuEvent(TaowuEventType.ZonesEnd)
            e.ids = ids
            return e
        }

        @JvmStatic
        fun timer(ms: Int): TaowuEvent = of(TaowuEventType.Timer, ms)

        @JvmStatic
        fun timerResult(value: Boolean): TaowuEvent {
            val e = TaowuEvent(TaowuEventType.TimerResult)
            e.flag = value
            return e
        }

        /** Rows of three ints, plus the fourth value as a byte flag when flagged. */
        private fun encodeRows(outPacket: OutPacket, rows: Array<IntArray>, flagged: Boolean) {
            outPacket.encodeInt(rows.size)
            for (r in rows) {
                outPacket.encodeInt(r[0])
                outPacket.encodeInt(r[1])
                outPacket.encodeInt(r[2])
                if (flagged) {
                    outPacket.encodeByte(r[3] != 0)
                }
            }
        }

        private fun encodeIds(outPacket: OutPacket, ids: IntArray) {
            outPacket.encodeInt(ids.size)
            for (id in ids) {
                outPacket.encodeInt(id)
            }
        }
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(type.getVal())
        when (type) {
            TaowuEventType.TeslaCoils -> {
                outPacket.encodeInt(arg)
                encodeRows(outPacket, rows!!, true)
                encodeRows(outPacket, links!!, false)
                encodeRows(outPacket, triangles!!, true)
                outPacket.encodeInt(miniCoilParam)
                encodeRows(outPacket, miniCoils!!, true)
            }
            TaowuEventType.CoilStates -> {
                outPacket.encodeByte(flag)
                encodeIds(outPacket, ids!!)
            }
            TaowuEventType.Attack -> {
                outPacket.encodeByte(flag)
                outPacket.encodeInt(arg)
                if (flag) {
                    outPacket.encodeByte(facing)
                }
            }
            TaowuEventType.Current -> {
                outPacket.encodeInt(arg)
                outPacket.encodeByte(flag)
            }
            TaowuEventType.InCurrent, TaowuEventType.TimerResult -> outPacket.encodeByte(flag)
            TaowuEventType.MiniCoilUsed -> {
                outPacket.encodeInt(arg)
                encodeIds(outPacket, ids!!)
            }
            TaowuEventType.MiniCoilReady, TaowuEventType.ZoneAck, TaowuEventType.Timer -> outPacket.encodeInt(arg)
            TaowuEventType.ZonesAdd -> {
                outPacket.encodeInt(rows!!.size)
                for (z in rows!!) {
                    KalingFlameEvent.encodeInts(outPacket, z)
                }
            }
            TaowuEventType.ZonesEnd -> {
                outPacket.encodeByte(ids == null)
                if (ids != null) {
                    encodeIds(outPacket, ids!!)
                }
            }
        }
    }
}
