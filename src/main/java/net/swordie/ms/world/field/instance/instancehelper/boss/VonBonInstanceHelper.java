package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.ObstacleAtomEnum;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.life.mob.skill.MobSkillStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.ClockPacket;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.ScheduledFuture;

public class VonBonInstanceHelper extends InstanceHelper {

    private static final int DIMENSION_DURATION = 20000; //ms
    static final String COLLAPSE_FAILED_MESSAGE = "Space-Time Collapse failed! You will return to the real world soon.";
    static final int TIMER_GAUGE_OFF = -1;
    // 272 GMS returns the party 6 s after the spirit falls
    static final int REALM_RETURN_DELAY_MS = 6000;
    static final String REALM_PORTAL_SCRIPT = "banbanGoInside";
    static final String GATE_OBJECT_SUFFIX = "gate";
    private static final Logger log = LogManager.getLogger(VonBonInstanceHelper.class);

    private String openGate;

    private boolean dimensionCleared = false;
    private ScheduledFuture dimensionTickDamage = null;
    private boolean dimensionActive = false;
    private ScheduledFuture greenClockTimer = null;
    private ScheduledFuture blueClockTimer = null;
    private ScheduledFuture purpleClockTimer = null;
    //Used for dimension clock time left calculation
    private LocalDateTime remainingTime = null;
    private boolean percent10Reached = false;
    private boolean percent40Reached = false;
    private boolean percent75Reached = false;

    @Override
    public void setup(Instance instance) {
        super.setup(instance);
        addTimer(EventManager.addFixedRateEvent(() -> tickCheckClockAA(), 1500, 1500));
    }

    private void tickCheckClockAA() {
        Mob mob = getVonBon();
        if (mob != null) {
            mob.getField().checkMobInAffectedAreas(mob);
        }
    }

