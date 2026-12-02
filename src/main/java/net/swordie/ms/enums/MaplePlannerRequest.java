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
    /** Complete All's popup, Yes (0x142F1C470): the done Daily quests and each row's reward checks. No tab field. */
    CompleteAll(4),
    /** Save: the rows the player checked. */
    Save(5),
    /** The row types the tab shows, in the player's order (sender 0x142b20e00). */
    TypeOrder(6),
    /** Complete All's popup closed (0x142F1C370), with the same list as CompleteAll; nothing to do. No tab field. */
    CompleteAllClosed(8);

    private final int val;

    MaplePlannerRequest(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    /** Whether an int tab follows the request type. */
    public boolean hasTab() {
        return this != StartAll && this != CompleteAll && this != CompleteAllClosed;
    }

    public static MaplePlannerRequest getByVal(int val) {
        return Arrays.stream(values()).filter(r -> r.getVal() == val).findAny().orElse(null);
    }
}
