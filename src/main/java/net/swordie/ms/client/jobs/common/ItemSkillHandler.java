package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.util.Rect;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Created on 09/07/2021.
 *
 * @author Asura
 */
public class ItemSkillHandler implements ICommonSkillHandler {


    // Item Skill
    // Spawn totems (pendants): a summon that doesn't move; while it stands the map respawns faster (y%) and holds more
    // monsters (z%). The client gates the Monolith and Chains of Resentment on the field's ASkillMonolithManager.
    public static final int MONOLITH = 80011261; // Frenzy Totem
    public static final int CHAINS_OF_RESENTMENT = 80012584;
    public static final int RING_OF_TORMENT = 80011513;
    public static final int FIRESTARTER_RING = 80011492;
    public static final int LUCIDS_NIGHTMARE = 80011540;
    public static final int ELEMENTAL_SYLPH = 80001518;
    public static final int FLAME_SYLPH = 80001519;
    public static final int THUNDER_SYLPH = 80001520;
    public static final int ICE_SYLPH = 80001521;
    public static final int EARTH_SYLPH = 80001522;
    public static final int DARK_SYLPH = 80001523;
    public static final int HOLY_SYLPH = 80001524;
    public static final int SALAMANDER_SYLPH = 80001525;
    public static final int ELECTRON_SYLPH = 80001526;
    public static final int UNDINE_SYLPH = 80001527;
    public static final int GNOME_SYLPH = 80001528;
    public static final int DEVIL_SYLPH = 80001529;
    public static final int ANGEL_SYLPH = 80001530;
    public static final int ELEMENTAL_SYLPH_2 = 80001715;
    public static final int FLAME_SYLPH_2 = 80001716;
    public static final int THUNDER_SYLPH_2 = 80001717;
    public static final int ICE_SYLPH_2 = 80001718;
    public static final int EARTH_SYLPH_2 = 80001719;
    public static final int DARK_SYLPH_2 = 80001720;
    public static final int HOLY_SYLPH_2 = 80001721;
    public static final int SALAMANDER_SYLPH_2 = 80001722;
    public static final int ELECTRON_SYLPH_2 = 80001723;
    public static final int UNDINE_SYLPH_2 = 80001724;
    public static final int GNOME_SYLPH_2 = 80001725;
    public static final int DEVIL_SYLPH_2 = 80001726;
    public static final int ANGEL_SYLPH_2 = 80001727;
    public static final int WHITE_ANGELIC_BLESSING = 80000155;
    public static final int WHITE_ANGELIC_BLESSING_2 = 80001154;
    public static final int LIGHTNING_GOD_RING = 80001262;
    public static final int LIGHTNING_GOD_RING_2 = 80011178;
    public static final int GUARD_RING = 80011149;
    public static final int SUN_RING = 80010067;
    public static final int RAIN_RING = 80010068;
    public static final int RAINBOW_RING = 80010069;
    public static final int SNOW_RING = 80010070;
    public static final int LIGHTNING_RING = 80010071;
    public static final int WIND_RING = 80010072;
    // Breath of Divinity ring. 80011247 is the cast; the client itself then sends 80011248 (the buff) and an attack
    // (80011250 Divine Shield if hit within 0.5 s, else 80011251 Divine Brilliance), and 80011249 when the buff's time
    // runs out. The v272.2 client doesn't cast 80011249 when the shield breaks: the server starts it then.
    public static final int DAWN_SHIELD = 80011247;
    public static final int DAWN_SHIELD_BUFF = 80011248;
    public static final int DIVINE_GUARDIAN = 80011249;
    /** The shield's size (% of max HP) and the most it holds. The data has none; 100 fills the HP bar's overlay. */
    static final int DAWN_SHIELD_HP_PERCENT = 100;
    /** % of the shield's size it loses each second, never below 1 (GMS drains it; no data gives the rate). */
    static final int DAWN_SHIELD_DRAIN_PERCENT = 2;
    /** % of the shield's size each attack that deals damage gives back (GMS refills it; no data gives the rate). */
    static final int DAWN_SHIELD_REFILL_PERCENT = 10;
    private static final long DAWN_SHIELD_DRAIN_MS = TimeUnit.SECONDS.toMillis(1);
    /** Hits, attacks and the drain change the shield from different threads. */
    private static final Object DAWN_SHIELD_LOCK = new Object();
    private static final Map<SkillStat, CharacterTemporaryStat> DAWN_SHIELD_STATS = Map.of(
            SkillStat.indiePdd, CharacterTemporaryStat.IndieDEF,
            SkillStat.indieMdd, CharacterTemporaryStat.IndieMDF,
            SkillStat.indieStance, CharacterTemporaryStat.IndieStance);

