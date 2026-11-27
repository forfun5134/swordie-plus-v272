package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.boss.darknell.DarknellElitePattern;

import java.util.Collection;

public class DarknellFieldPacket {

    /** Darknell's field reads WILL_USE_SKILL as a list of elite attacks, each behind a 1 byte; 0 ends it (272 0x143137fb0). */
    public static OutPacket elitePatterns(Collection<DarknellElitePattern> patterns) {
        OutPacket outPacket = new OutPacket(OutHeader.WILL_USE_SKILL);
        for (DarknellElitePattern pattern : patterns) {
            outPacket.encodeByte(true);
            outPacket.encode(pattern);
        }
        outPacket.encodeByte(false);
        return outPacket;
    }
}
