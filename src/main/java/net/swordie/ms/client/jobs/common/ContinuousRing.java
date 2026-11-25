package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.ItemSkill;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.world.field.Field;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static net.swordie.ms.client.character.skills.SkillStat.indieBDR;
import static net.swordie.ms.client.character.skills.SkillStat.indieMadR;
import static net.swordie.ms.client.character.skills.SkillStat.indiePadR;
import static net.swordie.ms.client.character.skills.SkillStat.time;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * The Continuous Ring (item skill 80003341), worn in any ring slot. Equipping it or logging in with it starts its
 * preparation (the skill's time); once ready, every skill the client reports gives 80003342's stats at the ring's level.
 * The preparation clock runs only outside boss fights: a boss waiting room makes the ring ready at once and stops the
 * clock until the character leaves the boss's instance, where it goes on from what was left. Once ready, the same clock
 * counts the time spent ready outside boss fights, which GMS sends as a negative time. The state outlives a channel
 * change, not a logout. The client holds it as CommonItemSkillContinuous: n 1 and explicit 0 while preparing (time
 * left), n 0 and explicit 1 while ready; it sends its request only while the explicit int is 1.
 */
public final class ContinuousRing {
    public static final int RING = 80003341;
    public static final int BUFF = 80003342;
    static final int PREPARING = 0;
    static final int READY = 1;
    /** The time GMS sends for a ring that has only just turned ready (-1 to -5 ms in its logs). */
    static final int JUST_READY = -1;
    /** The buff's attack and magic attack: GMS sends both at 0 with the data's stats. */
    private static final int BUFF_ATTACK = 0;
    private static final int BUFF_FLOATING = 1;

    private static final Map<Integer, State> STATES = new ConcurrentHashMap<>();

    private ContinuousRing() {
    }

    static final class State {
        private Char chr;
        private long left;
        private long since;
        private boolean ready;
        private boolean inBoss;
        private int generation;
        private ScheduledFuture<?> timer;

        State(Char chr, long left, long now) {
            this.chr = chr;
            this.left = left;
            this.since = now;
        }

        long clock(long now) {
            return since < 0 ? left : left - (now - since);
        }

        private void stopClock(long now) {
            left = clock(now);
            since = -1;
        }

        private void startClock(long now) {
            if (since < 0) {
                since = now;
            }
        }

        boolean isActive() {
            return ready || inBoss;
        }

        boolean isReady() {
            return ready;
        }

        boolean isInBoss() {
            return inBoss;
        }
    }

    /** The stat as GMS sends it for this state. */
    static Option option(State s, long now) {
        Option o = new Option();
        o.rOption = RING;
        o.setInMillis(true);
        synchronized (s) {
            if (s.isActive()) {
                o.xOption = READY;
                o.tOption = s.ready ? (int) Math.min(JUST_READY, s.clock(now)) : JUST_READY;
            } else {
                o.nOption = 1;
                o.xOption = PREPARING;
                o.tOption = (int) s.clock(now);
            }
        }
        return o;
    }

    static State state(Char chr) {
        return STATES.get(chr.getId());
    }

    static boolean givesRing(Equip equip) {
        EquipItemInfo ei = ItemData.getEquipInfoById(equip.getItemId());
        if (ei == null) {
            return false;
        }
        for (ItemSkill itemSkill : ei.getItemSkillsByEquipLv(equip.getItemLevel())) {
            if (itemSkill.getSkill() == RING) {
                return true;
            }
        }
        return false;
    }

    private static long prepMillis(int slv) {
        SkillInfo si = SkillData.getSkillInfoById(RING);
        return si == null ? 0 : TimeUnit.SECONDS.toMillis(si.getValue(time, slv));
    }

    /** The ring went on (after its skill): preparation from the full time. GMS sends it before the inventory move. */
    public static void onEquip(Char chr, Equip equip) {
        int slv = chr.getSkillLevel(RING);
        if (slv <= 0 || !givesRing(equip)) {
            return;
        }
        start(chr, prepMillis(slv), System.currentTimeMillis(), true);
    }

    static State start(Char chr, long prepMillis, long now, boolean send) {
        State old = STATES.remove(chr.getId());
        if (old != null) {
            cancel(old);
        }
        State s = new State(chr, prepMillis, now);
        STATES.put(chr.getId(), s);
        put(chr, s, now, send);
        schedule(s, now);
        return s;
    }

    /**
     * The ring comes off (before its skill goes): GMS keeps the stat with no skill and nothing set and sends nothing; the
     * client gets it so on its next boss waiting room.
     */
    public static void onUnequip(Char chr, Equip equip) {
        if (!givesRing(equip)) {
            return;
        }
        forget(chr);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm.hasStat(CommonItemSkillContinuous)) {
            Option o = tsm.getOption(CommonItemSkillContinuous);
            o.rOption = 0;
            o.nOption = 0;
            o.xOption = PREPARING;
            o.tOption = 0;
        }
    }

    public static void onLogout(Char chr) {
        forget(chr);
    }

    private static void forget(Char chr) {
        State s = STATES.remove(chr.getId());
        if (s != null) {
            cancel(s);
        }
    }

    /**
     * After SET_FIELD. Entering a boss waiting room readies the ring and stops its clock; leaving the boss's instance
     * starts the clock again and, while the ring still prepares, sends the time left. A login or channel change only
     * sets the stat: the client gets it with the rest of its buffs once the map has loaded.
     */
    public static void onFieldEnter(Char chr, boolean characterData) {
        Field field = chr.getField();
        boolean waitingRoom = field != null && FieldConstants.isBossWaitingRoom(field.getInfo());
        int slv = chr.getSkillLevel(RING);
        long now = System.currentTimeMillis();
        State s = state(chr);
        if (slv <= 0) {
            if (s != null) {
                forget(chr);
            }
            resendTakenOff(chr.getTemporaryStatManager(), waitingRoom && !characterData);
            return;
        }
        if (s == null) {
            s = start(chr, prepMillis(slv), now, false);
        }
        synchronized (s) {
            s.chr = chr;
        }
        enter(s, waitingRoom, chr.getInstance() != null, characterData, now);
    }

    private static void resendTakenOff(TemporaryStatManager tsm, boolean send) {
        if (!send || !tsm.hasStat(CommonItemSkillContinuous)) {
            return;
        }
        Option o = tsm.getOption(CommonItemSkillContinuous);
        if (o.rOption != 0) {
            return;
        }
        Option off = new Option();
        off.setInMillis(true);
        tsm.putCharacterStatValue(CommonItemSkillContinuous, off, true);
        tsm.sendSetStatPacket();
    }

    /** True when the client was sent the stat. */
    static boolean enter(State s, boolean waitingRoom, boolean instanced, boolean characterData, long now) {
        boolean send;
        Char chr;
        synchronized (s) {
            boolean wasBoss = s.inBoss;
            s.inBoss = waitingRoom || (wasBoss && instanced);
            if (s.inBoss) {
                s.stopClock(now);
            } else {
                s.startClock(now);
            }
            send = !characterData && (!wasBoss && s.inBoss || wasBoss && !s.inBoss && !s.ready);
            chr = s.chr;
        }
        if (characterData || send) {
            put(chr, s, now, send);
        }
        schedule(s, now);
        return send;
    }

    private static void put(Char chr, State s, long now, boolean send) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(CommonItemSkillContinuous, option(s, now), true);
        if (send) {
            tsm.sendSetStatPacket();
        }
    }

    private static void cancel(State s) {
        synchronized (s) {
            s.generation++;
            if (s.timer != null) {
                s.timer.cancel(false);
                s.timer = null;
            }
        }
    }

    private static void schedule(State s, long now) {
        int generation;
        long delay;
        synchronized (s) {
            s.generation++;
            if (s.timer != null) {
                s.timer.cancel(false);
                s.timer = null;
            }
            if (s.isActive()) {
                return;
            }
            generation = s.generation;
            delay = Math.max(0, s.clock(now));
        }
        ScheduledFuture<?> timer = EventManager.addEvent(() -> ready(s, generation, System.currentTimeMillis()), delay,
                TimeUnit.MILLISECONDS);
        synchronized (s) {
            if (s.generation == generation && !s.ready) {
                s.timer = timer;
            } else {
                timer.cancel(false);
            }
        }
    }

    /** The preparation ran out outside a boss fight: the ring is ready, and its clock counts on from zero. */
    static boolean ready(State s, int generation, long now) {
        Char chr;
        synchronized (s) {
            if (s.generation != generation || s.isActive()) {
                return false;
            }
            s.timer = null;
            s.ready = true;
            s.left = 0;
            s.since = now;
            chr = s.chr;
        }
        put(chr, s, now, true);
        return true;
    }

    static int generation(State s) {
        synchronized (s) {
            return s.generation;
        }
    }

    /** CONTINUOUS_RING_REQUEST: the client used a skill while the ring is ready. */
    public static void onRequest(Char chr, int ringSkill) {
        int slv = chr.getSkillLevel(RING);
        State s = state(chr);
        if (ringSkill != RING || slv <= 0 || s == null || !s.isActive()) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(BUFF);
        if (si == null) {
            return;
        }
        giveBuff(chr.getTemporaryStatManager(), si.getValue(indieBDR, slv), si.getValue(indiePadR, slv),
                si.getValue(indieMadR, slv), si.getValue(time, slv));
    }

    /** 80003342 as GMS gives it: always the data's time, not stretched by buff duration. */
    static void giveBuff(TemporaryStatManager tsm, int bossDamage, int attackR, int magicR, int seconds) {
        put(tsm, IndiePAD, BUFF_ATTACK, seconds);
        put(tsm, IndieMAD, BUFF_ATTACK, seconds);
        put(tsm, IndieBDR, bossDamage, seconds);
        put(tsm, IndiePADR, attackR, seconds);
        put(tsm, IndieMADR, magicR, seconds);
        put(tsm, IndieFloating, BUFF_FLOATING, seconds);
        tsm.sendSetStatPacket();
    }

    private static void put(TemporaryStatManager tsm, CharacterTemporaryStat cts, int value, int seconds) {
        tsm.putCharacterStatValue(cts, new Option(value, BUFF, seconds), true);
    }
}
