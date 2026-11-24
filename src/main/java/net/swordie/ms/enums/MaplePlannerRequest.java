package net.swordie.ms.enums;

import java.util.Arrays;

/**
 * In MAPLE_PLANNER_MODIFIED request types.
 */
public enum MaplePlannerRequest {
    /** A row's Start (it completes the mission instead once it's done). */
    Start(0),
    /** A row's Complete. */
    Complete(1),
    /** Move to the row's map. */
    Move(2),
    /** Accept All for the scheduled Daily quests. The request has no tab or row fields. */
    StartAll(3),
    /** Save: the rows the player checked. */
    Save(5),
    /** The row types the tab shows, in the player's order (sender 0x142b20e00). */
    TypeOrder(6);

    private final int val;

    MaplePlannerRequest(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static MaplePlannerRequest getByVal(int val) {
        return Arrays.stream(values()).filter(r -> r.getVal() == val).findAny().orElse(null);
    }
}
