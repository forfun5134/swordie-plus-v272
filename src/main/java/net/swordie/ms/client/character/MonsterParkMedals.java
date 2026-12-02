package net.swordie.ms.client.character;

import net.swordie.ms.util.ResetClock;

/**
 * [Monster Park] Daily Medal Challenge (15196): while it's in progress, each Monster Park clear counts toward that
 * day of the week's medal (15181 Monday ... 15187 Sunday). Their Quest.wz Check/1 reads record 15179: key "0"
 * (Sunday) to "6" (Saturday) for Monster Park clears, at least 30, or "ex0" to "ex6" for Monster Park Extreme
 * clears, at least 3 ("Clear Monster Park 30 times or Monster Park Extreme 3 times on Monday").
 */
public final class MonsterParkMedals {

    public static final int CHALLENGE_QUEST = 15196;
    public static final int COUNT_RECORD = 15179;

    private MonsterParkMedals() {
    }

    /** A clear at the final exit (counted, so rewarded); extreme for Monster Park Extreme. */
    public static void onClear(Char chr, boolean extreme) {
        if (chr == null || chr.getQuestManager() == null
                || !chr.getQuestManager().hasQuestInProgress(CHALLENGE_QUEST)) {
            return;
        }
        int day = ResetClock.today().getDayOfWeek().getValue() % 7; // Sunday 0 ... Saturday 6
        String key = (extreme ? "ex" : "") + day;
        var sm = chr.getScriptManager();
        int count;
        try {
            count = Integer.parseInt(sm.getQRValue(COUNT_RECORD, key));
        } catch (NumberFormatException | NullPointerException e) {
            count = 0;
        }
        sm.setQRValue(COUNT_RECORD, key, String.valueOf(count + 1));
    }
}
