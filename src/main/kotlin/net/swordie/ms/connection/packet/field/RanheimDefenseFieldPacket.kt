package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

object RanheimDefenseFieldPacket {

    @JvmStatic
    fun state(state: Int, destroyed: Int, gauge: Int): OutPacket {
        val out = OutPacket(OutHeader.RANHEIM_DEFENSE_877)
        out.encodeInt(state)
        out.encodeInt(destroyed)
        out.encodeInt(gauge)
        return out
    }

    @JvmStatic
    fun launch(charId: Int, launcher: Int): OutPacket {
        val out = OutPacket(OutHeader.RANHEIM_DEFENSE_879)
        out.encodeInt(charId)
        out.encodeInt(launcher)
        return out
    }

    @JvmStatic
    fun shotHit(launcher: Int, mobObjectId: Int): OutPacket {
        val out = OutPacket(OutHeader.RANHEIM_DEFENSE_880)
        out.encodeInt(launcher)
        out.encodeInt(mobObjectId)
        return out
    }
}
