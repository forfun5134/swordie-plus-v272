package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

object BossPatternFieldPacket {

    enum class BossPatternResultType(private val v: Int) {
        DeathCount(7),
        RoomGauges(14),
        ;

        fun getVal(): Int = v
    }

    /** The 4-digit death count number (Baldrix: the party's Magic Erosion so far, 0 to 1000; GMS sends no effect). */
    @JvmStatic
    fun deathCount(value: Int, effect: Boolean): OutPacket {
        val outPacket = result(BossPatternResultType.DeathCount)
        outPacket.encodeByte(effect)
        outPacket.encodeInt(value)
        return outPacket
    }

    /**
    * Baldrix's phase 1 Overflowing Magic, all rooms at once (as on GMS, after each change): the gauge of each room
    * (keyed by the room's field type), five lists GMS sends empty in phase 1 (the first sometimes holds Baldrix's
    * room and a number), which rooms hold a player, then whether the gauges have started.
    */
    @JvmStatic
    fun roomGauges(roomIds: IntArray, values: IntArray, occupied: BooleanArray, started: Boolean): OutPacket {
        val outPacket = result(BossPatternResultType.RoomGauges)
        outPacket.encodeInt(roomIds.size)
        for (i in roomIds.indices) {
            outPacket.encodeInt(roomIds[i])
            outPacket.encodeInt(values[i])
        }
        for (list in 0 until 5) {
            outPacket.encodeInt(0)
        }
        outPacket.encodeInt(roomIds.size)
        for (i in roomIds.indices) {
            outPacket.encodeInt(roomIds[i])
            outPacket.encodeInt(if (occupied[i]) 1 else 0)
        }
        outPacket.encodeInt(if (started) 1 else 0)
        outPacket.encodeByte(0)
        return outPacket
    }

    @JvmStatic
    private fun result(type: BossPatternResultType): OutPacket {
        val outPacket = OutPacket(OutHeader.BOSS_PATTERN_FIELD_RESULT)
        outPacket.encodeInt(type.getVal())
        return outPacket
    }
}
