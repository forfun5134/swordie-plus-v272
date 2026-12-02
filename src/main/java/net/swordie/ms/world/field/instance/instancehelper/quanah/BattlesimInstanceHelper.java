package net.swordie.ms.world.field.instance.instancehelper.quanah;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.challenger.DimensionalMissions;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.client.character.skills.HologramSkills;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.connection.packet.BattlesimPacket;
import net.swordie.ms.connection.packet.NpcNoticePacket;
import net.swordie.ms.connection.packet.ReactorPool;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.Reactor;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.life.drop.DropInfo;
import net.swordie.ms.life.mob.Mob;
import java.util.concurrent.ScheduledFuture;
import net.swordie.ms.util.Rect;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.ClockPacket;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Quanah's Battlesim, as GMS v272 plays it: I-BA's window (UI 140121) and its start button, the
 * lobby (693126500) with the run's 30-minute clock, then one floor after another through the pt_QD_Next portals:
 * pt_Normal to a battle floor (defeat every monster, or survive 30 seconds), pt_Special to the Simulation Console's
 * room, every fifth floor a boss floor. A cleared floor pauses the clock, gives Bytes and Inspector EXP and opens the
 * portals. The run's records are 69480 (weekly), 69482 (the floor), 69319 (the run), 69321 (the console) and 506521 /
 * 69190 (the best floor). What the run picks up waits in its training-ground inventory (BOSS_REWARD_STORAGE) until a
 * boss floor's exit takes it out; a death or leaving loses it.
 */
public class BattlesimInstanceHelper extends InstanceHelper {

    public static final int HOLOGRAM_ROOM = 693100012;
    public static final int LOBBY = 693126500;
    public static final int FIRST_MAP = 693109000;
    public static final int LAST_MAP = 693126500;
    public static final int BATTLESIM_UI = 140121;
    public static final int START_BUTTON = 5200;
    public static final int CONSOLE_UI = 140125;
    public static final int I_BA = 9201877;
    public static final int EXIT_ROOM = 693124000;
    public static final int PROGRAM_UI = 140124;
    public static final int PROGRAM_CONSOLE = 9201892;
    public static final int ENCOUNTER_CONSOLE = 9201896;
    /** the console windows' first choice; the next ones follow it */
    public static final int FIRST_CHOICE_BUTTON = 2000;
    /** the temporary skill bar whose loadout In 710 saves (the lobby's bar packet names 69481 as its record) */
    public static final int LOADOUT_BAR = 139;
    static final int LOADOUT_RECORD = 69481;
    private static final Pattern LOADOUT_SLOT = Pattern.compile("[0-9]{1,2}_[0-9]{1,2}");

    static final int WEEKLY_RECORD = 69480;
    static final int FLOOR_RECORD = 69482;
    static final int RUN_RECORD = 69319;
    static final int CONSOLE_RECORD = 69321;
    static final int PROGRAM_RECORD = 69320;
    static final int PROGRAM_LEVEL_RECORD = 69483;
    static final int BEST_FLOOR_RECORD = 506521;
    static final int FLOOR_INFO_RECORD = 69190;

    static final int RUN_SECONDS = 1800;
    static final int SURVIVE_MS = 30_000;
    static final int CLEAR_PAUSE = 60;
    static final int MAX_WEEKLY_POWER = 150;
    static final int BYTES_PER_DROP = 3;
    static final int BYTES_PER_CLEAR = 20;
    static final int BASE_CLEAR_EXP = 17_500;
    static final int CLEAR_EXP_STEP_PERCENT = 5;
    static final int CLEAR_EXP_ROUNDING = 100;
    static final int BOSS_FLOOR_EVERY = 5;
    static final int MIN_FLOOR_MOBS = 13;
    static final int MAX_FLOOR_MOBS = 16;
    static final int POTION_SKILL = 80013271;
    static final int POTIONS = 5;
    static final int NOTICE_MS = 5000;
    static final int SHORT_NOTICE_MS = 3000;
    static final int OFFERED_PROGRAMS = 3;
    static final int BROKEN_HEART = BattlesimProgramEffects.BROKEN_HEART;
    /** the floors' sector (69482 sector, 1 on GMS) */
    static final int SECTOR = 1;
    /** Skill.wz 80013244 time and 80013256 w: Quality Assurance's and Memory Leak's period */
    static final int PROGRAM_TICK_SECONDS = 10;
    static final String TIME_UP = "Time is up. The Battlesim run has ended.";
    static final Set<Integer> CHARGE_SKILLS = Set.of(BattlesimProgramEffects.DEBUGGY, BattlesimProgramEffects.DUMMY_MAPAE,
            80013293, 80013294);
    static final int GARBAGE_COLLECTION = 80013293;
    static final int DESYNCED_TIMER = 80013294;
    static final int ENTRY_GUARD = 80013327;
    static final int ENTRY_GUARD_MS = 2000;
    /** GMS 272.3: a Debuggy revival is followed by 2 s of invincibility. */
    static final int DEBUGGY_GUARD_MS = 2000;
    /** 6th job skill ids start here (HEXA skills 5000xxxxx); Desynced Timer resets the ones below */
    static final int SIXTH_JOB_SKILLS_FROM = 500_000_000;
    static final int FIRST_PROGRAM_LEVEL = 1;
    /** how GMS writes the down arrow before a lost share of HP in I-BA's notice */
    static final String HP_DOWN = "\u0081\u00C2\u00C8\u00D2";
    /** the lobby's portal opens half a second after the entry */
    static final int LOBBY_READY_MS = 500;
    /** the console's room counts as cleared a second after the entry */
    static final int CONSOLE_READY_MS = 1000;
    static final int FULL_PERCENT = 100;
    static final int BYTE_ITEM = 2833579;
    static final String EXTRACTED_REWARD = "Battlesim reward";
    static final String EXTRACT_FAILED = "Some items could not be moved to your gift box. "
            + "They are still in the training-ground inventory.";
    static final String CLEAR_SOUND = "Sound/SoundEff.img/HighMountainEff/clearEff";
    static final int CLEAR_SOUND_VOLUME = 100;

    /** 69482 fieldType */
    static final int TYPE_BATTLE = 1;
    static final int TYPE_BOSS = 2;
    static final int TYPE_LOBBY = 4;
    static final int TYPE_CONSOLE = 5;
    /** 69482 cond */
    static final int COND_NONE = 0;
    static final int COND_DEFEAT_ALL = 1;
    static final int COND_SURVIVE = 2;
    static final int COND_CONSOLE = 4;

    /** REACTOR_CHANGE_STATE of the portal reactors (8659197) when a floor is cleared */
    static final byte PORTAL_OPEN = 1;
    static final byte PORTAL_TO_BOSS = 2;
    static final byte SPECIAL_OPEN = 5;
    static final String NORMAL_PORTAL = "pt_Normal";
    static final String SPECIAL_PORTAL = "pt_Special";

    /** The keys of the run's records in the order GMS first writes them, one message per key. */
    static final String[] WEEKLY_KEYS = {"weekly", "wp", "a1", "a2", "a3", "a4", "a5", "a6", "record", "best", "count"};
    static final String[] FLOOR_KEYS = {"pot", "mainEffect", "effectCount", "subEffect", "cond", "sector", "fieldType",
            "restCount", "cc", "floor", "stage"};
    static final String[] RUN_KEYS = {"rp", "ds", "ef", "mc", "hl", "hr", "r1", "r2", "r3", "g1", "g2", "g3", "rr", "dc",
            "rv", "rc", "lb", "dx", "lt", "rs", "rn", "nr", "rt", "rf", "tg", "p1", "p2", "p3", "p4", "p5", "ps", "tr", "t"};
    static final String[] CONSOLE_KEYS = {"dl", "fo", "enc", "npc", "s1", "s2", "s3", "pk", "b1", "b2", "b3"};
    private static final DateTimeFormatter REROLL_TIME = DateTimeFormatter.ofPattern("yy/MM/dd/HH/mm");

