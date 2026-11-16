package net.swordie.ms.client.jobs.adventurer.thief;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.adventurer.Beginner;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Util;

import java.util.List;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class Thief extends Beginner {

    // Rogue
    public static final int HASTE = 4001005; //Buff
    public static final int DARK_SIGHT = 4001003; //Buff


    // V Skill
    public static final int SHADOW_WALKER = 400001023;
    public static final int HEXA_SHADOW_WALKER_NL = 500001030;
    public static final int HEXA_SHADOW_WALKER_SHAD = 500001032;
    public static final int HEXA_SHADOW_WALKER_DB = 500001034;

    // String.wz Shadow Meld: "Cooldown upon successful dodge: 5 sec."
    private static final int SHADOW_MELD_COOLDOWN_MS = 5000;
    private static final int SHADOW_MELD_TIMER = -BladeMaster.SHADOW_MELD;

    private int darkSightCount = 0;
    private int darknessFragmentsUsed;
    private boolean shadowMeldReady;

    public Thief(Char chr) {
        super(chr);
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return id == JobConstants.JobEnum.THIEF.getJobId();
    }

    /** A dodge (or a hit on Mirrored Target) readies Shadow Meld once per 5 sec.; the client then asks for the buff. */
    public void readyShadowMeld() {
        if (!chr.hasSkill(BladeMaster.SHADOW_MELD) || chr.hasSkillOnCooldown(SHADOW_MELD_TIMER)) {
            return;
        }
        chr.addSkillCoolTime(SHADOW_MELD_TIMER, SHADOW_MELD_COOLDOWN_MS);
        shadowMeldReady = true;
        chr.write(UserLocal.dodgeSkillReady());
    }

    @Override
    public void handleDodgeSkillRequest(int skillId) {
        if (skillId != BladeMaster.SHADOW_MELD || !shadowMeldReady) {
            super.handleDodgeSkillRequest(skillId);
            return;
        }
        shadowMeldReady = false;
        int slv = chr.getSkillLevel(BladeMaster.SHADOW_MELD);
        SkillInfo si = SkillData.getSkillInfoById(BladeMaster.SHADOW_MELD);
        if (si == null || slv <= 0) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndiePAD, new Option(si.getValue(indiePad, slv), BladeMaster.SHADOW_MELD, si.getValue(time, slv)));
        tsm.sendSetStatPacket();
    }

    private static boolean isHexaShadowWalker(int skillId) {
        return skillId == HEXA_SHADOW_WALKER_NL || skillId == HEXA_SHADOW_WALKER_SHAD || skillId == HEXA_SHADOW_WALKER_DB;
    }

    private static boolean isShadowWalker(int skillId) {
        return skillId == SHADOW_WALKER || isHexaShadowWalker(skillId);
    }

    /** The Darkness Fragment hit of a HEXA Shadow Walker buff is the next id (Skill.wz 500001031, 033, 035). */
    private static int darknessFragmentOf(int shadowWalkerId) {
        return shadowWalkerId + 1;
    }

    private int activeShadowWalker() {
        Option o = chr.getTemporaryStatManager().getOption(DarkSight);
        return o != null && isShadowWalker(o.rOption) ? o.rOption : 0;
    }

    /** HEXA Shadow Walker: a landed skill spends a Darkness Fragment for a bonus hit, s fragments a cast, one per t sec. */
    private void useDarknessFragment(AttackInfo attackInfo) {
        int buffId = activeShadowWalker();
        if (!isHexaShadowWalker(buffId)) {
            return;
        }
        int fragment = darknessFragmentOf(buffId);
        if (attackInfo.skillId == fragment || chr.hasSkillOnCooldown(-fragment)) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(buffId);
        int slv = chr.getSkillLevel(buffId);
        if (si == null || slv <= 0 || darknessFragmentsUsed >= si.getValue(s, slv)) {
            return;
        }
        darknessFragmentsUsed++;
        chr.addSkillCoolTime(-fragment, (int) (si.getValueD(t, slv) * 1000));
        List<Integer> mobs = attackInfo.mobAttackInfo.stream().map(mai -> mai.mobId).toList();
        chr.write(UserLocal.userBonusAttackRequest(fragment, mobs));
    }

    private Skill getAdvDarkSightSkill() {
        Skill skill = null;
        if (chr.hasSkill(Shadower.ADVANCED_DARK_SIGHT_SHAD)) {
            skill = chr.getSkill(Shadower.ADVANCED_DARK_SIGHT_SHAD);
        } else if (chr.hasSkill(BladeMaster.ADVANCED_DARK_SIGHT_DB)) {
            skill = chr.getSkill(BladeMaster.ADVANCED_DARK_SIGHT_DB);
        }
        return skill;
    }

    /**
     * Attacking ends Dark Sight (GMS resets it right after the attack) unless Advanced Dark Sight's chance keeps it or
     * Smoke Screen / Shadow Veil is up; Advanced Dark Sight can also put the player back into it.
     */
    private void procAdvDarkSight(AttackInfo attackInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!chr.hasSkill(DARK_SIGHT) || activeShadowWalker() != 0) {
            return;
        }
        Skill skill = getAdvDarkSightSkill();
        SkillInfo si = skill == null ? null : SkillData.getSkillInfoById(skill.getSkillId());
        int slv = skill == null ? 0 : skill.getCurrentLevel();
        if (tsm.getOptByCTSAndSkill(DarkSight, DARK_SIGHT) != null) {
            boolean kept = (si != null && Util.succeedProp(si.getValue(prop, slv)))
                    || tsm.hasStatBySkillId(Shadower.SMOKE_SCREEN) || tsm.hasStatBySkillId(Shadower.SHADOW_VEIL);
            if (!kept) {
                breakDarkSightOnAttack(attackInfo, DARK_SIGHT);
            }
        } else if (si != null && (Util.succeedProp(si.getValue(x, slv))
                || (skill.getSkillId() == Shadower.ADVANCED_DARK_SIGHT_SHAD && tsm.hasStatBySkillId(Shadower.SMOKE_SCREEN)))) {
            handleSkill(chr, tsm, DARK_SIGHT, chr.getSkillLevel(DARK_SIGHT), null, new SkillUseInfo());
        }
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
            skillID = SkillConstants.getActualSkillIDfromSkillID(skill.getSkillId());
        }
        if (!SkillConstants.isSummon(attackInfo.skillId) && hasHitMobs) {
            // Venom & Toxic Venom Passives
            applyPassiveDoTSkillsOnMob(attackInfo);
        }

        // Proc Adv Dark Sight
        if (!(SkillConstants.isSummon(attackInfo.skillId) || SkillConstants.isAffectedArea(attackInfo.skillId))) {
            procAdvDarkSight(attackInfo);
            if (hasHitMobs) {
                useDarknessFragment(attackInfo);
            }
        }


        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        switch (attackInfo.skillId) {


            case BladeMaster.SUDDEN_RAID_DB:
                chr.reduceSkillCoolTime(BladeMaster.FINAL_CUT, (int) (chr.getRemainingCoolTime(BladeMaster.FINAL_CUT) * 0.2F));
                // fall through
            case Shadower.SUDDEN_RAID_SHAD:
            case NightLord.SUDDEN_RAID_NL:
            case NightLord.HEXA_SUDDEN_RAID:
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                    if (mob == null) {
                        continue;
                    }
                    MobTemporaryStat mts = mob.getTemporaryStat();
                    mts.createAndAddBurnedInfo(chr, skill);
                }
                break;

            // Boomerang Stab / Flying Assaulter stuns are applied in Shadower / BladeMaster


        }
        if (!JobConstants.isPhantom(chr.getJob())) {
            super.handleAttack(c, attackInfo);
        }
    }

    private Skill getPassiveDoTSkill() {
        Skill skill = null;
        if (chr.hasSkill(NightLord.VENOM_NL)) {
            skill = chr.getSkill(NightLord.VENOM_NL);
        }
        if (chr.hasSkill(Shadower.VENOM_SHAD)) {
            skill = chr.getSkill(Shadower.VENOM_SHAD);
        }
        if (chr.hasSkill(BladeMaster.VENOM_DB)) {
            skill = chr.getSkill(BladeMaster.VENOM_DB);
        }
        if (chr.hasSkill(NightLord.TOXIC_VENOM_NL)) {
            skill = chr.getSkill(NightLord.TOXIC_VENOM_NL);
        }
        if (chr.hasSkill(Shadower.TOXIC_VENOM_SHAD)) {
            skill = chr.getSkill(Shadower.TOXIC_VENOM_SHAD);
        }
        if (chr.hasSkill(BladeMaster.TOXIC_VENOM_DB)) {
            skill = chr.getSkill(BladeMaster.TOXIC_VENOM_DB);
        }
        return skill;
    }

    private void applyPassiveDoTSkillsOnMob(AttackInfo attackInfo) {
        if (getPassiveDoTSkill() == null) {
            return;
        }
        Skill skill = getPassiveDoTSkill();
        int slv = skill.getCurrentLevel();
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        int proc = si.getValue(prop, slv);
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            if (Util.succeedProp(proc)) {
                Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                if (mob == null) {
                    continue;
                }
                MobTemporaryStat mts = mob.getTemporaryStat();
                mts.createAndAddBurnedInfo(chr, skill.getSkillId(), slv, si.getValue(dotSuperpos, slv));
            }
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
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (skillId) {
            case DARK_SIGHT:
                darkSightCount = 0;
                // fall through
            case HEXA_SHADOW_WALKER_NL:
            case HEXA_SHADOW_WALKER_SHAD:
            case HEXA_SHADOW_WALKER_DB:
                darknessFragmentsUsed = 0;
                // fall through
            case SHADOW_WALKER:
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(DarkSight, o1);
                break;
            case NightLord.SHADOW_PARTNER_NL:
            case Shadower.SHADOW_PARTNER_SHAD:
            case BladeMaster.MIRROR_IMAGE:
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(ShadowPartner, o1);
                break;
            case NightLord.DARK_FLARE_NL:
            case NightLord.HEXA_DARK_FLARE:
            case Shadower.DARK_FLARE_SHAD:
            case Shadower.HEXA_DARK_FLARE:
                Summon summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setFlyMob(false);
                summon.setAttackActive(true);
                summon.setMoveAbility(MoveAbility.Stop);
                summon.setAssistType(AssistType.Attack);
                chr.getField().spawnSummonAndRemoveOld(summon);
                break;
            case BladeMaster.EPIC_ADVENTURE_DB:
            case NightLord.EPIC_ADVENTURE_NL:
            case Shadower.EPIC_ADVENTURE_SHAD:
                o1.rOption = skillId;
                o1.nOption = si.getValue(indieDamR, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
        }
        tsm.sendSetStatPacket();
    }

    public int alterCooldownSkill(int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        switch (skillId) {
            case DARK_SIGHT:
                return 0;
        }

        return super.alterCooldownSkill(skillId, slv, attackInfo, sui, source);
    }

    public void handleRemoveCTS(CharacterTemporaryStat cts, Option o) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (cts == DarkSight && o != null && o.rOption == DARK_SIGHT) {
            SkillInfo si = SkillData.getSkillInfoById(DARK_SIGHT);
            int slv = chr.getSkillLevel(DARK_SIGHT);
            int totalCooltime = (si.getValue(cooltime, slv) * 1000) * Math.min(darkSightCount, si.getValue(y, slv));
            if (totalCooltime > 0) {
                chr.addSkillCoolTime(DARK_SIGHT, totalCooltime);
            }
        }

        super.handleRemoveCTS(cts, o);
    }


    // Hit related methods ---------------------------------------------------------------------------------------------

    @Override
    public void handleHit(Client c, InPacket inPacket, HitInfo hitInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();

        if (hitInfo.hpDamage <= 0) {
            readyShadowMeld();
        }

        if (chr.hasSkill(DARK_SIGHT)) {
            if (hitInfo.hpDamage <= 0 && tsm.getOptByCTSAndSkill(DarkSight, DARK_SIGHT) != null) {
                darkSightCount++;
            }
        }
        super.handleHit(c, inPacket, hitInfo);
    }
}