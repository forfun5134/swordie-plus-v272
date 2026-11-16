package net.swordie.ms.enums;

import java.util.Arrays;

/**
 * The Maple Planner's tabs: the quest-ex record GMS keeps each tab's choices in ("scheduled=&lt;flags&gt;" and
 * "typeOrder=&lt;types&gt;"), the Etc.wz MapleScheduler.img/contents tab with its rows, and the tab whose rows have
 * quests the planner can start (none for bosses).
 */
public enum MaplePlannerTab {
    Daily(1, 39395, "daily", "daily"),
    Weekly(2, 39396, "weekly", "weekly"),
    Boss(3, 39397, "boss", null);

    private final int val;
    private final int recordId;
    private final String rowsTab;
    private final String schedulerTab;

    MaplePlannerTab(int val, int recordId, String rowsTab, String schedulerTab) {
        this.val = val;
        this.recordId = recordId;
        this.rowsTab = rowsTab;
        this.schedulerTab = schedulerTab;
    }

    public int getVal() {
        return val;
    }

    public int getRecordId() {
        return recordId;
    }

    public String getRowsTab() {
        return rowsTab;
    }

    public String getSchedulerTab() {
        return schedulerTab;
    }

    public static MaplePlannerTab getByVal(int val) {
        return Arrays.stream(values()).filter(t -> t.getVal() == val).findAny().orElse(null);
    }
}
