package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterBossClears;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * New Recruit Missions (Event List 3/8, window 1803), as GMS v272.2 runs it. The window is client-side
 * (UI.wz/UIWindowEvent2.img/2606newCharacterMission) and reads three records:
 *
 * <ul>
 *   <li>quest-ex 103126: "new=1" unlocks the All New Recruit track, "lethe=1" the Lethe exclusive track. Their
 *       layers (layer:newOnly / layer:letheOnly, the "Available to ..." canvases) are shown while the key is not 1.</li>
 *   <li>600560: "s=1" started; "q1".."q6" = 1 when mission N is complete (shows its Complete button) and 2 when the
 *       mission is claimed (shows its reward lines); "n1".."n6" the same for the Lethe track.</li>
 *   <li>600561: "r1".."r23" (All) and "a1".."a12" (Lethe) per reward line; the line's claim button is shown while the
 *       key is not 2, and the server sets it to 2 once that line's item was given.</li>
 * </ul>
 *
 * <p>GMS 2026-11-19 14:51:58/14:52:04: claiming a mission writes qN=2 and the mission's r lines to 1; claiming a line
 * gives its item and hides the button. The mission and reward tables are in resources/data
 * (new-recruit-missions-272.tsv, new-recruit-rewards-272.tsv), taken from the window's buttons and itemslots.
 */
public final class NewRecruitMissions {

    private static final Logger log = LogManager.getLogger(NewRecruitMissions.class);

    /** The window GMS opens from Event List 3/8; UI_BUTTON_REQUEST's ui id. */
    public static final int WINDOW = 1803;
    /** The event quest (startscript q103126s) whose quest-ex record carries the two track flags. */
    static final int START_QUEST = 103126;
    /** Quest-ex records the window reads. */
    static final int START_RECORD = 600560;
    static final int MISSION_RECORD = 600561;

    static final String KEY_STARTED = "s";
    static final String KEY_ALL = "q";
    static final String KEY_LETHE = "n";
    static final String KEY_ELIGIBLE_NEW = "new";
    static final String KEY_ELIGIBLE_LETHE = "lethe";

    static final String DONE = "1";
    static final String CLAIMED = "2";

    /** A mission row: its Complete button per track and how the server sees it as complete. */
    record Mission(int number, int allClaimButton, int letheClaimButton, String name, String condition, int value) {
    }

    /** A reward line: 600561 key, mission it belongs to, track, the item it gives, and its claim button. */
    record Reward(String line, int mission, boolean lethe, int itemId, int count, int button, String name) {
    }

    private static final Supplier<List<Mission>> MISSIONS = DataTable.cached("new-recruit-missions-272", t ->
            t.rows().stream().map(r -> new Mission(r.i("mission"), r.i("all_claim"), r.i("lethe_claim"),
                    r.str("name"), r.str("condition"), r.i("value", 0))).toList());

    private static final Supplier<List<Reward>> REWARDS = DataTable.cached("new-recruit-rewards-272", t ->
            t.rows().stream().map(r -> new Reward(r.str("line").trim(), r.i("mission"), "lethe".equalsIgnoreCase(r.str("track")),
                    r.i("item"), r.i("count"), r.i("button"), r.str("name"))).toList());

    private NewRecruitMissions() {
    }

    static List<Mission> missions() {
        return MISSIONS.get();
    }

    static List<Reward> rewards() {
        return REWARDS.get();
    }

    static Reward reward(String line) {
        return rewards().stream().filter(r -> r.line().equals(line)).findFirst().orElse(null);
    }

    /** The window opens client-side, so every character gets its records at login. */
    public static void onLogin(Char chr) {
        if (chr.getQuestManager() != null) {
            open(chr);
        }
    }

    /**
     * Channel entries keep the character but the client drops the event records, so the three records are sent whole
     * again (one message each) instead of the per-key writes {@link #open} only makes when a key is missing.
     */
    public static void sync(Char chr) {
        if (chr.getQuestManager() == null) {
            return;
        }
        open(chr);
        resend(chr, START_QUEST);
        resend(chr, START_RECORD);
        resend(chr, MISSION_RECORD);
    }

    private static void resend(Char chr, int recordId) {
        String value = chr.getScriptManager().getQRValue(recordId);
        if (value != null && !value.isEmpty()) {
            chr.getScriptManager().setQRValue(recordId, value, true);
        }
    }

    /** Opening the window: unlock the tracks this character is eligible for and refresh the six mission states. */
    public static void open(Char chr) {
        if (chr.getQuestManager() == null) {
            return;
        }
        setIfMissing(chr, START_QUEST, KEY_ELIGIBLE_NEW, "1");
        boolean lethe = JobConstants.isLethe(chr.getJob());
        if (lethe) {
            setIfMissing(chr, START_QUEST, KEY_ELIGIBLE_LETHE, "1");
        }
        setIfMissing(chr, START_RECORD, KEY_STARTED, "1");
        for (Mission mission : missions()) {
            if (!isComplete(chr, mission) && !alreadyCleared(chr, mission)) {
                continue;
            }
            markComplete(chr, START_RECORD, KEY_ALL + mission.number());
            if (lethe) {
                markComplete(chr, START_RECORD, KEY_LETHE + mission.number());
            }
        }
    }

    /**
     * Answers a click in window 1803: a mission's Complete button unlocks its reward lines, a reward line's button
     * gives its item. Returns whether the button belongs to this window.
     */
    public static boolean onButton(Char chr, int ui, int button) {
        if (ui != WINDOW) {
            return false;
        }
        for (Mission mission : missions()) {
            if (button == mission.allClaimButton()) {
                claimMission(chr, mission, false);
                return true;
            }
            if (button == mission.letheClaimButton()) {
                claimMission(chr, mission, true);
                return true;
            }
        }
        for (Reward reward : rewards()) {
            if (reward.button() == button) {
                claimReward(chr, reward);
                return true;
            }
        }
        return false;
    }