    enum Kind {BATTLE, BOSS, CONSOLE}

    record MapRow(int map, Kind kind, List<Integer> pool) {
    }

    record DropRow(int item, int chance, boolean sixthJob) {
    }

    private static final Supplier<List<DropRow>> DROPS = DataTable.cached("battlesim-drops", t -> {
        List<DropRow> rows = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            rows.add(new DropRow(r.i("item"), r.i("chance"), r.b("sixth")));
        }
        return List.copyOf(rows);
    });

    private static final Supplier<List<BattlesimPacket.BarSkill>> BAR = DataTable.cached("battlesim-bar", t -> {
        List<BattlesimPacket.BarSkill> rows = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            rows.add(new BattlesimPacket.BarSkill(r.i("skill"), r.i("state"), r.i("count"), r.i("cooltime"),
                    r.i("last") != 0));
        }
        return List.copyOf(rows);
    });

    private static final Supplier<List<MapRow>> MAPS = DataTable.cached("battlesim-maps", t -> {
        List<MapRow> rows = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            List<Integer> pool = new ArrayList<>();
            for (String s : r.str("pool").split(",")) {
                if (!s.isBlank()) {
                    pool.add(Integer.parseInt(s.trim()));
                }
            }
            rows.add(new MapRow(r.i("map"), Kind.valueOf(r.str("kind").trim().toUpperCase()), List.copyOf(pool)));
        }
        return List.copyOf(rows);
    });

    private int floor;
    private int clears;
    private int bytes;
    private int gained;
    private final List<BattlesimPrograms.Program> offer = new ArrayList<>();
    private boolean programTaken;
    private final Map<Integer, Integer> programLevels = new LinkedHashMap<>();
    private final BattlesimBar bar = new BattlesimBar();
    private final BattlesimFloorEffects effects = new BattlesimFloorEffects();
    private int battleFloors;
    private BattlesimPrograms.Encounter encounter;
    private int potionsLeft;
    private final Map<Integer, Integer> charges = new HashMap<>();
    private final List<ProgramStat> programStats = new ArrayList<>();
    private int qualityStacks;
    private int hardResetDeleted;
    private int disorder;
    private long backupReadyAt;
    private BattlesimProgramEffects.Injection injection = BattlesimProgramEffects.Injection.NONE;
    private ScheduledFuture<?> programTimer;
    private boolean encounterDone;
    private int cond;
    private boolean cleared;
    private Field current;
    private final Set<Mob> alive = new HashSet<>();
    private long clockEnd;
    private int pausedLeft = -1;
    private final List<Item> storage = new ArrayList<>();
    private boolean extracting;

    public static boolean isField(int fieldId) {
        return fieldId >= FIRST_MAP && fieldId <= LAST_MAP + 99;
    }

    @Override
    public boolean usesField(int fieldId) {
        return isField(fieldId);
    }

    @Override
    public boolean canSpawnMapMobs(Field field) {
        MapRow row = row(field.getId());
        return row != null && row.kind() == Kind.BOSS;
    }

    @Override
    public boolean canRespawnMobs(Field field) {
        return false;
    }

    static MapRow row(int fieldId) {
        for (MapRow r : MAPS.get()) {
            if (r.map() == fieldId) {
                return r;
            }
        }
        return null;
    }

    static List<MapRow> rows(Kind kind) {
        List<MapRow> list = new ArrayList<>();
        for (MapRow r : MAPS.get()) {
            if (r.kind() == kind) {
                list.add(r);
            }
        }
        return list;
    }

    // ------------------------------------------------------------------------------------------------ the window

    /** I-BA in the Hologram Projection Room: the weekly record, then the Battlesim window. */
    public static void openWindow(Char chr) {
        QuestManager qm = chr.getQuestManager();
        Quest weekly = qm.getOrCreateExRecord(WEEKLY_RECORD);
        weekly.convertQRValueToProperties();
        if (!weekly.hasProperty("weekly")) {
            for (String key : WEEKLY_KEYS) {
                weekly.setProperty(key, key.equals("weekly") ? "1" : key.equals("wp") ? String.valueOf(MAX_WEEKLY_POWER) : "0");
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(weekly)));
            }
        }
        if (qm.getQuestById(RUN_RECORD) != null) {
            chr.write(WvsContext.emptyBossRewardStorage());
        }
        chr.write(FieldPacket.openUI(BATTLESIM_UI));
    }

    /** The window's start button: the run starts in a lobby of its own. */
    public static boolean onButton(Char chr, int ui, int button) {
        if ((ui == PROGRAM_UI || ui == CONSOLE_UI) && isField(chr.getFieldID())) {
            if (InstanceHelperFactory.getHelperByInstance(chr.getInstance()) instanceof BattlesimInstanceHelper sim) {
                sim.onConsoleButton(chr, ui, button - FIRST_CHOICE_BUTTON);
            }
            return true;
        }
        if (ui != BATTLESIM_UI || button != START_BUTTON || chr.getFieldID() != HOLOGRAM_ROOM) {
            return false;
        }
        if (weeklyPower(chr) <= 0) {
            chr.chatMessage("You have no simulation power left this week.");
            return true;
        }
        chr.write(FieldPacket.closeUI(BATTLESIM_UI));
        writeWhole(chr, PROGRAM_RECORD, "");
        writeWhole(chr, PROGRAM_LEVEL_RECORD, "");
        chr.getScriptManager().warpInstanceIn(LOBBY, 0, false);
        return true;
    }

    static int weeklyPower(Char chr) {
        Quest weekly = chr.getQuestManager().getQuestById(WEEKLY_RECORD);
        String wp = weekly == null ? null : weekly.getProperty("wp");
        return wp == null || wp.isEmpty() ? MAX_WEEKLY_POWER : Integer.parseInt(wp);
    }

    // ------------------------------------------------------------------------------------------------- the floors

    @Override
    public void onWarp(Char chr, Field oldField, Field newField) {
        if (newField == null || newField.getInstance() != getInstance() || !isField(newField.getId())) {
            return;
        }
        current = newField;
        if (newField.getId() != EXIT_ROOM) {
            guard(chr, ENTRY_GUARD_MS);
        }
        if (newField.getId() == LOBBY) {
            enterLobby(chr);
        } else if (newField.getId() == EXIT_ROOM) {
            enterExitRoom(chr);
        } else {
            enterFloor(chr, newField);
        }
    }

    /** The run's clock, the potions, and the floor, run and console records from zero. */
    private synchronized void enterLobby(Char chr) {
        floor = 0;
        clears = 0;
        bytes = 0;
        gained = 0;
        offer.clear();
        programTaken = false;
        programLevels.clear();
        bar.clear();
        effects.reset(chr);
        battleFloors = 0;
        encounter = null;
        cond = COND_NONE;
        storage.clear();
        extracting = false;
        clockEnd = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(RUN_SECONDS);
        pausedLeft = -1;
        chr.write(FieldPacket.clock(ClockPacket.secondsClock(RUN_SECONDS)));
        scheduleTimeOut(chr);
        potionsLeft = POTIONS;
        removeProgramStats(chr);
        qualityStacks = 0;
        hardResetDeleted = 0;
        disorder = 0;
        backupReadyAt = 0;
        injection = BattlesimProgramEffects.Injection.NONE;
        if (programTimer != null) {
            programTimer.cancel(false);
        }
        programTimer = EventManager.addFixedRateEvent(() -> programTick(chr), PROGRAM_TICK_SECONDS,
                PROGRAM_TICK_SECONDS, TimeUnit.SECONDS);
        charges.clear();
        for (BattlesimPacket.BarSkill s : barSkills()) {
            if (s.state() == BattlesimPacket.SHOWN && s.skill() != POTION_SKILL) {
                charges.put(s.skill(), s.count());
            }
        }
        writeWhole(chr, FLOOR_RECORD, "cc=0");
        writeFloor(chr, 0, COND_NONE, TYPE_LOBBY, false);
        chr.write(BattlesimPacket.skillBar(LOADOUT_BAR, LOADOUT_RECORD, barSkills()));
        buildKeyByKey(chr, RUN_RECORD, RUN_KEYS);
        buildKeyByKey(chr, CONSOLE_RECORD, CONSOLE_KEYS);
        chr.write(BattlesimPacket.fieldSkillCount(POTION_SKILL, POTIONS));
        addTimer(EventManager.addEvent(() -> {
            cleared = true;
            writeFloor(chr, 0, COND_NONE, TYPE_LOBBY, true);
        }, LOBBY_READY_MS));
    }

    /** The portals of a cleared floor (pt_QD_Next): pt_Normal to the next battle floor, pt_Special to the console's. */
    public synchronized void onPortal(Char chr, int portalId) {
        Field field = chr.getField();
        if (!cleared || field == null || field != current) {
            return;
        }
        FieldInfo info = field.getInfo();
        Portal portal = info == null ? null : info.getPortalByID(portalId);
        boolean special = portal != null && SPECIAL_PORTAL.equals(portal.getName());
        if (special && floorType() == TYPE_BOSS) {
            extracting = true;
            chr.warp(chr.getOrCreateFieldByCurrentInstanceType(EXIT_ROOM));
            return;
        }
        int next = floor + 1;
        MapRow to = special && floor > 0 ? pick(Kind.CONSOLE) : pick(next % BOSS_FLOOR_EVERY == 0 ? Kind.BOSS : Kind.BATTLE);
        if (to == null) {
            return;
        }
        effects.leave(chr, bar, LOADOUT_BAR);
        writeFloor(chr, floor, cond, floorType(), false);
        setRun(chr, "ef", 0);
        if (encounter != null) {
            setConsole(chr, "enc", 0);
            setConsole(chr, "s1", 0);
            setConsole(chr, "s2", 0);
            encounter = null;
        }
        offer.clear();
        programTaken = false;
        if (pausedLeft >= 0) {
            chr.write(FieldPacket.clock(ClockPacket.pauseTimer(false, pausedLeft, 0)));
            clockEnd = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(pausedLeft);
            pausedLeft = -1;
            scheduleTimeOut(chr);
        }
        chr.warp(chr.getOrCreateFieldByCurrentInstanceType(to.map()));
    }

    private int floorType() {
        if (floor == 0) {
            return TYPE_LOBBY;
        }
        MapRow r = current == null ? null : row(current.getId());
        return r == null ? TYPE_BATTLE : r.kind() == Kind.BOSS ? TYPE_BOSS : r.kind() == Kind.CONSOLE ? TYPE_CONSOLE : TYPE_BATTLE;
    }

    static MapRow pick(Kind kind) {
        List<MapRow> pool = rows(kind);
        return pool.isEmpty() ? null : pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
    }

    /** A floor entered: survive, defeat all, the boss or the console's room. */
    private synchronized void enterFloor(Char chr, Field field) {
        MapRow r = row(field.getId());
        if (r == null) {
            return;
        }
        floor++;
        cleared = false;
        alive.clear();
        chr.write(FieldPacket.clock(ClockPacket.secondsClock(secondsLeft())));
        programsOnFloor(chr);
        if (r.kind() == Kind.BATTLE) {
            effects.roll(battleFloors++ == 0);
        } else {
            effects.clearFloor();
        }
        if (r.kind() == Kind.CONSOLE) {
            cond = COND_CONSOLE;
            writeFloor(chr, floor, cond, TYPE_CONSOLE, false);
            startEncounter(chr);
            addTimer(EventManager.addEvent(() -> consoleReady(chr, field), CONSOLE_READY_MS));
            return;
        }
        cond = r.kind() == Kind.BOSS ? COND_DEFEAT_ALL
                : ThreadLocalRandom.current().nextBoolean() ? COND_DEFEAT_ALL : COND_SURVIVE;
        int type = r.kind() == Kind.BOSS ? TYPE_BOSS : TYPE_BATTLE;
        if (cond == COND_SURVIVE) {
            chr.write(BattlesimPacket.objectiveTimer(true, SURVIVE_MS));
        }
        writeFloor(chr, floor, cond, type, false);
        effects.apply(chr, bar, LOADOUT_BAR);
        setRun(chr, "ef", 1);
        if (floor == 1) {
            setRun(chr, "hl", 2);
            setRun(chr, "rs", 1);
            setRun(chr, "lt", 1);
        }
        setRun(chr, "rn", floor);
        spendPower(chr);
        if (r.kind() == Kind.BATTLE) {
            spawnFloor(field, r);
        } else {
            alive.addAll(field.getMobs());
        }
        if (cond == COND_SURVIVE) {
            addTimer(EventManager.addEvent(() -> clear(chr, field), SURVIVE_MS));
        }
    }

    private void spawnFloor(Field field, MapRow r) {
        List<Position> spots = new ArrayList<>();
        for (Life gen : field.getMobGens()) {
            spots.add(gen.getPosition().deepCopy());
        }
        Collections.shuffle(spots);
        int count = Math.min(spots.size(), ThreadLocalRandom.current().nextInt(MIN_FLOOR_MOBS, MAX_FLOOR_MOBS + 1));
        for (int i = 0; i < count && !r.pool().isEmpty(); i++) {
            int template = r.pool().get(ThreadLocalRandom.current().nextInt(r.pool().size()));
            Position p = spots.get(i);
            Mob mob = field.spawnMob(template, p.getX(), p.getY(), false, 0);
            if (mob != null) {
                alive.add(mob);
            }
        }
    }

    private synchronized void consoleReady(Char chr, Field field) {
        if (field != current) {
            return;
        }
        cleared = true;
        writeFloor(chr, floor, cond, TYPE_CONSOLE, true);
        writeWhole(chr, BEST_FLOOR_RECORD, "dg=" + floor);
        setPortal(field, NORMAL_PORTAL, PORTAL_OPEN);
    }

    private void spendPower(Char chr) {
        Quest weekly = chr.getQuestManager().getOrCreateExRecord(WEEKLY_RECORD);
        weekly.convertQRValueToProperties();
        weekly.setProperty("wp", Math.max(0, weeklyPower(chr) - 1));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(weekly)));
    }

    /** A boss floor's monster comes with the map's own spawn, after the floor was entered. */
    @Override
    public synchronized void onMobSpawn(Field field, Mob mob) {
        MapRow r = row(field.getId());
        if (field == current && !cleared && r != null && r.kind() == Kind.BOSS) {
            alive.add(mob);
        }
    }

    @Override
    public synchronized void onMobDeath(Field field, Mob mob) {
        if (field != current || cleared || !alive.remove(mob)) {
            return;
        }
        Char chr = chr();
        if (chr == null) {
            return;
        }
        int fig = level(BattlesimProgramEffects.STRANGLER_FIG);
        if (fig > 0 && chance(BattlesimProgramEffects.value(BattlesimProgramEffects.STRANGLER_FIG, SkillStat.prop, fig))) {
            chr.heal((int) ((long) chr.getMaxHP() * BattlesimProgramEffects.value(BattlesimProgramEffects.STRANGLER_FIG,
                    SkillStat.killRecoveryR, fig) / FULL_PERCENT));
        }
        if (cond == COND_DEFEAT_ALL && alive.isEmpty()) {
            clear(chr, field);
        }
    }

    /** A floor survived or all defeated. */
    synchronized void clear(Char chr, Field field) {
        if (cleared || field != current) {
            return;
        }
        cleared = true;
        clears++;
        int type = floorType();
        writeFloor(chr, floor, cond, type, true);
        if (cond == COND_SURVIVE) {
            chr.write(BattlesimPacket.objectiveTimer(false, 0));
        }
        writeWhole(chr, BEST_FLOOR_RECORD, "dg=" + floor);
        pausedLeft = secondsLeft();
        chr.write(FieldPacket.clock(ClockPacket.pauseTimer(true, pausedLeft, CLEAR_PAUSE)));
        int percent = clearPercent(clears);
        int exp = clearExp(clears);
        DimensionalMissions.addInspectorExp(chr, exp);
        writeFloorInfo(chr);
        addBytes(chr, BYTES_PER_CLEAR);
        chr.write(NpcNoticePacket.show(new NpcNoticePacket.Notice(I_BA, "", NOTICE_MS, clearNotice(exp, percent), 0, false)));
        boolean bossNext = (floor + 1) % BOSS_FLOOR_EVERY == 0;
        setPortal(field, NORMAL_PORTAL, bossNext ? PORTAL_TO_BOSS : PORTAL_OPEN);
        if (!bossNext) {
            setPortal(field, SPECIAL_PORTAL, SPECIAL_OPEN);
        }
        chr.write(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz("Effect/HighMountain.img/effect/clearEff", 0)));
        chr.write(FieldPacket.fieldEffect(FieldEffect.playSound(CLEAR_SOUND, CLEAR_SOUND_VOLUME)));
        stopTimers();
    }

    /** 17,500 times 100% plus 5% for each earlier clear, up to the next 100. */
    static int clearExp(int clearNumber) {
        long raw = (long) BASE_CLEAR_EXP * clearPercent(clearNumber);
        long rounding = (long) CLEAR_EXP_ROUNDING * FULL_PERCENT;
        return (int) ((raw + rounding - 1) / rounding * CLEAR_EXP_ROUNDING);
    }

    static int clearPercent(int clearNumber) {
        return FULL_PERCENT + CLEAR_EXP_STEP_PERCENT * (clearNumber - 1);
    }

    static String clearNotice(int exp, int percent) {
        return "#bFloor cleared!#k\r\n#i" + BYTE_ITEM + "# Byte +" + BYTES_PER_CLEAR + "\r\nEXP: +" + exp
                + (percent > FULL_PERCENT ? " (" + percent + "%)" : "");
    }

    private void writeFloorInfo(Char chr) {
        Quest info = chr.getQuestManager().getOrCreateExRecord(FLOOR_INFO_RECORD);
        info.convertQRValueToProperties();
        String reroll = info.getProperty("rerollTime");
        Map<String, String> v = new LinkedHashMap<>();
        v.put("lv", "0");
        int best = info.hasProperty("maxFloor") ? Integer.parseInt(info.getProperty("maxFloor")) : 0;
        v.put("maxFloor", String.valueOf(Math.max(best, floor)));
        v.put("resetCnt", "0");
        v.put("rerollTime", reroll != null && !reroll.isEmpty() ? reroll
                : ZonedDateTime.now(ZoneOffset.UTC).format(REROLL_TIME));
        info.replaceProperties(v);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(info)));
    }

    private void setPortal(Field field, String name, byte state) {
        for (Reactor reactor : field.getReactors()) {
            if (name.equals(reactor.getName())) {
                reactor.setState(state);
                field.broadcastPacket(ReactorPool.reactorChangeState(reactor, (short) 0, 0));
            }
        }
    }

    int secondsLeft() {
        if (pausedLeft >= 0) {
            return pausedLeft;
        }
        return (int) Math.max(0, TimeUnit.MILLISECONDS.toSeconds(clockEnd - System.currentTimeMillis()));
    }

    /** No mesos; the server's equips stay, the rest is the Battlesim's own table. */
    @Override
    public void adjustMobDrops(Mob mob, Char killer, Set<DropInfo> drops) {
        if (mob.getField() == null || !isField(mob.getField().getId())) {
            return;
        }
        drops.removeIf(d -> d.isMoney() || !ItemConstants.isEquip(d.getItemID()));
        boolean sixthJob = killer != null && HexaModule.hasSixthJob(killer);
        for (DropRow r : DROPS.get()) {
            if (!r.sixthJob() || sixthJob) {
                drops.add(new DropInfo(r.item(), r.chance()));
            }
        }
    }

    /** A pickup in a run, when the run takes it: a Byte, or an item for the training-ground inventory. */
    public static boolean takePickup(Char chr, Drop drop) {
        Item item = drop.getItem();
        if (item == null || !isField(chr.getFieldID())
                || !(InstanceHelperFactory.getHelperByInstance(chr.getInstance()) instanceof BattlesimInstanceHelper sim)) {
            return false;
        }
        return sim.pickUp(chr, item);
    }

    /**
     * A Byte adds to the run's Bytes (t, then tg) and is used as it is picked up; an equip, use or etc item joins the
     * training-ground inventory, a bundle on its own kind's stack.
     */
    private synchronized boolean pickUp(Char chr, Item item) {
        if (item.getItemId() == BYTE_ITEM) {
            addBytes(chr, BYTES_PER_DROP * Math.max(1, item.getQuantity()));
            chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
            chr.write(WvsContext.message(MessagePacket.usedOnPickupMessage(BYTE_ITEM)));
            return true;
        }
        if (!WvsContext.fitsRewardStorage(item)) {
            return false;
        }
        int quantity = item.getQuantity();
        store(item);
        chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
        chr.write(WvsContext.bossRewardStorage(storage));
        chr.write(WvsContext.message(MessagePacket.dropPickupMessage(item, quantity)));
        return true;
    }

    private void store(Item item) {
        if (!ItemConstants.isEquip(item.getItemId())) {
            var info = ItemData.getItemInfoByID(item.getItemId());
            int slotMax = info == null ? item.getQuantity() : info.getSlotMax();
            for (Item stored : storage) {
                if (stored.getItemId() == item.getItemId() && stored.getQuantity() + item.getQuantity() <= slotMax) {
                    stored.setQuantity(stored.getQuantity() + item.getQuantity());
                    return;
                }
            }
        }
        storage.add(item);
    }

    /** The exit room: a boss floor's exit takes the training-ground inventory out, to the inventory or the gift box. */
    private synchronized void enterExitRoom(Char chr) {
        stopTimers();
        cleared = false;
        if (!extracting) {
            return;
        }
        extracting = false;
        List<Item> items = new ArrayList<>(storage);
        storage.clear();
        chr.write(WvsContext.bossRewardStorage(storage));
        List<Item> kept = extract(chr, items);
        if (!kept.isEmpty()) {
            storage.addAll(kept);
            chr.write(WvsContext.bossRewardStorage(storage));
        }
    }

    /**
     * Moves the run's items to the inventory, or to the gift box as the same item when it doesn't fit, so an equip
     * keeps its stats, stars and potential.
     * @return the items the gift box could not take; they stay in the training-ground inventory
     */
    static List<Item> extract(Char chr, List<Item> items) {
        List<Item> kept = new ArrayList<>();
        boolean gifted = false;
        for (Item item : items) {
            if (chr.canHold(item)) {
                chr.addItemToInventory(item);
            } else if (chr.addItemGift(item, EXTRACTED_REWARD)) {
                gifted = true;
            } else {
                kept.add(item);
            }
        }
        if (gifted) {
            chr.checkFirstEnterReward();
        }
        if (!kept.isEmpty()) {
            chr.chatMessage(ChatType.SystemNotice, EXTRACT_FAILED);
        }
        return kept;
    }

    /** I-BA in the exit room: back to the Hologram Projection Room. */
    public static void leave(Char chr) {
        chr.write(BattlesimPacket.skillBar(BattlesimPacket.NO_BAR, 0, List.of()));
        chr.getScriptManager().warpInstanceOut(HOLOGRAM_ROOM, 0);
    }

    private void scheduleTimeOut(Char chr) {
        addTimer(EventManager.addEvent(() -> timeOut(chr), Math.max(0, clockEnd - System.currentTimeMillis())));
    }

    /**
     * The run's clock reached 0 on a floor (not paused by a clear or a console): the run ends as a leave does, what it
     * picked up is lost and the player goes back to the Hologram Projection Room. Inferred, no GMS run timed out.
     */
    synchronized void timeOut(Char chr) {
        if (current == null || chr.getField() != current || current.getId() == EXIT_ROOM || pausedLeft >= 0
                || secondsLeft() > 0) {
            return; // paused, resumed with time left, or already out
        }
        storage.clear();
        extracting = false;
        chr.chatMessage(ChatType.SystemNotice, TIME_UP);
        leave(chr);
    }

    /** A death loses what the run picked up; GMS sends nothing for it. */
    @Override
    public synchronized void onChrDeath(Char chr) {
        storage.clear();
        extracting = false;
    }

    /** The run's Bytes (t) and all it gained (tg), as a clear or a pickup adds them. */
    private void addBytes(Char chr, int amount) {
        int got = BattlesimProgramEffects.bytesGained(amount, ownedSkills());
        bytes += got;
        gained += got;
        setRun(chr, "t", bytes);
        setRun(chr, "tg", gained);
        if (owns(BattlesimProgramEffects.NEST_EGG)) {
            refreshProgramStats(chr);
        }
    }

    private void spendBytes(Char chr, int amount) {
        bytes -= Math.min(bytes, amount);
        setRun(chr, "t", bytes);
    }

    /** A Simulation Console clicked (script npc_9201892 / npc_9201896). */
    public static void console(Char chr, int npc) {
        if (isField(chr.getFieldID())
                && InstanceHelperFactory.getHelperByInstance(chr.getInstance()) instanceof BattlesimInstanceHelper sim) {
            if (npc == PROGRAM_CONSOLE) {
                sim.offerPrograms(chr);
            } else if (npc == ENCOUNTER_CONSOLE) {
                sim.openEncounter(chr);
            }
        }
    }

    /**
     * A cleared floor's console offers three Programs, each with its tier as grade (69319 r1-r3, g1-g3, then rr), and
     * opens their window.
     */
    private synchronized void offerPrograms(Char chr) {
        if (!cleared || programTaken || chr.getField() != current) {
            return;
        }
        writeFloor(chr, floor, cond, floorType(), false);
        if (offer.isEmpty()) {
            offer.addAll(BattlesimPrograms.offer(BattlesimProgramEffects.offered(OFFERED_PROGRAMS, ownedSkills()),
                    notOffered()));
            if (offer.isEmpty()) {
                return;
            }
            for (int i = 0; i < offer.size(); i++) {
                setRun(chr, "r" + (i + 1), offer.get(i).code());
            }
            for (int i = 0; i < offer.size(); i++) {
                setRun(chr, "g" + (i + 1), offer.get(i).tier());
            }
            setRun(chr, "rr", 1);
        }
        chr.write(FieldPacket.openUI(PROGRAM_UI));
    }

    private synchronized void onConsoleButton(Char chr, int ui, int choice) {
        if (chr.getField() != current) {
            return;
        }
        if (ui == PROGRAM_UI) {
            takeProgram(chr, choice);
        } else {
            chooseEncounter(chr, choice);
        }
    }

    /**
     * The Program chosen (rt, rf, the offer cleared key by key), the window closed, its level (69483) and code (69320),
     * and I-BA's notice.
     */
    private void takeProgram(Char chr, int choice) {
        if (programTaken || choice < 0 || choice >= offer.size()) {
            return;
        }
        BattlesimPrograms.Program program = offer.get(choice);
        programTaken = true;
        setRun(chr, "rt", 1);
        setRun(chr, "rf", 1);
        for (int i = 0; i < offer.size(); i++) {
            setRun(chr, "r" + (i + 1), 0);
        }
        for (int i = 0; i < offer.size(); i++) {
            setRun(chr, "g" + (i + 1), 0);
        }
        offer.clear();
        chr.write(FieldPacket.closeUI(PROGRAM_UI));
        obtainProgram(chr, program, false);
        int level = programLevels.getOrDefault(program.code(), charges.getOrDefault(program.skill(), FIRST_PROGRAM_LEVEL));
        writeWhole(chr, PROGRAM_LEVEL_RECORD, "lv=" + level);
        writeWhole(chr, PROGRAM_RECORD, "code=" + program.code());
        chr.write(NpcNoticePacket.show(new NpcNoticePacket.Notice(I_BA, "", SHORT_NOTICE_MS,
                programNotice(program.skill()), 0, false)));
    }

    static List<BattlesimPacket.BarSkill> barSkills() {
        return BAR.get();
    }

    static BattlesimPacket.BarSkill barSkill(int skill) {
        for (BattlesimPacket.BarSkill s : BAR.get()) {
            if (s.skill() == skill) {
                return s;
            }
        }
        return new BattlesimPacket.BarSkill(skill, 0, 0, 0, false);
    }

    /**
     * A skill of the bar used in a run: the potions heal their share of max HP, the Return Protocol Program leaves
     * through its map (Skill.wz x, the exit room), taking the rewards out.
     */
    public static boolean useBarSkill(Char chr, int skillId) {
        if (!isField(chr.getFieldID()) || !(InstanceHelperFactory.getHelperByInstance(chr.getInstance())
                instanceof BattlesimInstanceHelper sim)) {
            return false;
        }
        if (skillId != POTION_SKILL && BattlesimPrograms.programBySkill(skillId) == null) {
            return false;
        }
        sim.useBarSkill0(chr, skillId);
        return true;
    }

    private synchronized void useBarSkill0(Char chr, int skillId) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null) {
            return;
        }
        if (skillId == POTION_SKILL) {
            if (potionsLeft <= 0 || chr.isDead()) {
                return;
            }
            potionsLeft--;
            int percent = effects.potionPercent(si.getValue(SkillStat.hp, 1)
                    * (FULL_PERCENT + BattlesimProgramEffects.potionBonus(ownedSkills())) / FULL_PERCENT);
            chr.heal((int) ((long) chr.getMaxHP() * percent / FULL_PERCENT));
            return;
        }
        if (useCharge(chr, skillId, si)) {
            return;
        }
        BattlesimPrograms.Program program = BattlesimPrograms.programBySkill(skillId);
        if (program == null || !programLevels.containsKey(program.code())) {
            return;
        }
        int map = si.getValue(SkillStat.x, 1);
        if (map == EXIT_ROOM && chr.getField() == current) {
            removeProgram(chr, program.code());
            extracting = true;
            chr.warp(chr.getOrCreateFieldByCurrentInstanceType(EXIT_ROOM));
        }
    }

    /**
     * The bar's own charges: Garbage Collection makes the character invincible for its Skill.wz time, Desynced Timer
     * resets the cooldowns of 5th job skills and below. A used charge leaves the bar.
     */
    private boolean useCharge(Char chr, int skillId, SkillInfo si) {
        Integer left = charges.get(skillId);
        if (left == null) {
            return false;
        }
        if (left <= 0 || chr.getField() != current) {
            return true;
        }
        if (skillId == GARBAGE_COLLECTION) {
            Option guard = new Option(1, skillId, (int) TimeUnit.SECONDS.toMillis(si.getValue(SkillStat.time, 1)));
            guard.setInMillis(true);
            chr.getTemporaryStatManager().putCharacterStatValue(CharacterTemporaryStat.IndieNotDamaged, guard, true);
            chr.getTemporaryStatManager().sendSetStatPacket();
        } else if (skillId == BattlesimProgramEffects.DUMMY_MAPAE) {
            stunAround(chr, skillId, si);
        } else if (skillId == DESYNCED_TIMER) {
            for (int onCooldown : new ArrayList<>(chr.getSkillCoolTimes().keySet())) {
                if (onCooldown < SIXTH_JOB_SKILLS_FROM) {
                    chr.resetSkillCoolTime(onCooldown);
                }
            }
        } else {
            return true;
        }
        charges.put(skillId, left - 1);
        if (left - 1 <= 0) {
            hideOnBar(chr, skillId);
        }
        return true;
    }

    private void hideOnBar(Char chr, int skillId) {
        chr.write(BattlesimPacket.skillBarRecords(LOADOUT_BAR, bar.set(skillId, 0)));
    }

    /** Dummy Mapae: up to Skill.wz mobCount monsters in its range around the character stunned for its time. */
    private void stunAround(Char chr, int skillId, SkillInfo si) {
        Rect range = si.getFirstRect() == null ? null : chr.getRectAround(si.getFirstRect());
        if (range == null || current == null) {
            return;
        }
        int left = si.getValue(SkillStat.mobCount, 1);
        for (Mob mob : current.getMobsInRect(range)) {
            if (left-- <= 0) {
                break;
            }
            Option stun = new Option(1, skillId, si.getValue(SkillStat.time, 1));
            mob.getTemporaryStat().addStatOptionsAndBroadcast(chr, MobStat.Stun, stun);
        }
    }

    /** Invincibility (IndieNotDamaged, 80013327): 2 s on every Battlesim field entered and after a Debuggy revival. */
    private static void guard(Char chr, int ms) {
        chr.getTemporaryStatManager().putCharacterStatValue(CharacterTemporaryStat.IndieNotDamaged, guardOption(ms),
                true);
        chr.getTemporaryStatManager().sendSetStatPacket();
    }

    static Option guardOption(int ms) {
        Option guard = new Option(1, ENTRY_GUARD, ms);
        guard.setInMillis(true);
        return guard;
    }

    /** Wild Pointer is not offered again once owned (Etc.wz: "보유 시, 더이상 출현하지 않는다"). */
    private Set<Integer> notOffered() {
        Set<Integer> out = new HashSet<>();
        BattlesimPrograms.Program wild = BattlesimPrograms.programBySkill(BattlesimProgramEffects.WILD_POINTER);
        if (wild != null && programLevels.containsKey(wild.code())) {
            out.add(wild.code());
        }
        return out;
    }

    /** The Programs owned as skill -> level. */
    private Map<Integer, Integer> ownedSkills() {
        Map<Integer, Integer> owned = new LinkedHashMap<>();
        programLevels.forEach((code, level) -> {
            BattlesimPrograms.Program p = BattlesimPrograms.program(code);
            if (p != null) {
                owned.put(p.skill(), level);
            }
        });
        return owned;
    }

    private boolean owns(int skill) {
        return ownedSkills().containsKey(skill);
    }

    private int level(int skill) {
        return ownedSkills().getOrDefault(skill, 0);
    }

    /**
     * The Programs' stats as indie temporary stats with no end, each from its Program; sent again whenever what they
     * depend on changes.
     */
    private void refreshProgramStats(Char chr) {
        removeProgramStats(chr);
        BattlesimProgramEffects.RunState state = new BattlesimProgramEffects.RunState(bytes, SECTOR, qualityStacks,
                hardResetDeleted, injection);
        List<BattlesimProgramEffects.Effect> effects = BattlesimProgramEffects.stats(ownedSkills(), state);
        if (effects.isEmpty()) {
            return;
        }
        for (BattlesimProgramEffects.Effect e : effects) {
            Option o = new Option(e.value(), e.skill(), Integer.MAX_VALUE);
            o.setInMillis(true);
            chr.getTemporaryStatManager().putCharacterStatValue(e.stat(), o, true);
            programStats.add(new ProgramStat(e.stat(), o));
        }
        chr.getTemporaryStatManager().sendSetStatPacket();
    }

    private void removeProgramStats(Char chr) {
        removeAndReset(chr.getTemporaryStatManager(), programStats);
    }

    /** The program stats off the server and the client: the reset goes out with them, not with the next buff that ends. */
    static void removeAndReset(TemporaryStatManager tsm, List<ProgramStat> stats) {
        if (stats.isEmpty()) {
            return;
        }
        for (ProgramStat ps : stats) {
            tsm.removeIndieStat(ps.stat(), ps.option());
        }
        stats.clear();
        tsm.sendResetStatPacket();
    }

    record ProgramStat(CharacterTemporaryStat stat, Option option) {
    }

    /**
     * A Program obtained, from the console or Black Box: shown on the bar, its level raised, and what it does at once
     * (Skill.wz 800132 and the Etc.wz texts): Hard Reset deletes the others, Black Box trades two for three, Wild
     * Pointer and Overclocked Fusion give their Bytes, Buffer Overflow pays for every new one. The bar's charges
     * (Debuggy, Dummy Mapae, Garbage Collection, Desynced Timer) get one more use instead.
     */
    private void obtainProgram(Char chr, BattlesimPrograms.Program program, boolean fromBlackBox) {
        chr.write(BattlesimPacket.skillBarRecords(LOADOUT_BAR, bar.set(program.skill(), BattlesimPacket.SHOWN)));
        if (CHARGE_SKILLS.contains(program.skill())) {
            charges.merge(program.skill(), 1, Integer::sum);
            return;
        }
        boolean isNew = !programLevels.containsKey(program.code());
        if (isNew && owns(BattlesimProgramEffects.BUFFER_OVERFLOW)) {
            addBytes(chr, BattlesimProgramEffects.value(BattlesimProgramEffects.BUFFER_OVERFLOW, SkillStat.x,
                    level(BattlesimProgramEffects.BUFFER_OVERFLOW)));
        }
        programLevels.merge(program.code(), FIRST_PROGRAM_LEVEL, Integer::sum);
        switch (program.skill()) {
            case BattlesimProgramEffects.HARD_RESET -> {
                for (int code : new ArrayList<>(programLevels.keySet())) {
                    if (code != program.code()) {
                        removeProgram(chr, code);
                        hardResetDeleted++;
                    }
                }
            }
            case BattlesimProgramEffects.WILD_POINTER -> addBytes(chr, BattlesimProgramEffects.value(program.skill(),
                    SkillStat.x, level(program.skill())));
            case BattlesimProgramEffects.OVERCLOCKED_FUSION -> addBytes(chr, BattlesimProgramEffects.value(
                    program.skill(), SkillStat.w, level(program.skill())));
            case BattlesimProgramEffects.BLACK_BOX -> {
                if (!fromBlackBox) {
                    openBlackBox(chr, program);
                }
            }
            default -> {
            }
        }
        refreshProgramStats(chr);
    }

    /** Black Box: Skill.wz y Programs owned removed at random, then x random Programs obtained. */
    private void openBlackBox(Char chr, BattlesimPrograms.Program box) {
        List<Integer> others = new ArrayList<>(programLevels.keySet());
        others.remove(Integer.valueOf(box.code()));
        Collections.shuffle(others);
        int remove = BattlesimProgramEffects.value(box.skill(), SkillStat.y, 1);
        for (int i = 0; i < remove && i < others.size(); i++) {
            removeProgram(chr, others.get(i));
        }
        int gain = BattlesimProgramEffects.value(box.skill(), SkillStat.x, 1);
        for (BattlesimPrograms.Program p : BattlesimPrograms.offer(gain, Set.of(box.code()))) {
            obtainProgram(chr, p, true);
            chr.write(NpcNoticePacket.show(new NpcNoticePacket.Notice(I_BA, "", SHORT_NOTICE_MS,
                    programNotice(p.skill()), 0, false)));
        }
    }

    private void removeProgram(Char chr, int code) {
        BattlesimPrograms.Program p = BattlesimPrograms.program(code);
        if (programLevels.remove(code) != null && p != null) {
            hideOnBar(chr, p.skill());
        }
    }

    /**
     * A floor entered with the Programs that act then: Energy Drink's attack (Skill.wz indiePadR/indieMadR for its
     * time), Dependency Injection spending its Bytes for one of its two rates, Overheated Head's Bytes and its chance
     * to delete a Program, Entropy's chance of a Disorder stack (at x stacks the run ends).
     */
    private void programsOnFloor(Char chr) {
        Map<Integer, Integer> owned = ownedSkills();
        if (owned.containsKey(BattlesimProgramEffects.ENERGY_DRINK)) {
            SkillInfo si = SkillData.getSkillInfoById(BattlesimProgramEffects.ENERGY_DRINK);
            if (si != null) {
                int ms = (int) TimeUnit.SECONDS.toMillis(si.getValue(SkillStat.time, 1));
                for (CharacterTemporaryStat stat : List.of(CharacterTemporaryStat.IndiePADR, CharacterTemporaryStat.IndieMADR)) {
                    Option o = new Option(si.getValue(stat == CharacterTemporaryStat.IndiePADR ? SkillStat.indiePadR
                            : SkillStat.indieMadR, 1), BattlesimProgramEffects.ENERGY_DRINK, ms);
                    o.setInMillis(true);
                    chr.getTemporaryStatManager().putCharacterStatValue(stat, o, true);
                }
                chr.getTemporaryStatManager().sendSetStatPacket();
            }
        }
        injection = BattlesimProgramEffects.Injection.NONE;
        if (owned.containsKey(BattlesimProgramEffects.DEPENDENCY_INJECTION)) {
            int cost = BattlesimProgramEffects.value(BattlesimProgramEffects.DEPENDENCY_INJECTION, SkillStat.x, 1);
            if (bytes >= cost) {
                spendBytes(chr, cost);
                injection = ThreadLocalRandom.current().nextBoolean() ? BattlesimProgramEffects.Injection.EXP
                        : BattlesimProgramEffects.Injection.DROP;
            }
        }
        if (owned.containsKey(BattlesimProgramEffects.OVERHEATED_HEAD)) {
            addBytes(chr, BattlesimProgramEffects.value(BattlesimProgramEffects.OVERHEATED_HEAD, SkillStat.x, 1));
            if (chance(BattlesimProgramEffects.value(BattlesimProgramEffects.OVERHEATED_HEAD, SkillStat.prop, 1))
                    && !programLevels.isEmpty()) {
                List<Integer> codes = new ArrayList<>(programLevels.keySet());
                removeProgram(chr, codes.get(ThreadLocalRandom.current().nextInt(codes.size())));
            }
        }
        refreshProgramStats(chr);
        if (owned.containsKey(BattlesimProgramEffects.ENTROPY)
                && chance(BattlesimProgramEffects.value(BattlesimProgramEffects.ENTROPY, SkillStat.prop, 1))
                && ++disorder >= BattlesimProgramEffects.value(BattlesimProgramEffects.ENTROPY, SkillStat.x, 1)) {
            storage.clear();
            leave(chr);
        }
    }

    private static boolean chance(int percent) {
        return ThreadLocalRandom.current().nextInt(FULL_PERCENT) < percent;
    }

    /**
     * Every Skill.wz time (10 s) a run's Quality Assurance gains a stack (up to y) and Memory Leak takes u% of max HP
     * (every w s).
     */
    private synchronized void programTick(Char chr) {
        Map<Integer, Integer> owned = ownedSkills();
        if (current == null || chr.getField() != current) {
            return;
        }
        if (owned.containsKey(BattlesimProgramEffects.QUALITY_ASSURANCE)) {
            int max = BattlesimProgramEffects.value(BattlesimProgramEffects.QUALITY_ASSURANCE, SkillStat.y, 1);
            if (qualityStacks < max) {
                qualityStacks++;
                refreshProgramStats(chr);
            }
        }
        if (owned.containsKey(BattlesimProgramEffects.MEMORY_LEAK)) {
            int loss = (int) ((long) chr.getMaxHP() * BattlesimProgramEffects.value(BattlesimProgramEffects.MEMORY_LEAK,
                    SkillStat.u, 1) / FULL_PERCENT);
            chr.setStatAndSendPacket(Stat.hp, hpAfterLoss(chr.getHP(), loss));
        }
    }

    /** Hit: Quality Assurance loses its stacks; Emergency Backup heals y% of max HP below x% HP (its cooltime). */
    @Override
    public synchronized void onChrHit(Char chr, int dmgAmount) {
        if (current == null || chr.getField() != current) {
            return;
        }
        if (qualityStacks > 0 && owns(BattlesimProgramEffects.QUALITY_ASSURANCE)) {
            qualityStacks = 0;
            refreshProgramStats(chr);
        }
        int backup = level(BattlesimProgramEffects.EMERGENCY_BACKUP);
        if (backup > 0 && System.currentTimeMillis() >= backupReadyAt
                && (long) chr.getHP() * FULL_PERCENT < (long) chr.getMaxHP()
                * BattlesimProgramEffects.value(BattlesimProgramEffects.EMERGENCY_BACKUP, SkillStat.x, backup)) {
            chr.heal((int) ((long) chr.getMaxHP() * BattlesimProgramEffects.value(
                    BattlesimProgramEffects.EMERGENCY_BACKUP, SkillStat.y, backup) / FULL_PERCENT));
            backupReadyAt = System.currentTimeMillis() + BattlesimProgramEffects.value(
                    BattlesimProgramEffects.EMERGENCY_BACKUP, SkillStat.cooltimeMS, backup);
        }
    }

    /** Simulation W/M/B/T/P: a Hologram skill's hit sends the Program's projection (Etc.wz codes 16-20). */
    @Override
    public void onAttack(Char chr, AttackInfo attackInfo) {
        if (!HologramSkills.isOwnHit(attackInfo.skillId)) {
            return;
        }
        List<Integer> programs;
        synchronized (this) {
            programs = new ArrayList<>(ownedSkills().keySet());
        }
        for (int program : programs) {
            int projection = HologramSkills.projectionOf(program);
            if (projection != 0) {
                chr.getHologramSkills().project(projection);
            }
        }
    }

    /** Backspace: its nocoolProp chance that a skill's cooldown ends at once. */
    @Override
    public void onSkillUse(Char chr, int skillId, int slv) {
        int level;
        synchronized (this) {
            level = level(BattlesimProgramEffects.BACKSPACE);
        }
        if (level > 0 && chance(BattlesimProgramEffects.value(BattlesimProgramEffects.BACKSPACE, SkillStat.nocoolProp,
                level))) {
            chr.resetSkillCoolTime(skillId);
        }
    }

    /** Debuggy: a death revived at full HP and briefly invincible, once (Skill.wz x), its charge gone from the bar. */
    public static boolean saveFromDeath(Char chr) {
        if (!isField(chr.getFieldID()) || !(InstanceHelperFactory.getHelperByInstance(chr.getInstance())
                instanceof BattlesimInstanceHelper sim)) {
            return false;
        }
        synchronized (sim) {
            Integer left = sim.charges.get(BattlesimProgramEffects.DEBUGGY);
            if (left == null || left <= 0) {
                return false;
            }
            sim.charges.put(BattlesimProgramEffects.DEBUGGY, left - 1);
            if (left - 1 <= 0) {
                sim.hideOnBar(chr, BattlesimProgramEffects.DEBUGGY);
            }
        }
        chr.heal(chr.getMaxHP());
        guard(chr, DEBUGGY_GUARD_MS);
        return true;
    }

    static String programNotice(int skill) {
        return "Program obtained\r\n#s" + skill + "# #b#q" + skill + "##k";
    }

    /**
     * The console's room starts an encounter (69321 with dn, then enc, npc, s1, s2); one that steals takes its Bytes (t
     * only) and says so.
     */
    private void startEncounter(Char chr) {
        List<BattlesimPrograms.Encounter> all = BattlesimPrograms.encounters();
        if (all.isEmpty()) {
            return;
        }
        encounter = all.get(ThreadLocalRandom.current().nextInt(all.size()));
        encounterDone = false;
        setConsole(chr, "dn", 0);
        setConsole(chr, "enc", encounter.id());
        setConsole(chr, "npc", 1);
        setConsole(chr, "s1", encounter.first());
        setConsole(chr, "s2", encounter.second());
        int stolen = Math.min(bytes, encounter.steal());
        if (stolen > 0) {
            bytes -= stolen;
            setRun(chr, "t", bytes);
            setConsole(chr, "pk", stolen);
            chr.write(NpcNoticePacket.show(new NpcNoticePacket.Notice(I_BA, "", SHORT_NOTICE_MS,
                    theftNotice(stolen), 0, false)));
        }
    }

    static String theftNotice(int stolen) {
        return "#rSomeone stole your Bytes!#k\r\n#i" + BYTE_ITEM + "# Byte -" + stolen;
    }

    /** The console of the room pauses the run's clock and opens the encounter's window. */
    private synchronized void openEncounter(Char chr) {
        if (encounter == null || encounterDone || chr.getField() != current) {
            return;
        }
        if (pausedLeft < 0) {
            pausedLeft = secondsLeft();
            chr.write(FieldPacket.clock(ClockPacket.pauseTimer(true, pausedLeft, CLEAR_PAUSE)));
        }
        chr.write(FieldPacket.openUI(CONSOLE_UI));
    }

    /**
     * A choice made. Its HP cost and Bytes (t, then tg), pk back to 0, I-BA's notice, then dn and npc, and the window
     * closed.
     */
    private void chooseEncounter(Char chr, int choice) {
        if (encounter == null || encounterDone || choice < 0 || choice > 1) {
            return;
        }
        encounterDone = true;
        BattlesimPrograms.Choice c = BattlesimPrograms.choice(choice == 0 ? encounter.first() : encounter.second());
        if (c != null && c.hpPercent() > 0) {
            int loss = (int) ((long) chr.getMaxHP() * c.hpPercent() / FULL_PERCENT);
            chr.setStatAndSendPacket(Stat.hp, hpAfterLoss(chr.getHP(), loss));
        }
        if (c != null && c.bytes() > 0) {
            addBytes(chr, c.bytes());
        }
        setConsole(chr, "pk", 0);
        if (c != null && !c.title().isEmpty()) {
            chr.write(NpcNoticePacket.show(new NpcNoticePacket.Notice(I_BA, "", NOTICE_MS, choiceNotice(c), 0, false)));
        }
        setConsole(chr, "dn", 1);
        setConsole(chr, "npc", 0);
        chr.write(FieldPacket.closeUI(CONSOLE_UI));
    }

    /** An HP cost leaves at least 1 HP and never brings a dead character back. */
    static int hpAfterLoss(int hp, int loss) {
        return hp <= 0 ? hp : Math.max(1, hp - loss);
    }

    static String choiceNotice(BattlesimPrograms.Choice c) {
        StringBuilder text = new StringBuilder("#b").append(c.title()).append("#k");
        if (c.hpPercent() > 0) {
            text.append("\r\n#rHP ").append(HP_DOWN).append(c.hpPercent()).append("%#k");
        }
        if (c.bytes() > 0) {
            text.append("\r\n#i").append(BYTE_ITEM).append("# Byte +").append(c.bytes());
        }
        return text.toString();
    }

    /** In 710: the Battlesim bar's loadout before a run, saved to 69481 a key at a time ("1_0=7"... "1_3=10"). */
    public static void saveLoadout(Char chr, int bar, Map<String, Integer> slots) {
        if (bar != LOADOUT_BAR) {
            return;
        }
        Quest q = chr.getQuestManager().getOrCreateExRecord(LOADOUT_RECORD);
        q.convertQRValueToProperties();
        for (Map.Entry<String, Integer> e : slots.entrySet()) {
            if (!LOADOUT_SLOT.matcher(e.getKey()).matches()) {
                continue;
            }
            q.setProperty(e.getKey(), e.getValue());
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
        }
    }

    // ------------------------------------------------------------------------------------------------- the records

    private void writeFloor(Char chr, int floorNumber, int condition, int fieldType, boolean cc) {
        Quest q = chr.getQuestManager().getOrCreateExRecord(FLOOR_RECORD);
        Map<String, String> v = new LinkedHashMap<>();
        for (String key : FLOOR_KEYS) {
            v.put(key, "0");
        }
        v.put("mainEffect", String.valueOf(effects.mainEffect()));
        v.put("effectCount", String.valueOf(effects.effectCount()));
        v.put("subEffect", String.valueOf(effects.subEffect()));
        v.put("cond", String.valueOf(condition));
        v.put("sector", "1");
        v.put("fieldType", String.valueOf(fieldType));
        v.put("cc", cc ? "1" : "0");
        v.put("floor", String.valueOf(floorNumber));
        v.put("stage", String.valueOf(floorNumber));
        q.replaceProperties(v);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    static void buildKeyByKey(Char chr, int recordId, String[] keys) {
        Quest q = chr.getQuestManager().getOrCreateExRecord(recordId);
        q.resetRecord("");
        for (String key : keys) {
            q.setProperty(key, "0");
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
        }
    }

    static void setRun(Char chr, String key, int value) {
        Quest q = chr.getQuestManager().getOrCreateExRecord(RUN_RECORD);
        q.convertQRValueToProperties();
        q.setProperty(key, value);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    static void setConsole(Char chr, String key, int value) {
        Quest q = chr.getQuestManager().getOrCreateExRecord(CONSOLE_RECORD);
        q.convertQRValueToProperties();
        q.setProperty(key, value);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    static void writeWhole(Char chr, int recordId, String value) {
        Quest q = chr.getQuestManager().getOrCreateExRecord(recordId);
        q.resetRecord(value);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    private Char chr() {
        Instance instance = getInstance();
        if (instance == null || instance.getChars().isEmpty()) {
            return null;
        }
        return instance.getChars().iterator().next();
    }

    @Override
    public synchronized void onChrRemoved(Char chr) {
        stopTimers();
        if (programTimer != null) {
            programTimer.cancel(false);
            programTimer = null;
        }
        removeProgramStats(chr);
        effects.reset(chr);
        alive.clear();
        storage.clear();
        current = null;
    }
}
