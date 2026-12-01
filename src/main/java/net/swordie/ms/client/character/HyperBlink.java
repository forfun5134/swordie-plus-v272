package net.swordie.ms.client.character;

import net.swordie.ms.Server;
import net.swordie.ms.client.character.events.TeraBlinkRun;
import net.swordie.ms.client.character.keys.FuncKeyRules;
import net.swordie.ms.client.character.quest.requirement.QuestRecordRequirement;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.enums.UserEffectType;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UIGuidePacket;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.script.QuestHandler;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Hyper Blink's World Inside the Hat: Spiegelmann's missions (quests 102425-102448) in a map of their own, as GMS v272
 * runs them. The quest scripts hold the dialogs; this holds the moves in and out of the hat, the level each mission
 * raises the character to and the mission records the game's own actions fill (resources/data/hyper-blink.tsv).
 */
public final class HyperBlink {

    /** [Hyper Blink] World Inside the Hat: Spiegelmann's invitation, and the record of the map to return to. */
    public static final int ENTRY_QUEST = 102425;
    /** [Hyper Blink] Welcome Inside My Hat!: the missions begin */
    public static final int WELCOME_QUEST = 102428;
    private static final int WORLDS_BEYOND_QUEST = 101716;
    private static final String FINAL_KEY = "final";
    private static final int THIRD_JOB_QUEST = 102436;
    private static final int FOURTH_JOB_QUEST = 102439;
    /** Quest.wz Check/1 jobLevelDemand of the 3rd and 4th job missions */
    private static final Map<Integer, Integer> JOB_LEVEL_DEMAND = Map.of(THIRD_JOB_QUEST, 3, FOURTH_JOB_QUEST, 4);
    private static final String ADVANCEMENT_GUIDE_KEY = "guide";
    private static final String ADVANCEMENT_GUIDE_SCRIPT = "hyperBlinkJobGuide";
    /** Hyper Blink : World Inside the Hat (Map.wz fieldScript event_teraBlink_v1). */
    public static final int FIELD = 993236800;
    public static final int TIME_LIMIT_SEC = 2400;
    /** Henesys mPark00: GMS puts every hat exit to Henesys there. */
    private static final int HENESYS_EXIT_PORTAL = 8;
    public static final String RETURN_FIELD_KEY = "rMap";
    public static final String NPC_KEY = "npc";
    private static final int ENTRY_LEVEL = 10;
    public static final String STEP_KEY = "step";
    public static final String STEP_DONE = "done";
    private static final String STEP_SKIPPED = "skip";
    private static final int UNGUIDED_PANEL_X = 30;
    private static final int UNGUIDED_PANEL_Y = 150;
    private static final String MET = "1";
    /** [Hyper Blink] What Skills Do You Have?: spend the SP, put a skill on a key */
    private static final int POTION_QUEST = 102429;
    public static final int SKILL_QUEST = 102430;
    private static final String SP_KEY = "sp";
    private static final String QUICK_SLOT_KEY = "quickSlot";
    public static final int MYSTICAL_POWER_OF_THE_HAT = 80003566;
    /** [Hyper Blink] Stronger With Each Level!: spend the AP */
    public static final int AP_QUEST = 102434;
    private static final String AP_KEY = "ap";
    /** [Hyper Blink] Time to Get Hyper!: learn the unlocked Active Hyper Skills */
    public static final int HYPER_QUEST = 102445;
    private static final String HYPER_KEY = "hyper";
    /** [Hyper Blink] Allies Have Your Back: equip a pet, set its auto potion and auto buff, feed it */
    public static final int PET_QUEST = 102431;
    public static final String PET_EQUIP_KEY = "petEquip";
    public static final String PET_BUFF_KEY = "petBuff";
    public static final String PET_FOOD_KEY = "petFood";
    public static final String PET_POTION_KEY = "petPotion";
    public static final String PET_POTION_HP_KEY = "petPotionHP";
    public static final String PET_POTION_MP_KEY = "petPotionMP";
    /** [Hyper Blink] Equip Your Way to Victory!: Star Force Spiegelmann's Ordinary Necklace to 8 stars */
    public static final int STAR_FORCE_QUEST = 102441;
    public static final int ORDINARY_NECKLACE = 1122444;
    private static final String CUR_STAR_KEY = "curStar";
    /** Quest.wz v272 102441 Check/1 infoex ruc=0 (the necklace's upgrade slots all used), with curStar=8 (AND option) */
    private static final String RUC_KEY = "ruc";
    /** Quest.wz 102441 Check/1 infoex curStar */
    static final int STAR_GOAL = 8;
    private static final String SUCCESS_KEY = "success";
    private static final String FAIL_KEY = "fail";
    /** [Hyper Blink] Look Good, Feel Good!: save a look to the Beauty Salon */
    public static final int LOOK_QUEST = 102440;
    public static final String LOOK_KEY = "mannequin";
    private static final String REWARDED_KEY = "exp";

