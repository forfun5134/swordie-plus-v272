package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.packet.field.kaling.TaowuEvent
import net.swordie.ms.handlers.header.OutHeader

/** Taowu's field (CField_KalingTaowu, client 0x142a03010), a sub-field of Kaling's. */
object KalingTaowuFieldPacket {

    @JvmStatic
    fun electricEvent(event: TaowuEvent): OutPacket {
        val outPacket = OutPacket(OutHeader.KALING_ELECTRIC_EVENT)
        event.encode(outPacket)
        return outPacket
    }
}
