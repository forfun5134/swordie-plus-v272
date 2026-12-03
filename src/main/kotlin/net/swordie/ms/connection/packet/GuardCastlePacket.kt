package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/** The guard castle's life and wave updates. */
object GuardCastlePacket {
    @JvmStatic
    fun guardCastleSetLife(life: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.GUARD_CASTLE_SET_LIFE)
        outPacket.encodeInt(life)
        return outPacket
    }

    @JvmStatic
    fun guardCastleSetWave(wave: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.GUARD_CASTLE_SET_WAVE)
        outPacket.encodeInt(wave)
        return outPacket
    }
}
