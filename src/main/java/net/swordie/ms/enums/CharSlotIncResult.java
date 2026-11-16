package net.swordie.ms.enums;

/** The result code of CHAR_SLOT_INC_RESULT; the client shows a message for each. */
public enum CharSlotIncResult {
    USED_TOO_SOON_COUPON(-100),
    USED_TOO_SOON(-2),
    ALREADY_EXPANDED(-1),
    FAILED(0),
    EXPANDED(1);

    private final int val;

    CharSlotIncResult(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}
