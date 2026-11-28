package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

/** Black Mage fields: BLACK_MAGE_FIELD_TIMER (int type then its body) and the falling obstacles of FieldSkill 100010. */
public class BlackMageFieldPacket {

    /**
     * One obstacle of a BMObstacle burst: it moves from start to end (length = the distance) at speed, hits for damR %
     * of max HP within range; delay is when it starts. Fields as GMS sends them (Black Mage phases 1 and 2).
     */
    public record Atom(int createType, int type, int key, int sx, int sy, int ex, int ey, int range, int damR,
                       int delay, int height, int speed, int maxP, int length, double angle) {
    }

    public enum BlackMageTimerType {
        PhaseOver(1),
        /** int ms to the next big pattern */
        NextPattern(2),
        /** the big pattern goes off (GMS phase 2, right after the clock restarts) */
        Pattern(3),
        ;

        private final int val;

        BlackMageTimerType(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    public static OutPacket timer(BlackMageTimerType type) {
        OutPacket out = new OutPacket(OutHeader.BLACK_MAGE_FIELD_TIMER);
        out.encodeInt(type.getVal());
        return out;
    }

    public static OutPacket nextPattern(int ms) {
        OutPacket out = timer(BlackMageTimerType.NextPattern);
        out.encodeInt(ms);
        return out;
    }

    /** Takes the obstacles of one create type off the field: those still waiting go, those falling end. */
    public static OutPacket clearObstacles(int createType) {
        OutPacket out = new OutPacket(OutHeader.OBSTACLE_CLEAR_BY_TYPE);
        out.encodeInt(createType);
        return out;
    }

    public static OutPacket obstacle(Atom a) {
        OutPacket out = new OutPacket(OutHeader.BLACK_MAGE_OBSTACLE);
        out.encodeByte(a.createType());
        out.encodeByte(true);
        out.encodeInt(a.type());
        out.encodeInt(a.key());
        out.encodeInt(a.sx());
        out.encodeInt(a.sy());
        out.encodeInt(a.ex());
        out.encodeInt(a.ey());
        out.encodeInt(a.range());
        out.encodeByte(false); // unknown flag, GMS sends 0
        out.encodeArr(new byte[16]); // hit rect (GMS: empty)
        out.encodeInt(a.damR());
        out.encodeInt(0); // mob damR
        out.encodeInt(a.delay());
        out.encodeInt(a.height());
        out.encodeInt(a.speed());
        out.encodeInt(a.maxP());
        out.encodeInt(a.length());
        out.encodeDouble(a.angle());
        out.encodeInt(0); // unknown, GMS sends 0
        out.encodeInt(0); // unknown, GMS sends 0
        out.encodeByte(false); // unknown flag, GMS sends 0
        return out;
    }
}
