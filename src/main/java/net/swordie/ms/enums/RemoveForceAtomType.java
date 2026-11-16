package net.swordie.ms.enums;

/** How REMOVE_FORCE_ATOM picks the force atoms to remove (the int that starts the packet). */
public enum RemoveForceAtomType {
    /** one force atom by its key and the character id */
    ByKeyAndChar(1),
    /** the same layout, for the other client handler */
    ByKeyAndChar2(2),
    /** a counted list of keys, then the character id */
    ByKeys(3),
    ;

    private final int val;

    RemoveForceAtomType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static RemoveForceAtomType getByVal(int val) {
        for (RemoveForceAtomType type : values()) {
            if (type.val == val) {
                return type;
            }
        }
        return null;
    }
}
