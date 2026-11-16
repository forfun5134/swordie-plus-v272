package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

/**
 * Created on 01/08/2021.
 *
 * @author Asura
 */
public class GloomFieldPacket {
    public static OutPacket gloomGaugeUpdate(boolean terrorisedState, int curGauge, int maxGauge) {
        OutPacket outPacket = new OutPacket(OutHeader.GLOOM_GAUGE_UPDATE);

        outPacket.encodeByte(terrorisedState);
        outPacket.encodeInt(curGauge);
        outPacket.encodeInt(maxGauge);

        return outPacket;
    }

    /** This character died while in Terror (its effect plays on them). */
    public static OutPacket terrorDeath(int charId) {
        OutPacket outPacket = new OutPacket(OutHeader.GLOOM_TERROR_DEATH);
        outPacket.encodeInt(charId);

        return outPacket;
    }

    /** This character's Terror ran out without a death (its effect plays on them). */
    public static OutPacket terrorSurvived(int charId) {
        OutPacket outPacket = new OutPacket(OutHeader.GLOOM_TERROR_SURVIVED);
        outPacket.encodeInt(charId);

        return outPacket;
    }
}
