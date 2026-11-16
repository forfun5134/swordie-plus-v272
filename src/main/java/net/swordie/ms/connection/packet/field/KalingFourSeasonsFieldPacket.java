package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.kaling.SeasonPickResult;
import net.swordie.ms.handlers.header.OutHeader;

/** Kaling's Four Seasons hub (fieldType 312, client 0x142a115a0): the party's season picks. */
public class KalingFourSeasonsFieldPacket {

    public static OutPacket seasonPick(SeasonPickResult result) {
        OutPacket outPacket = new OutPacket(OutHeader.KALING_SEASON_PICK);
        result.encode(outPacket);
        return outPacket;
    }
}
