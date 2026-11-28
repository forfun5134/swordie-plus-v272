package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

/** The pattern-system boss field (Baldrix; client 0x141b6d940): BOSS_PATTERN_FIELD_RESULT. */
public class BossPatternFieldPacket {

    public enum BossPatternResultType {
        DeathCount(7),
        RoomGauges(14),
        ;

        private final int val;

        BossPatternResultType(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    /** The 4-digit death count number (Baldrix: the party's Magic Erosion so far, 0 to 1000; GMS sends no effect). */
    public static OutPacket deathCount(int value, boolean effect) {
        OutPacket outPacket = result(BossPatternResultType.DeathCount);
        outPacket.encodeByte(effect);
        outPacket.encodeInt(value);
        return outPacket;
    }

    /**
     * Baldrix's phase 1 Overflowing Magic, all rooms at once (as on GMS, after each change): the gauge of each room
     * (keyed by the room's field type), five lists GMS sends empty in phase 1 (the first sometimes holds Baldrix's
     * room and a number), which rooms hold a player, then whether the gauges have started.
     */
    public static OutPacket roomGauges(int[] roomIds, int[] values, boolean[] occupied, boolean started) {
        OutPacket outPacket = result(BossPatternResultType.RoomGauges);
        outPacket.encodeInt(roomIds.length);
        for (int i = 0; i < roomIds.length; i++) {
            outPacket.encodeInt(roomIds[i]);
            outPacket.encodeInt(values[i]);
        }
        for (int list = 0; list < 5; list++) {
            outPacket.encodeInt(0);
        }
        outPacket.encodeInt(roomIds.length);
        for (int i = 0; i < roomIds.length; i++) {
            outPacket.encodeInt(roomIds[i]);
            outPacket.encodeInt(occupied[i] ? 1 : 0);
        }
        outPacket.encodeInt(started ? 1 : 0);
        outPacket.encodeByte(0);
        return outPacket;
    }

    private static OutPacket result(BossPatternResultType type) {
        OutPacket outPacket = new OutPacket(OutHeader.BOSS_PATTERN_FIELD_RESULT);
        outPacket.encodeInt(type.getVal());
        return outPacket;
    }
}
