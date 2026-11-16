package net.swordie.ms.enums;

/** The result code of TRUNK_SLOT_INC_RESULT; the client shows a message for each. */
public enum TrunkSlotIncResult {
    ALREADY_EXPANDED(-1),
    FAILED(0),
    EXPANDED(1);

    private final int val;

    TrunkSlotIncResult(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}
