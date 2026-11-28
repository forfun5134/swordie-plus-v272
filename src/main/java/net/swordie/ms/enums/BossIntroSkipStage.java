package net.swordie.ms.enums;

/** The stage of a boss intro's Skip window (Out BOSS_INTRO_SKIP_BUTTON). */
public enum BossIntroSkipStage {
    SHOW(1),
    ARMED(2),
    CLOSE(3);

    private final int val;

    BossIntroSkipStage(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}
