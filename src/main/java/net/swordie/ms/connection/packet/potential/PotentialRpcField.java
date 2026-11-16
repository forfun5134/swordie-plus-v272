package net.swordie.ms.connection.packet.potential;

/** Flags of a POTENTIAL_RPC_RESULT reply's field mask: which fields follow. */
public enum PotentialRpcField {
    /** 4: the call's result. */
    Result(0x1),
    /**
     * 4: the call's value. A cube family use: 1 when the cube raised the rank (the window's second success effect). A
     * Unicube roll: the line set anew (the bonus potential's are 3-5), which opens the Unicube window. A Violet Cube
     * roll: how many lines to pick.
     */
    Value(0x2),
    /** Compact count, then 4 option per line to pick from. */
    Lines(0x4),
    ;

    private final int val;

    PotentialRpcField(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static int mask(PotentialRpcField... fields) {
        int mask = 0;
        for (PotentialRpcField field : fields) {
            mask |= field.getVal();
        }
        return mask;
    }
}
