package net.swordie.ms.client.character.union;

import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.jobs.JobManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.connection.db.SaveRetry;
import net.swordie.ms.connection.packet.ContentPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.WeatherEffNoticeType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.World;
import net.swordie.orm.dao.CharDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;

/**
 * Champion Raid: Draco Isle. Lv. 260+, two or more registered Legion Champions; the squad is the account's
 * champions, played one at a time and swapped with Tab + 1-6. Each champion has its own play time; the raid ends when
 * all of it is used up or stage 6 is cleared. Six stages (993264000-993265000), five missions each (ChampionRaidStage):
 * hunts that fill by points while the monsters keep coming back, and a War Master / Draco Lord. The clocks stand still
 * between missions; a cleared stage opens its portal. The score becomes Champion Coins (quest-ex 505005 point): the
 * month's best score counts, scores reset on the 1st, and coins left over stay usable until the 7th of the next month.
 * <p>
 * Client (v265.3): the raid manager (0x1421e72b0) keeps one member per slot built from UNION_CHAMPION_INFO 626
 * (part 0 CharacterData, 1 key maps, 2 quick slots, 3 macros). The tag itself is client-side (0x1421ea490 swaps the
 * local user to the member's data), so the server swaps the Char behind the session the same way: the field,
 * instance and mob controllers move to the champion, and the owner comes back when the raid ends.
 * Out 627: 0 squad window, 4 {?, time frozen, tag cooldown ms, ?}, 6 {slot (-1 = end and back to the owner), int,
 * int n, n bytes} swap, 7 swap done (starts the cooldown), 8 slot out of time, 9 pause ms, 10 {char id, ms taken off}.
 * In 1154: int 0 reset, int 1 + int slot + byte forced (the client forces one when the active member runs out).
 */
public class ChampionRaid {
    private static final Logger log = LogManager.getLogger(ChampionRaid.class);

    public static final boolean ENABLED = ServerSettings.getBoolean("championRaid.enabled", true);

    public static final int[] STAGES = {993264000, 993264200, 993264400, 993264600, 993264800, 993265000};
    public static final int STAGING = 993265200;
    public static final int CABIN = 993265400;
    public static final int EXIT = 993265600;
    public static final int MIN_LEVEL = 260;
    public static final int MIN_CHAMPIONS = 2;
    public static final int HAMSELOT = 9010112;
    public static final String ENTRY_SCRIPT = "championBattleground";
    public static final String TOO_FEW_CHAMPIONS = "Champion Battleground, Draco Isle can only be entered when there "
            + "are #r" + MIN_CHAMPIONS + " or more characters registered as Champion#k.\r\nTry again after registering "
            + "enough Champions.";
    public static final int COIN_QUEST = 505005;
    public static final int COIN_ITEM_NAME = 4310387;
    /** maplestorywiki Legion Champion: each champion can be used for up to 1 minute 40 seconds. */
    public static final int PLAY_MS = 100_000;
    public static final int SETUP_SECONDS = 300;
    private static final int TAG_COOLDOWN_MS = 3000;
    /** The 4th value of GMS's raid config (627 type 4). */
    private static final int CONFIG_LAST = 500;
    private static final int RETURN_RECORD = 99993265;
    /** The clocks stand still this long when a stage is entered; its first mission starts when they run again. */
    static final int STAGE_ENTRY_PAUSE_MS = 8000;
    static final int MISSION_CLEAR_PAUSE_MS = 5000;
    static final int STAGE_CLEAR_PAUSE_MS = 10000;
    /** From a mission's clear to the next mission (GMS 5.1-6.0 s, at its next tick after the pause). */
    static final int NEXT_MISSION_MS = 5500;
    /** The next mission's notice comes this long before it. */
    static final int MISSION_NOTICE_LEAD_MS = 3000;
    /** From the finish effect (every Champion's time used up) to the exit. */
    static final int FINISH_TO_EXIT_MS = 3900;
    private static final int NOTICE_MS = 5000;
    private static final int BOSS_NOTICE_MS = 2000;
    public static final String HUNT_NOTICE = "Our incursion has not gone unnoticed. Fell the enemy forces to the last!";
    public static final String BOSS_NOTICE = "The enemy leader draws near. Tread with caution.";
    public static final String HUNT_CLEAR_NOTICE = "Commendable handiwork, Champion. To your victory! Huzzah!";
    public static final String BOSS_CLEAR_NOTICE = "You've bested their leader! Well done.";
    private static final String START_EFFECT = "Effect/ChampionRaid.img/start";
    private static final String START_SOUND = "Sound/Etc.img/ChampionRaidStartd";
    private static final String CLEAR_EFFECT = "Effect/ChampionRaid.img/clear";
    private static final String CLEAR_SOUND = "Sound/Etc.img/ChampionRaidCleard";
    private static final String FINISH_EFFECT = "Effect/ChampionRaid.img/finish";
    private static final String FINISH_SOUND = "Sound/Etc.img/ChampionRaidFinishd";

    /** Per stage: scout, brute, then the boss variants in the order the stage's boss missions come. */
    private static final Supplier<int[][]> MOBS = DataTable.cached("champion-raid-mobs", t -> t.rows().stream()
            .map(r -> IntStream.concat(IntStream.of(r.i("scout"), r.i("brute")), IntStream.of(r.ints("bosses")))
                    .toArray())
            .toArray(int[][]::new));
    /** Stage element (2215 type 0): 0 acid (Emerald), 1 frozen (Sapphire), 2 flame (Ruby). */
    private static final int[] ELEMENT = {0, 1, 2, 0, 1, 2};

    /** FIGHT: a stage is on (missions, or between them); CLEARED: its last mission is done; FINISHED: time is up. */
    private enum State {SETUP, FIGHT, CLEARED, FINISHED, ENDED}

    static final class Member {
        final int slot;
        final Char chr;
        final long posMap;
        int remainingMs = PLAY_MS;
        /** Was tagged in at least once: its character played on the owner's session and has to be saved. */
        boolean played;

