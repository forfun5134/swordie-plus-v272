package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.FileTime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Quanah's Dimensional Missions (resources/data/dimensional-missions.tsv): the client asks for a mission's start script
 * once its Quest.wz Check is met and GMS completes it at once; the emergency escape clears the Round missions.
 */
public final class DimensionalMissions {

    static final int INSPECTOR = 506503;
    static final int DIMENSIONAL_SKILLS = 506362;
    static final int BATTLESIM = 506521;
    /** Only set by GMS after the first Round mission (Inspector Lv. 5); what it counts is not known. */
    static final int MISSION_NOTICE = 506697;
    static final int FIRST_MISSION = 69197;
    static final String MISSION_NOTICE_KEY = "r31";
    /** Server-only: the Round missions that already gave their Mapae Module point. */
    static final int MODULE_POINTS_GIVEN = 89999930;

    static final String STATE = "state";
    static final String COMPLETED = "2";
    static final String MODULE_POINTS = "maxmpp";
    static final String MODULE_SLOT_PREFIX = "mps";
    static final String ROUND_SCORE = "rscore";
    static final String ROUND_BEST = "rscoremax";
    static final String ROUND_BEST_RUN = "rscoremaxr";
    static final String PERMANENT_SCORE = "pscore";
    static final String RUN = "run";
    static final String EXP = "exp";
    static final String LEVEL = "level";
    static final String LIFE = "life";
    static final int START_LEVEL = 1;
    static final int LIVES = 2;

    enum Type {ROUND, PERMANENT}

    public record Mission(int quest, int points, String category, Type type, String name) {
    }

    private static final Supplier<Map<Integer, Mission>> MISSIONS = DataTable.cached("dimensional-missions", t -> {
        Map<Integer, Mission> missions = new LinkedHashMap<>();
        for (DataTable.Row r : t.rows()) {
            missions.put(r.i("quest"), new Mission(r.i("quest"), r.i("points"), r.str("category").trim(),
                    Type.valueOf(r.str("type").trim().toUpperCase(Locale.ROOT)), r.str("name").trim()));
        }
        return Collections.unmodifiableMap(missions);
    });

    private DimensionalMissions() {
    }

    static Collection<Mission> missions() {
        return MISSIONS.get().values();
    }