    private static final Logger log = LogManager.getLogger();
    /** A spawn totem's respawn cut (y, %) when the skill data has none; the Monolith's Skill.wz gives 75. */
    static final int DEFAULT_TOTEM_RESPAWN_CUT = 75;
    /**
     * A spawn totem's extra monsters (z, %) when the skill data has none: the Monolith and Chains of Resentment have no
     * z, GMS's Frenzy Totem gives about +50-70%; this takes the top.
     */
    static final int DEFAULT_TOTEM_CAPACITY_INCREASE = 70;

    public static boolean isSpawnTotem(int skillId) {
        return skillId == MONOLITH || skillId == CHAINS_OF_RESENTMENT;
    }

    /** The map's monster count while this totem stands, in % of the normal (100 + z). */
    public static int totemCapacityPercent(int skillId, int slv) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        return totemCapacityPercent(si == null ? 0 : si.getValue(SkillStat.z, Math.max(1, slv)));
    }

    static int totemCapacityPercent(int increase) {
        return 100 + (increase > 0 ? increase : DEFAULT_TOTEM_CAPACITY_INCREASE);
    }

    private Char chr;

    public ItemSkillHandler(Char chr) {
        this.chr = chr;
    }

    /**
     * Places a spawn totem (Monolith, Chains of Resentment) at the character's feet, replacing their earlier one on the
     * map. While it stands the map gets an extra spawn pass every {@link #totemRespawnIntervalMs}.
     */
    public static Summon placeTotem(Char chr, int skillId, int slv) {
        Field field = chr.getField();
        Summon totem = Summon.getSummonByNoCTS(chr, skillId, Math.max(1, slv));
        totem.setMoveAbility(MoveAbility.Stop);
        // one totem each: a new one takes the place of the owner's other totems on the map, whatever kind they are
        for (Summon other : new ArrayList<>(field.getSummons())) {
            if (other.getChr() == chr && other.getSkillID() != skillId && isSpawnTotem(other.getSkillID())) {
                field.removeLife(other.getObjectId(), false);
            }
        }
        field.spawnSummonAndRemoveOld(totem);
        if (!field.isSpawnTotemField() || !field.getSummons().contains(totem)) {
            return totem;
        }
        field.generateMobs(false);
        long interval = totemRespawnIntervalMs(skillId, totem.getSlv());
        AtomicReference<ScheduledFuture<?>> task = new AtomicReference<>();
        task.set(EventManager.addFixedRateEvent(() -> {
            if (!field.getSummons().contains(totem)) {
                var running = task.get();
                if (running != null) {
                    running.cancel(false);
                }
                return;
            }
            try {
                field.generateMobs(false);
            } catch (Exception e) {
                log.error("Monolith spawn pass failed on field {}", field.getId(), e);
            }
        }, interval, interval));
        return totem;
    }

    /** How often the map respawns while the totem stands: the normal respawn time cut by the skill's y%. */
    public static long totemRespawnIntervalMs(int skillId, int slv) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        int value = si == null ? 0 : si.getValue(SkillStat.y, Math.max(1, slv));
        return totemRespawnIntervalMs(value);
    }

    static long totemRespawnIntervalMs(int respawnCut) {
        int cut = Math.min(99, respawnCut > 0 ? respawnCut : DEFAULT_TOTEM_RESPAWN_CUT);
        return (long) GameConstants.BASE_MOB_RESPAWN_RATE * (100 - cut) / 100;
    }

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        Skill skill = SkillData.getSkillDeepCopyById(skillId);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Summon summon;
        Field field = chr.getField();

        switch (skillId) {
            case MONOLITH:
            case CHAINS_OF_RESENTMENT:
                placeTotem(chr, skillId, slv);
                break;
            case RING_OF_TORMENT:
                if (hasData(si, skillId)) {
                    applyRingOfTorment(tsm, si, skillId, slv);
                }
                break;
            case FIRESTARTER_RING:
                if (hasData(si, skillId)) {
                    applyFirestarter(field, si, slv);
                }
                break;
            case LUCIDS_NIGHTMARE:
                if (hasData(si, skillId)) {
                    applyLucidsNightmare(skillUseInfo, si, skillId, slv);
                }
                break;
            case DAWN_SHIELD_BUFF:
                if (hasData(si, skillId)) {
                    applyDawnShield(tsm, si, skillId, slv);
                }
                break;
            case DIVINE_GUARDIAN:
                if (hasData(si, skillId) && !tsm.hasStat(CharacterTemporaryStat.DawnShieldWillCare)) {
                    startDivineGuardian(tsm, si, slv);
                }
                break;
            case WHITE_ANGELIC_BLESSING:
            case WHITE_ANGELIC_BLESSING_2:
            case LIGHTNING_GOD_RING:
            case LIGHTNING_GOD_RING_2:
            case GUARD_RING:
            case SUN_RING:
            case RAIN_RING:
            case RAINBOW_RING:
            case SNOW_RING:
            case LIGHTNING_RING:
            case WIND_RING:
                summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setMoveAction((byte) 4);
                summon.setAssistType(AssistType.Heal);
                field.spawnSummonAndRemoveOld(summon);
                break;
            case ELEMENTAL_SYLPH:
            case FLAME_SYLPH:
            case THUNDER_SYLPH:
            case ICE_SYLPH:
            case EARTH_SYLPH:
            case DARK_SYLPH:
            case HOLY_SYLPH:
            case SALAMANDER_SYLPH:
            case ELECTRON_SYLPH:
            case UNDINE_SYLPH:
            case GNOME_SYLPH:
            case DEVIL_SYLPH:
            case ANGEL_SYLPH:
            case ELEMENTAL_SYLPH_2:
            case FLAME_SYLPH_2:
            case THUNDER_SYLPH_2:
            case ICE_SYLPH_2:
            case EARTH_SYLPH_2:
            case DARK_SYLPH_2:
            case HOLY_SYLPH_2:
            case SALAMANDER_SYLPH_2:
            case ELECTRON_SYLPH_2:
            case UNDINE_SYLPH_2:
            case GNOME_SYLPH_2:
            case DEVIL_SYLPH_2:
            case ANGEL_SYLPH_2:
                summon = Summon.getSummonBy(chr, skillId, slv);
                field.spawnSummonAndRemoveOld(summon);
                break;
        }

        tsm.sendSetStatPacket();
    }

    /** An attack that deals damage refills the Dawn Shield by DAWN_SHIELD_REFILL_PERCENT of its size. */
    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        if (attackInfo.totalDamageDealt > 0) {
            changeDawnShield(chr, shield -> shield.current() + step(shield.size(), DAWN_SHIELD_REFILL_PERCENT));
        }
    }

    /**
     * The Dawn Shield takes the hit first (the client doesn't). A hit it can't hold breaks it and the HP takes none of
     * that hit (as on GMS); the server then starts Divine Guardian.
     */
    // Contributed by irohn (from GitLab).
    @Override
    public void handleHit(Client c, HitInfo hitInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (hitInfo.hpDamage <= 0) {
            return;
        }
        boolean broken;
        synchronized (DAWN_SHIELD_LOCK) {
            Option o = tsm.hasStat(CharacterTemporaryStat.DawnShieldExHP)
                    ? tsm.getOption(CharacterTemporaryStat.DawnShieldExHP) : null;
            if (o == null || o.nOption <= 0) {
                return;
            }
            broken = hitInfo.hpDamage >= o.nOption;
            o.nOption = broken ? 0 : o.nOption - hitInfo.hpDamage;
            hitInfo.hpDamage = 0;
            if (!broken) {
                tsm.updateBuff(CharacterTemporaryStat.DawnShieldExHP, o);
                return;
            }
        }
        SkillInfo si = SkillData.getSkillInfoById(DIVINE_GUARDIAN);
        if (hasData(si, DIVINE_GUARDIAN)) {
            startDivineGuardian(tsm, si, 1);
            tsm.sendSetStatPacket();
        }
    }

    /** The shield and the most it holds (DawnShieldExHP's nOption and xOption). */
    record DawnShield(int current, int size) {
    }

    /** @return pct % of the shield's size, at least 1 */
    static int step(int size, int pct) {
        return (int) Math.max(1, (long) size * pct / 100);
    }

    /** The shield's next value, kept between 1 and its size: draining and refilling never break it. */
    static int nextDawnShield(DawnShield shield, ShieldChange change) {
        return Math.max(1, Math.min(shield.size(), change.applyAsInt(shield)));
    }

    @FunctionalInterface
    interface ShieldChange {
        int applyAsInt(DawnShield shield);
    }

    /** Changes the shield while it is up and sends the new value; a broken (0) or missing shield is left alone. */
    static void changeDawnShield(Char chr, ShieldChange change) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        synchronized (DAWN_SHIELD_LOCK) {
            Option o = tsm.hasStat(CharacterTemporaryStat.DawnShieldExHP)
                    ? tsm.getOption(CharacterTemporaryStat.DawnShieldExHP) : null;
            if (o == null || o.nOption <= 0) {
                return;
            }
            int size = o.xOption > 0 ? o.xOption : o.nOption;
            int next = nextDawnShield(new DawnShield(o.nOption, size), change);
            if (next == o.nOption) {
                return;
            }
            o.nOption = next;
            tsm.updateBuff(CharacterTemporaryStat.DawnShieldExHP, o);
        }
    }

    /** The drain timer's tick: DAWN_SHIELD_DRAIN_PERCENT of the shield's size, down to 1. */
    private static void drainDawnShield(Char chr) {
        if (chr.isOnline()) {
            changeDawnShield(chr, shield -> shield.current() - step(shield.size(), DAWN_SHIELD_DRAIN_PERCENT));
        }
    }

    /**
     * Ends the Dawn Shield and starts Divine Guardian. The client keeps drawing the shield from the last value it was
     * sent, even after the stat is reset, so the shield goes to 0 before the Dawn Shield stats are removed.
     */
    private void startDivineGuardian(TemporaryStatManager tsm, SkillInfo si, int slv) {
        Option shield = tsm.getOption(CharacterTemporaryStat.DawnShieldExHP);
        if (tsm.hasStat(CharacterTemporaryStat.DawnShieldExHP) && shield != null) {
            shield.nOption = 0;
            tsm.updateBuff(CharacterTemporaryStat.DawnShieldExHP, shield);
        }
        tsm.removeStatsBySkill(DAWN_SHIELD_BUFF);
        tsm.putCharacterStatValue(CharacterTemporaryStat.DawnShieldWillCare,
                new Option(1, DIVINE_GUARDIAN, si.getValue(SkillStat.time, slv)));
    }

    @Override
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option o) {

    }

    @Override
    public void handleChangeHP(int curHP, int newHP) {

    }

    @Override
    public void handleChangeMP(int curMP, int newMP) {

    }

    private boolean hasData(SkillInfo si, int skillId) {
        if (si == null) {
            log.warn(String.format("Character %d used item skill %d without skill data", chr.getId(), skillId));
        }
        return si != null;
    }

    /** x% less damage dealt, y% more Bonus EXP. The ring skills here are contributed by irohn (from GitLab). */
    private void applyRingOfTorment(TemporaryStatManager tsm, SkillInfo si, int skillId, int slv) {
        int duration = si.getValue(SkillStat.time, slv);
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieEXP,
                new Option(si.getValue(SkillStat.y, slv), skillId, duration));
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieDamR,
                new Option(-si.getValue(SkillStat.x, slv), skillId, duration));
    }

    /** Raises the map's Burning stage to x, on maps that can burn. */
    private void applyFirestarter(Field field, SkillInfo si, int slv) {
        if (!field.canBeBurningField()) {
            chr.chatMessage("This map can't become a Burning Field.");
            return;
        }
        int stage = si.getValue(SkillStat.x, slv);
        if (field.getBurningFieldLevel() >= stage) {
            field.showBurningLevel(chr);
        } else {
            field.setBurningFieldLevel(stage);
        }
    }

    /**
     * Binds up to mobCount monsters in range for its time, the client's targets first, else the nearest. Its own
     * resistance (v ms), separate from the stun resistance other skills share.
     */
    private void applyLucidsNightmare(SkillUseInfo skillUseInfo, SkillInfo si, int skillId, int slv) {
        Field field = chr.getField();
        Set<Mob> targets = new LinkedHashSet<>();
        if (skillUseInfo != null) {
            for (int objectId : skillUseInfo.mobIds) {
                if (field.getLifeByObjectID(objectId) instanceof Mob mob) {
                    targets.add(mob);
                }
            }
        }
        if (targets.isEmpty() && si.getRects() != null && !si.getRects().isEmpty()) {
            Rect area = chr.getRectAround(si.getFirstRect());
            List<Mob> inRange = new ArrayList<>();
            for (Mob mob : field.getMobs()) {
                if (area.hasPositionInside(mob.getPosition())) {
                    inRange.add(mob);
                }
            }
            inRange.sort(Comparator.comparingDouble(m -> m.getPosition().distanceTo(chr.getPosition())));
            targets.addAll(inRange);
        }
        int mobCount = si.getValue(SkillStat.mobCount, slv);
        int bound = 0;
        for (Mob mob : targets) {
            if (bound++ >= mobCount) {
                break;
            }
            Option o = new Option(1, skillId, si.getValue(SkillStat.time, slv));
            o.mobStunSkillCooldown = si.getValue(SkillStat.v, slv);
            mob.getTemporaryStat().addStatOptionsAndBroadcast(chr, MobStat.Freeze, o);
        }
    }

    /**
     * Weapon/magic DEF and knockback immunity from the data, and the shield (index 1054) for the same time, full and
     * with its size kept in xOption. A timer drains it each second until the stat is removed (Job stops the timer).
     */
    private void applyDawnShield(TemporaryStatManager tsm, SkillInfo si, int skillId, int slv) {
        int duration = si.getValue(SkillStat.time, slv);
        for (var e : DAWN_SHIELD_STATS.entrySet()) {
            int value = si.getValue(e.getKey(), slv);
            if (value > 0) {
                tsm.putCharacterStatValue(e.getValue(), new Option(value, skillId, duration));
            }
        }
        int size = step(chr.getMaxHP(), DAWN_SHIELD_HP_PERCENT);
        Option shield = new Option(size, skillId, duration);
        shield.xOption = size;
        tsm.putCharacterStatValue(CharacterTemporaryStat.DawnShieldExHP, shield);
        Char owner = chr;
        chr.getJobHandler().startCTSTimer(CharacterTemporaryStat.DawnShieldExHP, EventManager.addFixedRateEvent(
                () -> drainDawnShield(owner), DAWN_SHIELD_DRAIN_MS, DAWN_SHIELD_DRAIN_MS,
                (int) (TimeUnit.SECONDS.toMillis(duration) / DAWN_SHIELD_DRAIN_MS)));
    }
}
