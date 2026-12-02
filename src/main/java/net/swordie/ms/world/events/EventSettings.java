package net.swordie.ms.world.events;

import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.events.ItemBurningMissions;
import net.swordie.ms.client.character.events.TeraBlinkDialogue;
import net.swordie.ms.client.character.events.TeraBlinkSummons;
import net.swordie.ms.client.character.events.TeraBlinkSummons.Stats;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
import net.swordie.ms.world.events.EventSetting.Kind;
import net.swordie.ms.world.events.RunOverrideStore.Scope;
import net.swordie.ms.world.events.RunOverrideStore.Stored;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** The burning-event settings an admin can override per run, and the shipped value each one starts from. */
public final class EventSettings {
    private static final Logger log = LogManager.getLogger(EventSettings.class);
    public static final String WAVE_PREFIX = "tera.wave.";
    public static final String SUMMONS_KEY = "table";
    public static final int MAX_LINES = 10;
    public static final int MAX_LINE_LENGTH = 1000;
    public static final String LIMIT_SCOPE = "burn.limit_scope";
    public static final String MAX_CHARACTERS = "burn.max_characters";
    public static final int MIN_CHARACTERS = 1;
    public static final String MISSION_RULE = "tera.mission_rule";
    public static final String STAGE_PROFILE = "item.stage_profile";
    public static final String WORLD_SCOPE = "item.world_scope";
    public static final String ITEM_NEW_CHARACTERS_ONLY = "item.new_characters_only";
    public static final String ITEM_LIMIT_SCOPE = "item.limit_scope";
    public static final String ITEM_CREST_PER_PASS = "item.crest_per_pass";
    public static final String ITEM_PASSES_PER_WEEK = "item.passes_per_week";
    public static final String ITEM_KILLS_PER_PASS = "item.kills_per_pass";
    public static final String ITEM_PASS_PRICE = "item.pass_price";
    public static final String CHALLENGER_WORLD_SCOPE = "challenger.world_scope";
    public static final String CHALLENGER_MIN_LEVEL = "challenger.min_level";
    public static final String CHALLENGER_WEEKLY_RESET = "challenger.weekly_reset";
    public static final String CHALLENGER_WEEKLY_EXP_CAP = "challenger.weekly_exp_cap";
    public static final String CHALLENGER_POINTS_PER_MISSION = "challenger.points_per_mission";
    public static final String CHALLENGER_EXP_PASS_PRICE = "challenger.exp_pass_price";
    public static final String CHALLENGER_PREMIUM_PASS_PRICE = "challenger.premium_pass_price";
    public static final String CHALLENGER_BUY_POINTS_PRICE = "challenger.buy_points_price";
    public static final String CHALLENGER_BUY_POINTS_WEEKLY_CAP = "challenger.buy_points_weekly_cap";
    public static final String CHALLENGER_CATCHUP_MISSED_ONLY = "challenger.catchup_missed_only";
    public static final String CHALLENGER_GRANT_SUPPORT_SKILL = "challenger.grant_support_skill";
    public static final String CHALLENGER_REWARD_EXPIRY_DAYS = "challenger.reward_expiry_days";
    public static final String EXPRESS_MIN_LEVEL = "express.min_level";
    public static final String EXPRESS_MAX_DAYS = "express.max_days";
    public static final String EXPRESS_KILLS_PER_DAY = "express.kills_per_day";
    public static final String EXPRESS_PASS_PRICE = "express.pass_price";
    public static final String EXPRESS_CATCHUP_ENABLED = "express.catchup_enabled";
    public static final String EXPRESS_CATCHUP_PRICE = "express.catchup_price";
    public static final String EXPRESS_REWARD_EXPIRY_DAYS = "express.reward_expiry_days";
    public static final String SHINE_ALLOW_SIA = "shine.allow_sia";
    public static final String SHINE_NEW_CHARACTERS_ONLY = "shine.new_characters_only";
    public static final String SHINE_PREMIUM_PASS_PRICE = "shine.premium_pass_price";
    public static final String SHINE_FASHION_PASS_PRICE = "shine.fashion_pass_price";
    public static final String SHINE_FASHION_DAILY_UNLOCK = "shine.fashion_daily_unlock";
    public static final String SHINE_BONUS_EXP_PCT = "shine.bonus_exp_pct";
    public static final String SHINE_BONUS_DROP_PCT = "shine.bonus_drop_pct";
    public static final String SHINE_REVIVE_IN_PLACE = "shine.revive_in_place";
    public static final String SHINE_DAILY_TIME_CAP_MINUTES = "shine.daily_time_cap_minutes";
    public static final String SHINE_TIME_GIFT_HOURS_1 = "shine.time_gift_hours_1";
    public static final String SHINE_TIME_GIFT_HOURS_2 = "shine.time_gift_hours_2";
    public static final String SHINE_TIME_GIFT_HOURS_3 = "shine.time_gift_hours_3";
    public static final String SHINE_TIME_GIFT_HOURS_4 = "shine.time_gift_hours_4";
    public static final String SHINE_REWARD_EXPIRY_DAYS = "shine.reward_expiry_days";
    private static final List<String> SHINE_TIME_GIFT_HOURS = List.of(
            SHINE_TIME_GIFT_HOURS_1, SHINE_TIME_GIFT_HOURS_2, SHINE_TIME_GIFT_HOURS_3, SHINE_TIME_GIFT_HOURS_4);
    public static final int MIN_SUMMON_ROWS = 2;
    public static final int MAX_SUMMON_ROWS = 50;
    public static final int MIN_SUMMON_LEVEL = 1;
    public static final int MAX_SUMMON_LEVEL = 300;
    public static final long MIN_SUMMON_HP = 1;
    public static final long MAX_SUMMON_HP = 2_000_000_000L;
    public static final long MIN_SUMMON_EXP = 0;
    public static final long MAX_SUMMON_EXP = 9_000_000_000_000L;
    private static final String WAVE_TABLE = "tera-blink-wave";
    private static final String WAVE_KEY = "key";
    private static final String WAVE_VALUE = "value";
    private static final String LEVEL = "level";
    private static final String HP = "hp";
    private static final String EXP = "exp";
    private static final String MOMENT_SEPARATOR = ":";
    private static final String SUMMONS_LABEL = "The summoned monsters' HP and EXP table";
    private static final String REWARD_LABEL = "The reward at";
    private static final Pattern WHOLE_NUMBER = Pattern.compile("-?\\d+");
    private static final Pattern DECIMAL_NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?");
    /** the Yes/No moments: the quest script asks their one line as the question */
    private static final Set<String> YES_NO_MOMENTS = Set.of("offer", "guide_ask");
    private static final Map<String, String> MOMENT_WORDS = Map.of("say", "before it starts",
            "offer", "when he offers it", "guide_ask", "when he asks", "guide", "after Yes", "no", "after No",
            "met", "when it is already done", "remind", "when it is handed in too early", "done", "after the hand-in");
    /** what the player still has to do when a reminder names it */
    private static final Map<String, String> REMIND_WORDS = Map.of(
            "remind:petBuff", "when it is handed in before a pet buff skill is set",
            "remind:petFood", "when it is handed in before the pet is fed",
            "remind:petPotion", "when it is handed in before a pet potion is set");
    private static final Set<RunPhase> SCHEDULED_ONLY = Set.of(RunPhase.SCHEDULED);
    private static final Set<RunPhase> ANY_LIVE = Set.of(RunPhase.SCHEDULED, RunPhase.ACTIVE, RunPhase.CLAIM_ONLY);
    /** while the run still pays missions: after it, a change would pay nothing and could catch nobody up */
    private static final Set<RunPhase> WHILE_PROGRESSION = Set.of(RunPhase.SCHEDULED, RunPhase.ACTIVE);

