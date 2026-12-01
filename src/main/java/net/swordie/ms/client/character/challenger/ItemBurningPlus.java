package net.swordie.ms.client.character.challenger;

import java.util.LinkedHashMap;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.BossFirstClearModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.FirstEnterReward;
import net.swordie.ms.client.character.HeroicItemReward;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.events.BurningEventEnrollment;
import net.swordie.ms.client.character.events.CreationEvidence;
import net.swordie.ms.client.character.events.ItemBurningMissions;
import net.swordie.ms.client.character.events.ItemBurningProgress;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.GiftBoxes;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.ItemBurningPlusPacket;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.FlameStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.loaders.containerclasses.SetItemInfo;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.eventlist.EventList;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.EventSetting;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunOverrideStore;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.Track;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * Item Burning Plus (Event List, Challenger World group; window UIMake 1798), as GMS v272 runs it: the Challenger
 * gear issued once per account (resources/data/item-burning-plus-gear-272.tsv), the gear each stage would give shown
 * in the window, and a stage's clear levelling the gear up (resources/data/item-burning-plus-steps-272.tsv). Where a
 * burning-event run holds Item Burning Plus in the world, its 11 stages are this event on the run's dates and world
 * scope, and its 8 stages the run's own event instead ({@link Governing}).
 */
public final class ItemBurningPlus {

    private static final Logger log = LogManager.getLogger();
    public static final int WINDOW = 1798;
    /** the key window 1798's manager registers with the client's UI-event router; window 1740's is 0 */
    public static final int LISTENER = 1;
    public static final short RUN_SCRIPT_MISSION_GEAR = 120;
    static final int MAIN_RECORD = 102992;
    static final int COIN_RECORD = 102993;
    private static final int CHALLENGE_RECORD = 68980;
    private static final int HUNT_QUEST = 103033;
    /** The crest hunt: a pass is 2,000 near-level kills for 100 Challenge Crests; five passes a week. */
    private static final int CREST_PER_PASS = 100;
    private static final int PASSES_PER_WEEK = 5;
    private static final int KILLS_PER_PASS = 2000;
    private static final int KILLS_PER_WEEK = PASSES_PER_WEEK * KILLS_PER_PASS;
    /** A pass buys a missed Weekly Hunting Mission's 100 crests; v272's notes price it at 1,000 Maple Points. */
    private static final int MAPLE_POINTS_PER_PASS = 1000;
    private static final int NEAR_LEVEL = 20;
    private static final int BUTTON_CREST_PASS = 3002;
    private static final String KEY_PASS = "pass";
    private static final String KEY_HUNT = "m0";
    private static final String KEY_BOSS = "boss";
    private static final String KEY_BOSS_DATE = "bossDate";
    private static final String KEY_HUNT_PAID = "hunt";
    private static final String KEY_RESET_DATE = "resetDate";
    private static final int FIRST_MISSION_QUEST = 103002;
    private static final int LAST_MISSION_QUEST = 103032;
    private static final int A_GREATER_POWER = 1466;
    private static final int MIN_LEVEL = 200;
    private static final int EVENT_CATEGORY = 1;
    private static final int EVENT_ID = 2;
    static final int BUTTON_BASE = 2000;
    static final int BUTTON_STEP = 10;
    static final int BUTTON_CLAIM = 0;
    static final int BUTTON_IN_PROGRESS = 1;
    static final int ISSUED = -1;
    private static final int HAT = 1;
    private static final int SHOULDER = 7;
    private static final int WEAPON = 8;
    /** The order GMS adds the pieces in (bow, hat, shoes, cape, gloves, top, pants, shoulder). */
    private static final int[] ISSUE_ORDER = {WEAPON, HAT, 4, 5, 6, 2, 3, 7};
    /** Zero receives the seven armor pieces only; Lapis/Lazuli keep their own item and borrow the set effect. */
    private static final int[] ISSUE_ORDER_ZERO = {HAT, 4, 5, 6, 2, 3, 7};
    private static final int BUTTON_ZERO_WEAPON = 1200;
    private static final int ZERO_SET_RECORD = 41907;
    private static final int ZERO_CHALLENGER_SET = 1015;
    private static final int ZERO_IGNITIA_SET = 1112;
    private static final int ZERO_WEAPON_SLOT = 11;
    private static final int KANNA_CHALLENGER_FAN = 1552151;
    private static final int LYNN_CHALLENGER_SCEPTER = 1252128;
    private static final int SIA_CHALLENGER_LIGHT = 1253028;
    /** Etc.wz GL_ItemBurningChallenge.img itemBurningChallenge: one p<n> / s<n> key pair per piece, and its season. */
    private static final int CHALLENGE_PIECES = 8;
    private static final String CHALLENGE_SEASON = "2606";
    private static final String KEY_STEP = "step";
    private static final String KEY_START = "start";
    private static final String KEY_WEAPON = "weapon";
    private static final String KEY_COOLDOWN_HAT = "useCooldownCap";
    private static final String KEY_REWARD = "r";
    private static final String KEY_COIN = "coin";
    /** Challenger Key (2340001): 2 from each of the first four stages, for the Ignitia set effect. */
    private static final int CHALLENGER_KEY = 2340001;
    private static final int CHALLENGER_KEYS_PER_STAGE = 2;
    private static final int LAST_KEY_STAGE = 3;
    /** A record key marking that a stage's Challenger Keys were handed out (they were added after the event ran). */
    private static final String KEY_STAGE_KEY = "key";
    private static final String ITEM_KEY_SLOT = "item:key";
    private static final String ITEM_KEY_ITEM_RULE = "item.key_item";
    private static final String ITEM_KEYS_PER_STAGE_RULE = "item.keys_per_stage";
    private static final String ITEM_KEY_STAGES_RULE = "item.key_stages";
    private static final String ITEM_MIN_LEVEL_RULE = "item.min_level";
    private static final String ITEM_PREREQ_QUEST_RULE = "item.prerequisite_quest";
    private static final String ITEM_PREREQ_HINT_RULE = "item.prerequisite_hint";
    private static final String DONE = "1";
    private static final String MISSION_KEY = "mission";
    private static final String SETS_PREFIX = "sets:";
    private static final String COOLDOWN_KEY = "_cooldownCap";
    private static final int TIER_OPTIONS = 10000;
    private static final int HP_PERCENT_OFFSET = 45;
    private static final int ALL_STAT_PERCENT_OFFSET = 86;
    private static final int ATTACK_PERCENT = 51;
    private static final int MAGIC_ATTACK_PERCENT = 52;
    private static final int XENON_MIN_ALL_STAT_TIER = 2;
    private static final int XENON_ISSUED_ALL_STAT_LINES = 2;
    private static final int DA_HP_PER_MAIN = 50;
    private static final int BONUS_ATT_RARE_FLAT = 2011;
    private static final int BONUS_ATT_EPIC_FLAT = 12011;
    private static final int BONUS_MATT_RARE_FLAT = 2012;
    private static final int BONUS_MATT_EPIC_FLAT = 12012;
    private static final int BONUS_ATT_PERCENT_RARE = 12051;
    private static final int BONUS_ATT_PERCENT_EPIC = 22051;
    private static final int BONUS_ATT_PERCENT_UNIQUE = 32051;
    private static final int BONUS_MATT_PERCENT_RARE = 12052;
    private static final int BONUS_MATT_PERCENT_EPIC = 22052;
    private static final int BONUS_MATT_PERCENT_UNIQUE = 32053;
    private static final int BONUS_EPIC_STAT_BASE = 22040;
    private static final int BONUS_EPIC_HP = 22045;
    private static final int BONUS_EPIC_ALL_STAT = 22086;
    private record ScrollTrace(int main, int hp, int def, int att, boolean allStatOn15, boolean weapon) {
    }
    private static final ScrollTrace TRACE_HAT_70 = new ScrollTrace(48, 840, 60, 1, false, false);
    private static final ScrollTrace TRACE_ARMOR_70 = new ScrollTrace(32, 560, 40, 1, false, false);
    private static final ScrollTrace TRACE_GLOVES_70 = new ScrollTrace(0, 0, 0, 16, false, false);
    private static final ScrollTrace TRACE_SHOULDER_70 = new ScrollTrace(8, 140, 10, 0, false, false);
    private static final ScrollTrace TRACE_WEAPON_70 = new ScrollTrace(18, 0, 0, 45, false, true);
    private static final ScrollTrace TRACE_HAT_15 = new ScrollTrace(120, 2040, 180, 1, true, false);
    private static final ScrollTrace TRACE_ARMOR_15 = new ScrollTrace(80, 1360, 120, 1, true, false);
    private static final ScrollTrace TRACE_GLOVES_15 = new ScrollTrace(0, 0, 0, 32, true, false);
    private static final ScrollTrace TRACE_SHOULDER_15 = new ScrollTrace(20, 340, 30, 0, true, false);
    private static final ScrollTrace TRACE_WEAPON_15 = new ScrollTrace(36, 0, 0, 81, false, true);
    private static final Map<String, ScrollTrace> SCROLL_TRACES = Map.of(
            "hat70", TRACE_HAT_70, "armor70", TRACE_ARMOR_70, "gloves70", TRACE_GLOVES_70,
            "shoulder70", TRACE_SHOULDER_70, "weapon70", TRACE_WEAPON_70,
            "hat15", TRACE_HAT_15, "armor15", TRACE_ARMOR_15, "gloves15", TRACE_GLOVES_15,
            "shoulder15", TRACE_SHOULDER_15, "weapon15", TRACE_WEAPON_15);
    private static final String LEDGER_KIND = "item_burning_plus";
    private static final String LEDGER_KEY = "start";
    private static final String SCRIPT = "IBP2606_mission";
    private static final int ADMIN = 9010000;
    private static final DateTimeFormatter RESET_DATE = DateTimeFormatter.ofPattern("yy/MM/dd");
    private static final DateTimeFormatter EVENT_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private static AccountLedger ledger = AccountLedger.DATABASE;
    /** a run start's transaction scope: one per account, so its characters start one at a time */
    private static final String RUN_SCOPE = "burning-event:item-burning-plus:";
    private static final EconomicTransaction transactions = new EconomicTransaction(HikariCPDataSource::getConnection);
    private static RunStartStore runStartStore = new DatabaseRunStartStore();

    record Step(int step, int level, int levelQuest, int bossQuest, int crest, int crestQuest, String boss,
                String clear) {

        boolean clearedBy(BossFirstClearModule.Boss cleared) {
            return cleared != null && clear.equals(cleared.key());
        }
    }

