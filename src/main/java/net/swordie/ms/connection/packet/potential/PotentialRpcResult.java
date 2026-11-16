package net.swordie.ms.connection.packet.potential;

import net.swordie.ms.connection.OutPacket;

import java.util.List;

/**
 * The reply to one Enhance window cube call: 4 call id, 4 call status, then the call's own reply, a field mask
 * (PotentialRpcField) and the fields it names.
 */
public class PotentialRpcResult {

    /** The call status before the reply; anything else fails the call itself. */
    private static final int CALL_OK = 0;

    private final PotentialRpcResultType type;
    private final int callId;
    private final PotentialRpcResultCode result;
    private int value;
    private List<Integer> lines;

    private PotentialRpcResult(PotentialRpcResultType type, int callId, PotentialRpcResultCode result) {
        this.type = type;
        this.callId = callId;
        this.result = result;
    }

    public static PotentialRpcResult cubeUse(int callId, PotentialRpcResultCode result, boolean rankUp) {
        PotentialRpcResult r = new PotentialRpcResult(PotentialRpcResultType.CubeUse, callId, result);
        r.value = rankUp ? 1 : 0;
        return r;
    }

    /** @param line the line set anew (the bonus potential's are 3-5); the client opens the Unicube window on it */
    public static PotentialRpcResult uniCube(int callId, PotentialRpcResultCode result, int line) {
        PotentialRpcResult r = new PotentialRpcResult(PotentialRpcResultType.UniCubeUse, callId, result);
        r.value = line;
        return r;
    }

    public static PotentialRpcResult uniCubeConfirm(int callId, PotentialRpcResultCode result) {
        return new PotentialRpcResult(PotentialRpcResultType.UniCubeConfirm, callId, result);
    }

    /**
     * The lines to pick from and how many to pick come only with Ok; the client sends the pick once that many are
     * checked.
     */
    public static PotentialRpcResult violetCube(int callId, PotentialRpcResultCode result, int pickCount,
                                                List<Integer> lines) {
        PotentialRpcResult r = new PotentialRpcResult(PotentialRpcResultType.VioletCubeUse, callId, result);
        r.value = pickCount;
        r.lines = lines;
        return r;
    }

    public static PotentialRpcResult violetCubePick(int callId, PotentialRpcResultCode result) {
        return new PotentialRpcResult(PotentialRpcResultType.VioletCubePick, callId, result);
    }

    public PotentialRpcResultType getType() {
        return type;
    }

    public PotentialRpcResultCode getResult() {
        return result;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(callId);
        outPacket.encodeInt(CALL_OK);
        switch (type) {
            case CubeUse:
                outPacket.encodeByte(PotentialRpcField.mask(PotentialRpcField.Result, PotentialRpcField.Value));
                outPacket.encodeInt(result.getVal());
                outPacket.encodeInt(value);
                break;
            case UniCubeUse:
                // a roll that failed answers with the result only: the line would open the Unicube window
                boolean rolled = result == PotentialRpcResultCode.Ok;
                outPacket.encodeByte(rolled
                        ? PotentialRpcField.mask(PotentialRpcField.Result, PotentialRpcField.Value)
                        : PotentialRpcField.Result.getVal());
                outPacket.encodeInt(result.getVal());
                if (rolled) {
                    outPacket.encodeInt(value);
                }
                break;
            case UniCubeConfirm:
            case VioletCubePick:
                outPacket.encodeByte(PotentialRpcField.Result.getVal());
                outPacket.encodeInt(result.getVal());
                break;
            case VioletCubeUse:
                boolean withLines = result == PotentialRpcResultCode.Ok && lines != null && !lines.isEmpty();
                outPacket.encodeByte(withLines
                        ? PotentialRpcField.mask(PotentialRpcField.Result, PotentialRpcField.Value,
                        PotentialRpcField.Lines)
                        : PotentialRpcField.Result.getVal());
                outPacket.encodeInt(result.getVal());
                if (withLines) {
                    outPacket.encodeInt(value);
                    outPacket.encodeCompactInt(lines.size());
                    for (int option : lines) {
                        outPacket.encodeInt(option);
                    }
                }
                break;
        }
    }
}
