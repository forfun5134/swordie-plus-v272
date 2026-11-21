package net.swordie.ms.enums;

/** Why a Masterpiece or Luna Crystal use failed; the client picks its notice from the low byte (272 0x14603b760). */
public enum MasterPieceFailReason {
    FAILED(0),
    NO_INVENTORY_SLOT(0x1A),
    IDENTICAL_ITEMS(0x36),
    WRONG_ITEM(0x39),
    CASH_INVENTORY_FULL(0x3F),
    CANNOT_FUSE(0x4D),
    CANNOT_USE_NOW(0x54);

    private final int val;

    MasterPieceFailReason(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}
