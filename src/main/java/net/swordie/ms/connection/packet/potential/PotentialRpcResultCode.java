package net.swordie.ms.connection.packet.potential;

/** A POTENTIAL_RPC_RESULT reply's result: Ok plays the window's success effect. */
public enum PotentialRpcResultCode {
    Ok(0),
    Failed(1),
    ;

    private final int val;

    PotentialRpcResultCode(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static PotentialRpcResultCode of(boolean ok) {
        return ok ? Ok : Failed;
    }
}
