package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.packet.field.kaling.KalingFlameEvent
import net.swordie.ms.connection.packet.field.kaling.KalingResult
import net.swordie.ms.handlers.header.OutHeader

/**
 * Kaling's field (CField_Kaling, client 0x1429ffbc0). Its sub-fields have their own classes: KalingTaowuFieldPacket,
 * KalingQiongqiFieldPacket, KalingHundunFieldPacket and KalingFourSeasonsFieldPacket.
 */
object KalingFieldPacket {

    @JvmStatic
    fun fieldResult(result: KalingResult): OutPacket {
        val outPacket = OutPacket(OutHeader.KALING_FIELD_RESULT)
        result.encode(outPacket)
        return outPacket
    }

    @JvmStatic
    fun flameEvent(event: KalingFlameEvent): OutPacket {
        val outPacket = OutPacket(OutHeader.KALING_FIELD_EVENT)
        event.encode(outPacket)
        return outPacket
    }
}
