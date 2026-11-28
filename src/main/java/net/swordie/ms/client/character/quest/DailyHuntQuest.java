package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.util.ResetClock;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** The hunt assignments shared by the Daily Planner and the individual quest NPCs (resources/data/daily-hunts.tsv). */
public final class DailyHuntQuest {
    private record Hunt(int[] reducedTo100, int[] reducedTo300, boolean direct, boolean startFirst) { }

    private static final int REDUCED_KILLS = 100;
    private static final int HALF_KILLS = 300;
    private static final int FULL_KILLS = 500;
    private static final int MISSIONS = 3;
    private static final String DATE_KEY = "date";

    private static final Supplier<Map<Integer, Hunt>> HUNTS = DataTable.cached("daily-hunts", t -> {
        Map<Integer, Hunt> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.i("quest"), new Hunt(r.ints("to100"), r.ints("to300"), r.b("direct"), r.b("startFirst")));
        }
        return m;
    });

    private DailyHuntQuest() { }

    public static boolean hasAssignment(int questId) {
        return HUNTS.get().containsKey(questId);
    }

    public static int killCount(Char chr, int questId) {
        Hunt hunt = HUNTS.get().get(questId);
        QuestManager qm = chr.getQuestManager();
        if (hunt == null) {
            return 0;
        }
        if (hunt.direct() || Arrays.stream(hunt.reducedTo100()).anyMatch(qm::hasQuestCompleted)) {
            return REDUCED_KILLS;
        }
        return Arrays.stream(hunt.reducedTo300()).anyMatch(qm::hasQuestCompleted) ? HALF_KILLS : FULL_KILLS;
    }

    /** @return the mission that started, or 0 if the player could not take the assignment. */
    public static int accept(Char chr, int questId) {
        synchronized (chr) {
            QuestManager qm = chr.getQuestManager();
            String today = ResetClock.todayYYMMDD();
            Quest existing = qm.getQuestById(questId);
            Hunt hunt = HUNTS.get().get(questId);
            if (hunt == null || QuestData.getQuestInfoById(questId) == null
                    || (existing != null && today.equals(existing.getProperty(DATE_KEY))) || !qm.canStartQuest(questId)) {
                return 0;
            }
            if (hunt.direct()) {
                qm.addQuest(QuestData.createQuestFromId(questId));
                if (!qm.hasQuestInProgress(questId)) {
                    return 0;
                }
                chr.getScriptManager().setQRValue(questId, DATE_KEY, today);
                return questId;
            }

            int missionId = questId + switch (killCount(chr, questId)) {
                case REDUCED_KILLS -> 1;
                case HALF_KILLS -> 2;
                default -> MISSIONS;
            };
            for (int mission = questId + 1; mission <= questId + MISSIONS; mission++) {
                if (qm.hasQuestInProgress(mission)) {
                    return 0;
                }
            }
            if (QuestData.getQuestInfoById(missionId) == null || !qm.canStartQuestFromScript(missionId)) {
                return 0;
            }
            if (hunt.startFirst()) {
                qm.addQuest(QuestData.createQuestFromId(questId));
                if (!qm.isComplete(questId)) {
                    return 0;
                }
            }
            if (!qm.completeQuest(questId)) {
                return 0;
            }
            chr.getScriptManager().setQRValue(questId, DATE_KEY, today);
            qm.addQuest(QuestData.createQuestFromId(missionId));
            return qm.hasQuestInProgress(missionId) ? missionId : 0;
        }
    }
}
