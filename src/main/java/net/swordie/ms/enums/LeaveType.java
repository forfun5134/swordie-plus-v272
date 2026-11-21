package net.swordie.ms.enums;

/**
 * Created on 1/13/2018.
 */
public enum LeaveType {
    NO_ANIMATION(0),
    ANIMATION(1),

    CHANGE_FIELD(4), // the owner changes maps

    SELF_DESTRUCT(5),

    OWNER_DEAD(9), // off the field until the owner's revive

    RECAST(13), // its skill was cast again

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
