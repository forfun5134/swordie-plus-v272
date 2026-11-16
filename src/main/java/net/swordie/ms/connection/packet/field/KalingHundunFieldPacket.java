package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.kaling.HundunResult;
import net.swordie.ms.handlers.header.OutHeader;

/** Hundun's field (CField_KalingHundun, client 0x142a08d00), a sub-field of Kaling's. */
public class KalingHundunFieldPacket {

    public static OutPacket hundunResult(HundunResult result) {
        OutPacket outPacket = new OutPacket(OutHeader.KALING_HUNDUN_FIELD);
        result.encode(outPacket);
        return outPacket;
    }
}