    private static final int LEVEL_CAP = GameConstants.MAX_CHAR_LEVEL;
    /** the burn limit is one rule for both leveling burns, shown with whichever of them the run holds */
    private static final List<Track> BURNS = List.of(Track.BEYOND, Track.TERA_BURNING);
    private static final String LIMIT_SCOPE_HELP = "LOGIN: per login across the run's worlds, each event on its own: "
            + "up to the number below of Hyper Burning MAX characters, of Burning Beyond characters and of Tera "
            + "Burning characters; a place stays taken after its burn is done, but a deleted Hyper Burning MAX "
            + "character's place is free again. ACCOUNT_WORLD: per account in each world, the characters burning at "
            + "once, up to the number below: Hyper Burning MAX, Burning Beyond and Tera Burning characters together, "
            + "the account's burns outside the run included; a finished or ended burn frees its place. Tera Burning "
            + "also keeps its own limit of characters per account";
    private static final String MAX_CHARACTERS_HELP = "With ACCOUNT_WORLD: per account in each world, the characters "
            + "burning at once, Hyper Burning MAX, Burning Beyond and Tera Burning together. With LOGIN: per login "
            + "across the run's worlds, for each event on its own";
    /** past it v272 counts a level as Burning Beyond's, so a Hyper burn stops there */
    private static final int HYPER_CAP = BurningModule.HYPER_MAX_LEVEL;
    private static final String ZERO_MIN_LEVEL = "hyper.zero_min_level";
    /** Zero's first burning level as the shipped profile has it: a run may raise it, never lower it */
    /** H-03 in the shipped rules: used when the rules file can't be found, so a missing data folder can't stop the start */
    private static final int ZERO_MIN_LEVEL_DEFAULT = 100;
    private static final int ZERO_MIN_LEVEL_FLOOR = zeroMinLevelFloor();
    private static final int MAX_ENTRY_MINUTES = (int) Duration.ofDays(1).toMinutes();
    private static final int MIN_RESPAWN_MS = 100;
    private static final int MAX_RESPAWN_MS = 60_000;
    private static final int MAX_ELITE_AFTER = 1000;
    private static final int MAX_HP = 2_000_000_000;
    private static final int MAX_HINT_LENGTH = 300;
    private static final int MAX_KEYS = 100;
    private static final int MAX_CREST_PER_PASS = 10_000;
    private static final int MAX_PASSES_PER_WEEK = 100;
    private static final int MAX_KILLS_PER_PASS = 50_000;
    private static final int MAX_PASS_PRICE = 1_000_000;
    private static final int MIN_CHALLENGER_WEEKLY_CAP = 100;
    private static final int MAX_CHALLENGER_WEEKLY_CAP = 3_000;
    private static final int MIN_CHALLENGER_MISSION_POINTS = 10;
    private static final int MAX_CHALLENGER_MISSION_POINTS = 1_000;
    private static final int MAX_CHALLENGER_PASS_PRICE = 1_000_000;
    private static final int MAX_CHALLENGER_BUY_POINTS_PRICE = 100_000;
    private static final int MAX_CHALLENGER_BUY_POINTS_CAP = 3_000;
    private static final int MAX_REWARD_EXPIRY_DAYS = 365;
    private static final int MAX_EXPRESS_DAYS = 21;
    private static final int MAX_EXPRESS_KILLS_PER_DAY = 50_000;
    private static final int MAX_EXPRESS_PASS_PRICE = 1_000_000;
    private static final int MAX_EXPRESS_CATCHUP_PRICE = 100_000;
    private static final int MAX_SHINE_PRICE = 1_000_000;
    private static final int MAX_SHINE_PCT = 500;
    private static final int MIN_SHINE_MINUTES = 1;
    private static final int MAX_SHINE_MINUTES = 1_440;
    private static final int MIN_SHINE_HOURS = 1;
    private static final int MAX_SHINE_HOURS = 2_000;

