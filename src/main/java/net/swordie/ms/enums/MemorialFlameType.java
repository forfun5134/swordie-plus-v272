package net.swordie.ms.enums;

/** What BLACK_FLAME_OF_RESURRECTION_MODIFIED tells the client (the int that starts the packet). */
public enum MemorialFlameType {
    /** A flame was used without a keep/replace choice: ends the Enhance window's Bonus Stats step. */
    Applied(0),
    /** The before/after window with the reset results. */
    Window(1),
    /** Closes the window. */
    Clear(2),
    ;

    private final int val;

    MemorialFlameType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static MemorialFlameType getByVal(int val) {
        for (MemorialFlameType type : values()) {
            if (type.val == val) {
                return type;
            }
        }
        return null;
    }
}
