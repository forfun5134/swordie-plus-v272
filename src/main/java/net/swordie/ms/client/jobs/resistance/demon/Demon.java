package net.swordie.ms.client.jobs.resistance.demon;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class Demon extends Job {

    //Demon Skills
    public static final int DARK_WINDS = 30010110;
    public static final int DEMONIC_BLOOD = 30010185;
    public static final int SECRET_ASSEMBLY = 30001281;

    // Demon V skill
    public static final int DEFENDER_OF_THE_DEMON = 400001013;
    public static final int DEFENDER_OF_THE_DEMON_MASTEMA_MARK = 400001016;
    public static final int HEXA_DEFENDER_OF_THE_DEMON_DS = 500001068;
    public static final int HEXA_MASTEMAS_MARK_DS = 500001069;
    public static final int HEXA_DEFENDER_OF_THE_DEMON_DA = 500001070;
    public static final int HEXA_MASTEMAS_MARK_DA = 500001071;
    public static final int TEMPLE_OF_TIME_CORRIDOR_1_FIELD = 927000000;

    private static final int[] addedSkills = new int[]{
            SECRET_ASSEMBLY,
            DARK_WINDS,
            DEMONIC_BLOOD,
    };

    private long mastemaMarkTime;

    public Demon(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(addedSkills, false);
        }
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return id == JobConstants.JobEnum.DEMON.getJobId();
    }


    public static boolean isDefenderOfTheDemon(int skillId) {
        return skillId == DEFENDER_OF_THE_DEMON || skillId == HEXA_DEFENDER_OF_THE_DEMON_DS
                || skillId == HEXA_DEFENDER_OF_THE_DEMON_DA;
    }

    /** The HEXA Mastema's Mark is the summon's id + 1 (Skill.wz 500001069 / 500001071, type 51 as 400001016). */
    private static int mastemasMarkOf(int defenderId) {
        return defenderId == DEFENDER_OF_THE_DEMON ? DEFENDER_OF_THE_DEMON_MASTEMA_MARK : defenderId + 1;
    }

    private static int defenderOfMark(int markId) {
        return markId == DEFENDER_OF_THE_DEMON_MASTEMA_MARK ? DEFENDER_OF_THE_DEMON : markId - 1;
    }

    /**
     * Mastema's Mark from a Defender of the Demon summon: the base one for q sec and w hits; the HEXA one for x hits
     * of its own data while Mastema stays.
     */
    public void giveMastemasMark(Summon mastema) {
        int defender = mastema.getSkillID();
        int slv = chr.getSkillLevel(defender);
        int mark = mastemasMarkOf(defender);
        SkillInfo si = SkillData.getSkillInfoById(defender == DEFENDER_OF_THE_DEMON ? defender : mark);
        if (slv <= 0 || si == null) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        o.nOption = 1;
        o.rOption = mark;
        long now = System.currentTimeMillis();
        if (defender == DEFENDER_OF_THE_DEMON) {
            o.tOption = si.getValue(q, slv);
            o.xOption = si.getValue(w, slv);
            mastemaMarkTime = now + 1000L * o.tOption;
        } else {
            o.setInMillis(true);
            o.tOption = (int) Math.max(0, mastema.getSpawnTime() + mastema.getSummonTerm() - now);
            o.xOption = si.getValue(x, slv);
            mastemaMarkTime = now + o.tOption;
        }
        tsm.putCharacterStatValue(MastemasMark, o);
        tsm.sendSetStatPacket();
    }

    private int mastemasMarkReduction(int mark) {
        int defender = defenderOfMark(mark);
        int slv = chr.getSkillLevel(defender);
        SkillInfo si = SkillData.getSkillInfoById(defender == DEFENDER_OF_THE_DEMON ? defender : mark);
        if (si == null) {
            return 0;
        }
        return si.getValue(defender == DEFENDER_OF_THE_DEMON ? s : y, slv);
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
        switch (attackInfo.skillId) {
        }

        super.handleAttack(c, attackInfo);
    }


    // Skill related methods -------------------------------------------------------------------------------------------

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        Skill skill = chr.getSkill(skillId);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (skillId) {
            case DemonSlayer.DEMONIC_FORTITUDE_DS:
            case DemonAvenger.DEMONIC_FORTITUDE_DA:
                o1.rOption = skillId;
                o1.nOption = si.getValue(indieDamR, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;


        }
        tsm.sendSetStatPacket();
    }


    // Hit related methods ---------------------------------------------------------------------------------------------

    @Override
    public void handleHit(Client c, InPacket inPacket, HitInfo hitInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o1 = new Option();


        // Mastema's Mark
        Option mark = tsm.getOption(MastemasMark);
        if (mark.nOption > 0 && hitInfo.hpDamage > 0) {
            int markId = mark.rOption;
            int dmgIntakeReduction = mastemasMarkReduction(markId);
            int count = mark.xOption;

            if (hitInfo.clientHpDamage < 0) { // a client's reported hit has it taken off already
                hitInfo.hpDamage -= (hitInfo.hpDamage * dmgIntakeReduction) / 100;
            }

            if (count > 0) {
                count--;
                o1.setInMillis(true);
                o1.nOption = 1;
                o1.rOption = markId;
                o1.tOption = (int) (mastemaMarkTime - System.currentTimeMillis());
                o1.xOption = count;
                tsm.putCharacterStatValue(MastemasMark, o1);
                tsm.sendSetStatPacket();
            } else {
                tsm.removeStatsBySkill(markId);
            }
        }

        super.handleHit(c, inPacket, hitInfo);
    }

    // Character creation related methods ---------------------------------------------------------------------------------------------
    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        chr.getAvatarData().getCharacterStat().setPosMap(TEMPLE_OF_TIME_CORRIDOR_1_FIELD);
    }

    @Override
    public void stopTimers() {
        super.stopTimers();
    }
}
