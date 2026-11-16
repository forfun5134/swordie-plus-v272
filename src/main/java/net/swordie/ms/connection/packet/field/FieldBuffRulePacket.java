package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

/**
 * The boss run's buff rule (client 0x145b50140): int a, int on, int c, int d. With on and c set the client keeps its
 * local skill sets aside (0x1454b94b0, 0x1454bd960) until the rule goes off; it answers every one with
 * FIELD_BUFF_RULE_ACK. GMS: a 0 (1 only in the guild battle fields), c 1, d 0.
 */
public class FieldBuffRulePacket {

    private static final int KEEP_SKILL_SETS = 1;

    public static OutPacket rule(boolean on) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_BUFF_RULE);
        outPacket.encodeInt(0);
        outPacket.encodeInt(on ? 1 : 0);
        outPacket.encodeInt(KEEP_SKILL_SETS);
        outPacket.encodeInt(0);
        return outPacket;
    }

    /** GMS's empty answer to FIELD_BUFF_RULE_ACK (client 0x145b502e0 reads nothing). */
    public static OutPacket ackResult() {
        return new OutPacket(OutHeader.FIELD_BUFF_RULE_ACK_RESULT);
    }
}
