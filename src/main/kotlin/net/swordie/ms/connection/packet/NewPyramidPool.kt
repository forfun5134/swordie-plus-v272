package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/** The new pyramid's wave, life, point and result updates. */
object NewPyramidPool {
    @JvmStatic
    fun newPyramidSetWave(wave: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.NEW_PYRAMID_SET_WAVE)
        outPacket.encodeInt(wave)
        return outPacket
    }

    @JvmStatic
    fun newPyramidSetLife(life: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.NEW_PYRAMID_SET_LIFE)
        outPacket.encodeInt(life)
        return outPacket
    }

    @JvmStatic
    fun newPyramidSetPoint(point: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.NEW_PYRAMID_SET_POINT)
        outPacket.encodeInt(point)
        return outPacket
    }

    @JvmStatic
    fun newPyramidResult(success: Boolean, wave: Int, life: Int, point: Int, exp: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.NEW_PYRAMID_RESULT)
        outPacket.encodeByte(success)
        outPacket.encodeInt(wave)
        outPacket.encodeInt(life)
        outPacket.encodeInt(point)
        outPacket.encodeInt(exp)
        outPacket.encodeInt(0) // ?
        return outPacket
    }
}
