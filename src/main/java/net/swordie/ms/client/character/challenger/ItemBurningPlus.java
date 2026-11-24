package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.BossFirstClearModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.GiftBoxes;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.ItemBurningPlusPacket;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.FlameStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.eventlist.EventList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Item Burning Plus (Event List, Challenger World group; window UIMake 1798), as GMS v272 runs it: the Challenger
 * gear issued once per account (resources/data/item-burning-plus-gear-272.tsv), the gear each stage would give shown
 * in the window, and a stage's clear levelling the gear up (resources/data/item-burning-plus-steps-272.tsv).
 */
public final class ItemBurningPlus {

    private static final Logger log = LogManager.getLogger();
    public static final int WINDOW = 1798;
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
    private static final int WEAPON = 8;
    /** The order GMS adds the pieces in (gms-1115-v272-bowmaster 15:08:27.016: bow, hat, shoes, cape, gloves, top, pants, shoulder). */
    private static final int[] ISSUE_ORDER = {WEAPON, HAT, 4, 5, 6, 2, 3, 7};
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
    /** A record key marking that a stage's Challenger Keys were handed out (they were added after the event ran). */
    private static final String KEY_STAGE_KEY = "key";
    private static final String DONE = "1";
    private static final String MISSION_KEY = "mission";
    private static final String COOLDOWN_KEY = "_cooldownCap";
    private static final int TIER_OPTIONS = 10000;
    private static final int ATTACK_PERCENT = 51;
    private static final int MAGIC_ATTACK_PERCENT = 52;
    private static final String LEDGER_KIND = "item_burning_plus";
    private static final String LEDGER_KEY = "start";
    private static final String SCRIPT = "IBP2606_mission";
    private static final int ADMIN = 9010000;
    private static final DateTimeFormatter RESET_DATE = DateTimeFormatter.ofPattern("yy/MM/dd");
    private static final DateTimeFormatter EVENT_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private static AccountLedger ledger = AccountLedger.DATABASE;

    record Step(int step, int level, int levelQuest, int bossQuest, int crest, int crestQuest, String boss,
                String clear) {

        boolean clearedBy(BossFirstClearModule.Boss cleared) {
            return cleared != null && clear.equals(cleared.key());
        }
    }

