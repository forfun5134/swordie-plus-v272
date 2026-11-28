package net.swordie.ms.enums;

/** The reason after a refused SET_USER_CUSTOM_TITLE (272 0x145f92540 picks the message by it). */
public enum CustomTitleFailReason {
    /** This cannot be used. */
    CannotBeUsed(1),
    /** This can only be used as the Frame. */
    FrameOnly(2),
    /** Set up a Custom Boost Title. */
    NotSetUp(3),
    /** One of the Titles used to assemble the Custom title has expired. */
    SourceTitleExpired(4),
    /** The Custom Boost Title has expired. */
    Expired(5),
    /** 30 minutes have not passed yet; the minutes left follow. */
    TooSoon(6),
    /** A Custom Boost Title can't be assembled while a Custom Boost Title is equipped. */
    WhileEquipped(7),
    ;

    private final int val;

    CustomTitleFailReason(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}
