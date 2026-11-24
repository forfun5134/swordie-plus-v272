package net.swordie.ms.life.mob.boss.papulatus;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.ReactorPool;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.field.PapulatusFieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.Reactor;
import net.swordie.ms.life.drop.DropInfo;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.life.mob.skill.MobSkillStat;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;

/**
 * Papulatus's seal time, "11:59 Mission" (MobSkill 241 level 7, cast by the clock at 20% HP), as GMS v272 Chaos runs
 * it (2016 Channel 1 20:31:34-20:32:35, lost with 3 seals; 4.txt 17:46:50-17:47:50, won with 5).
 * <p>
 * The clock stops, the alarm and the lasers go quiet, and the clock face opens for 60 seconds with its hands at 11:57.
 * The face has 6 pieces of 2 hours each. Darkstars come out of the map's spawn points and drop Time Travel Items, which
 * move the hands on when picked up; touching the Dimensional Portal seals the piece the hands are on and closes the
 * next Dimensional Crack. When the time is up the clock goes back to its fight, and unless every crack is closed it
 * heals to full.
 */
public final class PapulatusSealTime {

    public static final int MISSION_LEVEL = 7;
    /** Field property: the alarm and laser schedule's generation; a callback from an older one does nothing. */
    public static final String CYCLE_PROPERTY = "PapulatusCycle";
    static final String PROPERTY = "PapulatusSealTime";
    static final String PHASE_PROPERTY = "Phase";
    static final int SPAWN_PHASE = 2;
    static final int FIGHT_PHASE = 1;

    static final int SECONDS = 60;
    static final int PIECES = 6;
    static final int MINUTES_PER_PIECE = 120;
    static final int MINUTES_ON_FACE = 12 * 60;
    static final int MAX_PIECE_TYPE = 3;
    static final int START_HOUR = 11;
    static final int START_MINUTE = 57;
    /** The cracks in the order GMS closes them (its Chaos map has no 2208006). */
    static final int[] CRACKS = {2208005, 2208007, 2208008, 2208009, 2208010};
    static final int PORTAL = 2208011;
    static final byte CRACK_OPEN = 0;
    static final byte CRACK_CLOSED = 1;
    static final byte PORTAL_IDLE = 0;
    static final byte PORTAL_OPEN = 1;
    static final byte PORTAL_SEALED = 2;

    static final int LOW_DARKSTAR = 8500003;
    static final int HIGH_DARKSTAR = 8500004;
    static final int TICK_TOCK = 8500007;
    /** Time Travel Items 1-6: +10 min, +30 min, +50 min, +2 h, +4 h, +9 h (scripts/item/consume_2437659-64). */
    static final int[] TIME_TRAVEL_ITEMS = {2437659, 2437660, 2437661, 2437662, 2437663, 2437664};
    /** GMS: 57 of 70 Darkstars killed dropped one (2016 Channel 1). */
    static final int DROP_PERCENT = 80;

    static final int WEATHER_ITEM = 5120177;
    static final int WEATHER_SECONDS = 4;
    static final long WEATHER_CLEAR_MS = 4000;
    static final String START_NOTICE = "The Dimensional Crack must be sealed to prevent Papulatus from time traveling.";
    static final String SEALED_NOTICE = "The Dimensional Crack has been sealed.";
    static final String MOVED_NOTICE = "Papulatus's Clock is moving. Seal time through the Dimensional Portal.";
    static final String END_NOTICE = "Papulatus is trying to use dimensional warping to recover HP.";
    static final String MOVING = "Papulatus's Clock is moving.";
    static final String CANNOT_MOVE = "You cannot move Papulatus's Clock right now.";

    private final Field field;
    private final Mob clock;
    private final int[] pieceTypes;
    private final boolean[] sealed = new boolean[PIECES];
    private int minutes;
    private int cracksClosed;
    private int absorbed;
    private boolean over;
    private ScheduledFuture<?> weatherClear;

    PapulatusSealTime(Field field, Mob clock, int hour, int minute, int[] pieceTypes) {
        this.field = field;
        this.clock = clock;
        this.minutes = hour * 60 + minute;
        this.pieceTypes = pieceTypes;
    }

