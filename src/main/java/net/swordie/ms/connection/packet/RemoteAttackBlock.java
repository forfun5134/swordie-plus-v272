package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.util.Position;

/**
 * One skill-specific block the v271 remote attack reader (0x145699040) reads after the hit list: its fields in the
 * client's order (b byte, s short, i int, l long) and where the values come from.
 */
public final class RemoteAttackBlock {

    /** What fills a block; NONE sends zeros, which also keeps every flag of the block off. */
    public enum Value {
        NONE,
        KEY_DOWN,
        REF_POINT,
        POSITION,
        SHOOT_OBJECT;

        long[] of(AttackInfo ai) {
            switch (this) {
                case KEY_DOWN:
                    return new long[]{ai.keyDown};
                case REF_POINT:
                    return point(ai.ptAttackRefPoint);
                case POSITION:
                    return point(ai.pos3);
                case SHOOT_OBJECT:
                    return new long[]{ai.shootObjId, ai.idk5};
                default:
                    return new long[0];
            }
        }

        private static long[] point(Position p) {
            return p == null ? new long[0] : new long[]{p.getX(), p.getY()};
        }
    }

    private final String name;
    private final String fields;
    private final Value value;

    RemoteAttackBlock(String name, String fields, Value value) {
        this.name = name;
        this.fields = fields;
        this.value = value;
    }

    public String getName() {
        return name;
    }

    /** Whether every field letter is one the writer knows. */
    boolean isValid() {
        return !fields.isEmpty() && fields.chars().allMatch(c -> "bsil".indexOf(c) >= 0);
    }

    void encode(OutPacket out, AttackInfo ai) {
        long[] values = value.of(ai);
        for (int i = 0; i < fields.length(); i++) {
            long v = i < values.length ? values[i] : 0;
            switch (fields.charAt(i)) {
                case 'b':
                    out.encodeByte((byte) v);
                    break;
                case 's':
                    out.encodeShort((short) v);
                    break;
                case 'i':
                    out.encodeInt((int) v);
                    break;
                default:
                    out.encodeLong(v);
            }
        }
    }
}