    record Gear(int step, int[] pieces, int stars, String potential, String cooldown, String flames, int flameUp,
                String bonusPotential, String scrolls) {
        boolean has(int piece) {
            return Arrays.stream(pieces).anyMatch(p -> p == piece);
        }
    }

    private static final Supplier<List<Step>> STEPS = DataTable.cached("item-burning-plus-steps-272", t -> t.rows()
            .stream().map(r -> new Step(r.i("step"), r.i("level"), r.i("level_quest"), r.i("boss_quest"), r.i("crest"),
                    r.i("crest_quest"), r.str("boss"), r.str("clear").trim())).toList());

    /** A boss defeat mission of the window's boss grid: its record quest and the crests a solo clear pays. */
    record BossMission(String bossId, int quest, int crest) {
    }

    private static final Supplier<List<BossMission>> BOSS_MISSIONS = DataTable.cached("item-burning-plus-bosses-272",
            t -> t.rows().stream().map(r -> new BossMission(r.str("boss_id").trim(), r.i("quest"), r.i("crest")))
                    .toList());

    static List<BossMission> bossMissions() {
        return BOSS_MISSIONS.get();
    }

    private static final Supplier<List<Gear>> GEAR = DataTable.cached("item-burning-plus-gear-272", t -> t.rows()
            .stream().map(r -> new Gear(r.i("step"), r.ints("pieces"), r.i("stars"), r.str("potential"),
                    r.str("cooldown"), r.str("flames"), r.i("flame_up"),
                    r.has("bonus_potential") ? r.str("bonus_potential").trim() : "",
                    r.has("scrolls") ? r.str("scrolls").trim() : "")).toList());

    private ItemBurningPlus() {
    }

    static List<Step> steps() {
        return STEPS.get();
    }

    static Step step(int step) {
        return steps().stream().filter(s -> s.step() == step).findFirst().orElse(null);
    }

    static Gear gear(int step, int piece) {
        return GEAR.get().stream().filter(g -> g.step() == step && g.has(piece)).findFirst().orElse(null);
    }

    private static int accountId(Char chr) {
        return chr.getAccount() == null ? 0 : chr.getAccount().getId();
    }

    /**
     * The account's ledger answer, kept on the character for the session: the login sync fills it once and a saved start
     * fills it, so a kill or a window button never waits on the database. {@link #refusal} still reads the ledger, since
     * another character of the account may have started the event after this one logged in.
     */
    public static boolean started(Char chr) {
        Boolean known = chr.getItemBurningPlusStarted();
        if (known != null) {
            return known;
        }
        Optional<Governing> run = governing(chr, serverNow());
        if (limitScope(run) == EventSettings.ItemLimitScope.PER_RUN_LOGIN) {
            boolean hasMainStart = chr.getQuestManager() != null && DONE.equals(key(chr, MAIN_RECORD, KEY_START));
            boolean enrolled = hasMainStart || (chr.getId() > 0
                    && runStartStore.isCharacterEnrolled(run.orElseThrow().run().id(), chr.getId()));
            chr.setItemBurningPlusStarted(enrolled);
            return enrolled;
        }
        known = ledger.has(accountId(chr), LEDGER_KIND, LEDGER_KEY, SwordieCoinRewards.EVER);
        chr.setItemBurningPlusStarted(known);
        return known;
    }

    /** Why Item Burning Plus won't start for a character, in the order they are checked. */
    public enum Refusal {
        PERIOD, WORLD, LEAP, ACCOUNT, NEW_CHARACTER, LEVEL, QUEST, NO_ROOM, NOT_ISSUED
    }

    /** This character took part, not only another one of its account. */
    public static boolean participating(Char chr) {
        return started(chr) && DONE.equals(key(chr, MAIN_RECORD, KEY_START));
    }

    /**
     * A burning-event run that holds Item Burning Plus in a world, with its settings: it decides the event there
     * while its claims are open. Its 11 stages are this event, on the run's dates and in the run's world scope; under
     * its 8 stages the world plays the run's own 8-stage event instead.
     */
    record Governing(BurningEventRun run, BurningEventData view) {
        boolean elevenStages() {
            return EventSettings.stageProfile(view) == EventSettings.StageProfile.ELEVEN;
        }
    }

    /** @return the run that holds the character's world's Item Burning Plus now, or none (the Event List's dates) */
    static Optional<Governing> governing(Char chr, Instant at) {
        if (chr == null || chr.getAccount() == null) {
            return Optional.empty();
        }
        BurningEventService service = BurningEventService.get();
        return service.itemRunIn(chr.getAccount().getWorldId(), at).map(r -> new Governing(r, service.profile(r)));
    }

    /**
     * GMS v272's requirements: the event period, a Challenger World character not designated for the Quanah World
     * Leap, the account's first go, Lv. 200+ and A Greater Power done; null when the character can start. Where a run
     * holds the event, the period is the run's, the worlds are its world scope, and the run's settings govern levels,
     * prerequisite quest, new-character restriction, and limit scope.
     */
    public static Refusal refusal(Char chr) {
        Instant at = serverNow();
        Optional<Governing> run = governing(chr, at);
        Refusal where = run.isPresent() ? runRefusal(chr, run.get(), at) : eventListRefusal(chr);
        if (where != null) {
            return where;
        }
        return refusalRequirements(chr, run.map(Governing::run).orElse(null),
                run.map(Governing::view).orElse(null), at);
    }

    private static Refusal refusalRequirements(Char chr, BurningEventRun run, BurningEventData view, Instant at) {
        if (ChallengerGear.isLeapCharacter(chr)) {
            return Refusal.LEAP;
        }
        if (limitScope(view) == EventSettings.ItemLimitScope.PER_RUN_LOGIN) {
            if (chr.getQuestManager() != null && DONE.equals(key(chr, MAIN_RECORD, KEY_START))) {
                return Refusal.ACCOUNT;
            }
            if (run != null && runStartStore.hasLoginEnrollment(run.id(), chr.getUserId())) {
                return Refusal.ACCOUNT;
            }
        } else if (ledger.has(accountId(chr), LEDGER_KIND, LEDGER_KEY, SwordieCoinRewards.EVER)) {
            chr.setItemBurningPlusStarted(true);
            return Refusal.ACCOUNT;
        }
        if (run != null && newCharactersOnly(view)
                && CreationEvidence.of(chr.getCreatedAt(), run, at) != CreationEvidence.NEW) {
            return Refusal.NEW_CHARACTER;
        }
        if (chr.getLevel() < minLevel(view)) {
            return Refusal.LEVEL;
        }
        int prereq = prerequisiteQuest(view);
        if (prereq > 0 && (chr.getQuestManager() == null || !chr.getQuestManager().hasQuestCompleted(prereq))) {
            return Refusal.QUEST;
        }
        return null;
    }

    /** @return whether the character's world holds the 11 stages: the run's world scope, else Challenger World */
    private static boolean heldIn(Char chr) {
        Optional<Governing> run = governing(chr, serverNow());
        if (run.isPresent()) {
            if (!run.get().elevenStages()) {
                return false;
            }
            return EventSettings.worldScope(run.get().view()) == EventSettings.WorldScope.ANY
                    || ChallengerWorld.isChallenger(chr);
        }
        return ChallengerWorld.isChallenger(chr);
    }

    private static Refusal eventListRefusal(Char chr) {
        if (!inPeriod(clientNow())) {
            return Refusal.PERIOD;
        }
        return ChallengerWorld.isChallenger(chr) ? null : Refusal.WORLD;
    }

    /** PERIOD: the run plays its 8 stages there, or its progression is closed; WORLD: outside its world scope. */
    private static Refusal runRefusal(Char chr, Governing run, Instant at) {
        if (!run.elevenStages() || !run.run().phase(at).progressionOpen()) {
            return Refusal.PERIOD;
        }
        boolean challengerOnly = EventSettings.worldScope(run.view()) == EventSettings.WorldScope.CHALLENGER;
        return challengerOnly && !ChallengerWorld.isChallenger(chr) ? Refusal.WORLD : null;
    }

    public static boolean canStart(Char chr) {
        return refusal(chr) == null;
    }

    /** The Event List entry's period, start to the end minute, in client time; closed without the entry. */
    static boolean inPeriod(LocalDateTime now) {
        EventList.Entry entry = EventList.find(EVENT_CATEGORY, EVENT_ID);
        if (entry == null) {
            log.warn("Item Burning Plus: no Event List entry {}/{}, so no period", EVENT_CATEGORY, EVENT_ID);
            return false;
        }
        if (!entry.start().isBlank() && now.isBefore(LocalDateTime.parse(entry.start(), EVENT_DATE))) {
            return false;
        }
        return entry.end().isBlank() || now.isBefore(LocalDateTime.parse(entry.end(), EVENT_DATE).plusMinutes(1));
    }

    /** The Equip tab slots the issued gear takes. */
    public static int gearSlots() {
        return ISSUE_ORDER.length;
    }

    /** The class's potential lines: stat:t = main stat % at tier t, att:t = Attack Power / Magic ATT %, else an option id. */
    static List<Integer> potential(int job, String spec) {
        List<Integer> out = new ArrayList<>();
        if (spec.isBlank()) {
            return out;
        }
        GiftBoxes.PotentialStat stat = GiftBoxes.mainPotential(job);
        for (String token : spec.split(",")) {
            String[] parts = token.trim().split(":");
            switch (parts[0]) {
                case "stat" -> {
                    int tier = Integer.parseInt(parts[1]);
                    if (JobConstants.isDemonAvenger(job)) {
                        out.add(tier * TIER_OPTIONS + HP_PERCENT_OFFSET);
                    } else if (JobConstants.isXenon(job)) {
                        if (tier >= XENON_MIN_ALL_STAT_TIER) {
                            out.add(tier * TIER_OPTIONS + ALL_STAT_PERCENT_OFFSET);
                        } else if (out.size() < XENON_ISSUED_ALL_STAT_LINES) {
                            out.add(XENON_MIN_ALL_STAT_TIER * TIER_OPTIONS + ALL_STAT_PERCENT_OFFSET);
                        }
                    } else if (stat != null) {
                        out.add(stat.option(tier));
                    }
                }
                case "att" -> out.add(Integer.parseInt(parts[1]) * TIER_OPTIONS
                        + (magic(job) ? MAGIC_ATTACK_PERCENT : ATTACK_PERCENT));
                default -> out.add(Integer.parseInt(parts[0]));
            }
        }
        return out;
    }

