package net.swordie.ms.enums;

/** The short after the key in EXTRA_SYSTEM_RESULT. */
public enum ExtraSystemType {
    /** GMS sends it right before SET_FIELD. */
    Init(35),
    /** GMS sends it right after clearing the gauge slots on each field entry. */
    GaugesCleared(48),
    /** A gauge slot (Mo Xuan's Tian/Di/Divine and other classes). */
    Gauge(49),
    ;

    private final int val;

    ExtraSystemType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static ExtraSystemType getByVal(int val) {
        for (ExtraSystemType type : values()) {
            if (type.val == val) {
                return type;
            }
        }
        return null;
    }
}
