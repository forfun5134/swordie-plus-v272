package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.packet.field.kaling.HundunResult
import net.swordie.ms.handlers.header.OutHeader

/** Hundun's field (CField_KalingHundun, client 0x142a08d00), a sub-field of Kaling's. */
object KalingHundunFieldPacket {

    @JvmStatic
    fun hundunResult(result: HundunResult): OutPacket {
        val outPacket = OutPacket(OutHeader.KALING_HUNDUN_FIELD)
        result.encode(outPacket)
        return outPacket
    }
}
