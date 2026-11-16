package net.swordie.ms.enums;

/** What GUIDE_FORCE_ATOM carries after its type and interaction object id. */
public enum GuideForceAtomType {
    /** the default: a count and a mob id (any type number that is not listed here) */
    Mob(0),
    /** a short rect */
    Rect(1),
    /** a count, a flip flag and a short rect */
    CountRect(2),
    /** two path ints */
    Path(3),
    ;

    private final int val;

    GuideForceAtomType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    /** The type for a client number; numbers that are not listed read like Mob. */
    public static GuideForceAtomType getByVal(int val) {
        for (GuideForceAtomType type : values()) {
            if (type.val == val) {
                return type;
            }
        }
        return Mob;
    }
}