    @Override
    public void onMobSkill(Mob mob, MobSkillInfo msi, MobSkillID msId) {
        super.onMobSkill(mob, msi, msId);
        if (msi.getSkillId() == MobSkillID.BreakdownTimezone.getVal()) {
            remainingTime = LocalDateTime.now();
            openGate = pickGate(mob.getField());
            if (openGate != null) {
                mob.getField().broadcastPacket(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromObject(openGate)));
            }
            mob.getField().broadcastPacket(FieldPacket.clock(ClockPacket.timerGauge(DIMENSION_DURATION, DIMENSION_DURATION)));
            dimensionCleared = false;
            dimensionActive = true;

            //Spawn Disembodied Von Bon in Von Bon's Realm
            boolean isChaosMode = isChaosMode();
            Field field = isChaosMode ? getInstance().getField(BossConstants.VON_BON_CHAOS_REALM_FIELDID) : getInstance().getField(BossConstants.VON_BON_NORMAL_REALM_FIELDID);
            int disembodiedVonBon = isChaosMode ? BossConstants.VON_BON_CHAOS_DISEMBODIED : BossConstants.VON_BON_NORMAL_DISEMBODIED;
            field.spawnMob(disembodiedVonBon, new Position(-50, 245)); // GMS spot in the realm

            //Tick damage in Von Bon's Realm
            dimensionTickDamage = addTimer(EventManager.addFixedRateEvent(() -> doDimensionTickDamage(), 1000, 1000));
        }
    }

    @Override
    public void onMobDeath(Field field, Mob mob) {
        super.onMobDeath(field, mob);
        if (mob.getTemplateId() == BossConstants.VON_BON_CHAOS_DISEMBODIED || mob.getTemplateId() == BossConstants.VON_BON_NORMAL_DISEMBODIED) {
            if (dimensionTickDamage != null) {
                EventManager.stopTimer(dimensionTickDamage);
            }
            Mob vonBon = getVonBon();
            if (vonBon != null) {
                vonBon.getField().broadcastPacket(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromObjectDisable("Pt", true)));
                stunAfterCollapse(vonBon);
            }

            field.broadcastPacket(UserPacket.scriptProgressMessage(COLLAPSE_FAILED_MESSAGE));
            field.broadcastPacket(FieldPacket.clock(ClockPacket.timerGauge(TIMER_GAUGE_OFF, TIMER_GAUGE_OFF)));
            addTimer(EventManager.addEvent(() -> returnPlayersToMainMap(), REALM_RETURN_DELAY_MS));
            dimensionCleared = true;
            dimensionActive = false;
        }
        if (mob.getTemplateId() == BossConstants.VON_BON_CHAOS || mob.getTemplateId() == BossConstants.VON_BON_NORMAL) {
            getInstance().shortenTimeout(BossConstants.BOSS_CLEARED_SECONDS);
        }
        if (mob.getTemplateId() == BossConstants.VON_BON_CHAOS) {
            EventManager.stopTimer(greenClockTimer);
            EventManager.stopTimer(blueClockTimer);
            EventManager.stopTimer(purpleClockTimer);
        }
    }

    @Override
    public void onWarp(Char chr, Field oldField, Field newField) {
        super.onWarp(chr, oldField, newField);
        if (dimensionActive) {
            int timeBetween = (int) ChronoUnit.SECONDS.between(remainingTime, LocalDateTime.now());
            if (timeBetween < DIMENSION_DURATION) {
                chr.write(FieldPacket.clock(ClockPacket.timerGauge(DIMENSION_DURATION - timeBetween * 1000, DIMENSION_DURATION)));
                if (openGate != null && (newField.getId() == BossConstants.VON_BON_NORMAL_FIELDID || newField.getId() == BossConstants.VON_BON_CHAOS_FIELDID)) {
                    chr.write(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromObject(openGate)));
                }
            }
        }
    }

    /**
     * One of the fight map's realm portals (Map.wz 105200510/105200110 portal PtNN, script banbanGoInside) opens at
     * random; its map object is the portal's name + "gate".
     */
    static String pickGate(Field field) {
        List<Portal> gates = field.getInfo().getPortals().stream()
                .filter(p -> REALM_PORTAL_SCRIPT.equals(p.getScript()))
                .toList();
        if (gates.isEmpty()) {
            log.warn(String.format("No %s portal in field %d: Space-Time Collapse opens no gate", REALM_PORTAL_SCRIPT, field.getId()));
            return null;
        }
        return Util.getRandomFromCollection(gates).getName() + GATE_OBJECT_SUFFIX;
    }

    public boolean canPlayerWarpToDimension(){
        if(dimensionCleared == false && dimensionActive == true){
            return true;
        }
        return false;
    }

    public void onTimerGaugeTimeout(Char chr) {
        if (!dimensionCleared) {

            chr.write(UserLocal.chatMsg(ChatType.SystemNotice, "Time has collapsed, so you cannot survive. Time Collapse ignores revive skills."));
            Mob mob = getVonBon();
            if (mob != null) {
                chr.write(MobPool.breakDownTimeZoneTimeOut(mob.getObjectId()));
                chr.die();
            }
        }
        Mob mob = getVonBon();
        if (mob != null) {
            mob.getField().broadcastPacket(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromObjectDisable("Pt", true)));
            mob.getField().broadcastPacket(MobPool.breakDownTimeZoneTimeOut(mob.getObjectId()));
        }
        if (dimensionTickDamage != null) {
            EventManager.stopTimer(dimensionTickDamage);
        }
    }


    private void returnPlayersToMainMap() {
        boolean isChaosMode = isChaosMode();
        Field field = isChaosMode ? getInstance().getField(BossConstants.VON_BON_CHAOS_REALM_FIELDID) : getInstance().getField(BossConstants.VON_BON_NORMAL_REALM_FIELDID);
        for (Char chr : field.getChars()) {
            chr.warp(isChaosMode ? BossConstants.VON_BON_CHAOS_FIELDID : BossConstants.VON_BON_NORMAL_FIELDID);
        }
    }

    /**
     * Von Bon stands stunned for Space-Time Collapse's time (Skill.wz MobSkill/203 level 1 time) once the realm's
     * spirit falls.
     */
    static Option collapseStun() {
        MobSkillInfo msi = SkillData.getMobSkillInfoByIdAndLevel((short) MobSkillID.BreakdownTimezone.getVal(), (short) 1);
        Option o = new Option();
        o.nOption = 1;
        o.tOption = msi == null ? 0 : msi.getSkillStatIntValue(MobSkillStat.time) * 1000;
        return o;
    }

    private void stunAfterCollapse(Mob vonBon) {
        Option o = collapseStun();
        if (o.tOption > 0) {
            vonBon.getTemporaryStat().addStatOptionsAndBroadcast(null, MobStat.Stun, o);
        }
    }

    private void doDimensionTickDamage() {
        Field field = isChaosMode() ? getInstance().getField(BossConstants.VON_BON_CHAOS_REALM_FIELDID) : getInstance().getField(BossConstants.VON_BON_NORMAL_REALM_FIELDID);
        for (Char chr : field.getChars()) {
            int damage = Math.min(chr.getHP(), chr.getMaxHP() / 5);
            if (damage != 0) {
                chr.damage(damage, true);
            }
        }
    }

    private Mob getVonBon() {
        Mob vonBon = getInstance().getField(BossConstants.VON_BON_NORMAL_FIELDID).getMobs().stream().filter(mob -> mob.getTemplateId() == BossConstants.VON_BON_NORMAL).findFirst().orElse(null);
        if (vonBon == null) {
            vonBon = getInstance().getField(BossConstants.VON_BON_CHAOS_FIELDID).getMobs().stream().filter(mob -> mob.getTemplateId() == BossConstants.VON_BON_CHAOS).findFirst().orElse(null);
        }
        return vonBon;
    }

    //Use this with care, it will return normal mode when there is no boss found yet
    public boolean isChaosMode() {
        Mob mob = getVonBon();
        if (mob != null) {
            if (mob.getTemplateId() == BossConstants.VON_BON_CHAOS) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onMobSpawn(Field field, Mob mob) {
        super.onMobSpawn(field, mob);
        if (mob.getTemplateId() == BossConstants.VON_BON_NORMAL || mob.getTemplateId() == BossConstants.VON_BON_CHAOS) {
            mob.addBlockedSkill(MobSkillID.Teleport, 11);
            mob.addBlockedSkill(MobSkillID.BreakdownTimezone, 1);
            mob.addBlockedSkill(MobSkillID.ReturnTeleport, 1);
            mob.addBlockedAttack(2); //Slam
        }
    }

    @Override
    public void onMobDamaged(Char attacker, Mob mob, long damage, long oldHp, long newHp) {
        Field field = isChaosMode() ? getInstance().getField(BossConstants.VON_BON_CHAOS_FIELDID) : getInstance().getField(BossConstants.VON_BON_NORMAL_FIELDID);
        super.onMobDamaged(attacker, mob, damage, oldHp, newHp);
        if (mob.getTemplateId() != BossConstants.VON_BON_CHAOS && mob.getTemplateId() != BossConstants.VON_BON_NORMAL)
            return;
        if (mob.getHpPerc() <= 75 && !percent75Reached) {
            percent75Reached = true;
            mob.removeBlockedSkill(MobSkillID.ReturnTeleport, 1);
            mob.removeBlockedAttack(2); //Slam
        }

        // Space-Time Collapse runs from 41% to 11% (Chaos)
        if (mob.getHpPerc() <= 41 && mob.getTemplateId() == BossConstants.VON_BON_CHAOS && !percent40Reached) {
            percent40Reached = true;
            mob.removeBlockedSkill(MobSkillID.BreakdownTimezone, 1);
        }
        if (mob.getHpPerc() <= 11 && !percent10Reached) {
            percent10Reached = true;
            mob.addBlockedSkill(MobSkillID.BreakdownTimezone, 1);
            mob.removeBlockedSkill(MobSkillID.Teleport, 11);
            mob.addBlockedSkill(MobSkillID.AreaTimezone, 1);
            mob.addBlockedSkill(MobSkillID.AreaTimezone, 2);
            mob.addBlockedAttack(0); //Block Whack
            mob.addBlockedAttack(2); //Block Slam
            if (greenClockTimer == null && mob.getTemplateId() == BossConstants.VON_BON_CHAOS) {
                greenClockTimer = EventManager.addFixedRateEvent(() -> field.createObstacleAtom(ObstacleAtomEnum.VonBonGreenClock, 1, BossConstants.VON_BON_GREEN_ATOM_DAMAGE,
                        Util.getRandomInclUpperBound(BossConstants.VON_BON_ATOM_MIN_VELOCITY, BossConstants.VON_BON_ATOM_MAX_VELOCITY), 0, BossConstants.VON_BON_GREEN_ATOM_AMOUNT,
                        BossConstants.VON_BON_GREEN_ATOM_PROP), BossConstants.VON_BON_GREEN_ATOM_EXECUTION_DELAY, BossConstants.VON_BON_GREEN_ATOM_EXECUTION_DELAY);
                addTimer(greenClockTimer);

                blueClockTimer = EventManager.addFixedRateEvent(() -> field.createObstacleAtom(ObstacleAtomEnum.VonBonBlueClock, 1, BossConstants.VON_BON_BLUE_ATOM_DAMAGE,
                        Util.getRandomInclUpperBound(BossConstants.VON_BON_ATOM_MIN_VELOCITY, BossConstants.VON_BON_ATOM_MAX_VELOCITY),0, BossConstants.VON_BON_BLUE_ATOM_AMOUNT,
                        BossConstants.VON_BON_BLUE_ATOM_PROP), BossConstants.VON_BON_BLUE_ATOM_EXECUTION_DELAY, BossConstants.VON_BON_BLUE_ATOM_EXECUTION_DELAY);
                addTimer(blueClockTimer);

                purpleClockTimer = EventManager.addFixedRateEvent(() -> field.createObstacleAtom(ObstacleAtomEnum.VonBonPurpleClock, 1, BossConstants.VON_BON_PURPLE_ATOM_DAMAGE,
                        Util.getRandomInclUpperBound(BossConstants.VON_BON_ATOM_MIN_VELOCITY, BossConstants.VON_BON_ATOM_MAX_VELOCITY),0, BossConstants.VON_BON_PURPLE_ATOM_AMOUNT,
                        BossConstants.VON_BON_PURPLE_ATOM_PROP), BossConstants.VON_BON_PURPLE_ATOM_EXECUTION_DELAY, BossConstants.VON_BON_PURPLE_ATOM_EXECUTION_DELAY);
                addTimer(purpleClockTimer);

            }
        }
    }
}