    record Gear(int step, int[] pieces, int stars, String potential, String cooldown, String flames, int flameUp) {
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
                    r.str("cooldown"), r.str("flames"), r.i("flame_up"))).toList());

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
        if (known == null) {
            known = ledger.has(accountId(chr), LEDGER_KIND, LEDGER_KEY, SwordieCoinRewards.EVER);
            chr.setItemBurningPlusStarted(known);
        }
        return known;
    }

    /** Why Item Burning Plus won't start for a character, in the order they are checked. */
    public enum Refusal {
        PERIOD, WORLD, LEAP, ACCOUNT, LEVEL, QUEST, NO_ROOM, NOT_ISSUED
    }

    /** This character took part, not only another one of its account. */
    public static boolean participating(Char chr) {
        return started(chr) && DONE.equals(key(chr, MAIN_RECORD, KEY_START));
    }

    /**
     * GMS v272's requirements: the event period, a Challenger World character not designated for the Quanah World
     * Leap, the account's first go, Lv. 200+ and A Greater Power done; null when the character can start.
     */
    public static Refusal refusal(Char chr) {
        if (!inPeriod(clientNow())) {
            return Refusal.PERIOD;
        }
        if (!ChallengerWorld.isChallenger(chr)) {
            return Refusal.WORLD;
        }
        if (ChallengerGear.isLeapCharacter(chr)) {
            return Refusal.LEAP;
        }
        if (ledger.has(accountId(chr), LEDGER_KIND, LEDGER_KEY, SwordieCoinRewards.EVER)) {
            chr.setItemBurningPlusStarted(true);
            return Refusal.ACCOUNT;
        }
        if (chr.getLevel() < MIN_LEVEL) {
            return Refusal.LEVEL;
        }
        if (!chr.getQuestManager().hasQuestCompleted(A_GREATER_POWER)) {
            return Refusal.QUEST;
        }
        return null;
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
                    if (stat != null) {
                        out.add(stat.option(Integer.parseInt(parts[1])));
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
        for (String token : spec.split(",")) {
            String[] parts = token.trim().split(":");
            FlameStat stat = switch (parts[0]) {
                case "main" -> single(main);
                case "pair" -> pair(main);
                case "att" -> magic(job) ? FlameStat.MagicAttack : FlameStat.Attack;
                case "allstat" -> FlameStat.AllStats;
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

    /** Sets a piece to its state at a step (ISSUED: as given): stars, potential lines and bonus stats. */
    static void apply(Equip equip, int job, int step, int piece, boolean cooldownHat) {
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

    /**
     * Issues the gear as GMS does: record 102992 weapon, the window's gear of every stage, record 68980, 102992 start
     * and step, the pieces, the mission records and the weekly hunting mission, then the gain effect.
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
        List<Item> issued = new ArrayList<>();
        for (int piece : ISSUE_ORDER) {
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
        sendMissionGear(chr, pieces, false);
        chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
        if (!InventoryModule.addItems(chr, issued, true)) {
            log.error("Item Burning Plus gear of character {} did not fit after the check", chr.getId());
            releaseStart(chr);
            return Refusal.NOT_ISSUED;
        }
        setKey(chr, MAIN_RECORD, KEY_WEAPON, String.valueOf(pieces.get(WEAPON - 1).getItemId()));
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
        QuestManager qm = chr.getQuestManager();
        qm.startRecordQuest(MAIN_RECORD, "", true);
        qm.startRecordQuest(COIN_RECORD, "", true);
        for (int quest = FIRST_MISSION_QUEST; quest <= LAST_MISSION_QUEST; quest++) {
            qm.startRecordQuest(quest, "", true);
        }
        sm.startQuestNoCheck(HUNT_QUEST);
        setKey(chr, HUNT_QUEST, KEY_RESET_DATE, weekKey());
        setKey(chr, HUNT_QUEST, KEY_HUNT, "0");
        setKey(chr, COIN_RECORD, KEY_COIN, "0");
        setKey(chr, COIN_RECORD, KEY_PASS, String.valueOf(PASSES_PER_WEEK));
        setKey(chr, COIN_RECORD, KEY_HUNT_PAID, "0");
        setKey(chr, COIN_RECORD, KEY_BOSS, "0");
        setKey(chr, COIN_RECORD, KEY_BOSS_DATE, weekKey());
        List<Tuple<Integer, Integer>> shown = issued.stream().map(i -> new Tuple<>(i.getItemId(), 1)).toList();
        ScriptManagerImpl.writeStepEffect(chr, UserPacket.effect(Effect.gainQuestItem(new ArrayList<>(shown))));
        return null;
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

    /** The eight pieces as issued, in challenger-gear.tsv row order; null when one is missing from the item data. */
    static List<Equip> issuedPieces(Char chr) {
        List<Equip> pieces = new ArrayList<>();
        FileTime until = expiry();
        for (int piece = HAT; piece <= WEAPON; piece++) {
            int itemId = itemOf(chr, piece);
            Item item = itemId == 0 ? null : ItemData.getItemDeepCopy(itemId);
            if (!(item instanceof Equip equip)) {
                log.error("Item Burning Plus piece {} ({}) of {} is not in the item data", piece, itemId, chr.getId());
                return null;
            }
            apply(equip, chr.getJob(), ISSUED, piece, false);
            if (until != null) {
                equip.setDateExpire(until);
            }
            pieces.add(equip);
        }
        return pieces;
    }

    /** The client needs the event record to open window 1798; a character that has not started gets start=0. */
    public static void sync(Char chr) {
        if (chr.getQuestManager() == null || !ChallengerWorld.isChallenger(chr)) {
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
     * Stages 1-4 (Lv. 225/250/255/260) pay 2 Challenger Keys. A character that cleared them before that reward was
     * implemented gets them here, once per stage (record key key&lt;stage&gt;).
     */
    static void grantMissedStageKeys(Char chr) {
        if (!started(chr) || chr.getQuestManager() == null) {
            return;
        }
        for (int stage = 0; stage <= 3; stage++) {
            if (!DONE.equals(key(chr, MAIN_RECORD, KEY_REWARD + stage))) {
                continue;
            }
            String marker = KEY_STAGE_KEY + stage;
            if (DONE.equals(key(chr, MAIN_RECORD, marker))) {
                continue;
            }
            setKey(chr, MAIN_RECORD, marker, DONE);
            net.swordie.ms.client.character.EventGifts.give(chr, CHALLENGER_KEY, 2,
                    "Item Burning Plus stage " + (stage + 1) + " Challenger Key");
        }
    }

    public static void open(Char chr) {        if (started(chr)) {
            if (key(chr, COIN_RECORD, KEY_COIN) == null) {
                setKey(chr, COIN_RECORD, KEY_COIN, "0");
            }
            if (key(chr, COIN_RECORD, KEY_PASS) == null) {
                setKey(chr, COIN_RECORD, KEY_PASS, String.valueOf(PASSES_PER_WEEK));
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

    private static LocalDateTime clientNow() {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(ResetClock.millis()), FileTime.clientZone());
    }

    /** The gear after every stage from the first not cleared (or all, from the issue): mission<n> and its cooldown hat. */
    static void sendMissionGear(Char chr, List<Equip> pieces, boolean cooldownHat) {
        int job = chr.getJob();
        for (Step step : steps()) {
            List<Item> shown = new ArrayList<>();
            Equip hat = null;
            for (int piece = HAT; piece <= WEAPON; piece++) {
                Equip copy = (Equip) pieces.get(piece - 1).deepCopy();
                apply(copy, job, step.step(), piece, cooldownHat);
                shown.add(copy);
                if (piece == HAT) {
                    hat = (Equip) pieces.get(piece - 1).deepCopy();
                    apply(hat, job, step.step(), piece, true);
                }
            }
            chr.write(ItemBurningPlusPacket.missionGear(MISSION_KEY + step.step(), shown));
            chr.write(ItemBurningPlusPacket.missionGear(MISSION_KEY + step.step() + COOLDOWN_KEY, List.of(hat)));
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
        if (chr.isBossPractice() || !ChallengerWorld.isChallenger(chr) || !ChallengerMissions.isAlone(chr)
                || !started(chr)) {
            return;
        }

        // the crest hunt: near-level kills fill a pass, a solo boss adds the week's best boss crest
        BossCooldown boss = BossCooldown.byTemplateId(mob.getTemplateId());
        if (boss == null) {
            countCrestKill(chr, mob);
        } else {
            QuestManager qm = chr.getQuestManager();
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

    /** A near-level kill fills the crest hunt's current pass (2,000 kills) and pays the reached hunt missions. */
    private static void countCrestKill(Char chr, Mob mob) {
        if (Math.abs(chr.getLevel() - mob.getLevel()) > NEAR_LEVEL) {
            return;
        }
        resetWeek(chr);
        int kills = questKey(chr, HUNT_QUEST, KEY_HUNT);
        if (kills >= KILLS_PER_WEEK) {
            return;
        }
        kills++;
        setKey(chr, HUNT_QUEST, KEY_HUNT, String.valueOf(kills));
        payHuntCrests(chr, kills);
    }

    /**
     * Every 2,000 near-level kills pays 100 crests, up to the week's five; the passes buy the missions hunting did not
     * reach, so hunted and bought missions together never pass five. The passes only cover missions the player missed.
     */
    private static void payHuntCrests(Char chr, int kills) {
        int earned = kills / KILLS_PER_PASS;
        int paid = intKey(chr, COIN_RECORD, KEY_HUNT_PAID);
        int bought = PASSES_PER_WEEK - intKey(chr, COIN_RECORD, KEY_PASS);
        int due = Math.min(earned, PASSES_PER_WEEK - bought);
        if (due <= paid) {
            return;
        }
        setKey(chr, COIN_RECORD, KEY_HUNT_PAID, String.valueOf(due));
        addCrests(chr, (due - paid) * CREST_PER_PASS);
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
        String week = weekKey();
        if (week.equals(chr.getScriptManager().getQRValue(COIN_RECORD, KEY_BOSS_DATE))) {
            return;
        }
        setKey(chr, COIN_RECORD, KEY_BOSS_DATE, week);
        for (BossMission mission : BOSS_MISSIONS.get()) {
            setKey(chr, COIN_RECORD, "b" + mission.quest(), "0");
        }
    }

    /** The crest hunt's five passes and its kill count reset on Wednesday 00:00 UTC. */
    private static void resetWeek(Char chr) {
        String week = weekKey();
        if (week.equals(chr.getScriptManager().getQRValue(HUNT_QUEST, KEY_RESET_DATE))) {
            return;
        }
        setKey(chr, HUNT_QUEST, KEY_RESET_DATE, week);
        setKey(chr, HUNT_QUEST, KEY_HUNT, "0");
        setKey(chr, COIN_RECORD, KEY_PASS, String.valueOf(PASSES_PER_WEEK));
        setKey(chr, COIN_RECORD, KEY_HUNT_PAID, "0");
        setKey(chr, COIN_RECORD, KEY_BOSS, "0");
        setKey(chr, COIN_RECORD, KEY_BOSS_DATE, week);
        for (BossMission mission : BOSS_MISSIONS.get()) {
            setKey(chr, COIN_RECORD, "b" + mission.quest(), "0");
        }
    }

    private static String weekKey() {
        return clientNow().toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.WEDNESDAY)).format(RESET_DATE);
    }

    /** Why the window's pass button can't buy a pass, in the order they are checked; null when it can buy one. */
    public enum PassRefusal {
        NOT_STARTED, NO_PASSES, ALL_EARNED, NO_POINTS
    }

    /** The passes this week still to buy; the weekly reset puts it back to five. */
    public static int passesLeft(Char chr) {
        resetWeek(chr);
        return intKey(chr, COIN_RECORD, KEY_PASS);
    }

    /**
     * Whether the window's pass button can buy a pass: the event started, a pass left this week, a Weekly Hunting
     * Mission hunting has not already earned, and 1,000 Maple Points to pay with.
     */
    public static PassRefusal passRefusal(Char chr) {
        if (!started(chr)) {
            return PassRefusal.NOT_STARTED;
        }
        resetWeek(chr);
        int passes = intKey(chr, COIN_RECORD, KEY_PASS);
        if (passes <= 0) {
            return PassRefusal.NO_PASSES;
        }
        if (intKey(chr, COIN_RECORD, KEY_HUNT_PAID) >= passes) {
            return PassRefusal.ALL_EARNED;
        }
        if (chr.getNX() < MAPLE_POINTS_PER_PASS) {
            return PassRefusal.NO_POINTS;
        }
        return null;
    }

    /**
     * The window's pass button, after the player confirms: 1,000 Maple Points for the 100 Challenge Crests of a Weekly
     * Hunting Mission this week did not earn (v272: "a missed Weekly Hunting Mission"). The pass and the crests move
     * together, so no mission is paid by both hunting and a pass.
     *
     * @return null when bought, else why not (nothing is charged then)
     */
    public static PassRefusal buyPass(Char chr) {
        PassRefusal refusal = passRefusal(chr);
        if (refusal != null) {
            return refusal;
        }
        int passes = intKey(chr, COIN_RECORD, KEY_PASS);
        chr.deductNX(MAPLE_POINTS_PER_PASS);
        setKey(chr, COIN_RECORD, KEY_PASS, String.valueOf(passes - 1));
        addCrests(chr, CREST_PER_PASS);
        return null;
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

    /** A button of the window (2000 + 10 x stage + kind): claim clears the stage, in progress tells the missions are open. */
    public static void onButton(Char chr, int window, int button) {
        if (window != WINDOW || !started(chr)) {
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

    /** Clears a stage whose missions are done: each Challenger piece the character holds levels up to the stage's state. */
    public static boolean clear(Char chr, int stage) {
        Step step = step(stage);
        if (step == null || currentStep(chr) != stage || !missionsDone(chr, step)) {
            return false;
        }
        boolean cooldownHat = DONE.equals(key(chr, MAIN_RECORD, KEY_COOLDOWN_HAT));
        boolean worn = false;
        for (int piece = HAT; piece <= WEAPON; piece++) {
            int itemId = itemOf(chr, piece);
            for (Item item : held(chr, itemId)) {
                apply((Equip) item, chr.getJob(), stage, piece, cooldownHat);
                item.updateToChar(chr);
                worn |= item.getInvType() == InvType.EQUIPPED;
            }
        }
        if (worn) {
            chr.getEquippedInventory().recalcBaseStats(chr);
        }
        setKey(chr, MAIN_RECORD, KEY_REWARD + stage, DONE);
        setKey(chr, MAIN_RECORD, KEY_STEP, String.valueOf(stage + 1));
        // stages 1-4 (Lv. 225, 250, 255, 260) each pay 2 Challenger Keys (v272 event page)
        if (stage <= 3) {
            net.swordie.ms.client.character.EventGifts.give(chr, CHALLENGER_KEY, 2,
                    "Item Burning Plus stage " + (stage + 1) + " Challenger Key");
            setKey(chr, MAIN_RECORD, KEY_STAGE_KEY + stage, DONE);
        }
        return true;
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
        Map<String, String> all = new java.util.LinkedHashMap<>();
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
        for (Item item : chr.getEquippedInventory().getItems()) {
            if (item.getItemId() == itemId && item instanceof Equip) {
                out.add(item);
            }
        }
        for (Item item : chr.getEquipInventory().getItems()) {
            if (item.getItemId() == itemId && item instanceof Equip) {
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
}
