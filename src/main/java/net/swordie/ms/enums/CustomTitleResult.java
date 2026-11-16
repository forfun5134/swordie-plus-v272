package net.swordie.ms.enums;

/** The int that closes SET_USER_CUSTOM_TITLE after the title record. */
public enum CustomTitleResult {
    Set(0),
    /** Refused; a reason follows. */
    Refused(1),
    ;

    private final int val;

    CustomTitleResult(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static CustomTitleResult getByVal(int val) {
        for (CustomTitleResult type : values()) {
            if (type.val == val) {
                return type;
            }
        }
        return null;
    }
}
