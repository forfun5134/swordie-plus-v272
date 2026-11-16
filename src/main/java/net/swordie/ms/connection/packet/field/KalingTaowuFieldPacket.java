package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.kaling.TaowuEvent;
import net.swordie.ms.handlers.header.OutHeader;

/** Taowu's field (CField_KalingTaowu, client 0x142a03010), a sub-field of Kaling's. */
public class KalingTaowuFieldPacket {

    public static OutPacket electricEvent(TaowuEvent event) {
        OutPacket outPacket = new OutPacket(OutHeader.KALING_ELECTRIC_EVENT);
        event.encode(outPacket);
        return outPacket;
    }
}
