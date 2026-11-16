package net.swordie.ms.client.character.hexa;

import net.swordie.ms.connection.OutPacket;

/** A HEXA_MESSAGE: the result of a HEXA_MATRIX_OPERATION, int operation, int message (0 done), then its fields (a stat enhance has none). */
public class HexaMessage {

    private static final int DONE = 0;

    private final int type;
    private final int coreId, level;

    private HexaMessage(int type, int coreId, int level) {
        this.type = type;
        this.coreId = coreId;
        this.level = level;
    }

    /** A node or stat core activated. */
    public static HexaMessage activated(HexaOperation op, int coreId) {
        return new HexaMessage(op.getVal(), coreId, 0);
    }

    /** A node core enhanced to this level. */
    public static HexaMessage enhanced(HexaOperation op, int coreId, int level) {
        return new HexaMessage(op.getVal(), coreId, level);
    }

    /** An operation without fields; type is the request's own number, also one HexaOperation doesn't name. */
    public static HexaMessage done(int type) {
        return new HexaMessage(type, 0, 0);
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(type);
        outPacket.encodeInt(DONE);
        HexaOperation op = HexaOperation.getByVal(type);
        if (op == null) {
            return;
        }
        switch (op) {
            case ActivateNode, ActivateStat -> outPacket.encodeInt(coreId);
            case EnhanceNode -> {
                outPacket.encodeInt(coreId);
                outPacket.encodeInt(level);
            }
            default -> {
            }
        }
    }
}
