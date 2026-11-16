package net.swordie.ms.enums;

import java.util.Arrays;

/** A Maple Planner row type as MAPLE_PLANNER_MODIFIED TypeOrder sends it, and its name in the tab's typeOrder. */
public enum MaplePlannerRowType {
    Contents(2, "contents"),
    Quest(3, "quest"),
    BossDaily(4, "bossDaily"),
    BossWeekly(5, "bossWeekly");

    private final int val;
    private final String name;

    MaplePlannerRowType(int val, String name) {
        this.val = val;
        this.name = name;
    }

    public int getVal() {
        return val;
    }

    public String getName() {
        return name;
    }

    public static MaplePlannerRowType getByVal(int val) {
        return Arrays.stream(values()).filter(t -> t.getVal() == val).findAny().orElse(null);
    }
}