        Member(int slot, Char chr) {
            this.slot = slot;
            this.chr = chr;
            this.posMap = chr.getAvatarData().getCharacterStat().getPosMap();
        }
    }

    static final class Run {
        final Char owner;
        final Client client;
        final Instance instance;
        final List<Member> members = new ArrayList<>();
        volatile State state = State.SETUP;
        volatile Member active;
        volatile long activeSince;
        volatile long lastTag;
        volatile long outSince;
        int stage;
        int mission;
        int score;
        int stageStart;
        int missionStart;
        int goal;
        /** A mission is on: its monsters are in and score */
        boolean missionOn;
        /** Bumped on every mission and stage change: a delayed step of an older one does nothing. */
        int epoch;
        long pausedUntil;
        /** GMS numbers each swap (627 type 6): 1 for the first champion, then up by one, also for the last swap back */
        int swaps;
        final Map<Mob, ChampionRaidStage.Spawn> huntMobs = new ConcurrentHashMap<>();
        final Set<Mob> bossMobs = ConcurrentHashMap.newKeySet();
        final ChampionRaidStage.Respawns respawns = new ChampionRaidStage.Respawns();
        boolean started;
        ScheduledFuture<?> tick;
        ScheduledFuture<?> setup;

        Run(Char owner, Instance instance) {
            this.owner = owner;
            this.client = owner.getClient();
            this.instance = instance;
        }

        Member bySlot(int slot) {
            for (Member m : members) {
                if (m.slot == slot) {
                    return m;
                }
            }
            return null;
        }

        Member mostTime(Member except) {
            Member best = null;
            for (Member m : members) {
                if (m != except && m.remainingMs > 0 && (best == null || m.remainingMs > best.remainingMs)) {
                    best = m;
                }
            }
            return best;
        }
    }

    private static final Map<Integer, Run> runsByOwner = new ConcurrentHashMap<>();
    private static final Map<Client, Run> runsByClient = new ConcurrentHashMap<>();
    /** The owner and every squad member by character id, while their run is on. */
    private static final Map<Integer, Run> runsByMember = new ConcurrentHashMap<>();
    private static final Object COIN_LOCK = new Object();
    static Consumer<Char> championSave = ChampionRaid::saveNow;

    // ------------------------------------------------------------------------------------------------ entry

    public static boolean isRaidField(int fieldId) {
        for (int id : STAGES) {
            if (id == fieldId) {
                return true;
            }
        }
        return fieldId == STAGING;
    }

    /** Why this character can't start a raid, or null. */
    public static String getEntryBlock(Char chr) {
        if (!ENABLED) {
            return "The Champion Raid is closed at the moment.";
        }
        Account acc = chr.getAccount();
        if (acc == null || !ChampionModule.isUnlocked(chr)) {
            return "Complete the #b[Legion] Champion's Path#k quest first.";
        }
        if (chr.getLevel() < MIN_LEVEL) {
            return "You must be Level " + MIN_LEVEL + " or higher to enter the Champion Raid.";
        }
        if (chr.getParty() != null) {
            return "The Champion Raid is played alone. Leave your party first.";
        }
        if (chr.getInstance() != null || runsByOwner.containsKey(chr.getId())) {
            return "You are already in a raid.";
        }
        if (squad(chr).size() < MIN_CHAMPIONS) {
            return TOO_FEW_CHAMPIONS;
        }
        return null;
    }

    /** The Legion window's Champion Battleground button: Sir Hamselot says why not, or off to the Wanderer's Cabin. */
    public static void enterFromLegion(Char chr) {
        if (getEntryBlock(chr) == null) {
            toCabin(chr);
        } else {
            chr.getScriptManager().startScript(HAMSELOT, ENTRY_SCRIPT, ScriptType.Npc);
        }
    }

