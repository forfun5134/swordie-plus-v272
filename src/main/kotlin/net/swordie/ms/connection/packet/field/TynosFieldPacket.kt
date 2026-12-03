package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/** Tynos fields (client field class 0x14284abd0, OnPacket 0x1422bca70). */
object TynosFieldPacket {

    @JvmStatic
    fun flash(): OutPacket {
        return OutPacket(OutHeader.TYNOS_FLASH)
    }

    @JvmStatic
    fun mitraFlare(on: Boolean, x: Int, y: Int, l: Int, t: Int, r: Int, b: Int, sound: String): OutPacket {
        val out = OutPacket(OutHeader.TYNOS_MITRA_FLARE)
        out.encodeInt(if (on) 1 else 0)
        if (on) {
            out.encodeInt(x)
            out.encodeInt(y)
            out.encodeInt(l)
            out.encodeInt(t)
            out.encodeInt(r)
            out.encodeInt(b)
            out.encodeString(sound)
        }
        return out
    }

    @JvmStatic
    fun spine(delayMs: Int, id: Int, spine: String, ani: String): OutPacket {
        val out = OutPacket(OutHeader.TYNOS_SPINE)
        out.encodeInt(delayMs)
        out.encodeInt(id)
        out.encodeString(spine)
        out.encodeInt(0)
        out.encodeInt(1)
        out.encodeString(ani)
        out.encodeInt(0)
        return out
    }

    @JvmStatic
    fun phase(phase: String): OutPacket {
        val out = OutPacket(OutHeader.TYNOS_PHASE)
        out.encodeString(phase)
        return out
    }
}