    /**
     * A boss the window's BOSS cards name died: Vellum (Chaos) or Lucid (Easy). Only a solo clear counts, as the
     * cards say "by Yourself".
     */
    public static void onBossDeath(Field field, Mob mob) {
        int mission = bossMission(mob.getTemplateId());
        if (mission == 0) {
            return;
        }
        Char chr = soloKiller(field, mob);
        if (chr != null) {
            onBossKilled(chr, mob.getTemplateId());
        }
    }

    /** 5 for Chaos Vellum, 6 for the Easy Lucid clear (its reward box), 0 for any other mob. */
    static int bossMission(int mobId) {
        return switch (mobId) {
            case BossConstants.VELLUM_CHAOS -> 5;
            case BossConstants.LUCID_REWARD_BOX_EASY -> 6;
            default -> 0;
        };
    }

    /** Marks the mission complete for the killer; package-visible so the test can drive it without a Field. */
    static void onBossKilled(Char chr, int mobId) {
        int mission = bossMission(mobId);
        if (mission == 0) {
            return;
        }
        markComplete(chr, START_RECORD, KEY_ALL + mission);
        if (JobConstants.isLethe(chr.getJob())) {
            markComplete(chr, START_RECORD, KEY_LETHE + mission);
        }
    }

    /** The one character that fought the boss; a one-character boss instance counts even if the box took no damage. */
    private static Char soloKiller(Field field, Mob mob) {
        Collection<Char> fighters = mob.getDamageDone().keySet();
        if (fighters.size() == 1) {
            return fighters.iterator().next();
        }
        Collection<Char> chars = field.getInstance() != null ? field.getInstance().getChars() : field.getCharsReadOnly();
        return chars.size() == 1 ? chars.iterator().next() : null;
    }

    private static void claimMission(Char chr, Mission mission, boolean lethe) {
        String key = (lethe ? KEY_LETHE : KEY_ALL) + mission.number();
        if (!DONE.equals(get(chr, START_RECORD, key))) {
            return; // not complete, or already claimed
        }
        set(chr, START_RECORD, key, CLAIMED);
        Map<String, String> values = new LinkedHashMap<>();
        for (Reward reward : rewards()) {
            if (reward.mission() == mission.number() && reward.lethe() == lethe
                    && !CLAIMED.equals(get(chr, MISSION_RECORD, reward.line()))) {
                values.put(reward.line(), DONE);
            }
        }
        if (!values.isEmpty()) {
            chr.getScriptManager().setQuestEx(MISSION_RECORD, values);
        }
        log.info("New Recruit mission {} {} claimed by {}", mission.number(), lethe ? "(Lethe)" : "", chr.getName());
    }

    private static void claimReward(Char chr, Reward reward) {
        String missionKey = (reward.lethe() ? KEY_LETHE : KEY_ALL) + reward.mission();
        if (!CLAIMED.equals(get(chr, START_RECORD, missionKey))
                || CLAIMED.equals(get(chr, MISSION_RECORD, reward.line()))) {
            return;
        }
        // GMS gives these as event items; a full inventory sends it to the gift box instead of losing it. The marker
        // goes first: the gift box is saved to the database at once, so a crash after it must not leave it claimable.
        set(chr, MISSION_RECORD, reward.line(), CLAIMED);
        EventGifts.give(chr, reward.itemId(), reward.count(), reward.name());
        log.info("New Recruit reward {} ({} x{}) claimed by {}", reward.line(), reward.itemId(), reward.count(),
                chr.getName());
    }

    /** A boss already cleared this period counts for its BOSS card (the clear may predate this code). */
    private static boolean alreadyCleared(Char chr, Mission mission) {
        BossCooldown boss = switch (mission.number()) {
            case 5 -> BossCooldown.VellumHard;
            case 6 -> BossCooldown.LucidEasy;
            default -> null;
        };
        if (boss == null) {
            return false;
        }
        if (chr.getWorld() == null) {
            return false;
        }
        try {
            return CharacterBossClears.blockedUntil(chr, boss) > ResetClock.millis();
        } catch (RuntimeException e) {
            log.warn("New Recruit: could not read {}'s {} clear", chr.getName(), boss, e);
            return false;
        }
    }

    private static boolean isComplete(Char chr, Mission mission) {
        return switch (mission.condition()) {
            case "always" -> true;
            case "level" -> chr.getLevel() >= mission.value();
            case "quest" -> chr.getQuestManager().hasQuestCompleted(mission.value());
            default -> false; // "boss": no solo-clear record yet
        };
    }

    private static void markComplete(Char chr, int recordId, String key) {
        String value = get(chr, recordId, key);
        if (value.isEmpty() || "0".equals(value)) {
            set(chr, recordId, key, DONE);
        }
    }

    private static void setIfMissing(Char chr, int recordId, String key, String value) {
        if (get(chr, recordId, key).isEmpty()) {
            set(chr, recordId, key, value);
        }
    }

    private static String get(Char chr, int recordId, String key) {
        // ScriptManager returns null for a key the record does not have yet; treat it as empty.
        String value = chr.getScriptManager().getQRValue(recordId, key);
        return value == null ? "" : value;
    }

    private static void set(Char chr, int recordId, String key, String value) {
        chr.getScriptManager().setQRValue(recordId, key, value);
    }
}
