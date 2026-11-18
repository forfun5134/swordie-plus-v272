package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.AccountLedger;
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

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
                String bossId) {
    }

    record Gear(int step, int[] pieces, int stars, String potential, String cooldown, String flames, int flameUp) {
        boolean has(int piece) {
            return Arrays.stream(pieces).anyMatch(p -> p == piece);
        }
    }

    private static final Supplier<List<Step>> STEPS = DataTable.cached("item-burning-plus-steps-272", t -> t.rows()
            .stream().map(r -> new Step(r.i("step"), r.i("level"), r.i("level_quest"), r.i("boss_quest"), r.i("crest"),
                    r.i("crest_quest"), r.str("boss"), r.str("boss_id").trim())).toList());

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

    public static boolean started(Char chr) {
        return ledger.has(accountId(chr), LEDGER_KIND, LEDGER_KEY, SwordieCoinRewards.EVER);
    }

    /** Lv. 200+, made in a Challenger World, A Greater Power done, and the account's first go. */
    public static boolean canStart(Char chr) {
        return chr.getLevel() >= MIN_LEVEL && ChallengerWorld.isChallenger(chr)
                && chr.getQuestManager().hasQuestCompleted(A_GREATER_POWER) && !started(chr);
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
     * @return false when the character can't start or the pieces don't fit (nothing given then)
     */
    public static boolean start(Char chr) {
        if (!canStart(chr)) {
            return false;
        }
        List<Equip> pieces = issuedPieces(chr);
        if (pieces == null) {
            return false;
        }
        List<Item> issued = new ArrayList<>();
        for (int piece : ISSUE_ORDER) {
            issued.add(pieces.get(piece - 1));
        }
        if (!claim(chr, issued)) {
            return false;
        }
        setKey(chr, MAIN_RECORD, KEY_WEAPON, String.valueOf(pieces.get(WEAPON - 1).getItemId()));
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
        if (!InventoryModule.addItems(chr, issued, true)) {
            log.error("Item Burning Plus gear of character {} did not fit after the check", chr.getId());
            return false;
        }
        QuestManager qm = chr.getQuestManager();
        qm.startRecordQuest(MAIN_RECORD, "", true);
        qm.startRecordQuest(COIN_RECORD, "", true);
        for (int quest = FIRST_MISSION_QUEST; quest <= LAST_MISSION_QUEST; quest++) {
            qm.startRecordQuest(quest, "", true);
        }
        sm.startQuestNoCheck(HUNT_QUEST);
        sm.setQRValue(HUNT_QUEST, "resetDate", clientNow().format(RESET_DATE));
        List<Tuple<Integer, Integer>> shown = issued.stream().map(i -> new Tuple<>(i.getItemId(), 1)).toList();
        ScriptManagerImpl.writeStepEffect(chr, UserPacket.effect(Effect.gainQuestItem(new ArrayList<>(shown))));
        return true;
    }

    /** The account's start is saved before anything is given: false (nothing saved) when the pieces don't fit or it can't be saved. */
    static boolean claim(Char chr, List<Item> issued) {
        if (!InventoryModule.canHold(chr, issued)) {
            return false;
        }
        if (!ledger.write(accountId(chr), LEDGER_KIND, LEDGER_KEY, SwordieCoinRewards.EVER, 1)) {
            log.error("Item Burning Plus gear of character {} not given: its start could not be saved", chr.getId());
            return false;
        }
        return true;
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

    public static void open(Char chr) {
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
     * A boss dies: a stage whose boss this was, cleared alone, has its mission recorded (its record quest completed) so
     * the window ticks "Solo ..." and the stage can be claimed. GMS answers the clear itself, not the boss window.
     */
    public static void onMobKilled(Mob mob) {
        if (mob == null || mob.getField() == null) {
            return;
        }
        BossCooldown boss = BossCooldown.byTemplateId(mob.getTemplateId());
        if (boss == null) {
            return;
        }
        List<Char> credited = SwordieCoinRewards.creditedInField(mob);
        if (credited.size() != 1) {
            return;
        }
        Char chr = credited.get(0);
        if (!started(chr) || !ChallengerWorld.isChallenger(chr) || !ChallengerMissions.isAlone(chr)) {
            return;
        }
        QuestManager qm = chr.getQuestManager();
        for (Step step : steps()) {
            if (step.bossId().equals(boss.name()) && !qm.hasQuestCompleted(step.bossQuest())) {
                qm.completeQuestSilently(step.bossQuest());
            }
        }
    }

    /** A button of the window (2000 + 10 x stage + kind): claim clears the stage, in progress tells the missions are open. */
    public static void onButton(Char chr, int window, int button) {
        if (window != WINDOW || button < BUTTON_BASE || !started(chr)) {
            return;
        }
        int stage = (button - BUTTON_BASE) / BUTTON_STEP;
        int kind = (button - BUTTON_BASE) % BUTTON_STEP;
        if (step(stage) == null) {
            return;
        }
        Step step = step(stage);
        log.info("Item Burning Plus: {} pressed button {} (stage {}, kind {}) at step {}; level {} of {}, boss quest {} {}, "
                        + "coins {}", chr.getName(), button, stage, kind, currentStep(chr), chr.getLevel(), step.level(),
                step.bossQuest(), chr.getQuestManager().hasQuestCompleted(step.bossQuest()), coins(chr));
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
        sendGear(chr); // the window's gear for the stage it moved on to
        return true;
    }

    /**
     * A key of record 102992/102993. GMS keeps these as a quest record string ("weapon=...;start=1;step=0;r0=1") and
     * updates it as quest-ex; the same string is kept in the record itself too, because a login only carries the
     * record's value (not its quest-ex), so the window would start from stage 0 again after a relog.
     */
    static void setKey(Char chr, int record, String key, String value) {
        QuestManager qm = chr.getQuestManager();
        Quest quest = qm.getQuestById(record);
        if (quest == null) {
            quest = qm.newExRecord(record);
            if (quest == null) {
                quest = qm.getOrCreateQuestById(record);
            }
        }
        quest.putPropertiesEx(Map.of(key, value));
        quest.setQrValue(quest.getQRExValue());
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    static String key(Char chr, int record, String key) {
        Quest quest = chr.getQuestManager().getQuestById(record);
        if (quest == null) {
            return null;
        }
        String value = quest.getPropertyEx(key);
        if (value != null || quest.getQRValue() == null) {
            return value;
        }
        for (String part : quest.getQRValue().split(";")) {
            String[] pair = part.split("=", 2);
            if (pair.length == 2 && pair[0].equals(key)) {
                return pair[1];
            }
        }
        return null;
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
