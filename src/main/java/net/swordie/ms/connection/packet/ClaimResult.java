package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

/** CLAIM_RESULT (272 0x146029260): the answer to a player report, one StringPool message per result. */
public final class ClaimResult {

    public enum Type {
        REGISTERED(2),
        REPORTED_BY_USER(3),
        TRY_LATER(0x41),
        CHECK_NAME(0x42),
        CANNOT_CONNECT(0x43),
        LIMIT_EXCEEDED(0x44),
        OUTSIDE_HOURS(0x46),
        OTHER_CHANNEL(0x47),
        FALSE_REPORT_BAN(0x48),
        CANNOT_REPORT_SELF(0x49);

        private final int val;

        Type(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    private final Type type;
    private final int perDay;
    private final int usedToday;

    private ClaimResult(Type type, int perDay, int usedToday) {
        this.type = type;
        this.perDay = perDay;
        this.usedToday = usedToday;
    }

    /** "Report successful. You can make %d more report(s) today." with perDay - usedToday. */
    public static ClaimResult registered(int perDay, int usedToday) {
        return new ClaimResult(Type.REGISTERED, perDay, usedToday);
    }

    public static ClaimResult of(Type type) {
        return new ClaimResult(type, 0, 0);
    }

    public void encode(OutPacket out) {
        out.encodeByte(type.getVal());
        if (type == Type.REGISTERED) {
            out.encodeByte(0);
            out.encodeInt(perDay);
            out.encodeInt(usedToday);
        }
    }

    public static OutPacket packet(ClaimResult result) {
        OutPacket out = new OutPacket(OutHeader.CLAIM_RESULT);
        result.encode(out);
        return out;
    }
}