    private static List<Member> squad(Char owner) {
        List<Member> list = new ArrayList<>();
        Account acc = owner.getAccount();
        ChampionModule.Slot[] slots = ChampionModule.getSlots(acc);
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) {
                continue;
            }
            Char c = slots[i].charId == owner.getId() ? owner : acc.getCharById(slots[i].charId);
            if (c != null) {
                list.add(new Member(i, c));
            }
        }
        return list;
    }

    /** Town Sir Hamselot: to the Wanderer's Cabin, remembering where to come back to. */
    public static void toCabin(Char chr) {
        if (chr.getFieldID() != CABIN && !isRaidField(chr.getFieldID())) {
            chr.getQuestManager().setHiddenRecord(RETURN_RECORD, String.valueOf(chr.getFieldID()));
        }
        chr.warp(CABIN);
    }

    /** The cabin's door and the exit's Sir Hamselot: back where the character came from. */
    public static void leaveCabin(Char chr) {
        int map = chr.getQuestManager().getHiddenRecordInt(RETURN_RECORD, 0);
        chr.warp(map <= 0 ? FieldConstants.HENESYS_FIELD_ID : map);
    }

    /** Cabin Sir Hamselot: into the staging grounds (5 minutes to get ready). */
    public static boolean enter(Char chr) {
        String block = getEntryBlock(chr);
        if (block != null) {
            chr.chatMessage(block.replace("#b", "").replace("#r", "").replace("#k", ""));
            return false;
        }
        chr.getTemporaryStatManager().removeAllStats();
        chr.getScriptManager().warpInstanceIn(STAGING, 0);
        Instance inst = chr.getInstance();
        if (inst == null) {
            return false;
        }
        inst.setForcedReturn(EXIT);
        Run run = new Run(chr, inst);
        run.members.addAll(squad(chr));
        runsByOwner.put(chr.getId(), run);
        runsByClient.put(run.client, run);
        register(run);
        attachHelper(run);
        run.setup = EventManager.addEvent(() -> start(run), SETUP_SECONDS * 1000L);
        chr.write(FieldPacket.clock(net.swordie.ms.world.field.ClockPacket.secondsClock(SETUP_SECONDS)));
        notice(chr, String.format("Your squad: %d Champions, %d s each. Talk to Sir Hamselot when you're ready; the "
                + "raid starts by itself in 5 minutes.", run.members.size(), PLAY_MS / 1000));
        return true;
    }

    /** Staging Sir Hamselot (or the setup timer): stage 1. */
    public static void startNow(Char chr) {
        Run run = runsByClient.get(chr.getClient());
        if (run != null) {
            start(run);
        }
    }

    private static synchronized void start(Run run) {
        if (run.started || run.state == State.ENDED) {
            return;
        }
        // the members are the owner's account's characters: their data uses the owner's world
        FeatureValues settings = ServerFeatures.forCharacter(run.owner);
        run.started = true;
        if (run.setup != null) {
            run.setup.cancel(false);
        }
        Char owner = run.owner;
        Field stage1 = run.instance.getField(STAGES[0]);
        if (stage1 == null) {
            end(run, false);
            return;
        }
        owner.warp(stage1);
        Member first = run.bySlot(ChampionModule.getSlotOf(owner));
        if (first == null) {
            first = run.members.get(0);
        }
        // the client builds a member per slot from these
        owner.write(ContentPacket.championRaidResult(ChampionRaidResult.reset()));
        for (Member m : run.members) {
            for (var p : ContentPacket.championInfoAll(m.slot, m.chr, settings)) {
                owner.write(p);
            }
        }
        owner.write(ContentPacket.championRaidResult(ChampionRaidResult.open()));
        owner.write(ContentPacket.championRaidResult(
                ChampionRaidResult.config(PLAY_MS, 0, TAG_COOLDOWN_MS, CONFIG_LAST)));
        owner.write(ContentPacket.championRaidResult(ChampionRaidResult.tagTimer()));
        for (Member m : run.members) {
            owner.write(ContentPacket.championRaidResult(ChampionRaidResult.time(m.chr.getId(), -m.remainingMs)));
        }
        beginStage(run, 0);
        if (first.chr != owner) {
            swapTo(run, first);
        } else {
            run.active = first;
        }
        owner.write(ContentPacket.championRaidResult(ChampionRaidResult.swap(first.slot, ++run.swaps)));
        owner.write(ContentPacket.championRaidResult(ChampionRaidResult.swapDone()));
        run.activeSince = System.currentTimeMillis();
        run.lastTag = run.activeSince;
        run.state = State.FIGHT;
        run.tick = EventManager.addFixedRateEvent(() -> tick(run), 1000, 1000);
    }

    /** The stage's entry: its window, the entry effect and the clocks held while the first mission comes. */
    private static void beginStage(Run run, int stage) {
        ChampionRaidStage def = ChampionRaidStage.of(stage);
        run.stage = stage;
        run.mission = 0;
        run.stageStart = run.score;
        run.missionOn = false;
        int epoch = ++run.epoch;
        Char c = current(run);
        if (stage > 0) {
            c.write(ContentPacket.championRaidResult(ChampionRaidResult.tagTimer()));
        }
        int end = def == null ? run.score : def.endScore(run.score);
        c.write(ContentPacket.championRaidField(ChampionRaidField.stage(ELEMENT[stage], stage, run.score, end)));
        c.write(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz("Effect/ChampionRaid.img/enterStage/" + stage, 0)));
        pause(run, STAGE_ENTRY_PAUSE_MS);
        scheduleMission(run, epoch, STAGE_ENTRY_PAUSE_MS);
    }

    /** Holds the clocks (UNION_CHAMPION_RAID_RESULT pause) from now. */
    private static void pause(Run run, int ms) {
        settleTime(run);
        run.pausedUntil = System.currentTimeMillis() + ms;
        current(run).write(ContentPacket.championRaidResult(ChampionRaidResult.pause(ms)));
    }

    /** The next mission's notice, then the mission. */
    private static void scheduleMission(Run run, int epoch, int delayMs) {
        ChampionRaidStage def = ChampionRaidStage.of(run.stage);
        if (def == null || run.mission >= def.missionCount()) {
            return;
        }
        boolean boss = def.kind(run.mission) == ChampionRaidStage.Kind.BOSS;
        EventManager.addEvent(() -> {
            if (run.epoch == epoch && run.state == State.FIGHT) {
                current(run).write(WvsContext.weatherEffectNotice(WeatherEffNoticeType.ChampionRaid,
                        boss ? BOSS_NOTICE : HUNT_NOTICE, boss ? BOSS_NOTICE_MS : NOTICE_MS));
            }
        }, Math.max(0, delayMs - MISSION_NOTICE_LEAD_MS));
        EventManager.addEvent(() -> {
            synchronized (run) {
                if (run.epoch == epoch) {
                    startMission(run);
                }
            }
        }, delayMs);
    }

    // ------------------------------------------------------------------------------------------------ missions

    private static Char current(Run run) {
        Member a = run.active;
        return a == null ? run.owner : a.chr;
    }

    /** The run's instance events (monster deaths and damage, a champion's death) go to the raid. */
    static void attachHelper(Run run) {
        Helper helper = new Helper(run);
        run.instance.setInstanceHelper(helper);
        helper.setup(run.instance);
    }

    static void register(Run run) {
        runsByMember.put(run.owner.getId(), run);
        for (Member m : run.members) {
            runsByMember.put(m.chr.getId(), run);
        }
    }

    static void unregister(Run run) {
        runsByMember.values().removeIf(r -> r == run);
    }

    private static Run squadRun(Char chr) {
        Run run = chr == null ? null : runsByMember.get(chr.getId());
        if (run == null || run.state == State.ENDED) {
            return null;
        }
        if (chr == run.owner) {
            return run;
        }
        for (Member m : run.members) {
            if (m.chr == chr) {
                return run;
            }
        }
        return null;
    }

    /**
     * The character the client plays while a raid is on: the squad is one player, so what any squad member does or
     * gets (damage, kills, loot) is the champion's on screen, as GMS v272 keeps one character for the whole raid.
     * Anyone else is themselves.
     */
    public static Char onScreen(Char chr) {
        Run run = squadRun(chr);
        return run == null ? chr : current(run);
    }

    /** Whether the character with this id is in chr's running raid squad (the squad's drops are any member's). */
    public static boolean sameSquad(int charId, Char chr) {
        Run run = squadRun(chr);
        return run != null && runsByMember.get(charId) == run;
    }

    /** The damage the champion tagged away did to the stage's mobs is the one tagged in's (so are its kills). */
    static void handOverDamage(Field field, Char from, Char next) {
        for (Mob mob : field.getMobs()) {
            mob.handOverDamage(from, next);
        }
    }

    private static Field field(Run run) {
        return run.instance.getField(STAGES[run.stage]);
    }

    /** The map's ph_ portals, for a stage without spawn points of its own. */
    private static List<ChampionRaidStage.Spawn> portalSpawns(Field field) {
        List<ChampionRaidStage.Spawn> res = new ArrayList<>();
        for (Portal p : field.getInfo().getPortals()) {
            if (p.getName() != null && p.getName().startsWith("ph_")) {
                res.add(new ChampionRaidStage.Spawn(p.getName(), p.getX(), p.getY()));
            }
        }
        if (res.isEmpty()) {
            res.add(new ChampionRaidStage.Spawn("sp", 0, 0));
        }
        return res;
    }

    private static void startMission(Run run) {
        if (run.state != State.FIGHT || run.missionOn) {
            return;
        }
        ChampionRaidStage def = ChampionRaidStage.of(run.stage);
        Field field = field(run);
        if (def == null || field == null) {
            log.error("Champion Raid of {}: stage {} has no {}", run.owner.getId(), run.stage + 1,
                    def == null ? "row in champion-raid-stages" : "field");
            return;
        }
        ChampionRaidStage.Kind kind = def.kind(run.mission);
        run.missionStart = run.score;
        run.goal = def.goal(run.stageStart, run.mission);
        run.missionOn = true;
        run.huntMobs.clear();
        run.bossMobs.clear();
        run.respawns.clear();
        int[] mobs = MOBS.get()[run.stage];
        Char c = current(run);
        if (kind == ChampionRaidStage.Kind.HUNT) {
            List<ChampionRaidStage.Spawn> spawns = def.huntSpawns().isEmpty() ? portalSpawns(field) : def.huntSpawns();
            List<ChampionRaidStage.Spawn> order = ChampionRaidStage.shuffled(spawns);
            c.write(ContentPacket.championRaidField(ChampionRaidField.huntStart()));
            c.write(ContentPacket.championRaidField(ChampionRaidField.spawnPoints(
                    order.stream().map(ChampionRaidStage.Spawn::name).toList())));
            for (ChampionRaidStage.WaveMob w : def.wave(order)) {
                spawnHunt(run, field, w.spawn(), w.brute() ? mobs[1] : mobs[0]);
            }
        } else {
            List<ChampionRaidStage.Spawn> spawns = def.bossSpawns().isEmpty() ? portalSpawns(field) : def.bossSpawns();
            ChampionRaidStage.Spawn at = spawns.get(Util.getRandom(spawns.size() - 1));
            int variant = Math.min(2 + def.bossIndex(run.mission), mobs.length - 1);
            Mob boss = field.spawnMob(mobs[variant], at.x(), at.y(), false, -1);
            if (boss != null) {
                run.bossMobs.add(boss);
            }
            c.write(ContentPacket.championRaidField(ChampionRaidField.bossStart()));
            c.write(ContentPacket.championRaidField(ChampionRaidField.spawnPoints(List.of(at.name()))));
        }
        c.write(ContentPacket.championRaidField(ChampionRaidField.mission(kind, run.mission, run.goal)));
        if (run.mission == 0) {
            c.write(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz(START_EFFECT, 0)));
            c.write(FieldPacket.fieldEffect(FieldEffect.playSound(START_SOUND, 0)));
        }
        c.write(ContentPacket.championRaidField(ChampionRaidField.score(run.score)));
        if (run.huntMobs.isEmpty() && run.bossMobs.isEmpty()) {
            log.error("Champion Raid stage {} mission {}: none of its monsters could be spawned in {}", run.stage + 1,
                    run.mission + 1, field.getId());
            addScore(run, run.goal);
            missionDone(run);
        }
    }

    private static void spawnHunt(Run run, Field field, ChampionRaidStage.Spawn at, int templateId) {
        Mob mob = field.spawnMob(templateId, at.x(), at.y(), false, -1);
        if (mob != null) {
            run.huntMobs.put(mob, at);
        }
    }

    private static boolean isBrute(Run run, int templateId) {
        return templateId == MOBS.get()[run.stage][1];
    }

    private static void onMobDeath(Run run, Mob mob) {
        synchronized (run) {
            if (run.state == State.ENDED) {
                return;
            }
            ChampionRaidStage.Spawn at = run.huntMobs.remove(mob);
            if (at != null) {
                run.respawns.add(at, mob.getTemplateId(), System.currentTimeMillis());
                if (run.missionOn) {
                    addScore(run, ChampionRaidStage.of(run.stage).huntScore(run.score, run.goal,
                            isBrute(run, mob.getTemplateId())));
                } else if (run.state == State.FINISHED) {
                    addScore(run, ChampionRaidStage.of(run.stage).huntScore(run.score, Integer.MAX_VALUE,
                            isBrute(run, mob.getTemplateId())));
                }
            } else if (run.bossMobs.remove(mob) && run.missionOn) {
                addScore(run, run.goal);
            }
            if (run.missionOn && run.score >= run.goal) {
                missionDone(run);
            }
        }
    }

    /** A boss's lost HP fills the first half of its mission. */
    private static void onBossDamaged(Run run, Mob mob) {
        synchronized (run) {
            if (!run.missionOn || !run.bossMobs.contains(mob)) {
                return;
            }
            int s = ChampionRaidStage.of(run.stage).bossScore(run.missionStart, mob.getMaxHp() - mob.getHp(),
                    mob.getMaxHp());
            if (s > run.score) {
                addScore(run, s);
            }
        }
    }

    private static void addScore(Run run, int score) {
        run.score = score;
        current(run).write(ContentPacket.championRaidField(ChampionRaidField.score(score)));
    }

    /**
     * Drops the mission's monsters that are no longer in its field, however they left: a monster gone without the
     * raid hearing of its death would hold the stage forever, with nothing left to fight and the portal shut.
     *
     * @return the monsters dropped
     */
    static List<Mob> dropGone(Collection<Mob> missionMobs, Field field) {
        List<Mob> gone = new ArrayList<>();
        for (Mob m : missionMobs) {
            if (m.isDead() || field.getLifeByObjectID(m.getObjectId()) != m) {
                gone.add(m);
            }
        }
        missionMobs.removeAll(gone);
        return gone;
    }

    /**
     * Every raid tick: killed hunt monsters come back at their point, hunt monsters gone unseen come back too, and a
     * boss gone unseen ends its mission.
     */
    private static void tickMission(Run run) {
        Field field = field(run);
        if (field == null) {
            return;
        }
        synchronized (run) {
            if (!run.missionOn && run.state != State.FINISHED) {
                return;
            }
            long now = System.currentTimeMillis();
            Map<Mob, ChampionRaidStage.Spawn> before = new HashMap<>(run.huntMobs);
            for (Mob m : dropGone(run.huntMobs.keySet(), field)) {
                log.warn("Champion Raid of {}: a stage {} hunt monster left unseen, it comes back", run.owner.getId(),
                        run.stage + 1);
                run.respawns.add(before.get(m), m.getTemplateId(), now);
            }
            for (ChampionRaidStage.Respawns.Death d : run.respawns.due(now)) {
                spawnHunt(run, field, d.spawn(), d.templateId());
            }
            if (run.missionOn && !dropGone(run.bossMobs, field).isEmpty() && run.bossMobs.isEmpty()) {
                log.warn("Champion Raid of {}: stage {} mission {} ended with its boss gone unseen", run.owner.getId(),
                        run.stage + 1, run.mission + 1);
                addScore(run, run.goal);
                missionDone(run);
            }
        }
    }

    /** Takes the mission's remaining monsters away, as GMS does when a mission or the raid ends. */
    private static void clearMobs(Run run) {
        Field field = field(run);
        List<Mob> left = new ArrayList<>(run.huntMobs.keySet());
        left.addAll(run.bossMobs);
        run.huntMobs.clear();
        run.bossMobs.clear();
        if (field == null) {
            return;
        }
        for (Mob mob : left) {
            if (field.getLifeByObjectID(mob.getObjectId()) == mob) {
                field.removeLife(mob.getObjectId());
                field.broadcastPacket(MobPool.leaveFieldCleared(mob.getObjectId()));
            }
        }
    }

    private static void missionDone(Run run) {
        if (!run.missionOn) {
            return;
        }
        ChampionRaidStage def = ChampionRaidStage.of(run.stage);
        boolean boss = def.kind(run.mission) == ChampionRaidStage.Kind.BOSS;
        run.missionOn = false;
        run.respawns.clear();
        clearMobs(run);
        run.mission++;
        int epoch = ++run.epoch;
        Char c = current(run);
        c.write(WvsContext.weatherEffectNotice(WeatherEffNoticeType.ChampionRaid,
                boss ? BOSS_CLEAR_NOTICE : HUNT_CLEAR_NOTICE, boss ? BOSS_NOTICE_MS : NOTICE_MS));
        boolean stageDone = run.mission >= def.missionCount();
        pause(run, stageDone ? STAGE_CLEAR_PAUSE_MS : MISSION_CLEAR_PAUSE_MS);
        c.write(ContentPacket.championRaidField(ChampionRaidField.missionClear()));
        if (!stageDone) {
            scheduleMission(run, epoch, NEXT_MISSION_MS);
            return;
        }
        run.state = State.CLEARED;
        c.write(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz(CLEAR_EFFECT, 0)));
        c.write(FieldPacket.fieldEffect(FieldEffect.playSound(CLEAR_SOUND, 0)));
        if (run.stage + 1 >= STAGES.length) {
            EventManager.addEvent(() -> end(run, true), FINISH_TO_EXIT_MS);
        }
    }

    /** Portal next_championRai. */
    public static void nextStage(Char chr) {
        Run run = runsByClient.get(chr.getClient());
        if (run == null || run.state != State.CLEARED || run.stage + 1 >= STAGES.length) {
            chr.chatMessage("The portal opens once every mission of this stage is done.");
            chr.dispose();
            return;
        }
        Field next = run.instance.getField(STAGES[run.stage + 1]);
        if (next == null) {
            chr.dispose();
            return;
        }
        synchronized (run) {
            current(run).warp(next);
            run.state = State.FIGHT;
            beginStage(run, run.stage + 1);
        }
    }

    /** Every Champion's time is used up: the finish effect, and out a few seconds later. */
    private static void finish(Run run) {
        synchronized (run) {
            if (run.state == State.FINISHED || run.state == State.ENDED) {
                return;
            }
            settleTime(run);
            run.state = State.FINISHED;
            run.missionOn = false;
            run.epoch++;
            clearMobs(run);
            Char c = current(run);
            c.write(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz(FINISH_EFFECT, 0)));
            c.write(FieldPacket.fieldEffect(FieldEffect.playSound(FINISH_SOUND, 0)));
        }
        EventManager.addEvent(() -> end(run, true), FINISH_TO_EXIT_MS);
    }

    // ------------------------------------------------------------------------------------------------ time and tags

    private static void settleTime(Run run) {
        long now = System.currentTimeMillis();
        Member a = run.active;
        long from = Math.max(run.activeSince, run.pausedUntil);
        if (a != null && (run.state == State.FIGHT || run.state == State.CLEARED) && now > from) {
            a.remainingMs = (int) Math.max(0, a.remainingMs - (now - from));
        }
        run.activeSince = now;
    }

    private static void tick(Run run) {
        try {
            if (run.state == State.ENDED) {
                return;
            }
            Char c = current(run);
            if (c.getClient() != run.client || c.getField() == null || c.getInstance() != run.instance) {
                end(run, false);
                return;
            }
            if (run.state == State.SETUP) {
                return;
            }
            tickMission(run);
            if (run.state != State.FIGHT && run.state != State.CLEARED) {
                return;
            }
            settleTime(run);
            Member a = run.active;
            if (a == null || a.remainingMs > 0) {
                run.outSince = 0;
                return;
            }
            Member next = run.mostTime(a);
            // the client tags (or ends the raid) by itself when the time runs out; if it doesn't, the server does
            long now = System.currentTimeMillis();
            if (run.outSince == 0) {
                run.outSince = now;
            } else if (now - run.outSince > TAG_COOLDOWN_MS) {
                if (next == null) {
                    finish(run);
                } else {
                    tag(run, next, true);
                }
            }
        } catch (Exception e) {
            log.error("Champion Raid tick failed", e);
        }
    }

    /** UNION_CHAMPION_RAID_REQUEST 1154 */
    public static void handleRequest(Char chr, InPacket in) {
        Run run = runsByClient.get(chr.getClient());
        int type = in.decodeInt();
        if (run == null) {
            chr.dispose();
            return;
        }
        if (type == 1) {
            int slot = in.decodeInt();
            boolean forced = in.getUnreadAmount() > 0 && in.decodeByte() != 0;
            boolean playing = run.state == State.FIGHT || run.state == State.CLEARED;
            if (slot == -1 && playing) {
                settleTime(run);
                if (run.mostTime(null) == null) {
                    finish(run);
                }
                chr.dispose();
                return;
            }
            Member m = run.bySlot(slot);
            if (m == null || m == run.active || !playing) {
                chr.dispose();
                return;
            }
            settleTime(run);
            if (m.remainingMs <= 0) {
                chr.write(ContentPacket.championRaidResult(ChampionRaidResult.timeOver(slot)));
                chr.dispose();
                return;
            }
            if (!forced && System.currentTimeMillis() - run.lastTag < TAG_COOLDOWN_MS) {
                chr.dispose();
                return;
            }
            tag(run, m, forced);
        } else {
            chr.dispose();
        }
    }

    private static synchronized void tag(Run run, Member to, boolean forced) {
        if (run.state == State.ENDED || to == run.active) {
            return;
        }
        settleTime(run);
        Member from = run.active;
        if (from != null && from.remainingMs <= 0) {
            from.chr.write(ContentPacket.championRaidResult(ChampionRaidResult.timeOver(from.slot)));
        }
        swapTo(run, to);
        if (from != null && from.remainingMs <= 0) {
            saveChampion(run, from);
        }
        Char c = to.chr;
        c.write(ContentPacket.championRaidResult(ChampionRaidResult.swap(to.slot, ++run.swaps)));
        c.write(ContentPacket.championRaidResult(ChampionRaidResult.swapDone()));
        c.heal(c.getMaxHP(), false, true);
        c.healMP(c.getMaxMP());
        c.dispose();
        run.lastTag = System.currentTimeMillis();
        run.activeSince = run.lastTag;
        run.outSince = 0;
    }

    /** Moves the session from the active character to another squad member (no packets about the swap itself). */
    static void swapTo(Run run, Member to) {
        Char from = current(run);
        Char next = to.chr;
        if (from == next) {
            run.active = to;
            return;
        }
        Field field = from.getField();
        Position pos = from.getPosition() == null ? new Position(0, 0) : from.getPosition().deepCopy();
        from.removeLifesFromCurrentField();
        from.getTemporaryStatManager().removeAllStats();
        if (from != run.owner) {
            from.setOnlineSilently(false);
            if (from.getJobHandler() != null) {
                from.getJobHandler().stopTimers();
            }
        }

        takeOver(next, run.client, run.owner.getUser(), run.owner.getAccount());
        next.continueSessionOf(from);
        User user = next.getUser();
        Account acc = next.getAccount();
        if (field != null) {
            field.getChars().remove(from);
            next.setField(field);
            next.setPosition(pos);
            if (!field.getChars().contains(next)) {
                field.getChars().add(next);
            }
            for (Map.Entry<Life, Char> e : new HashMap<>(field.getLifeToControllers()).entrySet()) {
                if (e.getValue() == from) {
                    field.putLifeController(e.getKey(), next);
                }
            }
            handOverDamage(field, from, next);
        }
        run.instance.getChars().remove(from);
        if (!run.instance.getChars().contains(next)) {
            run.instance.getChars().add(next);
        }
        next.setInstance(run.instance);
        if (from != run.owner) {
            from.setInstance(null);
        }
        to.played = true;
        run.client.setChr(next);
        if (user != null) {
            user.setCurrentChr(next);
        }
        if (acc != null) {
            acc.setCurrentChr(next);
        }
        run.active = to;
    }

    /**
     * The tagged champion plays on the owner's session: a champion that was not logged in this session is online from
     * now on, or its first attack or skill is refused as an offline character's and the player is sent to the title.
     */
    static void takeOver(Char next, Client client, User user, Account acc) {
        boolean wasOnline = next.isOnline();
        next.setClient(client);
        next.setUser(user);
        next.setAccount(acc);
        next.setOnlineSilently(true);
        if (next.getJobHandler() == null) {
            next.setJobHandler(JobManager.getJobById(next.getJob(), next));
        }
        if (!wasOnline) {
            // what the login works out before SET_FIELD: its gear's star force and its passives' stats (buff and
            // summon time, MP cost, drop rate...) count from the tag on
            next.initEquips();
            next.initBaseStats();
        }
    }

    // ------------------------------------------------------------------------------------------------ end

    /** Back to the owner (server side and on the client), score into coins, out to the exit. */
    private static synchronized void end(Run run, boolean warp) {
        if (run.state == State.ENDED) {
            return;
        }
        settleTime(run);
        run.state = State.ENDED;
        if (run.tick != null) {
            run.tick.cancel(false);
        }
        if (run.setup != null) {
            run.setup.cancel(false);
        }
        runsByOwner.remove(run.owner.getId());
        runsByClient.remove(run.client);
        unregister(run);
        Char owner = run.owner;
        try {
            Char cur = current(run);
            if (cur != owner) {
                Member ownerMember = null;
                for (Member m : run.members) {
                    if (m.chr == owner) {
                        ownerMember = m;
                    }
                }
                swapTo(run, ownerMember != null ? ownerMember : new Member(-1, owner));
            }
            for (Member m : run.members) {
                if (m.chr != owner) {
                    m.chr.getAvatarData().getCharacterStat().setPosMap(m.posMap);
                    m.chr.setInstance(null);
                    m.chr.setClient(null);
                    m.chr.setOnlineSilently(false);
                    if (m.chr.getJobHandler() != null) {
                        m.chr.getJobHandler().stopTimers();
                    }
                }
            }
            for (Member m : run.members) {
                saveChampion(run, m);
            }
        } catch (Exception e) {
            log.error("Champion Raid end failed for " + owner.getName(), e);
        }
        if (warp && owner.getInstance() == run.instance && owner.getClient() != null) {
            owner.heal(owner.getMaxHP(), false, true);
            owner.getScriptManager().warpInstanceOut(EXIT, 0);
        }
        if (run.started) {
            try {
                owner.write(ContentPacket.championRaidResult(ChampionRaidResult.swap(-1, ++run.swaps)));
                owner.write(ContentPacket.championRaidResult(ChampionRaidResult.swapDone()));
                reward(owner, run.score);
            } catch (Exception e) {
                log.error("Champion Raid reward failed for " + owner.getName(), e);
            }
        }
    }

    /**
     * The raid stages' exit button (Etc.wz ExitButton, field type 409: "Do you want to leave the Champion Raid?"; the
     * client sends SPECIAL_GAME_EXIT): the run ends as when time runs out - back to the owner, the score so far into
     * coins - and out to the stages' returnMap. False when the character is not in a raid stage.
     */
    public static boolean leave(Char chr) {
        if (chr == null || !isRaidField(chr.getFieldID())) {
            return false;
        }
        Run run = runsByClient.get(chr.getClient());
        if (run != null) {
            end(run, true);
            return true;
        }
        if (chr.getInstance() == null) {
            return false;
        }
        chr.getScriptManager().warpInstanceOut(EXIT, 0);
        return true;
    }

    /** Before a logout: the session's character goes back to the owner so the owner is the one saved and removed. */
    public static Char onDisconnect(Char chr) {
        if (chr == null) {
            return null;
        }
        Run run = runsByClient.get(chr.getClient());
        if (run == null) {
            return chr;
        }
        end(run, false);
        return run.owner;
    }

    // ------------------------------------------------------------------------------------------------ coins

    /**
     * An account's Champion Coins: this month's (with the month's best score) and the ones left over from last month.
     * As on GMS v272, coins left at the month's end are kept until the 7th of the next month (they're gone from
     * midnight on the 8th). Champion's Renown (skill 80003840), which spends them, is not built.
     */
    public record Coins(String month, int best, int coins, String carryMonth, int carry) {
        /** Coins left over from last month stay usable up to this day of the month. */
        public static final int CARRY_LAST_DAY = 7;
        private static final DateTimeFormatter EXPIRE = DateTimeFormatter.ofPattern("yy/MM/dd/HH/mm");

        public static String monthOf(LocalDate day) {
            return String.format("%04d-%02d", day.getYear(), day.getMonthValue());
        }

        /** What the stored rows (either may be null) are worth on this day: a new month moves the coins to the carry. */
        public static Coins on(Coins stored, LocalDate today) {
            String month = monthOf(today);
            boolean carryDays = today.getDayOfMonth() <= CARRY_LAST_DAY;
            if (stored == null) {
                return new Coins(month, 0, 0, month, 0);
            }
            if (month.equals(stored.month)) {
                int carry = carryDays && month.equals(stored.carryMonth) ? stored.carry : 0;
                return new Coins(month, stored.best, stored.coins, month, carry);
            }
            boolean lastMonth = monthOf(today.minusMonths(1)).equals(stored.month);
            return new Coins(month, 0, 0, month, carryDays && lastMonth ? Math.max(0, stored.coins) : 0);
        }

        /** This month's coins and the carried-over ones, as the client shows them. */
        public int usable() {
            return coins + carry;
        }

        /** A better score than this month's best adds the difference. */
        public Coins withScore(int score) {
            int gain = Math.max(0, score - best);
            return new Coins(month, Math.max(best, score), coins + gain, carryMonth, carry);
        }

        /** Spent from the carried-over coins first; null when there aren't enough. */
        public Coins spend(int amount) {
            if (amount <= 0 || usable() < amount) {
                return null;
            }
            int fromCarry = Math.min(carry, amount);
            return new Coins(month, best, coins - (amount - fromCarry), carryMonth, carry - fromCarry);
        }

        /** When the carried-over coins expire, in the client's quest-record time form (midnight on the 8th). */
        public String carryExpire() {
            LocalDate first = LocalDate.parse(month + "-01");
            return first.withDayOfMonth(CARRY_LAST_DAY + 1).atStartOfDay().format(EXPIRE);
        }

        /**
         * Champion Coins on the client: quest-ex 505005 point, and carryPoint with carryExpire while carried-over
         * coins are left (the v272 client adds carryPoint to point until carryExpire passes).
         */
        public void writeTo(Quest q) {
            q.setProperty("point", coins);
            if (carry > 0) {
                q.setProperty("carryPoint", carry);
                q.setProperty("carryExpire", carryExpire());
            } else {
                q.removeProperty("carryPoint");
                q.removeProperty("carryExpire");
            }
        }
    }

    /**
     * The account's champion_raid row: this month (month, best, coins) and the coins carried over from last month
     * (carry_coins, usable in carry_month).
     */
    private static Coins record(Account acc) {
        Coins stored = null;
        for (Map<String, Object> row : DatabaseManager.queryRows("SELECT month AS m, best AS b, coins AS c, "
                + "carry_coins AS cc, carry_month AS cm FROM champion_raid WHERE accid = ?", acc.getId())) {
            Number carry = (Number) row.get("cc");
            stored = new Coins((String) row.get("m"), ((Number) row.get("b")).intValue(),
                    ((Number) row.get("c")).intValue(), (String) row.get("cm"), carry == null ? 0 : carry.intValue());
        }
        return Coins.on(stored, ResetClock.today());
    }

    private static void saveRecord(Account acc, Coins c) {
        DatabaseManager.executeQuery("INSERT INTO champion_raid (accid, month, best, coins, carry_coins, carry_month) "
                + "VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE month = VALUES(month), best = VALUES(best), "
                + "coins = VALUES(coins), carry_coins = VALUES(carry_coins), carry_month = VALUES(carry_month)",
                acc.getId(), c.month(), c.best(), c.coins(), c.carry(), c.carry() > 0 ? c.carryMonth() : null);
    }

    /** Champion Coins the account can use now: this month's and the carried-over ones. */
    public static int getCoins(Account acc) {
        return acc == null ? 0 : record(acc).usable();
    }

    /** Champion Coins on the client (quest-ex 505005 point, carryPoint, carryExpire). */
    public static void sendCoins(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return;
        }
        sendCoins(chr, record(chr.getAccount()));
    }

    private static void sendCoins(Char chr, Coins coins) {
        Quest q = chr.getQuestManager().getOrCreateQuestById(COIN_QUEST);
        coins.writeTo(q);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    /** Only a better score than this month's best adds coins (the difference). */
    private static void reward(Char owner, int score) {
        Account acc = owner.getAccount();
        Coins before;
        Coins after;
        synchronized (COIN_LOCK) {
            before = record(acc);
            after = before.withScore(score);
            saveRecord(acc, after);
        }
        sendCoins(owner, after);
        int gain = after.coins() - before.coins();
        owner.chatMessage(ChatType.SystemNotice, gain > 0
                ? String.format("[Champion Raid] Score %,d: %,d Champion Coins (best this month: %,d).", score, gain,
                after.best())
                : String.format("[Champion Raid] Score %,d. Beat this month's best of %,d for more Champion Coins.",
                score, before.best()));
    }

    /** Spends coins, the carried-over ones first; Champion's Renown would call it, and it is not built yet. */
    public static boolean spendCoins(Char chr, int amount) {
        Account acc = chr.getAccount();
        Coins after;
        synchronized (COIN_LOCK) {
            after = record(acc).spend(amount);
            if (after == null) {
                return false;
            }
            saveRecord(acc, after);
        }
        sendCoins(chr, after);
        return true;
    }

    /**
     * Saves a champion other than the owner that played on the owner's session (its loot, EXP and the rest, as a
     * logout saves), unless another copy of that character is logged in, whose progress the save would overwrite.
     */
    static void saveChampion(Run run, Member m) {
        if (m == null || !m.played || m.chr == run.owner) {
            return;
        }
        World world = run.client == null ? null : run.client.getWorld();
        Char online = world == null ? null : world.getCharByID(m.chr.getId());
        if (online != null && online != m.chr) {
            log.warn("Champion Raid of {}: champion {} is logged in elsewhere, the raid's copy is not saved",
                    run.owner.getId(), m.chr.getId());
            return;
        }
        try {
            championSave.accept(m.chr);
        } catch (RuntimeException e) {
            log.error("Champion Raid of " + run.owner.getId() + ": saving champion " + m.chr.getId() + " failed", e);
        }
    }

    private static void saveNow(Char chr) {
        CharDao dao = (CharDao) SworDaoFactory.getByClass(Char.class);
        if (SaveRetry.run("Champion Raid", chr.getName() + " (" + chr.getId() + ")",
                () -> dao.saveOrUpdate(chr.getAccount(), chr))) {
            log.info("Champion Raid: champion {} ({}) saved", chr.getName(), chr.getId());
        }
    }

    private static void notice(Char chr, String msg) {
        chr.chatMessage(ChatType.SystemNotice, "[Champion Raid] " + msg);
    }

    private static final class Helper extends InstanceHelper {
        private final Run run;

        Helper(Run run) {
            this.run = run;
        }

        @Override
        protected void startStage(int stageNumber) {
        }

        @Override
        public void onMobDeath(Field field, Mob mob) {
            ChampionRaid.onMobDeath(run, mob);
        }

        @Override
        public void onMobDamaged(Mob mob, Char dealer, long damage) {
            ChampionRaid.onBossDamaged(run, mob);
        }

        @Override
        public void onChrDeath(Char chr) {
            if ((run.state != State.FIGHT && run.state != State.CLEARED) || chr != current(run)) {
                return;
            }
            Member a = run.active;
            chr.heal(chr.getMaxHP(), false, true);
            if (a != null) {
                a.remainingMs = 0;
                chr.write(ContentPacket.championRaidResult(ChampionRaidResult.timeOver(a.slot)));
            }
            Member next = run.mostTime(a);
            if (next == null) {
                finish(run);
            } else {
                tag(run, next, true);
            }
        }

        @Override
        public void onInstanceCleared(Instance instance) {
            end(run, false);
        }
    }
}