    private static boolean magic(int job) {
        return JobConstants.getMainStatByJob(job) == BaseStat.inte;
    }

    /** The class's bonus stat lines (main, pair, att, allstat, boss, damage) at their tiers plus up; null: no fixed lines. */
    static List<Equip.FlameLine> flames(int job, String spec, int up) {
        List<Equip.FlameLine> out = new ArrayList<>();
        if (spec.isBlank()) {
            return out;
        }
        BaseStat main = JobConstants.getMainStatByJob(job);
        boolean da = JobConstants.isDemonAvenger(job);
        boolean xenon = JobConstants.isXenon(job);
        boolean weapon = spec.contains("boss");
        for (String token : spec.split(",")) {
            String[] parts = token.trim().split(":");
            FlameStat stat = switch (parts[0]) {
                case "main" -> da ? FlameStat.MaxHP : single(main);
                case "pair" -> da ? FlameStat.STR : (xenon ? FlameStat.STRDEX : pair(main));
                case "att" -> magic(job) ? FlameStat.MagicAttack : FlameStat.Attack;
                case "allstat" -> da && weapon ? FlameStat.MaxHP : FlameStat.AllStats;
                case "boss" -> FlameStat.BossDamage;
                case "damage" -> FlameStat.Damage;
                default -> null;
            };
            if (stat == null) {
                return null;
            }
            out.add(new Equip.FlameLine(stat, Integer.parseInt(parts[1]) + up));
        }
        return out;
    }

    private static FlameStat single(BaseStat main) {
        if (main == null) {
            return null;
        }
        return switch (main) {
            case str -> FlameStat.STR;
            case dex -> FlameStat.DEX;
            case inte -> FlameStat.INT;
            case luk -> FlameStat.LUK;
            default -> null;
        };
    }

    private static FlameStat pair(BaseStat main) {
        if (main == null) {
            return null;
        }
        return switch (main) {
            case str, dex -> FlameStat.STRDEX;
            case inte -> FlameStat.INTLUK;
            case luk -> FlameStat.DEXLUK;
            default -> null;
        };
    }

    /** Sets a Heroic piece to its state at a step (ISSUED: as given). */
    static void apply(Equip equip, int job, int step, int piece, boolean cooldownHat) {
        apply(equip, job, step, piece, cooldownHat, true);
    }

    /**
     * Sets a piece to its state at a step (ISSUED: as given): stars, potential lines and bonus stats, plus Interactive
     * scroll stats and bonus potential when {@code heroic} is false.
     */
    static void apply(Equip equip, int job, int step, int piece, boolean cooldownHat, boolean heroic) {
        Gear gear = gear(step, piece);
        Gear issued = gear(ISSUED, piece);
        if (gear == null || issued == null) {
            return;
        }
        equip.setChuc((short) gear.stars());
        String spec = cooldownHat && !gear.cooldown().isBlank() ? gear.cooldown() : gear.potential();
        List<Integer> lines = potential(job, spec);
        for (int i = 0; i < Equip.BASE_OPTIONS; i++) {
            equip.setOptionBase(i, i < lines.size() ? lines.get(i) : 0);
        }
        List<Equip.FlameLine> flames = flames(job, issued.flames(), gear.flameUp());
        if (flames == null) {
            log.warn("Item Burning Plus piece {} of job {}: no fixed bonus stat lines, left as they are", piece, job);
        } else {
            equip.setFlameLines(flames);
        }
        if (heroic) {
            for (int i = 0; i < Equip.BASE_OPTIONS; i++) {
                equip.setOptionBonus(i, 0);
            }
            return;
        }
        List<Integer> bonus = bonusPotential(job, gear.bonusPotential());
        for (int i = 0; i < Equip.BASE_OPTIONS; i++) {
            equip.setOptionBonus(i, i < bonus.size() ? bonus.get(i) : 0);
        }
        applyScrolls(equip, job, gear.scrolls());
    }

    private static List<Integer> bonusPotential(int job, String spec) {
        if (spec == null || spec.isBlank()) {
            return List.of();
        }
        boolean magic = magic(job);
        return switch (spec) {
            case "armor:rare" -> List.of(magic ? BONUS_MATT_EPIC_FLAT : BONUS_ATT_EPIC_FLAT,
                    magic ? BONUS_MATT_RARE_FLAT : BONUS_ATT_RARE_FLAT);
            case "armor:epic" -> {
                int first = epicBonusStatOption(job);
                int second = magic ? BONUS_MATT_EPIC_FLAT : BONUS_ATT_EPIC_FLAT;
                yield first == 0 ? List.of(second) : List.of(first, second);
            }
            case "weapon:epic" -> List.of(magic ? BONUS_MATT_PERCENT_EPIC : BONUS_ATT_PERCENT_EPIC,
                    magic ? BONUS_MATT_PERCENT_RARE : BONUS_ATT_PERCENT_RARE);
            case "weapon:unique" -> List.of(magic ? BONUS_MATT_PERCENT_UNIQUE : BONUS_ATT_PERCENT_UNIQUE,
                    magic ? BONUS_MATT_PERCENT_EPIC : BONUS_ATT_PERCENT_EPIC);
            default -> List.of();
        };
    }

    private static int epicBonusStatOption(int job) {
        if (JobConstants.isDemonAvenger(job)) {
            return BONUS_EPIC_HP;
        }
        if (JobConstants.isXenon(job)) {
            return BONUS_EPIC_ALL_STAT;
        }
        GiftBoxes.PotentialStat stat = GiftBoxes.mainPotential(job);
        return stat == null ? 0 : BONUS_EPIC_STAT_BASE + stat.getIndex();
    }

    private static void applyScrolls(Equip equip, int job, String spec) {
        if (spec == null || spec.isBlank()) {
            return;
        }
        ScrollTrace trace = SCROLL_TRACES.get(spec);
        if (trace == null) {
            return;
        }
        EquipItemInfo info = ItemData.getEquipInfoById(equip.getItemId());
        int str = info == null ? 0 : info.getiStr();
        int dex = info == null ? 0 : info.getiDex();
        int inte = info == null ? 0 : info.getiInt();
        int luk = info == null ? 0 : info.getiLuk();
        int hp = (info == null ? 0 : info.getiMaxHp()) + trace.hp()
                + (JobConstants.isDemonAvenger(job) ? trace.main() * DA_HP_PER_MAIN : 0);
        int mp = info == null ? 0 : info.getiMaxMp();
        int pad = (info == null ? 0 : info.getiPad()) + (magic(job) ? 0 : trace.att());
        int mad = (info == null ? 0 : info.getiMad()) + (magic(job) ? trace.att() : 0);
        int pdd = (info == null ? 0 : info.getiPDD()) + trace.def();
        if (!JobConstants.isDemonAvenger(job) && trace.main() > 0) {
            if (JobConstants.isXenon(job)) {
                if (trace.allStatOn15() && !trace.weapon()) {
                    int all = trace.main() * 2 / 5;
                    str += all;
                    dex += all;
                    inte += all;
                    luk += all;
                } else {
                    luk += trace.main();
                }
            } else {
                BaseStat main = JobConstants.getMainStatByJob(job);
                if (main == BaseStat.str) {
                    str += trace.main();
                } else if (main == BaseStat.dex) {
                    dex += trace.main();
                } else if (main == BaseStat.inte) {
                    inte += trace.main();
                } else if (main == BaseStat.luk) {
                    luk += trace.main();
                }
            }
        }
        equip.setiStr((short) str);
        equip.setiDex((short) dex);
        equip.setiInt((short) inte);
        equip.setiLuk((short) luk);
        equip.setiMaxHp(hp);
        equip.setiMaxMp((short) mp);
        equip.setiPad((short) pad);
        equip.setiMad((short) mad);
        equip.setiPDD((short) pdd);
    }

    private static boolean heroic(Char chr) {
        return CharacterMutation.guards(chr);
    }

    private static int[] issueOrder(Char chr) {
        return JobConstants.isZero(chr.getJob()) ? ISSUE_ORDER_ZERO : ISSUE_ORDER;
    }

    /** The piece of a challenger-gear.tsv row the character gets, 0 when its class has none. */
    static int itemOf(Char chr, int piece) {
        return ChallengerGear.itemOf(chr, ChallengerGear.rows().get(piece - 1));
    }

    static FileTime expiry() {
        EventList.Entry entry = EventList.find(EVENT_CATEGORY, EVENT_ID);
        if (entry == null || entry.end().isBlank()) {
            return null;
        }
        return FileTime.fromClientDate(LocalDateTime.parse(entry.end(), EVENT_DATE));
    }

    /** The gear's end: the run's equipment expiry where a run holds the event, else the Event List entry's end. */
    static FileTime expiry(Char chr) {
        Optional<Governing> run = governing(chr, serverNow());
        return run.map(r -> FileTime.fromEpochMillis(r.run().config().equipmentExpiry().toEpochMilli()))
                .orElseGet(ItemBurningPlus::expiry);
    }

    /**
     * Issues the gear as GMS does: record 102992 weapon, the window's gear of every stage, record 68980, 102992 start
     * and step, the pieces, the mission records and the weekly hunting mission, then the gain effect. Where a run
     * holds the event the account's start and the pieces are committed together first ({@link #startInRun}).
     *
     * @return null when it started, else why not (nothing given then)
     */
    public static Refusal start(Char chr) {
        Refusal refusal = refusal(chr);
        if (refusal != null) {
            return refusal;
        }
        List<Equip> pieces = issuedPieces(chr);
        if (pieces == null) {
            return Refusal.NOT_ISSUED;
        }
        Optional<Governing> run = governing(chr, serverNow());
        if (run.isPresent()) {
            return startInRun(chr, run.get().run(), pieces);
        }
        List<Item> issued = new ArrayList<>();
        for (int piece : issueOrder(chr)) {
            issued.add(pieces.get(piece - 1));
        }
        // room first: the account's marker is written before the gear, so nothing may be saved unless the gear fits
        if (!InventoryModule.canHold(chr, issued)) {
            return Refusal.NO_ROOM;
        }
        refusal = claim(chr, issued);
        if (refusal != null) {
            return refusal;
        }
        beforeGear(chr, pieces);
        if (!InventoryModule.addItems(chr, issued, true)) {
            log.error("Item Burning Plus gear of character {} did not fit after the check", chr.getId());
            releaseStart(chr);
            return Refusal.NOT_ISSUED;
        }
        afterGear(chr, issued);
        return null;
    }