    /** The clock casts 11:59 Mission: once per clock (the level is summonOnce in Skill.wz). */
    public static void start(Mob clock, MobSkillInfo msi, Field field) {
        if (field == null || clock == null || of(field) != null) {
            return;
        }
        clock.addBlockedSkill(MobSkillID.PapulatusSkill, MISSION_LEVEL);
        int[] types = new int[PIECES];
        for (int i = 0; i < PIECES; i++) {
            types[i] = 1 + Util.getRandom(MAX_PIECE_TYPE - 1);
        }
        int hour = msi == null ? START_HOUR : msi.getSkillStatIntValue(MobSkillStat.x);
        int minute = msi == null ? START_MINUTE : msi.getSkillStatIntValue(MobSkillStat.y);
        var sealTime = new PapulatusSealTime(field, clock, hour, minute, types);
        field.setProperty(PROPERTY, sealTime);
        sealTime.begin();
    }

    /** The seal time running in this field, or null. */
    public static PapulatusSealTime of(Field field) {
        Object o = field == null ? null : field.getProperty(PROPERTY);
        if (!(o instanceof PapulatusSealTime sealTime)) {
            return null;
        }
        synchronized (sealTime) {
            return sealTime.over || !field.getMobs().contains(sealTime.clock) ? null : sealTime;
        }
    }

    /** The piece of the face the hands point at, {@code minutes} past 12:00. */
    static int pieceAt(int minutes) {
        return Math.floorMod(minutes, MINUTES_ON_FACE) / MINUTES_PER_PIECE;
    }

    synchronized int piece() {
        return pieceAt(minutes);
    }

    synchronized boolean[] sealed() {
        return sealed.clone();
    }

    synchronized int cracksClosed() {
        return cracksClosed;
    }

    synchronized boolean isOver() {
        return over;
    }

    private boolean won() {
        return cracksClosed >= CRACKS.length;
    }

    synchronized void begin() {
        field.getScriptManager().pausePapulatusCycles(clock.getTemplateId());
        setReactors(CRACKS, CRACK_OPEN);
        setReactor(PORTAL, sealed[piece()] ? PORTAL_SEALED : PORTAL_OPEN);
        absorb(TICK_TOCK);
        notice(START_NOTICE, false);
        field.broadcastPacket(MobPool.freezeEffect(clock));
        clock.getTemporaryStat().addStatOptions(MobStat.AfterImage, missionStat());
        field.broadcastPacket(clock.getTemporaryStat().statSetPacket((short) 0));
        field.broadcastPacket(PapulatusFieldPacket.papulatusClock(
                PapulatusClock.start(SECONDS, minutes / 60, minutes % 60, pieceTypes, sealed)));
        field.setProperty(PHASE_PROPERTY, SPAWN_PHASE);
        field.setNoRespawn(BossConstants.PAPULATUS_OTHERWORLD);
        field.addEvent(EventManager.addEvent(() -> end(true), SECONDS * 1000L));
    }

    /** The clock's AfterImage stat while the seal time runs: GMS sends n 1, r 241 level 7, t 0. */
    static Option missionStat() {
        Option o = new Option();
        o.nOption = 1;
        o.rOption = MobSkillID.PapulatusSkill.getVal() | (MISSION_LEVEL << 16);
        o.slv = MISSION_LEVEL;
        o.tOption = 0;
        return o;
    }

    /** A Time Travel Item picked up: the hands move on, and the portal opens if the piece they reach is unsealed. */
    public static void moveHands(Char chr, int hours, int minutes) {
        var sealTime = of(chr.getField());
        if (sealTime == null) {
            chr.write(WvsContext.message(MessagePacket.systemMessage(CANNOT_MOVE)));
            return;
        }
        sealTime.move(hours, minutes);
    }

    synchronized void move(int hours, int addMinutes) {
        if (over) {
            return;
        }
        minutes += hours * 60 + addMinutes;
        field.broadcastPacket(PapulatusFieldPacket.papulatusClock(PapulatusClock.move(hours, addMinutes)));
        field.broadcastPacket(WvsContext.message(MessagePacket.systemMessage(MOVING)));
        if (sealed[piece()]) {
            setReactor(PORTAL, PORTAL_SEALED);
        } else {
            notice(MOVED_NOTICE, true);
            setReactor(PORTAL, PORTAL_OPEN);
        }
    }

    /** The Dimensional Portal (papulatusBlock) touched: seals the piece the hands are on; false if there is none. */
    public static boolean seal(Char chr) {
        var sealTime = of(chr.getField());
        return sealTime != null && sealTime.sealPiece();
    }

