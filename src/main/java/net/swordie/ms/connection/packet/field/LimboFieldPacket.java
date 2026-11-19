package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

import java.util.List;
import java.util.Map;

/**
 * CField_Limbo (272 switch 0x142b64ab0): LIMBO_FIELD_RESULT. Spirit Purification energy (0 to 100, full lets the
 * Interact key purify) and the risk gauge (0 to 1000). Phase: 0 for field type 380, 1 for 381/382/384, 2 for 383;
 * the client ignores a packet for another phase. Erosion is the field's player gauge list (FIELD_PLAYER_GAUGE_LIST).
 * 272 added type 3 (int, a second gauge value at 0x142a3e390) and moved 271.5's types 3 and up one higher.
 */
public class LimboFieldPacket {

    public enum LimboResultType {
        Init(0),
        Energy(1),
        Risk(2),
        TurnSoon(4),
        Turn(5),
        PlatformsRestored(13),
        ;

        private final int val;

        LimboResultType(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    public static OutPacket init(int phase, int energy, int risk) {
        OutPacket outPacket = result(LimboResultType.Init);
        outPacket.encodeInt(phase);
        outPacket.encodeInt(energy);
        outPacket.encodeInt(risk);
        return outPacket;
    }

    public static OutPacket energy(int phase, int energy, boolean used) {
        OutPacket outPacket = result(LimboResultType.Energy);
        outPacket.encodeInt(phase);
        outPacket.encodeInt(energy);
        outPacket.encodeByte(used);
        return outPacket;
    }

    public static OutPacket risk(int risk) {
        OutPacket outPacket = result(LimboResultType.Risk);
        outPacket.encodeInt(risk);
        return outPacket;
    }

    public static OutPacket turnSoon(boolean side) {
        OutPacket outPacket = result(LimboResultType.TurnSoon);
        outPacket.encodeByte(side);
        return outPacket;
    }

    public static OutPacket turn(boolean side) {
        OutPacket outPacket = result(LimboResultType.Turn);
        outPacket.encodeByte(side);
        return outPacket;
    }

    /** Field type 383 (272 0x142b6f450): no body. */
    public static OutPacket turnSoon() {
        return result(LimboResultType.TurnSoon);
    }

    /** Field type 383 (272 0x142b6f5b0): the form turned to, 0 being the one the client starts in (0x142b6ef46). */
    public static OutPacket turn(int form) {
        OutPacket outPacket = result(LimboResultType.Turn);
        outPacket.encodeInt(form);
        return outPacket;
    }

    /** The platforms a Spirit Purification (skill) brought back. */
    public static OutPacket platformsRestored(int skillId, List<String> names) {
        OutPacket outPacket = result(LimboResultType.PlatformsRestored);
        outPacket.encodeInt(skillId);
        outPacket.encodeInt(names.size());
        names.forEach(outPacket::encodeString);
        return outPacket;
    }

    private static OutPacket result(LimboResultType type) {
        OutPacket outPacket = new OutPacket(OutHeader.LIMBO_FIELD_RESULT);
        outPacket.encodeInt(type.getVal());
        return outPacket;
    }

    public static OutPacket erosionList(int stamp, Map<Integer, Integer> erosionByCharId) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_PLAYER_GAUGE_LIST);
        outPacket.encodeInt(stamp);
        outPacket.encodeInt(erosionByCharId.size());
        erosionByCharId.forEach((charId, erosion) -> {
            outPacket.encodeInt(charId);
            outPacket.encodeInt(erosion);
        });
        return outPacket;
    }

    public static OutPacket erosionRemove(int stamp, int charId) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_PLAYER_GAUGE_REMOVE);
        outPacket.encodeInt(stamp);
        outPacket.encodeInt(charId);
        return outPacket;
    }
}