    /** What a start shows before the pieces: the weapon and stage records, the window's gear of every stage. */
    private static void beforeGear(Char chr, List<Equip> pieces) {
        int weaponId = pieces.size() >= WEAPON ? pieces.get(WEAPON - 1).getItemId() : 0;
        setKey(chr, MAIN_RECORD, KEY_WEAPON, String.valueOf(weaponId));
        sendMissionGear(chr, pieces, false);
        ScriptManagerImpl sm = chr.getScriptManager();
        for (String prefix : List.of("p", "s")) {
            for (int i = 0; i < CHALLENGE_PIECES; i++) {
                sm.setQRValue(CHALLENGE_RECORD, prefix + i, "0");
            }
        }
        sm.setQRValue(CHALLENGE_RECORD, "season", CHALLENGE_SEASON);
        sm.setQRValue(CHALLENGE_RECORD, KEY_START, DONE);
        sm.setQRValue(CHALLENGE_RECORD, "z", "0");
        setKey(chr, MAIN_RECORD, KEY_START, DONE);
        setKey(chr, MAIN_RECORD, KEY_STEP, "0");
        chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
    }

    /**
     * What a start shows after the pieces: the mission records, the weekly crest hunt (its kills, passes and boss
     * crests from this week) and the gain effect.
     */
    private static void afterGear(Char chr, List<Item> issued) {
        ScriptManagerImpl sm = chr.getScriptManager();
        QuestManager qm = chr.getQuestManager();
        qm.startRecordQuest(MAIN_RECORD, "", true);
        qm.startRecordQuest(COIN_RECORD, "", true);
        for (int quest = FIRST_MISSION_QUEST; quest <= LAST_MISSION_QUEST; quest++) {
            qm.startRecordQuest(quest, "", true);
        }
        Optional<Governing> run = governing(chr, serverNow());
        String week = weekKey(run);
        sm.startQuestNoCheck(HUNT_QUEST);
        setKey(chr, HUNT_QUEST, KEY_RESET_DATE, week);
        setKey(chr, HUNT_QUEST, KEY_HUNT, "0");
        setKey(chr, COIN_RECORD, KEY_COIN, "0");
        setKey(chr, COIN_RECORD, KEY_PASS, String.valueOf(passesPerWeek(run)));
        setKey(chr, COIN_RECORD, KEY_HUNT_PAID, "0");
        setKey(chr, COIN_RECORD, KEY_BOSS, "0");
        setKey(chr, COIN_RECORD, KEY_BOSS_DATE, week);
        if (!issued.isEmpty()) {
            List<Tuple<Integer, Integer>> shown = issued.stream().map(i -> new Tuple<>(i.getItemId(), 1)).toList();
            ScriptManagerImpl.writeStepEffect(chr, UserPacket.effect(Effect.gainQuestItem(new ArrayList<>(shown))));
        }
    }

    /**
     * @return every item an 11-stage start can issue: each piece row's ids and the Challenger weapon sets' weapons,
     * for a run's longer equipment expiry to find
     */
    public static Set<Integer> gearTemplates() {
        Set<Integer> res = new TreeSet<>();
        for (ChallengerGear.Row row : ChallengerGear.rows()) {
            if (row.row() > WEAPON) {
                continue;
            }
            String items = row.items();
            if (items.startsWith(SETS_PREFIX)) {
                for (String set : items.substring(SETS_PREFIX.length()).split(",")) {
                    SetItemInfo info = EtcData.getSetItemInfoById(Integer.parseInt(set.trim()));
                    if (info != null) {
                        info.getItemIds().stream().filter(ItemConstants::isWeapon).forEach(res::add);
                    }
                }
            } else if (!items.contains(":")) {
                for (String id : items.split(",")) {
                    res.add(Integer.parseInt(id.trim()));
                }
            }
        }
        res.add(KANNA_CHALLENGER_FAN);
        res.add(ItemConstants.getClientSafeItemId(KANNA_CHALLENGER_FAN));
        res.add(LYNN_CHALLENGER_SCEPTER);
        res.add(SIA_CHALLENGER_LIGHT);
        return res;
    }

    /** Test hooks of a start under a run. */
    interface Faults {
        void at(String point);
    }

    /** after the commit, before anything reaches the character */
    static final String FAULT_GIVE = "give";
    private static volatile Faults faults = point -> {
    };

    static Faults useFaults(Faults next) {
        Faults old = faults;
        faults = next;
        return old;
    }

    /**
     * At login, before the character counts as online: a run start whose gear and ledger row are committed but whose
     * records no save stored (a give that failed after the commit, a stop before the save) gets its records again,
     * without the pieces, which the database already holds. The next save stores them.
     *
     * @return how many run starts had their records given again
     */
    public static int restoreAtLogin(Char chr) {
        if (chr == null || chr.getQuestManager() == null || DONE.equals(key(chr, MAIN_RECORD, KEY_START))) {
            return 0;
        }
        List<Long> runs;
        try (Connection con = HikariCPDataSource.getConnection()) {
            runs = BurningEventStore.elevenStageStarts(con, chr.getId());
            if (runs.isEmpty()) {
                BurningEventService service = BurningEventService.get();
                runs = BurningEventEnrollment.enrolledRuns(con, chr.getId(), Track.ITEM_BURNING_PLUS).stream()
                        .filter(id -> service.run(id).map(r -> EventSettings.stageProfile(service.profile(r))
                                == EventSettings.StageProfile.ELEVEN).orElse(false))
                        .toList();
            }
            con.rollback();
        } catch (SQLException e) {
            log.error("Item Burning Plus run starts of character {} could not be read", chr.getId(), e);
            return 0;
        }
        if (runs.isEmpty()) {
            return 0;
        }
        List<Equip> pieces = issuedPieces(chr);
        if (pieces == null) {
            return 0;
        }
        CharacterMutation.LOCK.lock();
        try {
            if (DONE.equals(key(chr, MAIN_RECORD, KEY_START))) {
                return 0;
            }
            beforeGear(chr, pieces);
            afterGear(chr, List.of());
            chr.setItemBurningPlusStarted(true);
            log.info("Item Burning Plus records of character {} given again for its start in run {}", chr.getId(),
                    runs.get(0));
            return 1;
        } catch (RuntimeException e) {
            log.error("Item Burning Plus records of character {} could not be given again; it tries at its next "
                    + "login", chr.getId(), e);
            quarantine(chr);
            return 0;
        } finally {
            CharacterMutation.LOCK.unlock();
        }
    }

    /** Seam for run-backed 11-stage start persistence and enrollment lookups. */
    interface RunStartStore {
        boolean hasLoginEnrollment(long runId, int userId);
        boolean isCharacterEnrolled(long runId, int characterId);
        Refusal commit(Char chr, BurningEventRun run, BurningEventData view, List<HeroicItemReward> plans, Instant at);
    }

    private static final class DatabaseRunStartStore implements RunStartStore {
        @Override
        public boolean hasLoginEnrollment(long runId, int userId) {
            if (userId <= 0) {
                return false;
            }
            try (Connection con = HikariCPDataSource.getConnection()) {
                boolean enrolled = BurningEventEnrollment.hasRunEnrollment(con, runId, userId, Track.ITEM_BURNING_PLUS);
                con.rollback();
                return enrolled;
            } catch (SQLException e) {
                log.error("Item Burning Plus enrollment check for user {} in run {} failed", userId, runId, e);
                return true;
            }
        }

        @Override
        public boolean isCharacterEnrolled(long runId, int characterId) {
            if (characterId <= 0) {
                return false;
            }
            try (Connection con = HikariCPDataSource.getConnection()) {
                boolean enrolled = BurningEventEnrollment.isCharacterEnrolled(con, runId, characterId,
                        Track.ITEM_BURNING_PLUS);
                con.rollback();
                return enrolled;
            } catch (SQLException e) {
                log.error("Item Burning Plus character enrollment check for {} in run {} failed", characterId, runId, e);
                return false;
            }
        }