    private static final Supplier<Map<Integer, Integer>> LEVEL_EXP = DataTable.cached("inspector-levels", t -> {
        Map<Integer, Integer> levels = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            levels.put(r.i("level"), r.i("exp"));
        }
        return Collections.unmodifiableMap(levels);
    });

    public static boolean isMission(int questId) {
        return MISSIONS.get().containsKey(questId);
    }

    /** In GMS's order. */
    public static boolean complete(Char chr, int questId) {
        Mission mission = MISSIONS.get().get(questId);
        QuestManager qm = chr.getQuestManager();
        if (mission == null || qm == null || !markCompleted(qm, questId)) {
            return false;
        }
        Quest quest = qm.getQuestById(questId);
        quest.setProperty(STATE, COMPLETED);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        if (firstModulePoint(qm, mission)) {
            Quest skills = qm.getOrCreateExRecord(DIMENSIONAL_SKILLS);
            set(chr, skills, MODULE_POINTS, intOf(skills, MODULE_POINTS) + 1);
        }
        Quest inspector = qm.getOrCreateExRecord(INSPECTOR);
        if (mission.type() == Type.ROUND) {
            int score = intOf(inspector, ROUND_SCORE) + mission.points();
            set(chr, inspector, ROUND_SCORE, score);
            if (score > intOf(inspector, ROUND_BEST)) {
                set(chr, inspector, ROUND_BEST, score);
                set(chr, inspector, ROUND_BEST_RUN, intOf(inspector, RUN));
            }
        } else {
            set(chr, inspector, PERMANENT_SCORE, intOf(inspector, PERMANENT_SCORE) + mission.points());
        }
        if (questId == FIRST_MISSION) {
            set(chr, qm.getOrCreateExRecord(MISSION_NOTICE), MISSION_NOTICE_KEY, 1);
        }
        chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
        chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
        return true;
    }

    /** Only the COMPLETE record, as GMS: the mission quest is never sent as started. */
    private static boolean markCompleted(QuestManager qm, int questId) {
        Quest quest = qm.getQuestById(questId);
        if (quest != null && quest.getStatus() == QuestStatus.Completed) {
            return false;
        }
        if (quest != null && quest.getStatus() == QuestStatus.Started) {
            return qm.completeQuestSilently(questId);
        }
        Quest done = new Quest(questId, QuestStatus.Completed);
        done.setCompletedTime(FileTime.currentTime());
        qm.addQuest(done);
        return true;
    }

    /** A Permanent mission completes once; a Round one gives its point only the first time (SEN-D, 693100034). */
    private static boolean firstModulePoint(QuestManager qm, Mission mission) {
        if (mission.type() == Type.PERMANENT) {
            return true;
        }
        String given = qm.getHiddenRecord(MODULE_POINTS_GIVEN);
        List<String> quests = given == null || given.isEmpty() ? new ArrayList<>()
                : new ArrayList<>(Arrays.asList(given.split(",")));
        String id = String.valueOf(mission.quest());
        if (quests.contains(id)) {
            return false;
        }
        quests.add(id);
        qm.setHiddenRecord(MODULE_POINTS_GIVEN, String.join(",", quests));
        return true;
    }

    /** A Quanah World kill of a mob with Inspector EXP (Mob.wz info/quanahExp), written with each kill as GMS does. */
    public static void onHunt(Char chr, int quanahExp) {
        QuestManager qm = chr.getQuestManager();
        if (quanahExp > 0 && qm != null && chr.getAccount() != null
                && ChallengerWorld.isLeapTarget(chr.getAccount().getWorldId())) {
            addHuntExp(chr, qm, quanahExp);
        }
    }

    /** Inspector EXP from elsewhere than a kill (a Battlesim floor clear), with the same level-ups. */
    public static void addInspectorExp(Char chr, int exp) {
        QuestManager qm = chr.getQuestManager();
        if (exp > 0 && qm != null) {
            addHuntExp(chr, qm, exp);
        }
    }

    /** A hunt's Inspector EXP: the first kill adds level 1, a later kill can level up. */
    static void addHuntExp(Char chr, QuestManager qm, int quanahExp) {
        Quest inspector = qm.getOrCreateExRecord(INSPECTOR);
        inspector.convertQRValueToProperties();
        int exp = intOf(inspector, EXP) + quanahExp;
        int level = inspector.hasProperty(LEVEL) ? intOf(inspector, LEVEL) : START_LEVEL;
        Integer levelExp = LEVEL_EXP.get().get(level);
        if (levelExp != null && exp >= levelExp) {
            exp -= levelExp;
            level++;
        }
        inspector.getProperties().put(EXP, String.valueOf(exp));
        inspector.getProperties().put(LEVEL, String.valueOf(level));
        inspector.setQRValueToProperties();
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(inspector)));
    }

    /** The emergency escape's reset, as GMS: the module points and slots stay. */
    public static void resetRound(Char chr) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        Quest skills = qm.getOrCreateExRecord(DIMENSIONAL_SKILLS);
        skills.convertQRValueToProperties();
        skills.getProperties().keySet().removeIf(k -> !k.equals(MODULE_POINTS) && !k.startsWith(MODULE_SLOT_PREFIX));
        skills.setQRValueToProperties();
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(skills)));

        Quest inspector = qm.getOrCreateExRecord(INSPECTOR);
        int run = intOf(inspector, RUN) + 1;
        inspector.getProperties().put(EXP, "0");
        inspector.getProperties().put(LEVEL, String.valueOf(START_LEVEL));
        inspector.getProperties().put(LIFE, String.valueOf(LIVES));
        inspector.getProperties().put(RUN, String.valueOf(run));
        inspector.getProperties().put(ROUND_SCORE, "0");
        inspector.setQRValueToProperties();
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(inspector)));

        Quest battlesim = qm.getOrCreateExRecord(BATTLESIM);
        clear(battlesim);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(battlesim)));

        for (Mission mission : missions()) {
            if (mission.type() != Type.ROUND) {
                continue;
            }
            Quest quest = qm.getQuestById(mission.quest());
            if (quest == null) {
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(mission.quest(), "")));
                continue;
            }
            clear(quest);
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
            qm.removeQuest(quest);
        }
    }

    private static void clear(Quest record) {
        record.getProperties().clear();
        record.setQrValue("");
    }

    private static void set(Char chr, Quest record, String key, int value) {
        record.convertQRValueToProperties();
        record.setProperty(key, value);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
    }

    private static int intOf(Quest record, String key) {
        String value = record.getProperty(key);
        try {
            return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
