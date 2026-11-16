package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.kaling.QiongqiResult;
import net.swordie.ms.handlers.header.OutHeader;

/** Qiongqi's field (CField_KalingQiongqi, client 0x142a088a0), a sub-field of Kaling's. */
public class KalingQiongqiFieldPacket {

    public static OutPacket springResult(QiongqiResult result) {
        OutPacket outPacket = new OutPacket(OutHeader.KALING_SPRING_RESULT);
        result.encode(outPacket);
        return outPacket;
    }
}