        @Override
        public Refusal commit(Char chr, BurningEventRun run, BurningEventData view, List<HeroicItemReward> plans,
                              Instant at) {
            int accId = accountId(chr);
            int worldId = chr.getAccount().getWorldId();
            boolean initialPerRunLogin = limitScope(view) == EventSettings.ItemLimitScope.PER_RUN_LOGIN;
            if (initialPerRunLogin && chr.getUserId() <= 0) {
                return Refusal.NOT_ISSUED;
            }
            String scope = initialPerRunLogin
                    ? "burning-event:" + run.id() + ":" + chr.getUserId() + ":" + Track.ITEM_BURNING_PLUS.name()
                    : RUN_SCOPE + accId;
            BurningEventEnrollment.Enrollment[] enrolled = {null};
            boolean[] usedPerRunLogin = {false};
            EconomicTransaction.Outcome outcome;
            try {
                outcome = transactions.execute(scope, LEDGER_KIND + ":" + run.id() + ":" + chr.getId(), con -> {
                    BurningEventRun locked = BurningEventStore.lock(con, run.id());
                    if (locked == null || !locked.offers(Track.ITEM_BURNING_PLUS) || !locked.includes(worldId)
                            || !locked.phase(at).progressionOpen()) {
                        throw new Refused(Refusal.PERIOD, "the run no longer holds it in world " + worldId);
                    }
                    BurningEventData lockedView = checkStages(con, locked, worldId);
                    if (ChallengerGear.isLeapCharacter(chr)) {
                        throw new Refused(Refusal.LEAP, "Quanah World Leap character");
                    }
                    if (chr.getQuestManager() != null && DONE.equals(key(chr, MAIN_RECORD, KEY_START))) {
                        throw new Refused(Refusal.ACCOUNT, "the character has started already");
                    }
                    boolean perRunLogin = limitScope(lockedView) == EventSettings.ItemLimitScope.PER_RUN_LOGIN;
                    usedPerRunLogin[0] = perRunLogin;
                    Instant createdAt = null;
                    if (perRunLogin || newCharactersOnly(lockedView)) {
                        if (chr.getUserId() <= 0) {
                            throw new Refused(Refusal.NOT_ISSUED, "missing user id");
                        }
                        BurningEventEnrollment.OwnerCheck owner = BurningEventEnrollment.ownerCheck(con, chr,
                                chr.getUserId(), worldId);
                        if (!owner.owned()) {
                            throw new Refused(Refusal.NOT_ISSUED, "login does not own character in world " + worldId);
                        }
                        createdAt = owner.createdAt();
                    }
                    if (newCharactersOnly(lockedView)
                            && CreationEvidence.of(createdAt, locked, at) != CreationEvidence.NEW) {
                        throw new Refused(Refusal.NEW_CHARACTER, "only characters created during the run can join");
                    }
                    if (chr.getLevel() < minLevel(lockedView)) {
                        throw new Refused(Refusal.LEVEL, "below minimum level");
                    }
                    int prereq = prerequisiteQuest(lockedView);
                    if (prereq > 0 && (chr.getQuestManager() == null
                            || !chr.getQuestManager().hasQuestCompleted(prereq))) {
                        throw new Refused(Refusal.QUEST, "prerequisite quest not completed");
                    }
                    if (perRunLogin) {
                        enrolled[0] = BurningEventEnrollment.enrollElevenStage(con, locked, chr, worldId, createdAt,
                                at);
                        if (enrolled[0] == null) {
                            throw new Refused(Refusal.ACCOUNT, "the login has started already in this run");
                        }
                    } else {
                        account(con, accId, worldId);
                        if (SwordieCoinRewards.held(con, accId, LEDGER_KIND, LEDGER_KEY, SwordieCoinRewards.EVER)) {
                            throw new Refused(Refusal.ACCOUNT, "the account has started already");
                        }
                        SwordieCoinRewards.insert(con, accId, LEDGER_KIND, LEDGER_KEY, SwordieCoinRewards.EVER, 1);
                        BurningEventStore.insertElevenStageStart(con, run.id(), chr.getUserId(), accId, chr.getId(),
                                worldId, at, LEDGER_KIND + ":" + run.id() + ":" + chr.getId());
                    }
                    for (HeroicItemReward plan : plans) {
                        plan.write(con);
                    }
                });
            } catch (Refused r) {
                log.info("Item Burning Plus gear of character {} not given in run {}: {}", chr.getId(), run.id(),
                        r.getMessage());
                if (r.refusal == Refusal.ACCOUNT && !usedPerRunLogin[0]) {
                    chr.setItemBurningPlusStarted(true);
                }
                return r.refusal;
            } catch (RuntimeException e) {
                log.error("Item Burning Plus start of character {} in run {} failed", chr.getId(), run.id(), e);
                return Refusal.NOT_ISSUED;
            }
            return switch (outcome) {
                case COMMITTED -> {
                    if (enrolled[0] != null) {
                        BurningEventEnrollment.publishEnrollment(chr, enrolled[0]);
                    }
                    yield null;
                }
                case ALREADY_COMMITTED -> {
                    if (usedPerRunLogin[0]) {
                        BurningEventEnrollment.forgetEnrollments(chr);
                    } else {
                        chr.setItemBurningPlusStarted(true);
                    }
                    yield Refusal.ACCOUNT;
                }
                case ROLLED_BACK -> Refusal.NOT_ISSUED;
                case UNKNOWN -> {
                    log.error("Item Burning Plus start of character {} in run {} has an unknown outcome; it reloads "
                            + "at its next login", chr.getId(), run.id());
                    quarantine(chr);
                    yield Refusal.NOT_ISSUED;
                }
            };
        }
    }

    /** A refusal inside the start's transaction: nothing is written. */
    private static final class Refused extends RuntimeException {
        private final Refusal refusal;

        Refused(Refusal refusal, String reason) {
            super(reason, null, false, false);
            this.refusal = refusal;
        }
    }

    /**
     * A start under a run, as every run claim: the character's mutation lock, the run's rules decided again on its
     * locked row, room for every piece, the account's start (or {@code PER_RUN_LOGIN} enrollment) and the pieces
     * written and committed together, then the pieces and records given. When the commit's outcome is unknown or the
     * gear can't reach the character after it, the character is quarantined and disconnected: the stored gear is the truth.
     */
    static Refusal startInRun(Char chr, BurningEventRun run, List<Equip> pieces) {
        BurningEventData view = BurningEventService.get().profile(run);
        Instant at = serverNow();
        Refusal where = runRefusal(chr, new Governing(run, view), at);
        if (where != null) {
            return where;
        }
        Refusal req = refusalRequirements(chr, run, view, at);
        if (req != null) {
            return req;
        }
        CharacterMutation.LOCK.lock();
        try {
            if (CharacterMutation.isQuarantined(chr)) {
                return Refusal.NOT_ISSUED;
            }
            List<HeroicItemReward.Grant> grants = new ArrayList<>();
            long expires = run.config().equipmentExpiry().toEpochMilli();
            boolean heroic = heroic(chr);
            for (int piece : issueOrder(chr)) {
                grants.add(new HeroicItemReward.Grant(pieces.get(piece - 1).getItemId(), 1, 0, expires,
                        item -> apply((Equip) item, chr.getJob(), ISSUED, piece, false, heroic)));
            }
            List<HeroicItemReward> plans;
            try {
                plans = HeroicItemReward.prepareGrants(chr, grants, CharacterMutation.guards(chr));
            } catch (IllegalArgumentException | IllegalStateException e) {
                log.error("Item Burning Plus gear of character {} can't be made", chr.getId(), e);
                return Refusal.NOT_ISSUED;
            }
            if (plans == null) {
                return Refusal.NO_ROOM;
            }
            return commitAndGive(chr, run, view, pieces, plans, at);
        } finally {
            CharacterMutation.LOCK.unlock();
        }
    }

    private static Refusal commitAndGive(Char chr, BurningEventRun run, BurningEventData view, List<Equip> pieces,
                                         List<HeroicItemReward> plans, Instant at) {
        Refusal refusal = runStartStore.commit(chr, run, view, plans, at);
        if (refusal != null) {
            return refusal;
        }
        chr.setItemBurningPlusStarted(true);
        return give(chr, run, pieces, plans);
    }

    /** The locked run's own settings, read on the start's transaction: its 11 stages, and the world in its scope. */
    private static BurningEventData checkStages(Connection con, BurningEventRun locked, int worldId)
            throws SQLException {
        BurningEventService service = BurningEventService.get();
        List<RunOverrideStore.Stored> rows = RunOverrideStore.read(con, locked.id());
        if (!locked.config().profileId().equals(service.profile().id()) || BurningEventService.itemStages(
                service.profile(), rows).orElse(null) != EventSettings.StageProfile.ELEVEN) {
            throw new Refused(Refusal.PERIOD, "the run no longer plays the 11 stages");
        }
        if (BurningEventService.itemScope(service.profile(), rows) == EventSettings.WorldScope.CHALLENGER
                && !ChallengerWorld.isChallengerWorld(worldId)) {
            throw new Refused(Refusal.WORLD, "world " + worldId + " is outside the run's world scope");
        }
        return service.profile().with(EventSettings.overrides(service.profile(), locked, rows, new ArrayList<>()));
    }

    private static Refusal give(Char chr, BurningEventRun run, List<Equip> pieces, List<HeroicItemReward> plans) {
        try {
            faults.at(FAULT_GIVE);
            beforeGear(chr, pieces);
            List<Item> issued = new ArrayList<>();
            for (HeroicItemReward plan : plans) {
                plan.publish();
                issued.addAll(plan.added());
            }
            afterGear(chr, issued);
            log.info("Item Burning Plus gear given to character {} of account {} in run {}", chr.getId(),
                    accountId(chr), run.id());
            return null;
        } catch (RuntimeException e) {
            log.error("Item Burning Plus gear of character {} is committed in run {} but could not reach it; it "
                    + "reloads at its next login", chr.getId(), run.id(), e);
            quarantine(chr);
            return Refusal.NOT_ISSUED;
        }
    }

