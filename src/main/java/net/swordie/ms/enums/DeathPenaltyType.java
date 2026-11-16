package net.swordie.ms.enums;

/** The short that starts DEATH_PENALTY. */
public enum DeathPenaltyType {
    /** The penalty starts. */
    Set(0),
    /** The penalty's numbers again, on a map change. */
    Update(1),
    /** The penalty is gone. */
    Clear(2),
    ;

    private final int val;

    DeathPenaltyType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static DeathPenaltyType getByVal(int val) {
        for (DeathPenaltyType type : values()) {
            if (type.val == val) {
                return type;
            }
        }
        return null;
    }
}
