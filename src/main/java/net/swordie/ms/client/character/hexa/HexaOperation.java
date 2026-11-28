package net.swordie.ms.client.character.hexa;

/** The HEXA Matrix requests (In HEXA_MATRIX_OPERATION) and the HEXA_MESSAGE replies, as the client numbers them. */
public enum HexaOperation {
    ActivateNode(0),
    EnhanceNode(1),
    ActivateStat(2),
    EnhanceStat(3),
    /** coreId: the main slot (at the node's max level) is copied to the sub slot (272 0x1430aa160, "[Stat] SaveToSubSlot") */
    SaveToSubSlot(4),
    /** coreId, slot: the slot whose lines count (272 0x1430b9e60, "[Stat] SetUsingSlot") */
    SetUsingSlot(5),
    ResetStat(6),
    ChangeStat(7),
    /** Nothing kept server side. */
    SecondPassword(8),
    ;

    private final int val;

    HexaOperation(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    /** @return the operation with this number, or null */
    public static HexaOperation getByVal(int val) {
        for (HexaOperation op : values()) {
            if (op.val == val) {
                return op;
            }
        }
        return null;
    }
}
