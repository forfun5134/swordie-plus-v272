package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

object HillaFieldPacket {

    @JvmStatic
    fun vampStart(hillaObjectId: Int): OutPacket {
        val out = OutPacket(OutHeader.HILLA_VAMP_EFFECT_START)
        out.encodeInt(hillaObjectId)
        return out
    }

    @JvmStatic
    fun vampMobAbsorb(hillaObjectId: Int, mobObjectIds: List<Int>): OutPacket {
        val out = OutPacket(OutHeader.HILLA_VAMP_EFFECT_MOB_ABSORB)
        out.encodeInt(hillaObjectId)
        out.encodeInt(mobObjectIds.size)
        for (id in mobObjectIds) {
            out.encodeInt(id)
        }
        return out
    }

    @JvmStatic
    fun vampHillaAbsorb(hillaObjectId: Int): OutPacket {
        val out = OutPacket(OutHeader.HILLA_VAMP_EFFECT_HILLA_ABSORB)
        out.encodeInt(hillaObjectId)
        return out
    }
}
