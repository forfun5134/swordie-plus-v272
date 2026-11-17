package net.swordie.ms.client.jobs.adventurer.warrior;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.ExtraSkillInfo;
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
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class Warrior extends Beginner {


    // V skill
    public static final int BLITZ_SHIELD_BUFF = 400001010;
    public static final int BLITZ_SHIELD_ATTACK = 400001011;
    public static final int HEXA_BLITZ_SHIELD = 500001015;
    public static final int BLITZ_BURST = 500001016;
    public static final int HEXA_BLITZ_SHIELD_2 = 500001017;
    public static final int BLITZ_BURST_2 = 500001018;
    public static final int HEXA_BLITZ_SHIELD_3 = 500001019;
    public static final int BLITZ_BURST_3 = 500001020;

    private static final int[] BLITZ_BURSTS = {BLITZ_BURST, BLITZ_BURST_2, BLITZ_BURST_3};

    private static final int EXTRA_ATTACK_UNK = 1;

    private long nextBlitzBurst;
    private Set<Integer> blitzBurstTargets = Set.of();

    public Warrior(Char chr) {
        super(chr);
    }

    /** Blitz Burst registers itself (its Skill.wz extraSkillInfo names itself); its own attack registers nothing more. */
    @Override
    public boolean registersExtraSkills(int skillId) {
        return isBlitzBurst(skillId) || super.registersExtraSkills(skillId);
    }

    @Override
    public void afterAttackDamage(Client c, AttackInfo attackInfo) {
        blitzBurst(attackInfo);
        super.afterAttackDamage(c, attackInfo);
    }

    private static boolean isBlitzBurst(int skillId) {
        return Arrays.stream(BLITZ_BURSTS).anyMatch(burst -> burst == skillId);
    }

    /**
     * Blitz Burst: a direct attack of its skill list that lands has the client make the stab at the enemies it hit, once
     * per cooltimeMS. The stab is an extra skill: 272 0x14592a630 runs only skillType 3 skills as final attacks.
     */
    private void blitzBurst(AttackInfo attackInfo) {
        long now = Util.getCurrentTimeLong();
        if (attackInfo.mobAttackInfo.isEmpty() || now < nextBlitzBurst) {
            return;
        }
        for (int burst : BLITZ_BURSTS) {
            int slv = chr.getSkillLevel(burst);
            if (slv <= 0 || !SkillData.getTriggerSkills(burst).contains(attackInfo.skillId)) {
                continue;
            }
            SkillInfo si = SkillData.getSkillInfoOrLog(burst, "Blitz Burst");
            if (si == null) {
                return;
            }
            List<Integer> hits = attackInfo.mobAttackInfo.stream()
                    .filter(mai -> mai.mob != null && !mai.mobDies && mai.mob.getHp() > 0)
                    .map(mai -> mai.mobId).distinct().limit(si.getValue(mobCount, slv)).toList();
            if (hits.isEmpty()) {
                return;
            }
            nextBlitzBurst = now + si.getValue(cooltimeMS, slv);
            blitzBurstTargets = Set.copyOf(hits);
            chr.write(FieldPacket.registerExtraSkill(burst,
                    new ExtraSkillInfo(burst, chr.getPosition(), chr.isLeft(), 0, EXTRA_ATTACK_UNK).withTargets(hits)));
            return;
        }
    }

    /** The stab lands only on its trigger's hits (String.wz 500001016) inside its Skill.wz box, up to mobCount. */
    @Override
    public void keepLandingHits(AttackInfo attackInfo) {
        if (!isBlitzBurst(attackInfo.skillId)) {
            return;
        }
        Set<Integer> targets = blitzBurstTargets;
        blitzBurstTargets = Set.of();
        SkillInfo si = SkillData.getSkillInfoOrLog(attackInfo.skillId, "Blitz Burst");
        Rect box = si == null || si.getFirstRect() == null ? null : chr.getRectAround(si.getFirstRect());
        int max = si == null ? 0 : si.getValue(mobCount, Math.max(1, chr.getSkillLevel(attackInfo.skillId)));
        Field field = chr.getField();
        List<MobAttackInfo> kept = new ArrayList<>();
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = field == null ? null : field.getLifeByObjectID(Mob.class, mai.mobId);
            if (kept.size() < max && box != null && mob != null && targets.contains(mai.mobId)
                    && box.hasPositionInside(mob.getPosition())) {
                kept.add(mai);
            }
        }
        attackInfo.mobAttackInfo = kept;
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return id == JobConstants.JobEnum.WARRIOR.getJobId();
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
            slv = skill.getCurrentLevel();
            skillID = skill.getSkillId();
        }

        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        switch (attackInfo.skillId) {

        }
        if (!JobConstants.isPhantom(chr.getJob())) {
            super.handleAttack(c, attackInfo);
        }
    }


    // Skill related methods -------------------------------------------------------------------------------------------

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        if (!JobConstants.isPhantom(chr.getJob())) {
            super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        }
        Skill skill = chr.getSkill(skillId);
        SkillInfo si = null;
        if (skill != null || SkillConstants.isDivineEchoMimicSkills(skillId)) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Field field = chr.getField();
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (skillId) {
            case DarkKnight.MAGIC_CRASH_DRK:
            case Hero.MAGIC_CRASH_HERO:
            case Paladin.MAGIC_CRASH_PALLY:
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                o1.chr = chr;

                var rect = chr.getRectAround(si.getFirstRect());

                for (var mob : field.getMobsInRect(rect)) {
                    MobTemporaryStat mts = mob.getTemporaryStat();
                    if (Util.succeedProp(si.getValue(prop, slv))) {
                        mts.removeBuffs();
                        mts.addStatOptionsAndBroadcast(chr, MobStat.MagicCrash, o1);
                    }
                }
                break;
            case BLITZ_SHIELD_ATTACK:
                tsm.removeStatsBySkill(BLITZ_SHIELD_BUFF);
                break;
            case DarkKnight.EPIC_ADVENTURE_DRK:
            case Hero.EPIC_ADVENTURE_HERO:
            case Paladin.EPIC_ADVENTURE_PALA:
                o1.rOption = skillId;
                o1.nOption = si.getValue(indieDamR, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
            case BLITZ_SHIELD_BUFF:
            case HEXA_BLITZ_SHIELD: // HEXA Blitz Shield: the same shield read from the HEXA data (x = HP%, time)
            case HEXA_BLITZ_SHIELD_2:
            case HEXA_BLITZ_SHIELD_3:
                o1.nOption = chr.getHPPerc(si.getValue(x, slv));
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(BlitzShield, o1);
                break;
        }
        tsm.sendSetStatPacket();
    }


    public void handleRemoveCTS(CharacterTemporaryStat cts, Option o) {
        if (cts == BlitzShield && o.nOption > 0) {
            chr.write(UserLocal.userBonusAttackRequest(BLITZ_SHIELD_ATTACK));
        }

        super.handleRemoveCTS(cts, o);
    }


    // Hit related methods ---------------------------------------------------------------------------------------------
}