    private static void account(Connection con, int accId, int worldId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT id FROM accounts WHERE id = ? AND worldid = ? "
                + "FOR UPDATE")) {
            ps.setInt(1, accId);
            ps.setInt(2, worldId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new Refused(Refusal.NOT_ISSUED, "account " + accId + " isn't stored in world " + worldId);
                }
            }
        }
    }

    private static void quarantine(Char chr) {
        CharacterMutation.quarantine(chr);
        if (chr.getClient() != null) {
            chr.getClient().close();
        }
    }

    /** The account's start is saved before anything is given: null when saved, else why nothing was saved. */
    static Refusal claim(Char chr, List<Item> issued) {
        if (!InventoryModule.canHold(chr, issued)) {
            return Refusal.NO_ROOM;
        }
        return saveStart(chr);
    }

    /** Saves the account's start; null when saved. */
    private static Refusal saveStart(Char chr) {
        if (!ledger.write(accountId(chr), LEDGER_KIND, LEDGER_KEY, SwordieCoinRewards.EVER, 1)) {
            log.error("Item Burning Plus gear of character {} not given: its start could not be saved", chr.getId());
            return Refusal.NOT_ISSUED;
        }
        chr.setItemBurningPlusStarted(true);
        return null;
    }

    /**
     * Clears a start whose gear could not be given, so the account can try again. The marker was written first, so
     * without this a full Equip tab would lock the account out of the event for good.
     */
    static void releaseStart(Char chr) {
        ledger.write(accountId(chr), LEDGER_KIND, LEDGER_KEY, SwordieCoinRewards.EVER, AccountLedger.NONE);
        chr.setItemBurningPlusStarted(false);
    }

    /** The seven (Zero) or eight pieces as issued, in challenger-gear.tsv row order; null when one is missing. */
    static List<Equip> issuedPieces(Char chr) {
        List<Equip> pieces = new ArrayList<>();
        FileTime until = expiry(chr);
        boolean heroic = heroic(chr);
        int lastPiece = JobConstants.isZero(chr.getJob()) ? SHOULDER : WEAPON;
        for (int piece = HAT; piece <= lastPiece; piece++) {
            int itemId = itemOf(chr, piece);
            Item item = itemId == 0 ? null : ItemData.getItemDeepCopy(itemId);
            if (!(item instanceof Equip equip)) {
                log.error("Item Burning Plus piece {} ({}) of {} is not in the item data", piece, itemId, chr.getId());
                return null;
            }
            apply(equip, chr.getJob(), ISSUED, piece, false, heroic);
            if (until != null) {
                equip.setDateExpire(until);
            }
            pieces.add(equip);
        }
        return pieces;
    }

    /** The client needs the event record to open window 1798; a character that has not started gets start=0. */
    public static void sync(Char chr) {
        if (chr.getQuestManager() == null || !heldIn(chr)) {
            return;
        }
        if (!started(chr) && chr.getQuestManager().getQuestById(MAIN_RECORD) == null) {
            chr.getScriptManager().setQRValue(MAIN_RECORD, "start", "0");
        }
        resetWeek(chr);
        payHuntCrests(chr, questKey(chr, HUNT_QUEST, KEY_HUNT));
        grantMissedStageKeys(chr);
        syncRecord(chr, MAIN_RECORD);
        syncRecord(chr, COIN_RECORD);
        Quest hunt = chr.getQuestManager().getQuestById(HUNT_QUEST);
        if (hunt != null) {
            // the crest indicator reads 103033's m0; without this it shows 0 until the next kill
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(hunt)));
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(hunt)));
        }
    }

    /**
     * Stages 1-4 (Lv. 225/250/255/260) pay Challenger Keys. A character that cleared them before that reward was
     * implemented gets them here, once per stage (record key key&lt;stage&gt;).
     */
    static void grantMissedStageKeys(Char chr) {
        if (!started(chr) || chr.getQuestManager() == null) {
            return;
        }
        Optional<Governing> run = governing(chr, serverNow());
        KeyReward keys = keyReward(run);
        if (keys.count() <= 0) {
            return;
        }
        for (int stage = 0; stage < keys.keyStages(); stage++) {
            if (!DONE.equals(key(chr, MAIN_RECORD, KEY_REWARD + stage))) {
                continue;
            }
            String marker = KEY_STAGE_KEY + stage;
            if (DONE.equals(key(chr, MAIN_RECORD, marker))) {
                continue;
            }
            setKey(chr, MAIN_RECORD, marker, DONE);
            EventGifts.give(chr, keys.itemId(), keys.count(),
                    "Item Burning Plus stage " + (stage + 1) + " Challenger Key");
            applyKeyExpiry(chr, run, keys.itemId(), keys.count());
        }
    }

    public static void open(Char chr) {
        if (started(chr)) {
            if (key(chr, COIN_RECORD, KEY_COIN) == null) {
                setKey(chr, COIN_RECORD, KEY_COIN, "0");
            }
            if (key(chr, COIN_RECORD, KEY_PASS) == null) {
                setKey(chr, COIN_RECORD, KEY_PASS, String.valueOf(passesPerWeek(chr)));
            }
            resetWeek(chr);
            payHuntCrests(chr, questKey(chr, HUNT_QUEST, KEY_HUNT));
        }
        syncRecord(chr, MAIN_RECORD);
        syncRecord(chr, COIN_RECORD);
        chr.write(FieldPacket.openUI(WINDOW));
    }

    /**
     * A record 102992/102993 as the window opens: its value goes out both as the record and as quest-ex, so the window
     * has it whether it reads either. Older builds kept it only as quest-ex; that value is copied into the record here.
     */
    static void syncRecord(Char chr, int record) {
        Quest quest = chr.getQuestManager().getQuestById(record);
        if (quest == null) {
            return;
        }
        String value = quest.getQRValue();
        if (value == null || value.isEmpty()) {
            value = quest.getQRExValue();
        }
        if (value == null || value.isEmpty()) {
            return;
        }
        if (!value.equals(quest.getQRValue())) {
            quest.setQrValue(value);
        }
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record, value)));
    }

    /** The client asks for every stage's gear (USER_RUN_SCRIPT 120) right after the window opens; it keeps them only for the session. */
    public static void sendGear(Char chr) {
        List<Equip> pieces = started(chr) ? issuedPieces(chr) : null;
        if (pieces != null) {
            sendMissionGear(chr, pieces, DONE.equals(key(chr, MAIN_RECORD, KEY_COOLDOWN_HAT)));
        }
    }

    /** the server's instant on the clock the event's dates are read with */
    private static Instant serverNow() {
        return Instant.ofEpochMilli(ResetClock.millis());
    }

    private static LocalDateTime clientNow() {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(ResetClock.millis()), FileTime.clientZone());
    }

    /** The gear after every stage from the first not cleared (or all, from the issue): mission<n> and its cooldown hat. */
    static void sendMissionGear(Char chr, List<Equip> pieces, boolean cooldownHat) {
        int job = chr.getJob();
        boolean heroic = heroic(chr);
        for (Step step : steps()) {
            List<Item> shown = new ArrayList<>();
            Equip hat = null;
            for (int piece = HAT; piece <= pieces.size(); piece++) {
                Equip copy = (Equip) pieces.get(piece - 1).deepCopy();
                apply(copy, job, step.step(), piece, cooldownHat, heroic);
                shown.add(copy);
                if (piece == HAT) {
                    hat = (Equip) pieces.get(piece - 1).deepCopy();
                    apply(hat, job, step.step(), piece, true, heroic);
                }
            }
            chr.write(ItemBurningPlusPacket.stage(LISTENER, MISSION_KEY + step.step(), shown));
            chr.write(ItemBurningPlusPacket.stage(LISTENER, MISSION_KEY + step.step() + COOLDOWN_KEY, List.of(hat)));
        }
    }

    static int currentStep(Char chr) {
        String value = key(chr, MAIN_RECORD, KEY_STEP);
        try {
            return value == null || value.isEmpty() ? ISSUED : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            log.warn("Item Burning Plus record of {} holds step {}", chr.getId(), value);
            return ISSUED;
        }
    }

    private static int coins(Char chr) {
        String value = key(chr, COIN_RECORD, KEY_COIN);
        try {
            return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** A stage's missions: the level, the solo boss clear (its quest completed) and the crests owned. */
    static boolean missionsDone(Char chr, Step step) {
        return chr.getLevel() >= step.level() && chr.getQuestManager().hasQuestCompleted(step.bossQuest())
                && coins(chr) >= step.crest();
    }

    /**
     * A stage's clear monster dies (its fight's difficulty only), killed alone outside practice: the stage's boss quest
     * completes, so the window ticks "Solo ..." and the stage can be claimed.
     */
    public static void onMobKilled(Mob mob) {
        if (mob == null || mob.getField() == null) {
            return;
        }
        List<Char> credited = SwordieCoinRewards.creditedInField(mob);
        if (credited.size() != 1) {
            return;
        }
        Char chr = credited.get(0);
        if (chr.isBossPractice() || !heldIn(chr) || !ChallengerMissions.isAlone(chr) || !started(chr)) {
            return;
        }
        Optional<Governing> run = governing(chr, serverNow());
        if (run.isPresent() && (!run.get().elevenStages() || !run.get().run().phase(serverNow()).progressionOpen())) {
            return;
        }

        // the crest hunt: near-level kills fill a pass, a solo boss adds the week's best boss crest
        BossCooldown boss = BossCooldown.byTemplateId(mob.getTemplateId());
        if (boss == null) {
            countCrestKill(chr, mob);
        } else {
            for (BossMission mission : BOSS_MISSIONS.get()) {
                if (mission.bossId().equals(boss.name())) {
                    completeRecordQuest(chr, mission.quest());
                    addBossCrests(chr, mission);
                }
            }
        }

        BossFirstClearModule.Boss cleared = BossFirstClearModule.clearOf(mob.getTemplateId(), mob.getField().getId());
        if (cleared == null || steps().stream().noneMatch(step -> step.clearedBy(cleared))) {
            return;
        }
        QuestManager qm = chr.getQuestManager();
        for (Step step : steps()) {
            if (step.clearedBy(cleared) && !qm.hasQuestCompleted(step.bossQuest())) {
                qm.completeQuestSilently(step.bossQuest());
            }
        }
    }

    /**
     * The boss mission quests (UI.wz normalQID/hardQID/...) are event records, not Quest.wz quests: make the record
     * the client shows and mark it completed.
     */
    private static void completeRecordQuest(Char chr, int questId) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null || qm.hasQuestCompleted(questId)) {
            return;
        }
        Quest quest = qm.getQuestById(questId);
        if (quest == null) {
            quest = new Quest(questId, QuestStatus.Started);
            qm.addCustomQuest(quest);
        }
        quest.setStatus(QuestStatus.Completed);
        quest.setCompletedTime(FileTime.currentTime());
        qm.sendRecord(quest);
    }

    /** A near-level kill fills the crest hunt's current pass and pays the reached hunt missions. */
    private static void countCrestKill(Char chr, Mob mob) {
        if (Math.abs(chr.getLevel() - mob.getLevel()) > NEAR_LEVEL) {
            return;
        }
        resetWeek(chr);
        Optional<Governing> run = governing(chr, serverNow());
        long maxKills = (long) passesPerWeek(run) * killsPerPass(run);
        int kills = questKey(chr, HUNT_QUEST, KEY_HUNT);
        if (kills >= maxKills) {
            return;
        }
        kills++;
        setKey(chr, HUNT_QUEST, KEY_HUNT, String.valueOf(kills));
        payHuntCrests(chr, kills);
    }

    /**
     * Every configured kill batch pays crests up to the week's pass limit; bought passes replace missed hunting
     * missions so hunted and bought missions together never exceed the weekly pass cap.
     */
    private static void payHuntCrests(Char chr, int kills) {
        Optional<Governing> run = governing(chr, serverNow());
        int passesWeek = passesPerWeek(run);
        int killsPass = killsPerPass(run);
        int crestPass = crestPerPass(run);
        int earned = kills / killsPass;
        int paid = intKey(chr, COIN_RECORD, KEY_HUNT_PAID);
        int bought = Math.max(0, passesWeek - intKey(chr, COIN_RECORD, KEY_PASS));
        int due = Math.min(earned, passesWeek - bought);
        if (due <= paid) {
            return;
        }
        setKey(chr, COIN_RECORD, KEY_HUNT_PAID, String.valueOf(due));
        addCrests(chr, (due - paid) * crestPass);
    }

    /** A solo boss pays its own crests once in the week, whichever order the bosses are cleared in. */
    private static void addBossCrests(Char chr, BossMission mission) {
        resetBossWeek(chr);
        String paid = "b" + mission.quest();
        if (DONE.equals(key(chr, COIN_RECORD, paid))) {
            return;
        }
        setKey(chr, COIN_RECORD, paid, DONE);
        addCrests(chr, mission.crest());
    }

    private static void addCrests(Char chr, int crests) {
        if (crests <= 0) {
            return;
        }
        int total = intKey(chr, COIN_RECORD, KEY_COIN) + crests;
        setKey(chr, COIN_RECORD, KEY_COIN, String.valueOf(total));
        chr.chatMessage(String.format("You received %d Challenge Crests (%,d total).", crests, total));
        completeCrestSteps(chr, total);
    }

    private static void completeCrestSteps(Char chr, int crests) {
        for (Step step : steps()) {
            if (step.crest() > 0 && step.crestQuest() != 0 && crests >= step.crest()
                    && !chr.getQuestManager().hasQuestCompleted(step.crestQuest())) {
                chr.getQuestManager().completeQuestSilently(step.crestQuest());
            }
        }
    }

    private static void resetBossWeek(Char chr) {
        String week = weekKey(governing(chr, serverNow()));
        if (week.equals(chr.getScriptManager().getQRValue(COIN_RECORD, KEY_BOSS_DATE))) {
            return;
        }
        setKey(chr, COIN_RECORD, KEY_BOSS_DATE, week);
        for (BossMission mission : BOSS_MISSIONS.get()) {
            setKey(chr, COIN_RECORD, "b" + mission.quest(), "0");
        }
    }

    /** The crest hunt's weekly passes and kill count reset on the configured week start (default Wednesday 00:00). */
    private static void resetWeek(Char chr) {
        Optional<Governing> run = governing(chr, serverNow());
        String week = weekKey(run);
        if (week.equals(chr.getScriptManager().getQRValue(HUNT_QUEST, KEY_RESET_DATE))) {
            return;
        }
        setKey(chr, HUNT_QUEST, KEY_RESET_DATE, week);
        setKey(chr, HUNT_QUEST, KEY_HUNT, "0");
        setKey(chr, COIN_RECORD, KEY_PASS, String.valueOf(passesPerWeek(run)));
        setKey(chr, COIN_RECORD, KEY_HUNT_PAID, "0");
        setKey(chr, COIN_RECORD, KEY_BOSS, "0");
        setKey(chr, COIN_RECORD, KEY_BOSS_DATE, week);
        for (BossMission mission : BOSS_MISSIONS.get()) {
            setKey(chr, COIN_RECORD, "b" + mission.quest(), "0");
        }
    }

    private static String weekKey(Optional<Governing> run) {
        if (run.isPresent()) {
            Optional<String> rule = run.get().view().optionalRule(BurningEventData.WEEK_START_RULE);
            if (rule.isPresent() && ItemBurningMissions.isWeekStart(rule.get())) {
                ZonedDateTime start = ItemBurningMissions.weekStartOf(rule.get(), serverNow());
                return start.toLocalDate().format(RESET_DATE);
            }
        }
        return clientNow().toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.WEDNESDAY)).format(RESET_DATE);
    }

    /** Why the window's pass button can't buy a pass, in the order they are checked; null when it can buy one. */
    public enum PassRefusal {
        NOT_STARTED("You have not started the Item Burning Plus event."),
        NO_PASSES("You have used all of this week's Item Burning Plus passes."),
        ALL_EARNED("You have already earned this week's Challenge Crests by hunting."),
        NO_POINTS("Please make sure you have enough Maple Points and try again.");

        private final String message;

        PassRefusal(String message) {
            this.message = message;
        }

        /** The Maple Administrator's line for it, as GMS v272 words it. */
        public String message() {
            return message;
        }
    }

    /** The passes this week still to buy; the weekly reset puts it back to five. */
    public static int passesLeft(Char chr) {
        resetWeek(chr);
        return intKey(chr, COIN_RECORD, KEY_PASS);
    }

    /**
     * Whether the window's pass button can buy one pass: the event started, a pass left this week, a Weekly Hunting
     * Mission hunting has not already earned, and 1,000 Maple Points to pay with.
     */
    public static PassRefusal passRefusal(Char chr) {
        return passRefusal(chr, 1);
    }

    /** Whether it can buy the given number of passes, all or nothing, for the same reasons as one pass. */
    static PassRefusal passRefusal(Char chr, int count) {
        if (!started(chr)) {
            return PassRefusal.NOT_STARTED;
        }
        resetWeek(chr);
        int passes = intKey(chr, COIN_RECORD, KEY_PASS);
        if (count < 1 || count > passes) {
            return PassRefusal.NO_PASSES;
        }
        // hunting already paid for missions a pass would buy; bought and hunted missions never pass the weekly limit
        if (passes - intKey(chr, COIN_RECORD, KEY_HUNT_PAID) < count) {
            return PassRefusal.ALL_EARNED;
        }
        long totalCost = (long) count * passPrice(chr);
        if (totalCost > 0 && availableCash(chr) < totalCost) {
            return PassRefusal.NO_POINTS;
        }
        return null;
    }

    /**
     * The window's pass button, after the player chooses how many: configured NX per pass (0 = free) for the
     * configured Challenge Crests of that many Weekly Hunting Missions this week did not earn. The passes and the
     * crests move together, so no mission is paid by both hunting and a pass.
     *
     * @return null when bought, else why not (nothing is charged then)
     */
    public static PassRefusal buyPasses(Char chr, int count) {
        PassRefusal refusal = passRefusal(chr, count);
        if (refusal != null) {
            return refusal;
        }
        long totalCost = (long) count * passPrice(chr);
        if (totalCost > 0) {
            Account account = chr.getAccount();
            if (account == null) {
                return PassRefusal.NO_POINTS;
            }
            boolean prepaidFirst = ServerFeatures.forAccount(account)
                    .on(ServerFeatures.Feature.CASH_SHOP_PREFER_PREPAID);
            int prepaid = Math.max(0, account.getNxPrepaid());
            int credit = Math.max(0, account.getNxCredit());
            int cost = (int) totalCost;
            int fromPrepaid = prepaidFirst ? Math.min(cost, prepaid) : Math.max(0, cost - credit);
            int fromCredit = cost - fromPrepaid;
            if (fromPrepaid > prepaid || fromCredit > credit) {
                return PassRefusal.NO_POINTS;
            }
            account.setNxPrepaid(prepaid - fromPrepaid);
            account.setNxCredit(credit - fromCredit);
            if (fromPrepaid > 0) {
                chr.write(WvsContext.setMaplePoints(account.getNxPrepaid()));
            }
            if (chr.getUser() != null) {
                chr.write(CCashShop.queryCashResult(chr));
            }
        }
        int passes = intKey(chr, COIN_RECORD, KEY_PASS);
        setKey(chr, COIN_RECORD, KEY_PASS, String.valueOf(passes - count));
        addCrests(chr, count * crestPerPass(chr));
        return null;
    }

    /** One pass, the number box's default. */
    public static PassRefusal buyPass(Char chr) {
        return buyPasses(chr, 1);
    }

    private static int intKey(Char chr, int record, String key) {
        String value = key(chr, record, key);
        try {
            return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static int questKey(Char chr, int questId, String key) {
        String value = chr.getScriptManager().getQRValue(questId, key);
        try {
            return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** A button of the window (2000 + 10 x stage + kind, 1200 Zero set, 3002 pass): claim clears the stage. */
    public static void onButton(Char chr, int window, int button) {
        if (window != WINDOW || !started(chr)) {
            return;
        }
        if (button == BUTTON_ZERO_WEAPON) {
            applyZeroWeaponSet(chr);
            return;
        }
        if (button == BUTTON_CREST_PASS) {
            chr.getScriptManager().startScript(ADMIN, SCRIPT, ScriptType.Npc, Map.of("action", "pass"));
            return;
        }
        if (button < BUTTON_BASE) {
            return;
        }
        int stage = (button - BUTTON_BASE) / BUTTON_STEP;
        int kind = (button - BUTTON_BASE) % BUTTON_STEP;
        if (step(stage) == null) {
            return;
        }
        if (kind == BUTTON_CLAIM && clear(chr, stage)) {
            return;
        }
        if (kind == BUTTON_CLAIM || kind == BUTTON_IN_PROGRESS) {
            chr.getScriptManager().startScript(ADMIN, SCRIPT, ScriptType.Npc, Map.of("action", "progress"));
        }
    }

    private static String zeroSetRecord(Char chr) {
        Quest q = chr.getQuestManager().getQuestById(ZERO_SET_RECORD);
        return q == null || q.getQRValue() == null || q.getQRValue().isEmpty() ? "0" : q.getQRValue();
    }

    private static void applyZeroWeaponSet(Char chr) {
        if (!JobConstants.isZero(chr.getJob()) || !participating(chr) || chr.getQuestManager() == null) {
            return;
        }
        String target = String.valueOf(ZERO_CHALLENGER_SET);
        String current = zeroSetRecord(chr);
        if (target.equals(current) || String.valueOf(ZERO_IGNITIA_SET).equals(current)) {
            return;
        }
        Quest q = chr.getQuestManager().getQuestById(ZERO_SET_RECORD);
        if (q == null) {
            q = new Quest(ZERO_SET_RECORD, QuestStatus.Started);
            chr.getQuestManager().getQuests().put(ZERO_SET_RECORD, q);
        }
        q.setStatus(QuestStatus.Started);
        q.setQrValue(target);
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(q)));
        if (chr.getEquippedInventory() != null) {
            chr.getEquippedInventory().recalcBaseStats(chr);
        }
        chr.chatMessage("The Challenger equipment set effect has been applied to Lapis and Lazuli.");
    }

    /**
     * Zero's worn Lazuli counts as a piece of the Challenger Warrior set (1015) while participating in 11-stage Item
     * Burning Plus and carrying its set record (41907 = 1015). Skips if an active 8-stage overlay is loaded.
     */
    public static void addSetPieces(Char chr, Map<Integer, Integer> setCount) {
        if (chr == null || !JobConstants.isZero(chr.getJob()) || chr.getQuestManager() == null || !participating(chr)) {
            return;
        }
        if (chr.getItemBurning() != null && chr.getItemBurning().isLoaded()
                && chr.getItemBurning().current().filter(p -> p.state() == ItemBurningProgress.State.ACTIVE)
                        .isPresent()) {
            return;
        }
        if (!String.valueOf(ZERO_CHALLENGER_SET).equals(zeroSetRecord(chr))) {
            return;
        }
        Item worn = chr.getEquippedInventory() == null ? null
                : chr.getEquippedInventory().getItemBySlot(ZERO_WEAPON_SLOT);
        if (worn instanceof Equip e && ItemConstants.isLongOrBigSword(e.getItemId()) && !e.isVestige()) {
            setCount.merge(ZERO_CHALLENGER_SET, 1, Integer::sum);
        }
    }

    /** Clears a stage whose missions are done: each Challenger piece the character holds levels up to the stage's state. */
    public static boolean clear(Char chr, int stage) {
        Step step = step(stage);
        if (step == null || currentStep(chr) != stage || !missionsDone(chr, step)) {
            return false;
        }
        Instant at = serverNow();
        Optional<Governing> run = governing(chr, at);
        if (run.isPresent() && (!run.get().elevenStages() || !run.get().run().phase(at).progressionOpen())) {
            return false;
        }
        boolean cooldownHat = DONE.equals(key(chr, MAIN_RECORD, KEY_COOLDOWN_HAT));
        boolean heroic = heroic(chr);
        boolean worn = false;
        for (int piece = HAT; piece <= WEAPON; piece++) {
            int itemId = itemOf(chr, piece);
            for (Item item : held(chr, itemId)) {
                apply((Equip) item, chr.getJob(), stage, piece, cooldownHat, heroic);
                item.updateToChar(chr);
                worn |= item.getInvType() == InvType.EQUIPPED;
            }
        }
        if (worn) {
            chr.getEquippedInventory().recalcBaseStats(chr);
        }
        setKey(chr, MAIN_RECORD, KEY_REWARD + stage, DONE);
        setKey(chr, MAIN_RECORD, KEY_STEP, String.valueOf(stage + 1));
        KeyReward keys = keyReward(run);
        if (stage < keys.keyStages() && keys.count() > 0) {
            EventGifts.give(chr, keys.itemId(), keys.count(),
                    "Item Burning Plus stage " + (stage + 1) + " Challenger Key");
            applyKeyExpiry(chr, run, keys.itemId(), keys.count());
            setKey(chr, MAIN_RECORD, KEY_STAGE_KEY + stage, DONE);
        }
        return true;
    }

    private static void applyKeyExpiry(Char chr, Optional<Governing> run, int itemId, int count) {
        if (itemId != CHALLENGER_KEY) {
            return;
        }
        FileTime keyExpiry = run.map(r -> FileTime.fromEpochMillis(r.run().config().equipmentExpiry().toEpochMilli()))
                .orElseGet(ItemBurningPlus::expiry);
        if (keyExpiry == null) {
            return;
        }
        FileTime permanent = FileTime.MAX_TIME();
        boolean updatedConsume = false;
        if (chr.getConsumeInventory() != null) {
            for (Item item : chr.getConsumeInventory().getItems()) {
                if (item.getItemId() == CHALLENGER_KEY
                        && (item.getDateExpire() == null || permanent.equals(item.getDateExpire()))) {
                    item.setDateExpire(keyExpiry);
                    item.updateToChar(chr);
                    updatedConsume = true;
                }
            }
        }
        if (!updatedConsume && !chr.canHold(CHALLENGER_KEY, count) && chr.getFirstEnterRewards() != null) {
            for (FirstEnterReward reward : chr.getFirstEnterRewards()) {
                if (reward.getItemId() == CHALLENGER_KEY && reward.getItem() == null) {
                    Item keyItem = ItemData.getItemDeepCopy(CHALLENGER_KEY);
                    if (keyItem != null) {
                        keyItem.setQuantity(reward.getQuantity());
                        keyItem.setDateExpire(keyExpiry);
                        reward.setItem(keyItem);
                        reward.setExpireTime(keyExpiry);
                    }
                }
            }
        }
    }

    /** A key of a record GMS keeps as quest-ex beside its started quest record (102992, 102993). */
    static void setKey(Char chr, int record, String key, String value) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        Quest quest = qm.getQuestById(record);
        if (quest == null) {
            quest = qm.newExRecord(record);
        }
        quest.convertQRValueToProperties();
        quest.convertQRExValueToPropertiesEx();
        Map<String, String> all = new LinkedHashMap<>();
        all.putAll(quest.getProperties());
        all.putAll(quest.getPropertiesEx());
        all.put(key, value);
        quest.replaceProperties(all);
        quest.putPropertiesEx(all);
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    static String key(Char chr, int record, String key) {
        Quest quest = chr.getQuestManager().getQuestById(record);
        return quest == null ? null : quest.getPropertyEx(key);
    }

    private static List<Item> held(Char chr, int itemId) {
        List<Item> out = new ArrayList<>();
        if (itemId == 0) {
            return out;
        }
        int safeId = ItemConstants.getClientSafeItemId(itemId);
        for (Item item : chr.getEquippedInventory().getItems()) {
            if ((item.getItemId() == itemId || item.getItemId() == safeId) && item instanceof Equip) {
                out.add(item);
            }
        }
        for (Item item : chr.getEquipInventory().getItems()) {
            if ((item.getItemId() == itemId || item.getItemId() == safeId) && item instanceof Equip) {
                out.add(item);
            }
        }
        return out;
    }

    static synchronized AccountLedger useLedger(AccountLedger next) {
        AccountLedger old = ledger;
        ledger = next;
        return old;
    }

    static synchronized RunStartStore useRunStartStore(RunStartStore next) {
        RunStartStore old = runStartStore;
        runStartStore = next;
        return old;
    }

    private record KeyReward(int itemId, int count, int keyStages) {
    }

    private static KeyReward keyReward(Optional<Governing> run) {
        if (run.isEmpty()) {
            return new KeyReward(CHALLENGER_KEY, CHALLENGER_KEYS_PER_STAGE, LAST_KEY_STAGE + 1);
        }
        BurningEventData view = run.get().view();
        int keyStages = ruleInt(view, ITEM_KEY_STAGES_RULE, LAST_KEY_STAGE + 1);
        Optional<RunRewards.RewardValue> override = view.overrides().reward(ITEM_KEY_SLOT);
        if (override.isPresent()) {
            RunRewards.RewardValue val = override.get();
            return new KeyReward(val.item(), val.count(), keyStages);
        }
        int count = ruleInt(view, ITEM_KEYS_PER_STAGE_RULE, CHALLENGER_KEYS_PER_STAGE);
        int itemId = ruleInt(view, ITEM_KEY_ITEM_RULE, CHALLENGER_KEY);
        return new KeyReward(itemId, count, keyStages);
    }

    private static EventSettings.ItemLimitScope limitScope(Optional<Governing> run) {
        return run.filter(Governing::elevenStages).map(g -> limitScope(g.view()))
                .orElse(EventSettings.ItemLimitScope.ACCOUNT_WORLD_EVER);
    }

    private static EventSettings.ItemLimitScope limitScope(BurningEventData view) {
        return view == null ? EventSettings.ItemLimitScope.ACCOUNT_WORLD_EVER : EventSettings.itemLimitScope(view);
    }

    private static boolean newCharactersOnly(BurningEventData view) {
        return view != null && view.optionalRule(EventSettings.ITEM_NEW_CHARACTERS_ONLY)
                .map(EventSetting.ON::equals).orElse(false);
    }

    private static int minLevel(BurningEventData view) {
        return ruleInt(view, ITEM_MIN_LEVEL_RULE, MIN_LEVEL);
    }

    private static int prerequisiteQuest(BurningEventData view) {
        return ruleInt(view, ITEM_PREREQ_QUEST_RULE, A_GREATER_POWER);
    }

    private static int crestPerPass(Optional<Governing> run) {
        return ruleInt(run.map(Governing::view).orElse(null), EventSettings.ITEM_CREST_PER_PASS, CREST_PER_PASS);
    }

    private static int passesPerWeek(Optional<Governing> run) {
        return ruleInt(run.map(Governing::view).orElse(null), EventSettings.ITEM_PASSES_PER_WEEK, PASSES_PER_WEEK);
    }

    private static int passesPerWeek(Char chr) {
        return passesPerWeek(governing(chr, serverNow()));
    }

    private static int killsPerPass(Optional<Governing> run) {
        return Math.max(1, ruleInt(run.map(Governing::view).orElse(null), EventSettings.ITEM_KILLS_PER_PASS,
                KILLS_PER_PASS));
    }

    private static int ruleInt(BurningEventData view, String key, int fallback) {
        if (view == null) {
            return fallback;
        }
        Optional<String> raw = view.overrides().rule(key);
        if (raw.isEmpty()) {
            try {
                raw = view.optionalRule(key);
            } catch (IllegalStateException e) {
                return fallback;
            }
        }
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.get().trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** @return the minimum level configured for Item Burning Plus in {@code chr}'s world (default 200) */
    public static int minLevel(Char chr) {
        return minLevel(governing(chr, serverNow()).map(Governing::view).orElse(null));
    }

    /** @return the prerequisite quest id configured in {@code chr}'s world (0 = none; default 1466) */
    public static int prerequisiteQuest(Char chr) {
        return prerequisiteQuest(governing(chr, serverNow()).map(Governing::view).orElse(null));
    }

    /** @return the display name of the configured prerequisite quest, or empty when 0 */
    public static String prerequisiteQuestName(Char chr) {
        int questId = prerequisiteQuest(chr);
        if (questId <= 0) {
            return "";
        }
        String name = StringData.getQuestStringById(questId);
        if (name != null && !name.isBlank()) {
            return name;
        }
        return questId == A_GREATER_POWER ? "A Greater Power" : String.valueOf(questId);
    }

    /** @return the hint text configured for the prerequisite quest, or empty when unset */
    public static String prerequisiteHint(Char chr) {
        return governing(chr, serverNow()).map(Governing::view)
                .flatMap(v -> v.optionalRule(ITEM_PREREQ_HINT_RULE))
                .orElse("");
    }

    /** @return whether the governing run uses {@code PER_RUN_LOGIN} participation limits */
    public static boolean isPerRunLogin(Char chr) {
        return limitScope(governing(chr, serverNow())) == EventSettings.ItemLimitScope.PER_RUN_LOGIN;
    }

    /** @return crests granted per pass in {@code chr}'s world (default 100) */
    public static int crestPerPass(Char chr) {
        return crestPerPass(governing(chr, serverNow()));
    }

    /** @return NX price per pass in {@code chr}'s world (0 = free; default 1,000) */
    public static int passPrice(Char chr) {
        return Math.max(0, ruleInt(governing(chr, serverNow()).map(Governing::view).orElse(null),
                EventSettings.ITEM_PASS_PRICE, MAPLE_POINTS_PER_PASS));
    }

    /** @return total spendable NX Cash (Prepaid + Credit) on {@code chr}'s account */
    public static long availableCash(Char chr) {
        Account account = chr == null ? null : chr.getAccount();
        if (account == null) {
            return 0L;
        }
        return (long) Math.max(0, account.getNxPrepaid()) + Math.max(0, account.getNxCredit());
    }
}
