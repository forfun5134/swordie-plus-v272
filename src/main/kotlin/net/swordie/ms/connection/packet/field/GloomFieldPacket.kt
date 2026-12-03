package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

object GloomFieldPacket {

    @JvmStatic
    fun gloomGaugeUpdate(terrorisedState: Boolean, curGauge: Int, maxGauge: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.GLOOM_GAUGE_UPDATE)
        outPacket.encodeByte(terrorisedState)
        outPacket.encodeInt(curGauge)
        outPacket.encodeInt(maxGauge)
        return outPacket
    }

    @JvmStatic
    fun terrorDeath(charId: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.GLOOM_TERROR_DEATH)
        outPacket.encodeInt(charId)
        return outPacket
    }

    @JvmStatic
    fun terrorSurvived(charId: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.GLOOM_TERROR_SURVIVED)
        outPacket.encodeInt(charId)
        return outPacket
    }
}
