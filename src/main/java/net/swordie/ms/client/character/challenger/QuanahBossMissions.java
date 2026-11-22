package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.UserEffectType;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.field.instance.Instance;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Quanah World's boss missions (resources/data/quanah-boss-missions.tsv): an entry spends Silver Entry Passes and
 * opens an hour of free re-entry to the same boss and difficulty, and a solo clear completes the boss's
 * [Dimensional Mission] quest.
 */
public final class QuanahBossMissions {

    static final int ENTRY_PASSES = 61768;
    static final String SILVER_PASSES = "silverCnt";
    static final int RE_ENTRY = 61433;
    static final String RE_ENTRY_BOSS = "reboss";
    static final String RE_ENTRY_DIFFICULTY = "rediff";
    static final String RE_ENTRY_UNTIL = "reTime";
    static final int RE_ENTRY_HOURS = 1;
    static final DateTimeFormatter RE_ENTRY_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    static final String PRACTICE_MODE = "IsPracticeMode";
    static final String CHALLENGE_TEXT = "[Quanah Boss Mission] You are challenging the %s by Yourself mission.";
    static final String SUCCESS_TEXT = "[Quanah Boss Mission] You succeeded in the %s mission.";
    static final String PASSES_USED_TEXT = "You used %d Entry Pass(es). For 1 hour, you can re-enter the same boss and "
            + "difficulty without an Entry Pass.";
    static final String NO_PASSES_TEXT = "You need %d Silver Entry Pass(es) to challenge this boss.";
    /** The boss instance's property naming the mission its solo clear completes. */
    static final String MISSION_PROPERTY = "quanahBossMission";

    public record Mission(int boss, int difficulty, int passes, int quest, String name, Set<Integer> mobs) {
    }

    private static final Supplier<List<Mission>> MISSIONS = DataTable.cached("quanah-boss-missions", t -> t.rows()
            .stream()
            .map(r -> new Mission(r.i("boss"), r.i("difficulty"), r.i("passes"), r.i("quest"), r.str("name").trim(),
                    Arrays.stream(r.str("mobs").split(",")).map(String::trim).filter(s -> !s.isEmpty())
                            .map(Integer::parseInt).collect(Collectors.toSet())))
            .toList());

    private QuanahBossMissions() {
    }

    static Mission mission(int boss, int difficulty) {
        return MISSIONS.get().stream().filter(m -> m.boss() == boss && m.difficulty() == difficulty).findFirst()
                .orElse(null);
    }

    private static Mission missionOf(Char chr, int boss, int difficulty) {
        return chr.getAccount() != null && ChallengerWorld.isLeapTarget(chr.getAccount().getWorldId())
                ? mission(boss, difficulty) : null;
    }

    static boolean reEnters(Quest reEntry, int boss, int difficulty, LocalDateTime now) {
        if (reEntry == null) {
            return false;
        }
        reEntry.convertQRValueToProperties();
        String until = reEntry.getProperty(RE_ENTRY_UNTIL);
        if (until == null || !String.valueOf(boss).equals(reEntry.getProperty(RE_ENTRY_BOSS))
                || !String.valueOf(difficulty).equals(reEntry.getProperty(RE_ENTRY_DIFFICULTY))) {
            return false;
        }
        try {
            return now.isBefore(LocalDateTime.parse(until, RE_ENTRY_TIME));
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    static int silverPasses(Quest passes) {
        if (passes == null) {
            return 0;
        }
        passes.convertQRValueToProperties();
        String value = passes.getProperty(SILVER_PASSES);
        try {
            return value == null ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** @return why this character can't enter the boss now (too few passes), or null */
    public static String refusal(Char chr, int boss, int difficulty) {
        Mission mission = missionOf(chr, boss, difficulty);
        QuestManager qm = chr.getQuestManager();
        if (mission == null || qm == null
                || reEnters(qm.getQuestById(RE_ENTRY), boss, difficulty, ChallengerSeason.nowUtc())) {
            return null;
        }
        return silverPasses(qm.getQuestById(ENTRY_PASSES)) < mission.passes()
                ? String.format(NO_PASSES_TEXT, mission.passes()) : null;
    }

    /**
     * Before the boss warp, in GMS's order: the mission line for a solo entry, the passes spent (none inside the
     * re-entry hour) with the re-entry window, then the portal sound.
     *
     * @return the mission the boss instance tracks, or null
     */
    public static Mission onEnter(Char chr, int boss, int difficulty, boolean solo) {
        Mission mission = missionOf(chr, boss, difficulty);
        QuestManager qm = chr.getQuestManager();
        if (mission == null || qm == null) {
            return null;
        }
        if (solo) {
            String line = String.format(CHALLENGE_TEXT, mission.name());
            chr.write(WvsContext.message(MessagePacket.systemMessage(line)));
            chr.write(UserPacket.scriptProgressMessage(line));
        }
        LocalDateTime now = ChallengerSeason.nowUtc();
        if (!reEnters(qm.getQuestById(RE_ENTRY), boss, difficulty, now)) {
            int left = silverPasses(qm.getQuestById(ENTRY_PASSES)) - mission.passes();
            setRecord(chr, ENTRY_PASSES, SILVER_PASSES, String.valueOf(left));
            setRecord(chr, RE_ENTRY, RE_ENTRY_BOSS, String.valueOf(boss));
            setRecord(chr, RE_ENTRY, RE_ENTRY_DIFFICULTY, String.valueOf(difficulty));
            setRecord(chr, RE_ENTRY, RE_ENTRY_UNTIL, now.plusHours(RE_ENTRY_HOURS).format(RE_ENTRY_TIME));
            chr.chatMessage(ChatType.SystemNotice, String.format(PASSES_USED_TEXT, mission.passes()));
        }
        chr.write(UserPacket.effect(new Effect(UserEffectType.PlayPortalSE)));
        return solo ? mission : null;
    }

    /** After the warp: the boss instance remembers the solo mission its clear completes. */
    public static void track(Char chr, Mission mission) {
        if (mission != null && chr.getInstance() != null) {
            chr.getInstance().addProperty(MISSION_PROPERTY, mission.quest());
        }
    }

    private static void setRecord(Char chr, int questId, String key, String value) {
        Quest quest = chr.getQuestManager().getOrCreateQuestById(questId);
        if (quest == null) {
            return;
        }
        quest.convertQRValueToProperties();
        quest.setProperty(key, value);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    /** A clear monster of a tracked solo mission died: its [Dimensional Mission] quest completes. */
    public static void onMobKilled(Mob mob) {
        Instance instance = mob.getField() == null ? null : mob.getField().getInstance();
        Object tracked = instance == null ? null : instance.getProperty(MISSION_PROPERTY);
        if (!(tracked instanceof Integer quest)) {
            return;
        }
        Mission mission = MISSIONS.get().stream().filter(m -> m.quest() == quest).findFirst().orElse(null);
        if (mission == null || !mission.mobs().contains(mob.getTemplateId())) {
            return;
        }
        for (Char chr : SwordieCoinRewards.creditedInField(mob)) {
            QuestManager qm = chr.getQuestManager();
            if (qm == null || chr.isBossPractice() || !qm.hasQuestInProgress(quest)) {
                continue;
            }
            setRecord(chr, quest, PRACTICE_MODE, "0");
            qm.completeQuestSilently(quest);
            chr.write(WvsContext.message(MessagePacket.systemMessage(String.format(SUCCESS_TEXT, mission.name()))));
        }
        instance.getProperties().remove(MISSION_PROPERTY);
    }
}
