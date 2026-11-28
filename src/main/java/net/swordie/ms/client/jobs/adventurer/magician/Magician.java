package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.adventurer.Beginner;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class Magician extends Beginner {
    //Common
    public static final int MAGIC_GUARD_PASSIVE = 2000002; // v271: on while MP > 0 (Job.handleHit)
    public static final int TELEPORT = 2001009;


    // V skills
    public static final int UNRELIABLE_MEMORY = 400001021; // v271: Arcane Overdrive (a buff), same id
    public static final int HEXA_ARCANE_OVERDRIVE = 500001021;
    public static final int HEXA_ARCANE_OVERDRIVE_2 = 500001022;
    public static final int HEXA_ARCANE_OVERDRIVE_3 = 500001023;


    private ScheduledFuture infinityTimer;


    public Magician(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            startInfinity();
        }
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return id == JobConstants.JobEnum.MAGICIAN.getJobId();
    }

    // v271 Infinity is passive: every x sec restores s% HP and MP (its final damage is a client passive)
    private int getInfinitySkill() {
        for (int id : new int[]{FirePoison.INFINITY_FP, IceLightning.INFINITY_IL, Bishop.INFINITY_BISH}) {
            if (chr.hasSkill(id)) {
                return id;
            }
        }
        return 0;
    }

    protected void startInfinity() {
        EventManager.stopTimer(infinityTimer);
        int skillId = getInfinitySkill();
        SkillInfo si = skillId == 0 ? null : SkillData.getSkillInfoById(skillId);
        if (si == null) {
            return;
        }
        int interval = Math.max(1, si.getValue(x, chr.getSkillLevel(skillId)));
        infinityTimer = EventManager.addFixedRateEvent(() -> infinityHeal(skillId), interval, interval, TimeUnit.SECONDS);
    }

    private void infinityHeal(int skillId) {
        if (!chr.hasSkill(skillId) || chr.getField() == null || chr.getHP() <= 0) {
            return;
        }
        int pct = chr.getSkillStatValue(s, skillId);
        if (pct > 0) {
            chr.heal((int) (chr.getMaxHP() * (long) pct / 100));
            chr.healMP((int) (chr.getMaxMP() * (long) pct / 100));
        }
    }

    @Override
    public void updateTimerSkill() {
        startInfinity();
        super.updateTimerSkill();
    }


    // Attack related methods ------------------------------------------------------------------------------------------

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        Char chr = c.getChr();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Skill skill = chr.getSkill(attackInfo.skillId);
        int skillID = 0;
        SkillInfo si = null;
        boolean hasHitMobs = attackInfo.mobAttackInfo.size() > 0;
        int slv = 0;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skill.getSkillId());
            slv = (byte) skill.getCurrentLevel();
            skillID = skill.getSkillId();
        }

        if (hasHitMobs) {
            incrementArcaneAim();
            mpEaterEffect(attackInfo);
        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (attackInfo.skillId) {

        }
        if (!JobConstants.isPhantom(chr.getJob())) {
            super.handleAttack(c, attackInfo);
        }
    }


    private void incrementArcaneAim() {
        Skill skill = chr.getSkill(getArcaneAimSkill());
        if (skill == null) {
            return;
        }
        SkillInfo arcaneAimInfo = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = skill.getCurrentLevel();
        int arcaneAimProp = arcaneAimInfo.getValue(prop, slv);
        if (!Util.succeedProp(arcaneAimProp)) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        Option o1 = new Option();
        Option o2 = new Option();
        int amount = 1;
        if (tsm.hasStat(ArcaneAim)) {
            amount = tsm.getOption(ArcaneAim).nOption;
            if (amount < arcaneAimInfo.getValue(y, slv)) {
                amount++;
            }
        }
        o.nOption = amount;
        o.rOption = skill.getSkillId();
        o.tOption = arcaneAimInfo.getValue(time, slv);
        tsm.putCharacterStatValue(ArcaneAim, o);
        o1.rOption = skill.getSkillId();
        o1.nOption = arcaneAimInfo.getValue(ignoreMobpdpR, slv);
        o1.tOption = arcaneAimInfo.getValue(time, slv);
        tsm.putCharacterStatValue(IndieIgnoreMobpdpR, o1);
        o2.rOption = skill.getSkillId();
        o2.nOption = (amount * arcaneAimInfo.getValue(x, slv));
        o2.tOption = arcaneAimInfo.getValue(time, slv);
        tsm.putCharacterStatValue(IndieDamR, o2);
        tsm.sendSetStatPacket();
    }

    private int getArcaneAimSkill() {
        int res = 0;
        if (chr.hasSkill(FirePoison.ARCANE_AIM_FP)) {
            res = FirePoison.ARCANE_AIM_FP;
        } else if (chr.hasSkill(IceLightning.ARCANE_AIM_IL)) {
            res = IceLightning.ARCANE_AIM_IL;
        } else if (chr.hasSkill(Bishop.ARCANE_AIM_BISH)) {
            res = Bishop.ARCANE_AIM_BISH;
        }
        return res;
    }



    // Skill related methods -------------------------------------------------------------------------------------------

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        if (!JobConstants.isPhantom(chr.getJob())) {
            super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        }
        Skill skill = chr.getSkill(skillId);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (skillId) {
            case UNRELIABLE_MEMORY:
                putArcaneOverdrive(tsm, si, skillId, slv);
                break;
            case HEXA_ARCANE_OVERDRIVE:
            case HEXA_ARCANE_OVERDRIVE_2:
            case HEXA_ARCANE_OVERDRIVE_3:
                putHexaArcaneOverdrive(tsm, si, skillId, slv);
                break;
            case FirePoison.MEDITATION_FP:
            case IceLightning.MEDITATION_IL:
                o1.nOption = si.getValue(indieMad, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieMAD, o1);
                break;
            case FirePoison.TELEPORT_MASTERY_FP:
            case IceLightning.TELEPORT_MASTERY_IL:
            case IceLightning.TELEPORT_MASTERY_RANGE_IL:
            case Bishop.TELEPORT_MASTERY_BISH:
                CharacterTemporaryStat masteryStat = skillId == IceLightning.TELEPORT_MASTERY_RANGE_IL ? TeleportMasteryRange : TeleportMasteryOn;
                if (tsm.hasStat(masteryStat)) {
                    tsm.removeStatsBySkill(skillId);
                    tsm.sendResetStatPacket();
                } else {
                    o1.nOption = si.getValue(y, slv);
                    o1.rOption = skillId;
                    tsm.putCharacterStatValue(masteryStat, o1);
                }
                break;
            case IceLightning.HEXA_ELQUINES:
            case FirePoison.IFRIT:
            case FirePoison.HEXA_IFRIT:
            case IceLightning.ELQUINES:
            case Bishop.BAHAMUT:
            case Bishop.HEXA_BAHAMUT:
                Summon summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setMoveAbility(MoveAbility.Walk);
                Field field = chr.getField();
                field.spawnSummonAndRemoveOld(summon);
                break;
            case FirePoison.EPIC_ADVENTURE_FP:
            case IceLightning.EPIC_ADVENTURE_IL:
            case Bishop.EPIC_ADVENTURE_BISH:
                o1.rOption = skillId;
                o1.nOption = si.getValue(indieDamR, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
        }
        tsm.sendSetStatPacket();
    }

    /** Arcane Overdrive: x stages of z% Final Damage for its time, one stage lost every y sec. */
    private static void putArcaneOverdrive(TemporaryStatManager tsm, SkillInfo si, int skillId, int slv) {
        int stages = Math.max(1, si.getValue(x, slv));
        int perStage = si.getValue(z, slv);
        long stageMs = si.getValue(y, slv) * 1000L;
        Option finalDamage = new Option(stages * perStage, skillId, si.getValue(time, slv));
        tsm.putCharacterStatValue(IndiePMdR, finalDamage);
        long castAt = finalDamage.tStartLong;
        long stacksAt = putOverdriveStacks(tsm, skillId, stages, si.getValue(time, slv));
        for (int lost = 1; lost < stages && stageMs > 0; lost++) {
            int left = (stages - lost) * perStage;
            int stagesLeft = stages - lost;
            EventManager.addEvent(() -> {
                boolean weakened = weaken(tsm, IndiePMdR, skillId, castAt, left);
                weakened |= weaken(tsm, Infinity, skillId, stacksAt, stagesLeft);
                if (weakened) {
                    tsm.sendSetStatPacket();
                }
            }, lost * stageMs);
        }
    }

    /**
     * The stack number on the buff icon: the client draws Infinity's n on Arcane Overdrive's icons (272 0x144696db0,
     * set from the Infinity stat by 0x141350710). The cast is not known on GMS, so the stat is inferred from the client.
     */
    private static long putOverdriveStacks(TemporaryStatManager tsm, int skillId, int stacks, int time) {
        Option o = new Option(stacks, skillId, time);
        tsm.putCharacterStatValue(Infinity, o);
        return o.tStartLong;
    }

    /** HEXA Arcane Overdrive: z% Final Damage and indieMadR% Magic ATT for y sec, then u% and u2% for the rest of its time; x stacks on its icon, one fewer after y sec. */
    private static void putHexaArcaneOverdrive(TemporaryStatManager tsm, SkillInfo si, int skillId, int slv) {
        int duration = si.getValue(time, slv);
        Option finalDamage = new Option(si.getValue(z, slv), skillId, duration);
        Option magicAtt = new Option(si.getValue(indieMadR, slv), skillId, duration);
        tsm.putCharacterStatValue(IndiePMdR, finalDamage);
        tsm.putCharacterStatValue(IndieMADR, magicAtt);
        long finalDamageAt = finalDamage.tStartLong;
        long magicAttAt = magicAtt.tStartLong;
        int stacks = Math.max(1, si.getValue(x, slv));
        long stacksAt = putOverdriveStacks(tsm, skillId, stacks, duration);
        int laterFinalDamage = si.getValue(u, slv);
        int laterMagicAtt = si.getValue(u2, slv);
        EventManager.addEvent(() -> {
            boolean weakened = weaken(tsm, IndiePMdR, skillId, finalDamageAt, laterFinalDamage);
            weakened |= weaken(tsm, IndieMADR, skillId, magicAttAt, laterMagicAtt);
            weakened |= stacks > 1 && weaken(tsm, Infinity, skillId, stacksAt, stacks - 1);
            if (weakened) {
                tsm.sendSetStatPacket();
            }
        }, si.getValue(y, slv) * 1000L);
    }

    /** Lowers the cast's option to the value, keeping its start and time; false when that cast's buff is gone. */
    private static boolean weaken(TemporaryStatManager tsm, CharacterTemporaryStat cts, int skillId, long castAt, int value) {
        Option cur = tsm.getOptByCTSAndSkill(cts, skillId);
        if (cur == null || cur.tStartLong != castAt) {
            return false;
        }
        tsm.changeValue(cts, cur, value);
        return true;
    }

    private void mpEaterEffect(AttackInfo attackInfo) {
        Skill skill = getMPEaterSkill();
        if (skill == null || attackInfo.skillId == 0) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = skill.getCurrentLevel();
        int mpStolen = si.getValue(x, slv);
        boolean showedEffect = false;
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            if (Util.succeedProp(si.getValue(prop, slv))) {
                Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                if (mob == null || mob.isBoss() || mob.getMp() <= 0) {
                    continue;
                }
                long mobMaxMP = mob.getMaxMp();
                int mpAbsorbed = (int) (mobMaxMP * ((double) mpStolen / 100));
                mob.healMP(-(mpAbsorbed > 500 ? 500 : mpAbsorbed));
                chr.healMP(mpAbsorbed > 500 ? 500 : mpAbsorbed);

                if (!showedEffect) {
                    showedEffect = true;
                    chr.write(UserPacket.effect(Effect.skillUse(getMPEaterSkill().getSkillId(), chr.getLevel(), slv, 0)));
                    chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillUse(getMPEaterSkill().getSkillId(), chr.getLevel(), slv, 0)));
                }
            }
        }
    }

    private Skill getMPEaterSkill() {
        Skill skill = null;
        if (chr.hasSkill(FirePoison.MP_EATER_FP)) {
            skill = chr.getSkill(FirePoison.MP_EATER_FP);

        } else if (chr.hasSkill(IceLightning.MP_EATER_IL)) {
            skill = chr.getSkill(IceLightning.MP_EATER_IL);

        } else if (chr.hasSkill(Bishop.MP_EATER_BISHOP)) {
            skill = chr.getSkill(Bishop.MP_EATER_BISHOP);
        }
        return skill;
    }

    // Hit related methods ---------------------------------------------------------------------------------------------

    public void handleMobDebuffSkill(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();

        // Elemental Adaptation - FP
        if (chr.hasSkill(FirePoison.ELEMENTAL_ADAPTATION_FP) && tsm.getOptByCTSAndSkill(AntiMagicShell, FirePoison.ELEMENTAL_ADAPTATION_FP) != null) {
            deductEleAdaptationFP();
            tsm.removeAllDebuffs();
        }

        // Elemental Adaptation - IL
        if (chr.hasSkill(IceLightning.ELEMENTAL_ADAPTATION_IL) && tsm.getOptByCTSAndSkill(AntiMagicShell, IceLightning.ELEMENTAL_ADAPTATION_IL) != null) {
            if (tsm.getOption(AntiMagicShell).bOption == 0) {
                Skill skill = chr.getSkill(IceLightning.ELEMENTAL_ADAPTATION_IL);
                SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
                int slv = skill.getCurrentLevel();

                tsm.removeStatsBySkill(skill.getSkillId());
                tsm.removeAllDebuffs();

                Option o = new Option();
                o.nOption = 1;
                o.rOption = skill.getSkillId();
                o.tOption = si.getValue(time, slv);
                o.bOption = 1;
                tsm.putCharacterStatValue(AntiMagicShell, o);
                tsm.sendSetStatPacket();
            } else {
                tsm.removeAllDebuffs();
            }
        }

        // Divine Protection - Bishop
        Option divineProtection = tsm.getOptByCTSAndSkill(AntiMagicShell, Bishop.DIVINE_PROTECTION);
        if (chr.hasSkill(Bishop.DIVINE_PROTECTION) && divineProtection != null) {
            if (divineProtection.nOption > 1) {
                Option left = divineProtection.deepCopy();
                left.nOption--;
                if (divineProtection.tOption > 0) {
                    left.tOption = (int) Math.max(1, divineProtection.getRemainingTime());
                    left.setInMillis(true);
                    left.restart();
                }
                tsm.putCharacterStatValue(AntiMagicShell, left, true);
                tsm.sendSetStatPacket();
            } else {
                tsm.removeStatsBySkill(Bishop.DIVINE_PROTECTION);
                tsm.sendResetStatPacket();
                chr.setSkillCooldown(Bishop.DIVINE_PROTECTION, chr.getSkillLevel(Bishop.DIVINE_PROTECTION));
            }
            tsm.removeAllDebuffs();
        }
    }

    // Elemental Adaptation - FP
    private void deductEleAdaptationFP() {
        if (!chr.hasSkill(FirePoison.ELEMENTAL_ADAPTATION_FP)) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        Skill skill = chr.getSkill(FirePoison.ELEMENTAL_ADAPTATION_FP);
        int slv = skill.getCurrentLevel();
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        int proc = si.getValue(prop, slv);

        int stack = tsm.getOption(AntiMagicShell).nOption;
        if (stack > 0) {
            if (Util.succeedProp(proc)) {
                stack--;

                o.nOption = stack;
                o.rOption = FirePoison.ELEMENTAL_ADAPTATION_FP;
                tsm.putCharacterStatValue(AntiMagicShell, o);
                tsm.sendSetStatPacket();
            } else {
                tsm.removeStatsBySkill(FirePoison.ELEMENTAL_ADAPTATION_FP);
                tsm.sendResetStatPacket();
                chr.setSkillCooldown(FirePoison.ELEMENTAL_ADAPTATION_FP, slv);
            }
        } else {
            tsm.removeStatsBySkill(FirePoison.ELEMENTAL_ADAPTATION_FP);
            tsm.sendResetStatPacket();
            chr.setSkillCooldown(FirePoison.ELEMENTAL_ADAPTATION_FP, slv);
        }
    }

    @Override
    public void stopTimers() {
        EventManager.stopTimer(infinityTimer);
        super.stopTimers();
    }
}

