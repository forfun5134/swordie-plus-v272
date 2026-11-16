package net.swordie.ms.enums;

/**
 * Created on 1/13/2018.
 */
public enum LeaveType {
    NO_ANIMATION(0),
    ANIMATION(1),

    CHANGE_FIELD(4), // the owner changes maps

    SELF_DESTRUCT(5),

    BAT_LEAVE_TYPE(17),
    REPLACED(18), // taken off to come back at another spot
    ;


    private byte val;

    LeaveType(int val) {
        this.val = (byte) val;
    }

    public byte getVal() {
        return val;
    }
}
