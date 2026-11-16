package net.swordie.ms.enums;

/** The modes of UI_STATUS_BAR_PACKET (272 client 0x1451868e0). */
public enum UiStatusBarType {
    SkillCooltimeReset(0);

    private final int val;

    UiStatusBarType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}