    private static final String FADE_OUT = "Etc/MinigameClient.img/teraBlink/FadeOut";
    private static final String FADE_IN = "Etc/MinigameClient.img/teraBlink/FadeIn";
    private static final int FADE_ARG = 10;
    private static final int FADE_ARG2 = 25;
    private static final String WARP_DRIVE = "WarpDrive";
    private static final int WARP_OUT_MS = 1080;
    private static final int WARP_IN_MS = 480;
    private static final int[] WARP_PARAMS = {50, 50, 35, 20};
    private static final int PHASE_OUT = 0;
    private static final int PHASE_IN = 1;
    /** the weather item of Spiegelmann's mission notices */
    private static final int NOTICE_ITEM = 5120243;
    private static final int NOTICE_SEC = 4;
    private static final String GUIDE_SCRIPT_PREFIX = "q";
    private static final String GUIDE_SCRIPT_TAG = "g";
    private static final int GUIDE_STEP_TRIES = 20;
    private static final long GUIDE_STEP_RETRY_MS = 500;
    private static final Logger log = LogManager.getLogger();

    record Mission(int quest, int level, int item, String key, String notice) {
    }

    private static final Supplier<Map<Integer, Mission>> MISSIONS = DataTable.cached("hyper-blink", t -> {
        Map<Integer, Mission> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.i("quest"), new Mission(r.i("quest"), r.i("level"), r.i("item"), r.str("key"), r.str("notice")));
        }
        return Map.copyOf(m);
    });

    private HyperBlink() {
    }

    static Mission mission(int questId) {
        return MISSIONS.get().get(questId);
    }

    public static boolean inHat(Char chr) {
        return chr.getField() != null && chr.getFieldID() == FIELD;
    }

    /** Horizon Inside the Hat: the hat's Map.wz forcedReturn, where a character that logs out inside the hat comes back. */
    static boolean onHorizon(Char chr) {
        FieldInfo hat = FieldData.getFieldInfoById(FIELD);
        return hat != null && chr.getFieldID() == hat.getForcedReturn();
    }

    /** The screen warp GMS plays before every move into or out of the hat. */
    public static List<OutPacket> warpEffects() {
        List<OutPacket> packets = new ArrayList<>();
        packets.add(FieldPacket.fieldEffect(FieldEffect.imageFade(PHASE_OUT, FADE_OUT, FADE_ARG, FADE_ARG2)));
        FieldEffect warpOut = FieldEffect.warpDrive(PHASE_OUT, WARP_DRIVE, WARP_OUT_MS, WARP_PARAMS);
        packets.add(FieldPacket.fieldEffect(warpOut));
        packets.add(FieldPacket.fieldEffect(warpOut));
        packets.add(FieldPacket.fieldEffect(FieldEffect.imageFade(PHASE_IN, FADE_IN, FADE_ARG, FADE_ARG2)));
        FieldEffect warpIn = FieldEffect.warpDrive(PHASE_IN, WARP_DRIVE, WARP_IN_MS, WARP_PARAMS);
        packets.add(FieldPacket.fieldEffect(warpIn));
        packets.add(FieldPacket.fieldEffect(warpIn));
        return packets;
    }

    /**
     * Npc.wz shows Spiegelmann (9063173) by this record: npc=0 where he stands in Henesys, npc=1 in Nameless Town. The
     * client's guide watch is the field's, so it ends with the field.
     */
    public static void onFieldEnter(Char chr) {
        chr.setGuideWatchQuestId(0);
        if (chr.getQuestManager().hasQuestInProgress(SKILL_QUEST)
                || chr.getQuestManager().hasQuestCompleted(SKILL_QUEST)) {
            boolean hasHatSkill = chr.hasSkill(MYSTICAL_POWER_OF_THE_HAT);
            if (inHat(chr) && !hasHatSkill) {
                chr.addSkill(MYSTICAL_POWER_OF_THE_HAT, 1, 1);
            } else if (!inHat(chr) && hasHatSkill) {
                removeHatSkill(chr);
            }
        }
        HyperBlinkMissions.resume(chr);
        int npc = switch (chr.getFieldID()) {
            case FieldConstants.HENESYS_FIELD_ID -> 0;
            case ArcaneRiverSkipModule.NAMELESS_TOWN -> 1;
            default -> -1;
        };
        if (npc < 0 || !canMeetSpiegelmann(chr)) {
            return;
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        String value = String.valueOf(npc);
        if (!value.equals(sm.getQRValue(ENTRY_QUEST, NPC_KEY))) {
            sm.setQRValue(ENTRY_QUEST, NPC_KEY, value);
        }
    }

    private static void removeHatSkill(Char chr) {
        chr.removeSkillAndSendPacket(MYSTICAL_POWER_OF_THE_HAT);
        var tsm = chr.getTemporaryStatManager();
        tsm.removeStatsBySkill(MYSTICAL_POWER_OF_THE_HAT);
    }

    static boolean offerAfterStorySkip(Char chr, ScriptManagerImpl sm) {
        if (chr.getFieldID() != FieldConstants.HENESYS_FIELD_ID
                || !BurningModule.isHyper(chr.getAvatarData().getCharacterStat().getBurningType())
                || chr.getQuestManager().hasQuestCompleted(ENTRY_QUEST)
                || MET.equals(sm.getQRValue(ENTRY_QUEST, "start"))) {
            return false;
        }
        QuestInfo quest = QuestData.getQuestInfoById(ENTRY_QUEST);
        if (quest == null) {
            return false;
        }
        sm.stop(ScriptType.Npc);
        QuestHandler.openQuestScript(chr, quest, true, 0);
        return true;
    }

    /** A run's Hyper Burning MAX character meets him under the run; anyone else as v272 has it. */
    public static boolean canMeetSpiegelmann(Char chr) {
        if (TeraBlinkRun.governing(chr).isPresent()) {
            return chr.getLevel() >= ENTRY_LEVEL;
        }
        if (chr.getQuestManager().hasQuestInProgress(ENTRY_QUEST) || chr.getQuestManager().hasQuestCompleted(ENTRY_QUEST)) {
            return true;
        }
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        return cs.getLevel() >= ENTRY_LEVEL && BurningModule.isHyper(cs.getBurningType());
    }

    /**
     * Into the hat for its 40 minutes (a run's visit length while a run governs); the map the character came from is
     * kept to return to. Once the missions have begun the guide window opens with it.
     *
     * @return false when a run holds Tera Blink in the world and neither it nor v272's hat lets the character in:
     * nothing happens
     */
    public static boolean enter(Char chr) {
        if (TeraBlinkRun.context(chr).isPresent() && !canMeetSpiegelmann(chr)) {
            return false;
        }
        Optional<EventContext> run = TeraBlinkRun.governing(chr);
        ScriptManagerImpl sm = chr.getScriptManager();
        warpEffects().forEach(chr::write);
        if (!inHat(chr) && !onHorizon(chr)) {
            sm.setQRValue(ENTRY_QUEST, RETURN_FIELD_KEY, String.valueOf(chr.getFieldID()));
        }
        if (sm.getQRValueByKey(WORLDS_BEYOND_QUEST, FINAL_KEY) == null) {
            sm.setQRValue(WORLDS_BEYOND_QUEST, FINAL_KEY, "0");
        }
        sm.warpInstanceIn(FIELD);
        sm.setInstanceTime(run.map(r -> TeraBlinkRun.entrySeconds(r.profile())).orElse(TIME_LIMIT_SEC),
                returnField(chr));
        if (chr.getQuestManager().hasQuestCompleted(WELCOME_QUEST)) {
            chr.write(FieldPacket.openUI(HyperBlinkMissions.GUIDE_UI));
        }
        return true;
    }

    /** Out of the hat to the map the character entered it from (the Exit button, the last mission). */
    public static void leave(Char chr) {
        int destination = returnField(chr);
        ScriptManagerImpl sm = chr.getScriptManager();
        leaveEffects().forEach(chr::write);
        removeHatSkill(chr);
        sm.warpInstanceOut(destination, destination == FieldConstants.HENESYS_FIELD_ID ? HENESYS_EXIT_PORTAL : 0);
        if (destination != FieldConstants.HENESYS_FIELD_ID || chr.getFieldID() != destination
                || sm.getLastActiveScriptType() != ScriptType.None) {
            return;
        }
        int quest = chr.getQuestManager().hasQuestInProgress(FOURTH_JOB_QUEST) ? FOURTH_JOB_QUEST : THIRD_JOB_QUEST;
        if (chr.getQuestManager().hasQuestInProgress(quest)
                && "1".equals(sm.getQRValue(quest, STEP_KEY))
                && !MET.equals(sm.getQRValue(quest, ADVANCEMENT_GUIDE_KEY))) {
            sm.startScript(quest, ADVANCEMENT_GUIDE_SCRIPT, ScriptType.Npc);
        }
    }

    /**
     * Whether the character already has the job advancement the 3rd or 4th job mission asks for: then Spiegelmann
     * keeps it in the hat and the client completes the mission at once.
     */
    public static boolean hasAdvancement(Char chr, int questId) {
        Integer demand = JOB_LEVEL_DEMAND.get(questId);
        return demand != null && JobConstants.getJobLevel(chr.getJob()) >= demand;
    }

    /** Spiegelmann's send-off at the end of the 3rd and 4th job missions: the hat's skill goes, then the warp, no effects. */
    public static void sendOut(Char chr) {
        removeHatSkill(chr);
        chr.getScriptManager().warpInstanceOut(returnField(chr), 0);
    }

    /** The way out: the guide window closed, the screen warp, the portal sound. */
    public static List<OutPacket> leaveEffects() {
        List<OutPacket> packets = new ArrayList<>();
        packets.add(FieldPacket.closeUI(HyperBlinkMissions.GUIDE_UI));
        packets.addAll(warpEffects());
        packets.add(UserPacket.effect(new Effect(UserEffectType.PlayPortalSE)));
        return packets;
    }

    /** The map entered from; for a run's character, the run's exit, and its final map once Worlds Beyond is done. */
    public static int returnField(Char chr) {
        int entered = intOr(chr.getScriptManager().getQRValue(ENTRY_QUEST, RETURN_FIELD_KEY),
                FieldConstants.HENESYS_FIELD_ID);
        return TeraBlinkRun.governing(chr).map(run -> TeraBlinkRun.field(run.profile(),
                chr.getQuestManager().hasQuestCompleted(HyperBlinkMissions.DOOR_QUEST) ? TeraBlinkRun.FINAL_FIELD_RULE
                        : TeraBlinkRun.EXIT_FIELD_RULE, entered)).orElse(entered);
    }

    private static int intOr(String value, int fallback) {
        try {
            return value == null || value.isEmpty() ? fallback : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /**
     * Levels the character up until it reaches the level, one level-up at a time as if by EXP (so Burning's extra
     * levels apply), leaving no EXP over, as GMS's mission rewards do.
     */
    public static void levelTo(Char chr, int level) {
        int target = Math.min(level, GameConstants.MAX_CHAR_LEVEL);
        while (chr.getLevel() < target) {
            int before = chr.getLevel();
            long need = GameConstants.charExp[before] - chr.getAvatarData().getCharacterStat().getExp();
            chr.addExactExp(Math.max(1, need), false);
            if (chr.getLevel() == before) {
                return;
            }
        }
    }

    /**
     * A completed mission's reward: its level, then the record GMS keeps of it (exp=1). Under a run's LEVEL rule the
     * run gives the level once per run ({@link TeraBlinkRun#completeLevelMission}); the record is kept only once the
     * run paid it or had already, so a hand-in that couldn't commit pays at the next try, and one the run stopped
     * governing meanwhile gets v272's level. Under its EXP rule the mission's EXP was paid as its quest completed
     * ({@link #onQuestCompleted}), so no level is set.
     */
    /** Whether the quest is a Hyper Blink mission that raises the character's level (hyper-blink.tsv). */
    public static boolean hasMissionReward(int questId) {
        Mission m = mission(questId);
        return m != null && m.level() > 0;
    }

    public static void reward(Char chr, int questId) {
        Mission m = mission(questId);
        if (m != null && m.level() > 0) {
            Optional<EventContext> run = TeraBlinkRun.governing(chr);
            if (run.isEmpty()) {
                levelTo(chr, m.level());
            } else if (TeraBlinkRun.missionReward(run) == TeraBlinkRun.MissionReward.TARGET_LEVEL
                    && !runLevel(chr, run.get(), questId, m.level())) {
                return;
            }
        }
        chr.getScriptManager().setQRValue(questId, REWARDED_KEY, MET);
    }

    /**
     * At login, the completed missions that didn't settle. Under a run's EXP rule a mission with no row of the run (its
     * hand-in rolled back) is paid its EXP now, once ({@link TeraBlinkRun#settleMissions}). A mission without its
     * record (exp=1) that would still raise the character is rewarded again by {@link #reward}: the run's level under
     * its LEVEL rule, v272's level when no run governs (its run's commit failed and the run ended since). A mission the
     * character has passed only gets its record, with no level. An EXP-rule mission whose run ended before it settled
     * pays nothing: its record was kept at the hand-in and the EXP rule is the run's alone. Under the LEVEL rule, the
     * missions an EXP rule paid before a switch give their level once ({@link TeraBlinkRun#catchUpLevel}).
     *
     * @return how many missions were settled
     */
    public static int rewardUnsettled(Char chr) {
        if (chr.getQuestManager() == null) {
            return 0;
        }
        Optional<EventContext> run = TeraBlinkRun.governing(chr);
        int res = 0;
        if (TeraBlinkRun.missionReward(run) == TeraBlinkRun.MissionReward.EXP) {
            res += TeraBlinkRun.settleMissions(chr, run.get());
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        for (Mission m : MISSIONS.get().values()) {
            if (!chr.getQuestManager().hasQuestCompleted(m.quest()) || MET.equals(sm.getQRValue(m.quest(), REWARDED_KEY))) {
                continue;
            }
            if (m.level() > chr.getLevel()) {
                reward(chr, m.quest());
            } else {
                sm.setQRValue(m.quest(), REWARDED_KEY, MET);
            }
            if (MET.equals(sm.getQRValue(m.quest(), REWARDED_KEY))) {
                res++;
            }
        }
        if (run.isPresent() && TeraBlinkRun.missionReward(run) == TeraBlinkRun.MissionReward.TARGET_LEVEL
                && catchUp(chr, run.get()) == ActionResult.APPLIED) {
            res++;
        }
        return res;
    }

    /** Under the run's LEVEL rule, the level of the missions its EXP rule paid ({@link TeraBlinkRun#catchUpLevel}). */
    private static ActionResult catchUp(Char chr, EventContext run) {
        ActionResult result = TeraBlinkRun.catchUpLevel(chr, run, HyperBlink::level);
        if (result == ActionResult.RETRY) {
            log.info(String.format("[Tera Blink] The mission levels of %d are given at a later login", chr.getId()));
        }
        return result;
    }

    private static int level(int questId) {
        Mission m = mission(questId);
        return m == null ? 0 : m.level();
    }

    /** A run's mission rule was switched: its online characters now on the LEVEL rule get their missions' level. */
    public static void missionRuleChanged(Collection<Integer> worldIds) {
        missionRuleChanged(worldIds, Server.getInstance().getAllOnlineCharacters());
    }

    /** @param online the characters online now */
    public static void missionRuleChanged(Collection<Integer> worldIds, Collection<Char> online) {
        for (Char chr : online) {
            if (chr.getAccount() == null || !worldIds.contains(chr.getAccount().getWorldId())) {
                continue;
            }
            try {
                Optional<EventContext> run = TeraBlinkRun.governing(chr);
                if (run.isPresent() && TeraBlinkRun.missionReward(run) == TeraBlinkRun.MissionReward.TARGET_LEVEL) {
                    catchUp(chr, run.get());
                }
            } catch (RuntimeException e) {
                log.error("[Tera Blink] " + chr.getName() + " gets the mission levels at the next login", e);
            }
        }
    }

    /** @return whether the mission's level is settled: the run paid it now or before, or v272's was given instead */
    private static boolean runLevel(Char chr, EventContext run, int questId, int level) {
        ActionResult result = TeraBlinkRun.completeLevelMission(chr, run, questId, level);
        if (result == ActionResult.ALREADY_APPLIED) {
            // the EXP rule may have paid it before a switch to LEVEL
            catchUp(chr, run);
        }
        if (result == ActionResult.APPLIED || result == ActionResult.ALREADY_APPLIED) {
            return true;
        }
        if (result == ActionResult.INELIGIBLE && (TeraBlinkRun.governing(chr).isEmpty()
                || TeraBlinkRun.missionOf(run.profile(), questId) == TeraBlinkRun.NO_MISSION)) {
            levelTo(chr, level);
            return true;
        }
        log.info(String.format("[Tera Blink] Quest %d of %d raised no level yet: %s", questId, chr.getId(), result));
        return false;
    }

    /** A quest completed for the first time: under a run's EXP rule a hat mission's quest pays the run's mission EXP. */
    public static void onQuestCompleted(Char chr, int questId) {
        if (mission(questId) == null) {
            return;
        }
        Optional<EventContext> run = TeraBlinkRun.governing(chr);
        if (TeraBlinkRun.missionReward(run) != TeraBlinkRun.MissionReward.EXP) {
            return;
        }
        int mission = TeraBlinkRun.missionOf(run.get().profile(), questId);
        if (mission == TeraBlinkRun.NO_MISSION) {
            return;
        }
        ActionResult result = TeraBlinkRun.completeMission(chr, run.get(), mission);
        if (result != ActionResult.APPLIED) {
            log.info(String.format("[Tera Blink] Quest %d of %d paid no mission EXP: %s", questId, chr.getId(),
                    result));
        }
    }

    /** Spiegelmann's notice that a mission is met ("... Talk to Spiegelmann ..."). */
    public static void notice(Char chr, int questId) {
        Mission m = mission(questId);
        if (m == null || m.notice().isEmpty()) {
            return;
        }
        chr.write(FieldPacket.removeBlowWeather());
        chr.write(FieldPacket.blowWeather(NOTICE_ITEM, m.notice(), NOTICE_SEC, true));
        chr.write(UserPacket.effect(Effect.questCompleteEffect()));
        chr.clearWeatherAfter(TimeUnit.SECONDS.toMillis(NOTICE_SEC));
    }

    /** An item used up: the mission waiting for that item is met. */
    public static void onItemUsed(Char chr, int itemId) {
        for (Mission m : MISSIONS.get().values()) {
            if (m.item() == itemId) {
                meet(chr, m.quest(), m.key());
            }
        }
    }

    /** Skills levelled or put on keys: the skill and Hyper Skill missions check again. */
    public static void onSkillsChanged(Char chr) {
        check(chr, SKILL_QUEST, SP_KEY);
        check(chr, SKILL_QUEST, QUICK_SLOT_KEY);
        check(chr, HYPER_QUEST, HYPER_KEY);
    }

    /** A Star Force attempt on the mission's necklace: the stars it has after a success or a change, then the count. */
    public static void onStarForce(Char chr, int itemId, boolean success, int stars) {
        if (itemId != ORDINARY_NECKLACE || !chr.getQuestManager().hasQuestInProgress(STAR_FORCE_QUEST)) {
            return;
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        String star = String.valueOf(stars);
        if (success || !star.equals(sm.getQRValue(STAR_FORCE_QUEST, CUR_STAR_KEY))) {
            sm.setQRValue(STAR_FORCE_QUEST, CUR_STAR_KEY, star);
        }
        String countKey = success ? SUCCESS_KEY : FAIL_KEY;
        sm.setQRValue(STAR_FORCE_QUEST, countKey, String.valueOf(intOr(sm.getQRValue(STAR_FORCE_QUEST, countKey), 0) + 1));
        refreshEnhancement(chr);
        if (success && stars == STAR_GOAL && allMet(chr, STAR_FORCE_QUEST)) {
            notice(chr, STAR_FORCE_QUEST);
        }
    }

    /**
     * [Hyper Blink] Learn About Equipment Enhancement! (v272 102441) asks for both of the necklace's records: ruc=0,
     * every upgrade slot used (scrolls or Spell Traces), and curStar=8. The scrolls go through many paths, so the
     * necklace (worn or in the inventory, the most enhanced one) is read when it's Star Forced and when the hand-in
     * is refused (q102441f); a mission met by then gets its notice.
     *
     * @return whether the mission is met now
     */
    public static boolean refreshEnhancement(Char chr) {
        if (!chr.getQuestManager().hasQuestInProgress(STAR_FORCE_QUEST)) {
            return false;
        }
        net.swordie.ms.client.character.items.Equip best = null;
        for (var inv : List.of(chr.getEquippedInventory(), chr.getEquipInventory())) {
            for (var item : inv.getItems()) {
                if (item.getItemId() == ORDINARY_NECKLACE && item instanceof net.swordie.ms.client.character.items.Equip e
                        && (best == null || e.getTuc() < best.getTuc()
                        || e.getTuc() == best.getTuc() && e.getChuc() > best.getChuc())) {
                    best = e;
                }
            }
        }
        if (best == null) {
            return false;
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        String ruc = String.valueOf(best.getTuc());
        if (!ruc.equals(sm.getQRValue(STAR_FORCE_QUEST, RUC_KEY))) {
            sm.setQRValue(STAR_FORCE_QUEST, RUC_KEY, ruc);
        }
        String star = String.valueOf(best.getChuc());
        if (!star.equals(sm.getQRValue(STAR_FORCE_QUEST, CUR_STAR_KEY))) {
            sm.setQRValue(STAR_FORCE_QUEST, CUR_STAR_KEY, star);
        }
        return allMet(chr, STAR_FORCE_QUEST);
    }

    /** AP spent: the AP mission checks again. */
    public static void onApChanged(Char chr) {
        check(chr, AP_QUEST, AP_KEY);
    }

    /** A pet potion set in the Equipment window: the HP or MP slot, then the auto potion as a whole. */
    public static void onPetPotionSet(Char chr, boolean hp) {
        meet(chr, PET_QUEST, hp ? PET_POTION_HP_KEY : PET_POTION_MP_KEY);
        meet(chr, PET_QUEST, PET_POTION_KEY);
    }

    /**
     * One part of a mission in progress is done: its record key is set. Once every part is done (the quest's infoex)
     * a guided mission (numbered steps) ends its guide (step=done) and the notice shows, unless the guide watches the
     * record itself: then the client's MISSION_GUIDE_REQUEST moves the guide on (onGuideStep).
     */
    public static void meet(Char chr, int questId, String key) {
        meet(chr, questId, key, true);
    }

    static void meet(Char chr, int questId, String key, boolean finish) {
        if (!chr.getQuestManager().hasQuestInProgress(questId)) {
            return;
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        if (MET.equals(sm.getQRValue(questId, key))) {
            return;
        }
        sm.setQRValue(questId, key, MET);
        if (!finish || chr.getGuideWatchQuestId() == questId || !allMet(chr, questId)) {
            return;
        }
        if (isGuided(sm.getQRValue(questId, STEP_KEY))) {
            sm.setQRValue(questId, STEP_KEY, STEP_DONE);
        }
        notice(chr, questId);
    }

    private static boolean isGuided(String step) {
        return step != null && !step.isEmpty() && step.chars().allMatch(Character::isDigit);
    }

    public static void skipGuide(Char chr, int questId) {
        if (!inHat(chr) || questId < POTION_QUEST || questId > HYPER_QUEST
                || mission(questId) == null || !chr.getQuestManager().hasQuestInProgress(questId)) {
            return;
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        synchronized (sm) {
            if (!isGuided(sm.getQRValue(questId, STEP_KEY))) {
                return;
            }
            if (sm.getLastActiveScriptType() != ScriptType.None) {
                if (sm.getLastActiveScriptType() != ScriptType.Quest
                        || sm.getParentIDByScriptType(ScriptType.Quest) != questId) {
                    return;
                }
                sm.stop(ScriptType.Quest);
            }
            if (chr.getGuideWatchQuestId() == questId) {
                chr.setGuideWatchQuestId(0);
            }
            sm.setQRValue(questId, STEP_KEY, STEP_SKIPPED);
            chr.write(UIGuidePacket.clear(chr.getFieldID()));
            sm.closeUI(HyperBlinkMissions.MISSION_UI);
            sm.openUI(HyperBlinkMissions.MISSION_UI);
            sm.moveUI(HyperBlinkMissions.MISSION_UI, UNGUIDED_PANEL_X, UNGUIDED_PANEL_Y);
            if (allMet(chr, questId)) {
                notice(chr, questId);
            }
        }
    }

    /** The guide waits for the record's key to be met; the client says when (MISSION_GUIDE_REQUEST). */
    public static void watch(Char chr, int questId, String key) {
        chr.setGuideWatchQuestId(questId);
        chr.write(UIGuidePacket.watch(chr.getFieldID(), questId, key, MET));
    }

    /**
     * The client met the watched step of a mission guide: the step moves on and the mission's guide script
     * (q&lt;quest&gt;g, with the new step) runs, as soon as no other script holds the dialog.
     */
    public static void onGuideStep(Char chr, int questId, int step) {
        onGuideStep(chr, questId, step, GUIDE_STEP_TRIES);
    }

    private static void onGuideStep(Char chr, int questId, int step, int tries) {
        ScriptManagerImpl sm = chr.getScriptManager();
        if (sm.getLastActiveScriptType() != ScriptType.None) {
            if (tries > 1) {
                EventManager.addEvent(() -> onGuideStep(chr, questId, step, tries - 1), GUIDE_STEP_RETRY_MS);
            } else {
                log.debug(String.format("Guide step %d of quest %d for %d dropped: a script stayed open", step, questId,
                        chr.getId()));
            }
            return;
        }
        synchronized (sm) {
            if (!advanceGuide(chr, questId, step)) {
                return;
            }
            sm.startScript(questId, GUIDE_SCRIPT_PREFIX + questId + GUIDE_SCRIPT_TAG, ScriptType.Quest,
                    Map.of("startQuest", false, "resignQuest", false, "step", step + 1));
        }
    }

    /** The guide's step after the one the client met, when the mission is in progress at that step. */
    static boolean advanceGuide(Char chr, int questId, int step) {
        if (chr.getGuideWatchQuestId() != questId || !chr.getQuestManager().hasQuestInProgress(questId)) {
            return false;
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        if (!String.valueOf(step).equals(sm.getQRValue(questId, STEP_KEY))) {
            return false;
        }
        chr.setGuideWatchQuestId(0);
        sm.setQRValue(questId, STEP_KEY, String.valueOf(step + 1));
        return true;
    }

    /** Whether every quest record condition of the quest's completion (Quest.wz Check/1 infoex) is met. */
    public static boolean allMet(Char chr, int questId) {
        QuestInfo qi = QuestData.getQuestInfoById(questId);
        if (qi == null) {
            return false;
        }
        return qi.getQuestCompleteRequirements().stream()
                .filter(r -> r instanceof QuestRecordRequirement)
                .allMatch(r -> r.hasRequirements(chr));
    }

    /**
     * A mission part Spiegelmann checks while he talks ("Oh, you already ..."): when the character has already done
     * it, it is met now; with finish false only its record key is set.
     */
    public static boolean check(Char chr, int questId, String key) {
        return check(chr, questId, key, true);
    }

    public static boolean check(Char chr, int questId, String key, boolean finish) {
        if (!chr.getQuestManager().hasQuestInProgress(questId)) {
            return false;
        }
        boolean done = switch (key) {
            case SP_KEY -> AutoSkillPointModule.isOn(chr)
                    || chr.getAvatarData().getCharacterStat().getExtendSP().getTotalSp() == 0;
            case QUICK_SLOT_KEY -> chr.getFuncKeyMap().stream().flatMap(m -> m.getKeymap().stream())
                    .anyMatch(k -> k.getType() == FuncKeyRules.TYPE_SKILL && k.getVal() != 0);
            case AP_KEY -> chr.getStat(Stat.ap) == 0;
            case HYPER_KEY -> chr.getSpentActiveHyperSkillSp()
                    >= SkillConstants.getTotalActiveHyperSpByLevel((short) chr.getLevel());
            case PET_EQUIP_KEY -> !chr.getPets().isEmpty();
            default -> MET.equals(chr.getScriptManager().getQRValue(questId, key));
        };
        if (done) {
            meet(chr, questId, key, finish);
        }
        return done;
    }
}