    synchronized boolean sealPiece() {
        int piece = piece();
        if (over || sealed[piece]) {
            return false;
        }
        sealed[piece] = true;
        field.broadcastPacket(PapulatusFieldPacket.papulatusClock(PapulatusClock.pieces(pieceTypes, sealed)));
        if (cracksClosed < CRACKS.length) {
            setReactor(CRACKS[cracksClosed], CRACK_CLOSED);
            cracksClosed++;
        }
        setReactor(PORTAL, PORTAL_SEALED);
        notice(SEALED_NOTICE, true);
        return true;
    }

    /**
     * The time is up (or the clock fell): every crack closes again, the Darkstars are drawn into the clock and the
     * fight goes on; a clock that is still up heals to full unless every crack was closed.
     */
    synchronized void end(boolean clockAlive) {
        if (over) {
            return;
        }
        over = true;
        boolean won = won();
        if (won || !clockAlive) {
            field.broadcastPacket(PapulatusFieldPacket.papulatusClock(PapulatusClock.off()));
        }
        setReactors(CRACKS, CRACK_CLOSED);
        setReactor(PORTAL, PORTAL_IDLE);
        field.setProperty(PHASE_PROPERTY, FIGHT_PHASE);
        field.allowRespawn(BossConstants.PAPULATUS_OTHERWORLD);
        absorb(LOW_DARKSTAR, HIGH_DARKSTAR);
        notice(END_NOTICE, false);
        field.getScriptManager().resumePapulatusCycles();
        if (!clockAlive) {
            return;
        }
        clock.getTemporaryStat().removeMobStat(MobStat.AfterImage);
        if (!won && clock.getHp() > 0 && clock.getHp() < clock.getMaxHp()) {
            long heal = clock.getMaxHp() - clock.getHp();
            clock.setHp(clock.getMaxHp());
            clock.sendHpUpdate();
            field.broadcastPacket(MobPool.healed(clock, heal));
        }
    }

    /** A Darkstar out during the seal time carries one Time Travel Item, most of the time. */
    public static void onMobSpawn(Field field, Mob mob) {
        if ((mob.getTemplateId() != LOW_DARKSTAR && mob.getTemplateId() != HIGH_DARKSTAR) || of(field) == null) {
            return;
        }
        Set<DropInfo> drops = new HashSet<>();
        if (Util.succeedProp(DROP_PERCENT)) {
            int item = TIME_TRAVEL_ITEMS[Util.getRandom(TIME_TRAVEL_ITEMS.length - 1)];
            drops.add(new DropInfo(item, GameConstants.MAX_DROP_CHANCE, 1, 1));
        }
        mob.setDrops(drops);
    }

    /** The clock fell during the seal time: it ends there, without the heal. */
    public static void onMobDeath(Field field, Mob mob) {
        Object o = field == null ? null : field.getProperty(PROPERTY);
        if (o instanceof PapulatusSealTime sealTime && sealTime.clock == mob) {
            sealTime.end(false);
        }
    }

    private void absorb(int... templateIds) {
        Set<Integer> ids = new HashSet<>();
        for (int id : templateIds) {
            ids.add(id);
        }
        List<Mob> taken = new ArrayList<>();
        for (Mob mob : field.getMobs()) {
            if (ids.contains(mob.getTemplateId())) {
                taken.add(mob);
            }
        }
        for (Mob mob : taken) {
            field.broadcastPacket(PapulatusFieldPacket.mobAbsorbed(absorbed++, mob.getObjectId()));
            Char controller = field.getLifeToControllers().get(mob);
            if (controller != null) {
                controller.write(MobPool.changeController(mob, false, false));
            }
            field.removeLife(mob.getObjectId());
            field.broadcastPacket(MobPool.leaveFieldCleared(mob.getObjectId()));
        }
    }

    private void notice(String message, boolean flag) {
        field.broadcastPacket(FieldPacket.removeBlowWeather());
        field.broadcastPacket(FieldPacket.blowWeather(WEATHER_ITEM, message, WEATHER_SECONDS, flag));
        if (weatherClear != null) {
            weatherClear.cancel(false);
        }
        weatherClear = EventManager.addEvent(() -> field.broadcastPacket(FieldPacket.removeBlowWeather()), WEATHER_CLEAR_MS);
    }

    private void setReactors(int[] templateIds, byte state) {
        for (int id : templateIds) {
            setReactor(id, state);
        }
    }

    private void setReactor(int templateId, byte state) {
        for (Reactor reactor : field.getReactors()) {
            if (reactor.getTemplateId() == templateId) {
                reactor.setState(state);
                field.broadcastPacket(ReactorPool.reactorChangeState(reactor, (short) 0, 0));
            }
        }
    }
}