    private static final List<EventSetting> ALL = List.of(
            new EventSetting("hyper.bonus_levels", Track.HYPER_MAX, "Levelling", Kind.WHOLE, "Extra levels per level up", "", "levels", 0, 10, null, ANY_LIVE, ""),
            new EventSetting("hyper.min_level", Track.HYPER_MAX, "Levelling", Kind.WHOLE, "Burns from level", "", "", 1, HYPER_CAP, "hyper.max_level", ANY_LIVE, ""),
            new EventSetting("hyper.max_level", Track.HYPER_MAX, "Levelling", Kind.WHOLE, "Burns through level", "", "", 1, HYPER_CAP, null, ANY_LIVE, ""),
            new EventSetting(ZERO_MIN_LEVEL, Track.HYPER_MAX, "Levelling", Kind.WHOLE, "Zero burns from level", "Zero starts at Lv. 100", "", ZERO_MIN_LEVEL_FLOOR, LEVEL_CAP, null, ANY_LIVE, ""),
            new EventSetting("hyper.new_min_level", Track.HYPER_MAX, "Who can join", Kind.WHOLE, "A character made during the run: from level", "", "", 1, LEVEL_CAP, "hyper.new_max_level", ANY_LIVE, ""),
            new EventSetting("hyper.new_max_level", Track.HYPER_MAX, "Who can join", Kind.WHOLE, "A character made during the run: through level", "", "", 1, LEVEL_CAP, null, ANY_LIVE, ""),
            new EventSetting("hyper.existing_min_level", Track.HYPER_MAX, "Who can join", Kind.WHOLE, "A character made before the run: from level", "", "", 1, LEVEL_CAP, "hyper.existing_max_level", ANY_LIVE, ""),
            new EventSetting("hyper.existing_max_level", Track.HYPER_MAX, "Who can join", Kind.WHOLE, "A character made before the run: through level", "", "", 1, LEVEL_CAP, null, ANY_LIVE, ""),
            new EventSetting(LIMIT_SCOPE, Track.HYPER_MAX, "Who can join", Kind.CHOICE, "Burning characters are counted per", LIMIT_SCOPE_HELP, "", 0, 0, null, SCHEDULED_ONLY, "", names(LimitScope.values()), BURNS),
            new EventSetting(MAX_CHARACTERS, Track.HYPER_MAX, "Who can join", Kind.WHOLE, "Characters that can burn", MAX_CHARACTERS_HELP, "characters", MIN_CHARACTERS, BurningModule.MAX_BURNING_PER_ACCOUNT, null, ANY_LIVE, "", List.of(), BURNS),
            new EventSetting("hyper.burning_skills", Track.HYPER_MAX, "Extras", Kind.SWITCH, "Burning passive skill", "", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting("hyper.hyper_blink", Track.HYPER_MAX, "Extras", Kind.SWITCH, "Hyper Blink skill", "EXP +5,000% from Lv. 200 to 260", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting("hyper.level_rewards", Track.HYPER_MAX, "Extras", Kind.SWITCH, "Level-up gifts", "", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting("hyper.existing_window", Track.HYPER_MAX, "Extras", Kind.SWITCH, "Burning window for characters made before the run", "", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting("hyper.start_greeting", Track.HYPER_MAX, "Extras", Kind.SWITCH, "Start effect and greeting", "", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting("hyper.step_records", Track.HYPER_MAX, "Extras", Kind.SWITCH, "Step gift records", "The gift record of each level step and the progress record", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting("beyond.bonus_levels", Track.BEYOND, "Levelling", Kind.WHOLE, "Extra levels per level up", "", "levels", 0, 10, null, ANY_LIVE, ""),
            new EventSetting("beyond.min_level", Track.BEYOND, "Levelling", Kind.WHOLE, "Burns from level", "", "", 1, LEVEL_CAP, "beyond.max_level", ANY_LIVE, ""),
            new EventSetting("beyond.max_level", Track.BEYOND, "Levelling", Kind.WHOLE, "Burns through level", "", "", 1, LEVEL_CAP, null, ANY_LIVE, ""),
            new EventSetting("beyond.enroll_min_level", Track.BEYOND, "Who can join", Kind.WHOLE, "A character can join from level", "", "", 1, LEVEL_CAP, "beyond.enroll_max_level", ANY_LIVE, ""),
            new EventSetting("beyond.enroll_max_level", Track.BEYOND, "Who can join", Kind.WHOLE, "A character can join through level", "", "", 1, LEVEL_CAP, null, ANY_LIVE, ""),
            new EventSetting("beyond.burning_skills", Track.BEYOND, "Extras", Kind.SWITCH, "Burning passive skill", "", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting("beyond.level_rewards", Track.BEYOND, "Extras", Kind.SWITCH, "Level-up gifts", "", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting("tera_burning.bonus_levels", Track.TERA_BURNING, "Levelling", Kind.WHOLE, "Extra levels per level up", "", "levels", 0, 10, null, ANY_LIVE, ""),
            new EventSetting("tera_burning.min_level", Track.TERA_BURNING, "Levelling", Kind.WHOLE, "Burns from level", "", "", 1, LEVEL_CAP, "tera_burning.max_level", ANY_LIVE, ""),
            new EventSetting("tera_burning.max_level", Track.TERA_BURNING, "Levelling", Kind.WHOLE, "Burns through level", "", "", 1, LEVEL_CAP, null, ANY_LIVE, ""),
            new EventSetting(MISSION_RULE, Track.TERA_BLINK, "General", Kind.CHOICE, "A mission pays", "LEVEL: the character goes up to the mission's level; EXP: the mission's EXP times Mission EXP. "
                    + "It can change while the run is on: a mission already paid stays paid, a switch to LEVEL takes a character "
                    + "the EXP rule paid up to its missions' highest level once, and a switch to EXP takes no level away", "", 0, 0, null, WHILE_PROGRESSION, "", names(MissionRule.values())),
            new EventSetting("tera.entry_minutes", Track.TERA_BLINK, "General", Kind.WHOLE, "Time in the hat per visit", "", "minutes", 1, MAX_ENTRY_MINUTES, null, ANY_LIVE, ""),
            new EventSetting("tera.exit_field", Track.TERA_BLINK, "General", Kind.FIELD, "Leaving goes to", "This map; when it can't be used, the map the character came from", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting("tera.final_field", Track.TERA_BLINK, "General", Kind.FIELD, "The door after the last mission leads to", "", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting("tera.mission_exp_rate", Track.TERA_BLINK, "General", Kind.DECIMAL, "Mission EXP", "Times the EXP each mission gives on hand-in", "\u00d7", 0, 10, null, ANY_LIVE, ""),
            new EventSetting("tera.wave.size", Track.TERA_BLINK, "Monsters", Kind.WHOLE, "Monsters out at once", "", "", 1, 30, null, ANY_LIVE, ""),
            new EventSetting("tera.wave.respawn_ms", Track.TERA_BLINK, "Monsters", Kind.WHOLE, "Milliseconds until a fallen monster is replaced", "", "ms", MIN_RESPAWN_MS, MAX_RESPAWN_MS, null, ANY_LIVE, ""),
            new EventSetting("tera.wave.elite_after", Track.TERA_BLINK, "Monsters", Kind.WHOLE, "Elite comes after", "", "kills", 1, MAX_ELITE_AFTER, null, ANY_LIVE, ""),
            new EventSetting("tera.wave.elite_hp", Track.TERA_BLINK, "Monsters", Kind.WHOLE, "Elite Monster HP (mission 16)", "", "HP", 1, MAX_HP, null, ANY_LIVE, ""),
            new EventSetting("tera.wave.boss_hp", Track.TERA_BLINK, "Monsters", Kind.WHOLE, "Elite Boss HP (mission 19)", "", "HP", 1, MAX_HP, null, ANY_LIVE, ""),
            new EventSetting("tera.wave.door_hp", Track.TERA_BLINK, "Monsters", Kind.WHOLE, "Door HP (mission 20)", "", "HP", 1, MAX_HP, null, ANY_LIVE, ""),
            new EventSetting(STAGE_PROFILE, Track.ITEM_BURNING_PLUS, "General", Kind.CHOICE, "Stages", "ELEVEN: 11 stages; EIGHT: 8 stages", "", 0, 0, null, SCHEDULED_ONLY, "", names(StageProfile.values())),
            new EventSetting(WORLD_SCOPE, Track.ITEM_BURNING_PLUS, "General", Kind.CHOICE, "Worlds", "ANY: every world of the run; CHALLENGER: its Challenger worlds. Unless set it follows the stages: 11 stages Challenger worlds, 8 stages any world", "", 0, 0, null, ANY_LIVE, "", names(WorldScope.values())),
            new EventSetting("item.min_level", Track.ITEM_BURNING_PLUS, "General", Kind.WHOLE, "Joins from level", "", "", 1, LEVEL_CAP, null, ANY_LIVE, ""),
            new EventSetting("item.prerequisite_quest", Track.ITEM_BURNING_PLUS, "General", Kind.QUEST, "Quest needed first", "", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting("item.prerequisite_hint", Track.ITEM_BURNING_PLUS, "General", Kind.TEXT, "What the player is told before the quest is done", "", "", 0, MAX_HINT_LENGTH, null, ANY_LIVE, ""),
            new EventSetting("item.keys_per_stage", Track.ITEM_BURNING_PLUS, "General", Kind.WHOLE, "Keys per stage", "", "keys", 0, MAX_KEYS, null, ANY_LIVE, ""),
            new EventSetting("item.key_stages", Track.ITEM_BURNING_PLUS, "General", Kind.WHOLE, "Stages that take keys", "", "stages", 0, 8, null, ANY_LIVE, ""),
            new EventSetting("item.crest_week_start", Track.ITEM_BURNING_PLUS, "General", Kind.WEEK_START, "Crest week starts", "A weekday and a time in UTC, like THURSDAY 00:00 UTC; it can be changed until the run starts", "", 0, 0, null, SCHEDULED_ONLY, ""),
            new EventSetting(ITEM_NEW_CHARACTERS_ONLY, Track.ITEM_BURNING_PLUS, "General", Kind.SWITCH, "New characters only", "Only characters created during the run can join", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting(ITEM_LIMIT_SCOPE, Track.ITEM_BURNING_PLUS, "General", Kind.CHOICE, "Participation limit", "ACCOUNT_WORLD_EVER: once per account in a world (legacy); PER_RUN_LOGIN: once per login in each run", "", 0, 0, null, ANY_LIVE, "", names(ItemLimitScope.values())),
            new EventSetting(ITEM_CREST_PER_PASS, Track.ITEM_BURNING_PLUS, "Passes", Kind.WHOLE, "Crests per pass", "", "crests", 1, MAX_CREST_PER_PASS, null, ANY_LIVE, ""),
            new EventSetting(ITEM_PASSES_PER_WEEK, Track.ITEM_BURNING_PLUS, "Passes", Kind.WHOLE, "Passes per week", "", "passes", 0, MAX_PASSES_PER_WEEK, null, ANY_LIVE, ""),
            new EventSetting(ITEM_KILLS_PER_PASS, Track.ITEM_BURNING_PLUS, "Passes", Kind.WHOLE, "Kills per pass", "", "kills", 1, MAX_KILLS_PER_PASS, null, ANY_LIVE, ""),
            new EventSetting(ITEM_PASS_PRICE, Track.ITEM_BURNING_PLUS, "Passes", Kind.WHOLE, "Pass price", "0 gives passes for free", "NX", 0, MAX_PASS_PRICE, null, ANY_LIVE, ""),
            new EventSetting(CHALLENGER_WORLD_SCOPE, Track.CHALLENGER_PASS, "General", Kind.CHOICE, "Worlds", "ANY: every world of the run; CHALLENGER: its Challenger worlds", "", 0, 0, null, ANY_LIVE, "", names(WorldScope.values())),
            new EventSetting(CHALLENGER_MIN_LEVEL, Track.CHALLENGER_PASS, "General", Kind.WHOLE, "Joins from level", "", "", 1, LEVEL_CAP, null, ANY_LIVE, ""),
            new EventSetting(CHALLENGER_WEEKLY_RESET, Track.CHALLENGER_PASS, "General", Kind.WEEK_START, "Mission week starts", "A weekday and a time in UTC, like WEDNESDAY 00:00 UTC; it can be changed until the run starts", "", 0, 0, null, SCHEDULED_ONLY, ""),
            new EventSetting(CHALLENGER_WEEKLY_EXP_CAP, Track.CHALLENGER_PASS, "Missions", Kind.WHOLE, "Weekly mission points cap", "", "points", MIN_CHALLENGER_WEEKLY_CAP, MAX_CHALLENGER_WEEKLY_CAP, null, ANY_LIVE, ""),
            new EventSetting(CHALLENGER_POINTS_PER_MISSION, Track.CHALLENGER_PASS, "Missions", Kind.WHOLE, "Points per mission", "", "points", MIN_CHALLENGER_MISSION_POINTS, MAX_CHALLENGER_MISSION_POINTS, null, ANY_LIVE, ""),
            new EventSetting(CHALLENGER_EXP_PASS_PRICE, Track.CHALLENGER_PASS, "Passes", Kind.WHOLE, "EXP Pass price", "0 gives it for free", "NX", 0, MAX_CHALLENGER_PASS_PRICE, null, ANY_LIVE, ""),
            new EventSetting(CHALLENGER_PREMIUM_PASS_PRICE, Track.CHALLENGER_PASS, "Passes", Kind.WHOLE, "Premium Pass price", "0 gives it for free", "NX", 0, MAX_CHALLENGER_PASS_PRICE, null, ANY_LIVE, ""),
            new EventSetting(CHALLENGER_BUY_POINTS_PRICE, Track.CHALLENGER_PASS, "Points purchase", Kind.WHOLE, "Price per 100 points", "0 gives points for free", "NX", 0, MAX_CHALLENGER_BUY_POINTS_PRICE, null, ANY_LIVE, ""),
            new EventSetting(CHALLENGER_BUY_POINTS_WEEKLY_CAP, Track.CHALLENGER_PASS, "Points purchase", Kind.WHOLE, "Weekly purchased points cap", "", "points", 0, MAX_CHALLENGER_BUY_POINTS_CAP, null, ANY_LIVE, ""),
            new EventSetting(CHALLENGER_CATCHUP_MISSED_ONLY, Track.CHALLENGER_PASS, "Points purchase", Kind.SWITCH, "Catch-up missed points only", "Limits bought points to missed mission points from earlier weeks of the run", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting(CHALLENGER_GRANT_SUPPORT_SKILL, Track.CHALLENGER_PASS, "Extras", Kind.SWITCH, "Support passive skill", "Grants skill 80000894 while EXP or Premium Pass is active during the run", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting(CHALLENGER_REWARD_EXPIRY_DAYS, Track.CHALLENGER_PASS, "Rewards", Kind.WHOLE, "Reward item expiry", "0 keeps items permanent", "days", 0, MAX_REWARD_EXPIRY_DAYS, null, ANY_LIVE, ""),
            new EventSetting(EXPRESS_MIN_LEVEL, Track.BURNING_EXPRESS, "General", Kind.WHOLE, "Joins from level", "", "", 1, LEVEL_CAP, null, ANY_LIVE, ""),
            new EventSetting(EXPRESS_MAX_DAYS, Track.BURNING_EXPRESS, "General", Kind.WHOLE, "Days", "", "days", 1, MAX_EXPRESS_DAYS, null, ANY_LIVE, ""),
            new EventSetting(EXPRESS_KILLS_PER_DAY, Track.BURNING_EXPRESS, "Daily mission", Kind.WHOLE, "Daily near-level monster kills", "", "kills", 1, MAX_EXPRESS_KILLS_PER_DAY, null, ANY_LIVE, ""),
            new EventSetting(EXPRESS_PASS_PRICE, Track.BURNING_EXPRESS, "Passes", Kind.WHOLE, "Flame Pass price", "0 gives it for free", "NX", 0, MAX_EXPRESS_PASS_PRICE, null, ANY_LIVE, ""),
            new EventSetting(EXPRESS_CATCHUP_ENABLED, Track.BURNING_EXPRESS, "Catch-up", Kind.SWITCH, "Allow catch-up", "Lets players buy missed days during the active run", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting(EXPRESS_CATCHUP_PRICE, Track.BURNING_EXPRESS, "Catch-up", Kind.WHOLE, "Catch-up price per day", "0 gives catch-up for free", "NX", 0, MAX_EXPRESS_CATCHUP_PRICE, null, ANY_LIVE, ""),
            new EventSetting(EXPRESS_REWARD_EXPIRY_DAYS, Track.BURNING_EXPRESS, "Rewards", Kind.WHOLE, "Reward item expiry", "0 keeps items permanent", "days", 0, MAX_REWARD_EXPIRY_DAYS, null, ANY_LIVE, ""),
            new EventSetting(SHINE_ALLOW_SIA, Track.SHINE_PASS, "Who can join", Kind.SWITCH, "Allow Sia Astelle", "Lets Sia Astelle characters join in addition to Erel Light", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting(SHINE_NEW_CHARACTERS_ONLY, Track.SHINE_PASS, "Who can join", Kind.SWITCH, "New characters only", "Only characters created during the run can join", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting(SHINE_PREMIUM_PASS_PRICE, Track.SHINE_PASS, "Passes", Kind.WHOLE, "Premium Pass price", "0 gives it for free", "NX", 0, MAX_SHINE_PRICE, null, ANY_LIVE, ""),
            new EventSetting(SHINE_FASHION_PASS_PRICE, Track.SHINE_PASS, "Passes", Kind.WHOLE, "Fashion Pass price", "0 gives it for free", "NX", 0, MAX_SHINE_PRICE, null, ANY_LIVE, ""),
            new EventSetting(SHINE_FASHION_DAILY_UNLOCK, Track.SHINE_PASS, "Passes", Kind.SWITCH, "Unlock Fashion slots daily", "Unlocks one Fashion Pass slot per day since purchase; off unlocks all 14 at once", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting(SHINE_BONUS_EXP_PCT, Track.SHINE_PASS, "Perks", Kind.WHOLE, "Bonus hunting EXP", "Extra EXP percentage while Premium Pass is active during the run", "%", 0, MAX_SHINE_PCT, null, ANY_LIVE, ""),
            new EventSetting(SHINE_BONUS_DROP_PCT, Track.SHINE_PASS, "Perks", Kind.WHOLE, "Bonus item drop rate", "Extra drop rate percentage while Premium Pass is active during the run", "%", 0, MAX_SHINE_PCT, null, ANY_LIVE, ""),
            new EventSetting(SHINE_REVIVE_IN_PLACE, Track.SHINE_PASS, "Perks", Kind.SWITCH, "Free revive in place", "Lets Premium Pass holders revive on normal fields without using a Safety Charm", "", 0, 0, null, ANY_LIVE, ""),
            new EventSetting(SHINE_DAILY_TIME_CAP_MINUTES, Track.SHINE_PASS, "Time Gift", Kind.WHOLE, "Daily online time cap", "", "minutes", MIN_SHINE_MINUTES, MAX_SHINE_MINUTES, null, ANY_LIVE, ""),
            new EventSetting(SHINE_TIME_GIFT_HOURS_1, Track.SHINE_PASS, "Time Gift", Kind.WHOLE, "Time Gift threshold 1", "Accumulated hours needed for the first Time Gift reward", "hours", MIN_SHINE_HOURS, MAX_SHINE_HOURS, null, ANY_LIVE, ""),
            new EventSetting(SHINE_TIME_GIFT_HOURS_2, Track.SHINE_PASS, "Time Gift", Kind.WHOLE, "Time Gift threshold 2", "Accumulated hours needed for the second Time Gift reward", "hours", MIN_SHINE_HOURS, MAX_SHINE_HOURS, null, ANY_LIVE, ""),
            new EventSetting(SHINE_TIME_GIFT_HOURS_3, Track.SHINE_PASS, "Time Gift", Kind.WHOLE, "Time Gift threshold 3", "Accumulated hours needed for the third Time Gift reward", "hours", MIN_SHINE_HOURS, MAX_SHINE_HOURS, null, ANY_LIVE, ""),
            new EventSetting(SHINE_TIME_GIFT_HOURS_4, Track.SHINE_PASS, "Time Gift", Kind.WHOLE, "Time Gift threshold 4", "Accumulated hours needed for the fourth Time Gift reward", "hours", MIN_SHINE_HOURS, MAX_SHINE_HOURS, null, ANY_LIVE, ""),
            new EventSetting(SHINE_REWARD_EXPIRY_DAYS, Track.SHINE_PASS, "Rewards", Kind.WHOLE, "Reward item expiry", "0 keeps items permanent", "days", 0, MAX_REWARD_EXPIRY_DAYS, null, ANY_LIVE, ""));

    /** what {@link #all()} lists: {@link #ALL}, and the entries a test adds to it */
    private static volatile List<EventSetting> catalogue = ALL;

    /** Who a run's burn limit counts characters of. */
    public enum LimitScope {
        /** v272: an account's characters burning at once in one world, Hyper Burning MAX, Burning Beyond and Tera Burning together */
        ACCOUNT_WORLD(false),
        /** 271.5: a login's characters across the run's worlds, each event on its own */
        LOGIN(true);

        private final boolean perEvent;

        LimitScope(boolean perEvent) {
            this.perEvent = perEvent;
        }

        /** @return whether each leveling burn (Hyper Burning MAX, Burning Beyond, Tera Burning) has its own count */
        public boolean perEvent() {
            return perEvent;
        }
    }

    /** What a completed Tera Blink mission pays. */
    public enum MissionRule {
        /** v272's Hyper Blink: the mission's level (hyper-blink.tsv) */
        LEVEL,
        /** 271.5's Tera Blink: the mission's EXP at the run's rate */
        EXP
    }

    /** Which worlds of a run hold its Item Burning Plus. */
    public enum WorldScope { ANY, CHALLENGER }

    /** How Item Burning Plus limits participation across characters. */
    public enum ItemLimitScope { ACCOUNT_WORLD_EVER, PER_RUN_LOGIN }

    /** Which Item Burning Plus a run plays, and the worlds it holds unless the run sets them. */
    public enum StageProfile {
        ELEVEN(WorldScope.CHALLENGER),
        EIGHT(WorldScope.ANY);

        private final WorldScope worlds;

        StageProfile(WorldScope worlds) {
            this.worlds = worlds;
        }

        public WorldScope worlds() {
            return worlds;
        }
    }

    /** the settings whose value, when the run sets none, follows another of the run's ({@link #WORLD_SCOPE} the stages) */
    private static final Set<String> FOLLOWING = Set.of(WORLD_SCOPE);

    private EventSettings() {
    }

    private static List<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).toList();
    }

    /** @throws IllegalStateException the profile has no such rule */
    public static MissionRule missionRule(BurningEventData profile) {
        return MissionRule.valueOf(profile.rule(MISSION_RULE));
    }

    /** @throws IllegalStateException the profile has no such rule */
    public static LimitScope limitScope(BurningEventData profile) {
        return LimitScope.valueOf(profile.rule(LIMIT_SCOPE));
    }

    /**
     * @return the rule, held to the setting's bounds (a stored override outside them is ignored already; a profile's
     * own value isn't checked)
     * @throws IllegalStateException the profile has no such rule
     */
    public static int maxCharacters(BurningEventData profile) {
        return Math.clamp(Integer.parseInt(profile.rule(MAX_CHARACTERS)), MIN_CHARACTERS,
                BurningModule.MAX_BURNING_PER_ACCOUNT);
    }

    /** @throws IllegalStateException the profile has no such rule */
    public static StageProfile stageProfile(BurningEventData profile) {
        return StageProfile.valueOf(profile.rule(STAGE_PROFILE));
    }

    /** @return the worlds the run sets, else the ones its stages hold */
    public static WorldScope worldScope(BurningEventData profile) {
        return profile.overrides().rule(WORLD_SCOPE).map(WorldScope::valueOf)
                .orElseGet(() -> stageProfile(profile).worlds());
    }

    /** @return how Item Burning Plus counts participation across characters */
    public static ItemLimitScope itemLimitScope(BurningEventData profile) {
        return profile.optionalRule(ITEM_LIMIT_SCOPE).map(ItemLimitScope::valueOf)
                .orElse(ItemLimitScope.ACCOUNT_WORLD_EVER);
    }

    /** @return which worlds of a run hold its Challenger Pass */
    public static WorldScope challengerWorldScope(BurningEventData profile) {
        return profile.optionalRule(CHALLENGER_WORLD_SCOPE).map(WorldScope::valueOf)
                .orElse(WorldScope.CHALLENGER);
    }

    /**
     * @return the value a rule has when the run sets none: the shipped one, or for {@link #WORLD_SCOPE} the one the
     * run's stages hold
     */
    public static Optional<String> runDefault(BurningEventData shipped, RunOverrides overrides, String key) {
        if (FOLLOWING.contains(key) && shippedRule(shipped, key).isPresent()
                && shippedRule(shipped, STAGE_PROFILE).isPresent()) {
            return Optional.of(stageProfile(shipped.with(overrides)).worlds().name());
        }
        return shippedRule(shipped, key);
    }

    public static List<EventSetting> all() {
        return catalogue;
    }

    public static Optional<EventSetting> of(String key) {
        return catalogue.stream().filter(s -> s.key().equals(key)).findFirst();
    }

    public static List<EventSetting> of(Track track) {
        return catalogue.stream().filter(s -> s.track() == track).toList();
    }

    /** @return the settings a run holding these events shows and saves with this one of them */
    public static List<EventSetting> of(Track track, Set<Track> held) {
        return catalogue.stream().filter(s -> s.trackIn(held) == track).toList();
    }

    /**
     * @return the event of a run holding these events that a row of that scope and key is shown and saved with; empty
     * for a key the catalogue doesn't have or none of whose events the run holds
     */
    public static Optional<Track> trackIn(Scope scope, String key, Set<Track> held) {
        if (scope == Scope.REWARD) {
            return RunRewards.track(key).filter(held::contains);
        }
        if (scope != Scope.RULE) {
            return held.contains(Track.TERA_BLINK) ? Optional.of(Track.TERA_BLINK) : Optional.empty();
        }
        return of(key).map(s -> s.trackIn(held));
    }

    /** Puts entries into the catalogue until {@link #clearTestEntries()}: for tests of a kind no shipped key uses yet. */
    public static void addForTest(EventSetting... extra) {
        List<EventSetting> added = new ArrayList<>(ALL);
        added.addAll(Arrays.asList(extra));
        catalogue = List.copyOf(added);
    }

    public static void clearTestEntries() {
        catalogue = ALL;
    }

    /**
     * @return the shipped value of a catalogued key: a rules row, or a row of the wave table for a
     * {@link #WAVE_PREFIX} key
     * @throws IllegalStateException the profile or the wave table has no such value
     */
    public static String defaultValue(BurningEventData shipped, String key) {
        if (!key.startsWith(WAVE_PREFIX)) {
            return shipped.rule(key);
        }
        String waveKey = key.substring(WAVE_PREFIX.length());
        for (DataTable.Row row : DataTable.read(WAVE_TABLE).rows()) {
            if (row.str(WAVE_KEY).equals(waveKey)) {
                return row.str(WAVE_VALUE).trim();
            }
        }
        throw new IllegalStateException("The wave table has no " + waveKey);
    }

    /**
     * @return the shipped value of a row of any scope, in its stored form: a rule's text, a moment's lines or the
     * level table as JSON
     * @throws IllegalStateException the profile ships no such value
     */
    public static String defaultValue(BurningEventData shipped, Scope scope, String key) {
        return switch (scope) {
            case RULE -> shippedRule(shipped, key).orElseThrow(() -> new IllegalStateException("No shipped " + key));
            case DIALOGUE -> {
                Moment moment = moment(key);
                yield new JSONArray(TeraBlinkDialogue.shipped(moment.mission(), moment.name())
                        .orElseThrow(() -> new IllegalStateException("No shipped moment " + key))).toString();
            }
            case SUMMONS -> tableJson(TeraBlinkSummons.shippedTable());
            case REWARD -> RunRewards.json(RunRewards.specOf(key)
                    .orElseThrow(() -> new IllegalStateException("No shipped reward slot " + key)).shipped());
        };
    }

    /** @return the event a row of that scope and key belongs to; empty for a key the catalogue doesn't have */
    public static Optional<Track> track(Scope scope, String key) {
        if (scope == Scope.REWARD) {
            return RunRewards.track(key);
        }
        return scope == Scope.RULE ? of(key).map(EventSetting::track) : Optional.of(Track.TERA_BLINK);
    }

    /**
     * Builds a run's overrides from its stored rows; a row that no longer validates (its key, moment or event is gone,
     * or its value no longer passes) is left out and added to ignored.
     *
     * @throws IllegalStateException the game data a map or quest is checked against can't be read
     */
    public static RunOverrides overrides(BurningEventData shipped, BurningEventRun run, List<Stored> rows,
                                         List<Stored> ignored) {
        Map<String, String> rules = new HashMap<>();
        Map<String, List<String>> dialogue = new HashMap<>();
        Map<String, Stored> ruleRows = new HashMap<>();
        Map<String, RunRewards.RewardValue> rewards = new HashMap<>();
        NavigableMap<Integer, Stats> summons = null;
        for (Stored row : rows) {
            Optional<Track> track = trackIn(row.scope(), row.key(), run.config().tracks());
            if (track.isEmpty() || unknown(shipped, run, track.get(), row.scope(), row.key()) != null
                    || invalid(shipped, row.scope(), row.key(), row.value()) != null) {
                ignored.add(row);
                continue;
            }
            switch (row.scope()) {
                case RULE -> {
                    rules.put(row.key(), canonical(of(row.key()).orElseThrow().kind(), row.value()));
                    ruleRows.put(row.key(), row);
                }
                case DIALOGUE -> dialogue.put(row.key(),
                        lines(row.key(), row.value()).stream().map(TeraBlinkDialogue::unescaped).toList());
                case SUMMONS -> summons = table(row.value());
                case REWARD -> rewards.put(row.key(), RunRewards.parse(row.value()));
            }
        }
        for (EventSetting s : catalogue) {
            if (s.pairKey() != null && (rules.containsKey(s.key()) || rules.containsKey(s.pairKey()))
                    && pairProblem(shipped, s, rules, RunOverrides.EMPTY) != null) {
                for (String key : List.of(s.key(), s.pairKey())) {
                    if (rules.remove(key) != null) {
                        ignored.add(ruleRows.get(key));
                    }
                }
            }
        }
        if (SHINE_TIME_GIFT_HOURS.stream().anyMatch(rules::containsKey)
                && strictAscendingProblem(shipped, SHINE_TIME_GIFT_HOURS, rules, RunOverrides.EMPTY) != null) {
            for (String key : SHINE_TIME_GIFT_HOURS) {
                if (rules.remove(key) != null) {
                    ignored.add(ruleRows.get(key));
                }
            }
        }
        return RunOverrides.of(rules, dialogue, summons, rewards);
    }

    /**
     * Checks a save of one event's settings against the run, its phase and the shipped data; nothing is written.
     *
     * @param current the run's overrides now: a pair is checked over them with the changes applied
     * @throws BurningEventRefusal UNKNOWN_SETTING (not the event's, or the run doesn't hold the event),
     *                             NOT_EDITABLE (not in this phase), INVALID_SETTING (the value doesn't pass)
     */
    public static void validate(BurningEventData shipped, BurningEventRun run, RunPhase phase, Track event,
                                RunOverrides current, List<SettingChange> changes) throws BurningEventRefusal {
        if (!run.offers(event)) {
            throw new BurningEventRefusal(Reason.UNKNOWN_SETTING, "This run doesn't hold that event.").ofRun(run.id())
                    .at(event);
        }
        checkLive(run, phase);
        checkOnce(run, event, changes);
        Map<String, String> after = new HashMap<>();
        for (SettingChange c : changes) {
            String unknown = unknown(shipped, run, event, c.scope(), c.key());
            if (unknown != null) {
                throw refusal(Reason.UNKNOWN_SETTING, unknown, run, event, c.key());
            }
            RunRewards.Refusal slotProblem = c.scope() == Scope.REWARD && !c.reset()
                    ? RunRewards.checkForSave(c.key(), c.value()) : null;
            if (slotProblem != null) {
                throw refusal(Reason.INVALID_SETTING, slotProblem.text(), run, event, c.key())
                        .because(slotProblem.code());
            }
            Set<RunPhase> editable = c.scope() == Scope.RULE ? of(c.key()).orElseThrow().editableIn() : ANY_LIVE;
            if (!editable.contains(phase)) {
                throw refusal(Reason.NOT_EDITABLE, label(c.scope(), c.key()) + (editable.equals(SCHEDULED_ONLY)
                        ? " can be changed only until the run starts." : " can't be changed now."), run, event,
                        c.key());
            }
            String value = !c.reset() ? c.value()
                    : c.scope() == Scope.RULE ? defaultValue(shipped, Scope.RULE, c.key()) : null;
            String invalid = c.reset() ? null : invalid(shipped, c.scope(), c.key(), value);
            if (invalid != null) {
                throw refusal(Reason.INVALID_SETTING, invalid, run, event, c.key());
            }
            if (c.scope() == Scope.RULE) {
                after.put(c.key(), value);
            }
        }
        checkRewardItems(run, event, current, changes);
        for (EventSetting s : of(event, run.config().tracks())) {
            if (s.pairKey() == null || !after.containsKey(s.key()) && !after.containsKey(s.pairKey())) {
                continue;
            }
            String problem = pairProblem(shipped, s, after, current);
            if (problem != null) {
                throw refusal(Reason.INVALID_SETTING, problem, run, event,
                        after.containsKey(s.key()) ? s.key() : s.pairKey());
            }
        }
        if (SHINE_TIME_GIFT_HOURS.stream().anyMatch(after::containsKey)) {
            AscendingRefusal ascending = strictAscendingProblem(shipped, SHINE_TIME_GIFT_HOURS, after, current);
            if (ascending != null) {
                throw refusal(Reason.INVALID_SETTING, ascending.message(), run, event, ascending.key());
            }
        }
    }

    /** @throws BurningEventRefusal INVALID_SETTING: a reward slot, changed or reset, would give an item another slot of its level gives
     *                             once every change of the save is applied */
    private static void checkRewardItems(BurningEventRun run, Track event, RunOverrides current,
                                         List<SettingChange> changes) throws BurningEventRefusal {
        Map<String, RunRewards.RewardValue> rewards = new HashMap<>(current.rewards());
        for (SettingChange c : changes) {
            if (c.scope() != Scope.REWARD) {
                continue;
            }
            if (c.reset()) {
                rewards.remove(c.key());
            } else {
                rewards.put(c.key(), RunRewards.parse(c.value()));
            }
        }
        for (SettingChange c : changes) {
            if (c.scope() == Scope.REWARD && RunRewards.sharesItem(rewards, c.key())) {
                throw refusal(Reason.INVALID_SETTING, label(c.scope(), c.key())
                        + " gives an item that another reward of the same level already gives.", run, event, c.key())
                        .because(RunRewards.Problem.DUPLICATE_IN_STEP);
            }
        }
    }

    /** @return whether a run in this phase can have its settings changed (some settings only until it starts) */
    public static boolean editable(RunPhase phase) {
        return ANY_LIVE.contains(phase);
    }

    /** @return whether a dialogue moment asks a question the player answers Yes or No */
    public static boolean yesNo(String moment) {
        return YES_NO_MOMENTS.contains(moment);
    }

    /** @throws BurningEventRefusal NOT_EDITABLE: the run is over or cancelled */
    static void checkLive(BurningEventRun run, RunPhase phase) throws BurningEventRefusal {
        if (!ANY_LIVE.contains(phase)) {
            throw new BurningEventRefusal(Reason.NOT_EDITABLE, "The settings of a run that is over or cancelled "
                    + "can't be changed.").ofRun(run.id());
        }
    }

    /** @throws BurningEventRefusal INVALID_SETTING: a setting appears twice in the save */
    static void checkOnce(BurningEventRun run, Track event, List<SettingChange> changes) throws BurningEventRefusal {
        Set<List<Object>> seen = new HashSet<>();
        for (SettingChange c : changes) {
            if (!seen.add(Arrays.asList(c.scope(), c.key()))) {
                throw refusal(Reason.INVALID_SETTING, label(c.scope(), c.key()) + " appears twice in this save; "
                        + "change it once.", run, event, c.key());
            }
        }
    }

    /** @return whether a valid value is the shipped one, so that it is stored as no row */
    static boolean isDefault(BurningEventData shipped, Scope scope, String key, String value) {
        return switch (scope) {
            case RULE -> {
                if (FOLLOWING.contains(key)) {
                    // a value the run chose stays its own when the value it follows changes
                    yield false;
                }
                String shippedValue = shippedRule(shipped, key).orElse(null);
                Kind kind = of(key).map(EventSetting::kind).orElse(null);
                yield shippedValue != null && (kind == Kind.WHOLE || kind == Kind.DECIMAL
                        ? DECIMAL_NUMBER.matcher(shippedValue.trim()).matches()
                        && Double.compare(Double.parseDouble(shippedValue.trim()), Double.parseDouble(value.trim())) == 0
                        : shippedValue.equals(value));
            }
            case DIALOGUE -> {
                Moment moment = moment(key);
                yield TeraBlinkDialogue.shipped(moment.mission(), moment.name()).orElse(List.of())
                        .equals(lines(key, value));
            }
            case SUMMONS -> TeraBlinkSummons.shippedTable().equals(table(value));
            case REWARD -> RunRewards.specOf(key).map(RunRewards.SlotSpec::shipped)
                    .filter(RunRewards.parse(value)::equals).isPresent();
        };
    }

    /** @return a valid value as it is stored: a rule as given, the lines and the table as compact JSON */
    static String stored(Scope scope, String key, String value) {
        return switch (scope) {
            case RULE -> canonical(of(key).map(EventSetting::kind).orElse(null), value);
            case DIALOGUE -> new JSONArray(lines(key, value)).toString();
            case SUMMONS -> tableJson(table(value));
            case REWARD -> RunRewards.json(RunRewards.parse(value));
        };
    }

    /** @return a valid number as it is stored ("0005" and " 5 " as "5", "1.50" as "1.5"); other values as given */
    private static String canonical(Kind kind, String value) {
        if (kind == Kind.WHOLE) {
            return Long.toString(Long.parseLong(value.trim()));
        }
        return kind == Kind.DECIMAL ? new BigDecimal(value.trim()).stripTrailingZeros().toPlainString() : value;
    }

    /** @return what an admin calls the row */
    public static String label(Scope scope, String key) {
        if (key == null) {
            return "That setting";
        }
        return switch (scope) {
            case RULE -> of(key).map(EventSetting::label).orElse("That setting");
            case DIALOGUE -> where(key);
            case SUMMONS -> SUMMONS_LABEL;
            case REWARD -> REWARD_LABEL + " " + key;
        };
    }

    /** @return why the row isn't one of the run's event's settings, or null */
    private static String unknown(BurningEventData shipped, BurningEventRun run, Track event, Scope scope,
                                  String key) {
        if (scope == Scope.REWARD && key != null && RunRewards.specOf(key).isEmpty()) {
            return null;
        }
        Set<Track> events = key == null ? Set.of() : scope == Scope.RULE
                ? of(key).map(EventSetting::tracks).orElse(Set.of())
                : scope == Scope.REWARD ? track(scope, key).map(Set::of).orElse(Set.of()) : Set.of(Track.TERA_BLINK);
        if (!events.contains(event)) {
            return label(scope, key == null ? "" : key) + " isn't one of this event's settings.";
        }
        if (!run.offers(event)) {
            return "This run doesn't hold that event.";
        }
        Track shownWith = trackIn(scope, key, run.config().tracks()).orElse(null);
        if (shownWith != event) {
            return label(scope, key) + " is one of " + shownWith + "'s settings in this run.";
        }
        if (scope == Scope.RULE && shippedRule(shipped, key).isEmpty()) {
            return label(scope, key) + " isn't one of this server's event settings.";
        }
        if (scope == Scope.SUMMONS && !key.equals(SUMMONS_KEY)) {
            return "That table isn't one of this event's settings.";
        }
        return null;
    }

    /** @return why the value doesn't pass, or null */
    private static String invalid(BurningEventData shipped, Scope scope, String key, String value) {
        if (value == null) {
            return label(scope, key) + " has no value.";
        }
        try {
            switch (scope) {
                case RULE -> {
                    return invalidRule(of(key).orElseThrow(), value);
                }
                case DIALOGUE -> {
                    Moment moment = moment(key);
                    if (moment == null || TeraBlinkDialogue.shipped(moment.mission(), moment.name()).isEmpty()) {
                        return "Spiegelmann has no such moment in that mission.";
                    }
                    List<String> lines = lines(key, value);
                    if (lines.size() != 1 && YES_NO_MOMENTS.contains(moment.name())) {
                        return where(key) + " ask a Yes or No question, so they must be exactly one line.";
                    }
                }
                case SUMMONS -> table(value);
                case REWARD -> {
                    return RunRewards.problem(key, value);
                }
            }
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
        return null;
    }

    private static String invalidRule(EventSetting s, String value) {
        switch (s.kind()) {
            case WHOLE, DECIMAL -> {
                boolean whole = s.kind() == Kind.WHOLE;
                String number = value.trim();
                if (!(whole ? WHOLE_NUMBER : DECIMAL_NUMBER).matcher(number).matches()) {
                    return s.label() + (whole ? " must be a whole number." : " must be a number.");
                }
                double n = Double.parseDouble(number);
                if (n < s.min() || n > s.max()) {
                    return s.label() + " must be from " + number(s.min()) + " to " + number(s.max()) + ".";
                }
            }
            case FIELD -> {
                if (id(value) == null || !exists(() -> FieldData.getFieldInfoById(id(value)))) {
                    return s.label() + ": there is no map " + value + ".";
                }
            }
            case QUEST -> {
                Integer questId = id(value);
                if (questId == null || questId < 0
                        || (questId > 0 && !exists(() -> QuestData.getQuestInfoById(questId)))) {
                    return s.label() + ": there is no quest " + value + ".";
                }
            }
            case TEXT -> {
                if (value.length() < s.min() || value.length() > s.max()) {
                    return s.label() + " must be " + number(s.min()) + " to " + number(s.max()) + " characters.";
                }
                if (value.indexOf('\t') >= 0 || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
                    return s.label() + " must be one line, without tabs.";
                }
            }
            case WEEK_START -> {
                if (!ItemBurningMissions.isWeekStart(value)) {
                    return s.label() + " must be a day, a time and a time zone, such as THURSDAY 00:00 UTC.";
                }
            }
            case SWITCH -> {
                if (!EventSetting.ON.equals(value) && !EventSetting.OFF.equals(value)) {
                    return s.label() + " must be " + EventSetting.ON + " or " + EventSetting.OFF + ".";
                }
            }
            case CHOICE -> {
                if (!s.choices().contains(value)) {
                    return s.label() + " must be one of " + String.join(", ", s.choices()) + ".";
                }
            }
        }
        return null;
    }

    /**
     * @return whether the game data has it
     * @throws IllegalStateException the game data can't be read: that says nothing about the value, so the row isn't
     *                               ignored for it
     */
    private static boolean exists(Supplier<Object> lookup) {
        try {
            return lookup.get() != null;
        } catch (RuntimeException e) {
            throw new IllegalStateException("The game data can't be read", e);
        }
    }

    /** @return why the pair's lower value is above its higher one with these values, or null */
    private static String pairProblem(BurningEventData shipped, EventSetting s, Map<String, String> values,
                                      RunOverrides current) {
        String low = pairValue(shipped, s.key(), values, current);
        String high = pairValue(shipped, s.pairKey(), values, current);
        if (low == null || high == null || !DECIMAL_NUMBER.matcher(low).matches()
                || !DECIMAL_NUMBER.matcher(high).matches() || Double.parseDouble(low) <= Double.parseDouble(high)) {
            return null;
        }
        return s.label() + " (" + low + ") must not be above " + label(Scope.RULE, s.pairKey()) + " (" + high + ").";
    }

    private static String pairValue(BurningEventData shipped, String key, Map<String, String> values,
                                    RunOverrides current) {
        String value = values.get(key);
        if (value == null) {
            value = current.rule(key).orElseGet(() -> shippedRule(shipped, key).orElse(null));
        }
        return value == null ? null : value.trim();
    }

    private record AscendingRefusal(String key, String message) {
    }

    private static AscendingRefusal strictAscendingProblem(BurningEventData shipped, List<String> orderedKeys,
                                                           Map<String, String> values, RunOverrides current) {
        for (int i = 0; i + 1 < orderedKeys.size(); i++) {
            String lowKey = orderedKeys.get(i);
            String highKey = orderedKeys.get(i + 1);
            String low = pairValue(shipped, lowKey, values, current);
            String high = pairValue(shipped, highKey, values, current);
            if (low == null || high == null || !WHOLE_NUMBER.matcher(low).matches()
                    || !WHOLE_NUMBER.matcher(high).matches()) {
                continue;
            }
            if (Long.parseLong(low) >= Long.parseLong(high)) {
                String culprit = values.containsKey(highKey) && !values.containsKey(lowKey) ? highKey
                        : values.containsKey(lowKey) ? lowKey : highKey;
                String msg = label(Scope.RULE, lowKey) + " (" + low + ") must be strictly less than "
                        + label(Scope.RULE, highKey) + " (" + high + ").";
                return new AscendingRefusal(culprit, msg);
            }
        }
        return null;
    }

    /** @return a rule's shipped value; empty when the profile or the wave table has none, or it isn't resolved */
    public static Optional<String> shippedRule(BurningEventData shipped, String key) {
        try {
            return key.startsWith(WAVE_PREFIX) ? Optional.of(defaultValue(shipped, key)) : shipped.optionalRule(key);
        } catch (IllegalStateException e) {
            return Optional.empty();
        }
    }

    private static BurningEventRefusal refusal(Reason reason, String message, BurningEventRun run, Track event,
                                               String key) {
        return new BurningEventRefusal(reason, message).ofRun(run.id()).at(event).about(key);
    }

    /** One moment of Spiegelmann's dialogue: {@code <mission>:<moment>}, the moment may hold a colon itself. */
    private record Moment(int mission, String name) {
    }

    /** @return the moment the key names, or null when it names none */
    private static Moment moment(String key) {
        int at = key.indexOf(MOMENT_SEPARATOR);
        Integer mission = at <= 0 ? null : id(key.substring(0, at));
        return mission == null ? null : new Moment(mission, key.substring(at + 1));
    }

    /** @return the moment in words, "Spiegelmann's lines in mission 3 after Yes" */
    private static String where(String key) {
        Moment moment = moment(key);
        if (moment == null) {
            return "Spiegelmann's lines";
        }
        String kind = moment.name().contains(MOMENT_SEPARATOR)
                ? moment.name().substring(0, moment.name().indexOf(MOMENT_SEPARATOR)) : moment.name();
        String words = REMIND_WORDS.getOrDefault(moment.name(), MOMENT_WORDS.get(kind));
        return "Spiegelmann's lines in mission " + moment.mission() + (words == null ? "" : " " + words);
    }

    /**
     * @return a moment's lines as given, each 1 to {@value #MAX_LINE_LENGTH} characters without a tab or a raw line
     * break (the escapes \r\n stand for one)
     * @throws IllegalArgumentException what is wrong with them, for the admin
     */
    private static List<String> lines(String key, String value) {
        JSONArray array;
        try {
            array = new JSONArray(value);
        } catch (JSONException e) {
            throw new IllegalArgumentException(where(key) + " must be a list of lines.");
        }
        if (array.length() > MAX_LINES) {
            throw new IllegalArgumentException(where(key) + " can have at most " + MAX_LINES + " lines.");
        }
        List<String> res = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            if (!(array.get(i) instanceof String line)) {
                throw new IllegalArgumentException(where(key) + " must be a list of lines.");
            }
            if (line.isEmpty() || line.length() > MAX_LINE_LENGTH) {
                throw new IllegalArgumentException("Each of " + where(key) + " must be 1 to "
                        + number(MAX_LINE_LENGTH) + " characters.");
            }
            if (line.indexOf('\t') >= 0 || line.indexOf('\n') >= 0 || line.indexOf('\r') >= 0) {
                throw new IllegalArgumentException(where(key) + " can't hold a tab or a line break; write a line "
                        + "break as \\r\\n.");
            }
            res.add(line);
        }
        return res;
    }

    /**
     * @return the level table: {@value #MIN_SUMMON_ROWS} to {@value #MAX_SUMMON_ROWS} rows of level, hp and exp with
     * the levels rising
     * @throws IllegalArgumentException what is wrong with it, for the admin
     */
    private static NavigableMap<Integer, Stats> table(String value) {
        JSONArray array;
        try {
            array = new JSONArray(value);
        } catch (JSONException e) {
            throw new IllegalArgumentException(SUMMONS_LABEL + " must be a list of levels.");
        }
        if (array.length() < MIN_SUMMON_ROWS || array.length() > MAX_SUMMON_ROWS) {
            throw new IllegalArgumentException(SUMMONS_LABEL + " must have " + MIN_SUMMON_ROWS + " to "
                    + MAX_SUMMON_ROWS + " levels.");
        }
        NavigableMap<Integer, Stats> res = new TreeMap<>();
        int previous = 0;
        for (int i = 0; i < array.length(); i++) {
            if (!(array.get(i) instanceof JSONObject row)) {
                throw new IllegalArgumentException(SUMMONS_LABEL + " must be a list of levels.");
            }
            long level = whole(row, LEVEL, "a level", MIN_SUMMON_LEVEL, MAX_SUMMON_LEVEL);
            long hp = whole(row, HP, "HP", MIN_SUMMON_HP, MAX_SUMMON_HP);
            long exp = whole(row, EXP, "EXP", MIN_SUMMON_EXP, MAX_SUMMON_EXP);
            if (level <= previous) {
                throw new IllegalArgumentException(SUMMONS_LABEL + " must list each level once, from low to high.");
            }
            previous = (int) level;
            res.put(previous, new Stats(exp, hp));
        }
        return res;
    }

    private static long whole(JSONObject row, String name, String what, long min, long max) {
        Object value = row.opt(name);
        if (!(value instanceof Integer || value instanceof Long) || ((Number) value).longValue() < min
                || ((Number) value).longValue() > max) {
            throw new IllegalArgumentException("Each row of " + SUMMONS_LABEL.toLowerCase(Locale.ROOT) + " needs "
                    + what + " from " + number(min) + " to " + number(max) + ".");
        }
        return ((Number) value).longValue();
    }

    private static String tableJson(NavigableMap<Integer, Stats> table) {
        List<String> rows = new ArrayList<>();
        table.forEach((level, stats) -> rows.add("{\"" + LEVEL + "\":" + level + ",\"" + HP + "\":" + stats.hp()
                + ",\"" + EXP + "\":" + stats.exp() + "}"));
        return "[" + String.join(",", rows) + "]";
    }

    /** @return the whole number an id is written as, or null when it isn't one or doesn't fit an id */
    private static Integer id(String value) {
        if (!WHOLE_NUMBER.matcher(value).matches()) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String number(double n) {
        return n == Math.rint(n) ? String.format(Locale.ROOT, "%,d", (long) n) : Double.toString(n);
    }

    private static int zeroMinLevelFloor() {
        try {
            return BurningEventData.load().optionalRule(ZERO_MIN_LEVEL).map(Integer::parseInt).orElseGet(() -> {
                log.error("[Burning events] " + BurningEventData.DIR.toAbsolutePath() + " has no " + ZERO_MIN_LEVEL
                        + " rule (is the server running from its source folder?); using " + ZERO_MIN_LEVEL_DEFAULT);
                return ZERO_MIN_LEVEL_DEFAULT;
            });
        } catch (RuntimeException e) {
            log.error("[Burning events] Could not read " + ZERO_MIN_LEVEL + "; using " + ZERO_MIN_LEVEL_DEFAULT, e);
            return ZERO_MIN_LEVEL_DEFAULT;
        }
    }
}
