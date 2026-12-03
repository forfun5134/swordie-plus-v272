package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

object EsferaGuardianFieldPacket {

    @JvmStatic
    fun info(maxErda: Int, gatesToClear: Int, erdaPerSlot: Int, erdaPerShot: Int, info5: Int, info6: Int, erdaMobs: IntArray): OutPacket {
        val out = OutPacket(OutHeader.ESFERA_GUARDIAN_INFO)
        out.encodeInt(maxErda)
        out.encodeInt(gatesToClear)
        out.encodeInt(erdaPerSlot)
        out.encodeInt(erdaPerShot)
        out.encodeInt(info5)
        out.encodeInt(info6)
        out.encodeInt(erdaMobs.size)
        for (id in erdaMobs) {
            out.encodeInt(id)
        }
        return out
    }

    @JvmStatic
    fun gauge(erda: Int, gatesDown: Int): OutPacket {
        val out = OutPacket(OutHeader.ESFERA_GUARDIAN_GAUGE)
        out.encodeInt(erda)
        out.encodeInt(gatesDown)
        return out
    }
}
