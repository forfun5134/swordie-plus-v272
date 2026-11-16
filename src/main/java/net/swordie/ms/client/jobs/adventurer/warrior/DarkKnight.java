package net.swordie.ms.client.jobs.adventurer.warrior;

import net.swordie.ms.client.jobs.common.PartyTargets;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

public class DarkKnight extends Warrior {
    public static final int EVIL_EYE = 1301013;
    public static final int HYPER_BODY = 1301007;
    public static final int SPEAR_SWEEP = 1301012;
    public static final int FINAL_ATTACK_SPEARMAN = 1300002;
    public static final int HEXA_FINAL_ATTACK = 1340007;


    public static final int EVIL_EYE_OF_DOMINATION = 1310013;
    public static final int CROSS_SURGE = 1311015;
    public static final int EVIL_EYE_SHOCK = 1301014;
    public static final int EVIL_EYE_SHOCK_2 = 1310018;
    public static final int EVIL_EYE_SHOCK_3 = 1321024;
    public static final int HEXA_EVIL_EYE_SHOCK = 1341008;
    public static final int EVIL_EYE_HEX_REINFORCE = 1320044;
    public static final int EVIL_EYE_AURA_REINFORCE = 1320045;
    public static final int HEX_OF_THE_EVIL_EYE = 1310016;
    public static final int LORD_OF_DARKNESS = 1310009;

    public static final int LA_MANCHA_SPEAR = 1311011;

    public static final int DARK_THIRST = 1321054; //Lv150
    public static final int DARK_RESONANCE = 1321015;
    public static final int MAPLE_WARRIOR_DARK_KNIGHT = 1321000;
    public static final int REVENGE_OF_THE_EVIL_EYE = 1320011;
    public static final int FINAL_PACT_INFO = 1320016;
    public static final int FINAL_PACT = 1320019;
    public static final int FINAL_PACT_REDUCE_TARGET = 1320047;
    public static final int FINAL_PACT_DAMAGE = 1320046;
    public static final int LESSER_PACT = 1320021;
    public static final int MODERATE_PACT = 1320022;
    public static final int GREATER_PACT = 1320023;
    public static final int ACCEPT_FINAL_PACT = 1321020;
    public static final int MAGIC_CRASH_DRK = 1321014;
    public static final int HEROS_WILL_DRK = 1321010;
    public static final int GUNGNIR_DESCENT = 1321013;
    public static final int EPIC_ADVENTURE_DRK = 1321053; //Lv200


    // V skills
    public static final int RADIANT_EVIL = 400011054;
    public static final int CALAMITOUS_CYCLONE = 400011068;
    public static final int CALAMITOUS_CYCLONE_FINAL_ATTACK = 400011069;
    public static final int DARKNESS_AURA = 400011047; // Uses SecondAtom
    public static final int DARKNESS_AURA_2 = 400011085;
    public static final int SPEAR_OF_DARKNESS = 400011004;
    public static final int HEXA_GUNGNIR_DESCENT = 1341000; // HEXA Gungnir's Descent
    // no Skill.wz stat for these
    private static final int SPEAR_SWEEP_STUN_SEC = 5; // hardcode-ok
    private static final int SPEAR_OF_DARKNESS_SEC = 2; // hardcode-ok


    public DarkKnight(Char chr) {
        super(chr);
    }


    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isDarkKnight(id);
    }

    private void spawnEvilEye(int skillID, int slv) {
        Field field = chr.getField();
        Summon evilEye = Summon.getSummonBy(chr, skillID, slv);
        evilEye.setMoveAbility(MoveAbility.Fly);
        evilEye.setAssistType(AssistType.Attack);
        field.spawnSummonAndRemoveOld(evilEye);
    }

    private Summon getEvilEye() {
        return chr.getField().getSummonByChrAndSkillId(chr, EVIL_EYE);
    }

    private void removeEvilEye() {
        if (getEvilEye() != null) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            chr.getField().removeSummon(getEvilEye());
            tsm.removeStatsBySkill(EVIL_EYE);
            tsm.removeStat(Beholder);
        }
    }

    public void healByEvilEye() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (chr.hasSkill(EVIL_EYE) && tsm.hasStatBySkillId(EVIL_EYE)) {
            Skill skill = chr.getSkill(EVIL_EYE);
            SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
            int slv = skill.getCurrentLevel();
            int amountHealed = si.getValue(hp, slv);
            if (chr.hasSkill(EVIL_EYE_AURA_REINFORCE)) {
                amountHealed = (int) (chr.getMaxHP() * 0.1F);
            }
            chr.heal(amountHealed);
        }
    }

    public void giveHexOfTheEvilEyeBuffs(Summon summon) {
        Skill skill = chr.getSkill(HEX_OF_THE_EVIL_EYE);
        int slv = skill.getCurrentLevel();
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());

        var rect = summon.getRectAround(si.getFirstRect());
        List<Char> chrList = PartyTargets.inRect(chr, rect);
        var eff = Effect.skillAffected(HEX_OF_THE_EVIL_EYE, (byte) 1, summon.getObjectId());

        var pad = si.getValue(epad, slv) + chr.getSkillStatValue(x, EVIL_EYE_HEX_REINFORCE);
        var tOpt = si.getValue(time, slv);

        for (var pChr : chrList) {
            var pTsm = pChr.getTemporaryStatManager();
            Option o1 = new Option();
            Option o2 = new Option();
            Option o3 = new Option();
            Option o4 = new Option();
            pChr.write(UserPacket.effect(eff));
            pChr.getField().broadcastPacket(UserRemote.effect(pChr.getId(), eff), pChr);


            o1.nOption = pad;
            o1.rOption = skill.getSkillId();
            o1.tOption = tOpt;
            pTsm.putCharacterStatValue(IndiePAD, o1);

            o2.nOption = pad;
            o2.rOption = skill.getSkillId();
            o2.tOption = tOpt;
            pTsm.putCharacterStatValue(IndieMAD, o2);

            o3.nOption = si.getValue(epdd, slv);
            o3.rOption = skill.getSkillId();
            o3.tOption = tOpt;
            pTsm.putCharacterStatValue(EPDD, o3);

            o4.rOption = skill.getSkillId();
            o4.nOption = si.getValue(indieCr, slv);
            o4.tOption = tOpt;
            pTsm.putCharacterStatValue(IndieCr, o4);
            pTsm.sendSetStatPacket();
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
            slv = skill.getCurrentLevel();
            skillID = skill.getSkillId();
        }

        if (hasHitMobs) {
            //Lord of Darkness
            lordOfDarkness();

            // Final Pact
            decreaseFinalPactCount(attackInfo);

            //Dark Thirst
            darkThirst();

            // Revenge of the Evil Eye: a direct attack that lands makes the Evil Eye strike too (cooldown)
            revengeOfTheEvilEye(attackInfo);

            reduceDarkResonanceCooldown(attackInfo);
        }

        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        switch (attackInfo.skillId) {

            case SPEAR_SWEEP:
                o1.nOption = 1;
                o1.rOption = skill.getSkillId();
                o1.tOption = SPEAR_SWEEP_STUN_SEC;
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                    if (mob == null || mob.isBoss()) {
                        continue;
                    }
                    MobTemporaryStat mts = mob.getTemporaryStat();
                    mts.addStatOptionsAndBroadcast(chr, MobStat.Stun, o1);
                }
                break;
            case EVIL_EYE:
                switch (attackInfo.summonSpecialSkillId) {
                    case EVIL_EYE_SHOCK:
                    case EVIL_EYE_SHOCK_2:
                    case EVIL_EYE_SHOCK_3:
                    case HEXA_EVIL_EYE_SHOCK:
                        skill = chr.getSkill(attackInfo.summonSpecialSkillId);
                        if (skill == null) {
                            break;
                        }
                        si = SkillData.getSkillInfoById(skill.getSkillId());
                        slv = skill.getCurrentLevel();

                        o1.nOption = 1;
                        o1.rOption = skill.getSkillId();
                        o1.tOption = si.getValue(time, slv);
                        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                            if (Util.succeedProp(si.getValue(prop, slv))) {
                                Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                                if (mob == null || mob.isBoss()) {
                                    continue;
                                }
                                MobTemporaryStat mts = mob.getTemporaryStat();
                                mts.addStatOptionsAndBroadcast(chr, MobStat.Stun, o1);
                            }
                        }
                        chr.setSkillCooldown(attackInfo.summonSpecialSkillId, chr.getSkillLevel(attackInfo.summonSpecialSkillId)); // hardcode-ok
                        break;
                    case RADIANT_EVIL:
                        if (!chr.hasSkillOnCooldown(RADIANT_EVIL) && chr.hasSkill(RADIANT_EVIL)) {
                            chr.applyMpCon(RADIANT_EVIL, chr.getSkillLevel(RADIANT_EVIL), attackInfo, attackInfo.sui,
                                    SkillUseSource.AttackUseRequest);
                            chr.setSkillCooldown(RADIANT_EVIL, chr.getSkillLevel(RADIANT_EVIL));
                        }
                        break;
                }
                break;
            case CALAMITOUS_CYCLONE_FINAL_ATTACK:
                if (hasHitMobs) {
                    chr.heal(chr.getHPPerc(10));
                }
                break;
            case DARKNESS_AURA:
                darknessAuraDrainLifeForce(attackInfo);
                break;
            case SPEAR_OF_DARKNESS:
                o2.nOption = -si.getValue(w, slv);
                o2.rOption = SPEAR_OF_DARKNESS;
                o2.tOption = SPEAR_OF_DARKNESS_SEC;
                tsm.putCharacterStatValue(IndieHitDamageInclHPR, o2);
                tsm.sendSetStatPacket();
                break;
        }
        super.handleAttack(c, attackInfo);
    }

    private void darkThirst() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm.getOptByCTSAndSkill(IndiePAD, DARK_THIRST) != null) {
            Skill skill = chr.getSkill(DARK_THIRST);
            int slv = skill.getCurrentLevel();
            SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
            int heal = si.getValue(x, slv);
            chr.heal(chr.getHPPerc(heal));
        }
    }

    private void lordOfDarkness() {
        if (chr.hasSkill(LORD_OF_DARKNESS)) {
            Skill skill = chr.getSkill(LORD_OF_DARKNESS);
            int slv = skill.getCurrentLevel();
            SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
            int proc = si.getValue(prop, slv);
            if (Util.succeedProp(proc)) {
                int heal = si.getValue(x, slv);
                chr.heal((int) (chr.getMaxHP() / ((double) 100 / heal)));
            }
        }
    }

    private Skill getFinalAtkSkill() {
        Skill skill = null;
        if (chr.hasSkill(FINAL_ATTACK_SPEARMAN)) {
            skill = chr.getSkill(FINAL_ATTACK_SPEARMAN);
        }
        if (chr.hasSkill(HEXA_FINAL_ATTACK)) {
            skill = chr.getSkill(HEXA_FINAL_ATTACK);
        }
        return skill;
    }

    @Override
    public int getFinalAttackSkill() {
        int fa = rollFinalAttack(getFinalAtkSkill(), 0);
        return fa != 0 ? fa : super.getFinalAttackSkill();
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
            case HYPER_BODY:
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(MaxHP, o1);
                o2.nOption = si.getValue(y, slv);
                o2.rOption = skillId;
                o2.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(MaxMP, o2);
                break;
            case CROSS_SURGE: {
                // GMS: CrossOverChain, n = x (the most final damage), x = damage taken reduction: y% of the missing
                // HP, at most z
                int missing = Math.max(0, chr.getMaxHP() - chr.getHP());
                o1.rOption = skillId;
                o1.nOption = si.getValue(x, slv);
                o1.xOption = (int) Math.min(si.getValue(z, slv), (long) missing * si.getValue(y, slv) / 100);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(CrossOverChain, o1);
                break;
            }
            case EVIL_EYE:
                if (getEvilEye() != null) {
                    removeEvilEye();
                }
                spawnEvilEye(skillId, slv);
                if (chr.hasSkill(EVIL_EYE_OF_DOMINATION)) {
                    o1.nOption = 1;
                    o1.rOption = skillId;
                    o1.sOption = EVIL_EYE_OF_DOMINATION;
                    o1.ssOption = 0;
                    tsm.putCharacterStatValue(Beholder, o1);
                }
                break;
            case DARK_RESONANCE:
                tsm.putCharacterStatValue(IndieIgnoreMobpdpR, new Option(si.getValue(x, slv), skillId, si.getValue(time, slv)));
                tsm.putCharacterStatValue(IndieBDR, new Option(si.getValue(indieBDR, slv), skillId, si.getValue(time, slv)));
                tsm.putCharacterStatValue(IndiePMdR, new Option(si.getValue(v, slv), skillId, si.getValue(time, slv)));
                chr.heal((int) (chr.getMaxHP() * (long) si.getValue(y, slv) / 100));
                break;
            case DARK_THIRST:
                o1.rOption = skillId;
                o1.nOption = si.getValue(indiePad, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePAD, o1);
                break;
            case ACCEPT_FINAL_PACT:
                acceptFinalPact(inPacket);
                break;
            case DARKNESS_AURA:
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                o1.xOption = 0; // life force
                tsm.putCharacterStatValue(DarknessAura, o1);
                break;

        }
        tsm.sendSetStatPacket();
    }

    public void increaseDarknessAuraLifeForce() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(DarknessAura)) {
            return;
        }

        Option o = tsm.getOption(DarknessAura);
        o.xOption += 1;
        var capLifeForce = chr.getSkillStatValue(s, DARKNESS_AURA);
        o.xOption = Math.max(0, Math.min(capLifeForce, o.xOption)); // cap to 15 Life Force

        tsm.updateBuff(DarknessAura, o);
    }

    public void darknessAuraDrainLifeForce(AttackInfo attackInfo) {
        var skillId = DARKNESS_AURA;
        if (!chr.hasSkill(skillId)) {
            return;
        }

        var si = SkillData.getSkillInfoById(skillId);

        if (si == null || si.getSecondAtomInfos().size() <= 0) {
            return;
        }
        var sai = si.getSecondAtomInfos().get(0);

        List<SecondAtom> saList = new ArrayList<>();
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
            if (mob == null) {
                continue;
            }
            var sa = SecondAtom.createFromInfo(chr, skillId, sai);
            sa.setTargetId(chr.getId());
            sa.setPosition(mob.getPosition());
            saList.add(sa);
        }

        chr.spawnSecondAtoms(saList);

        // Benefits of Darkness Aura Attack
        var healed = chr.getHPPerc(chr.getSkillStatValue(x, skillId));
        var diff = chr.getMaxHP() - chr.getHP();
        if (healed > diff) {
            var overMaxHp = healed - diff;
            var multi = chr.getSkillStatValue(v, DARKNESS_AURA);
            var protectiveShield = (int) ((multi * overMaxHp) / 100D);
            increaseDarknessAuraProtectiveShield(protectiveShield);
        }
        chr.heal(healed);
        increaseDarknessAuraLifeForce();
    }

    public void increaseDarknessAuraProtectiveShield() {
        var tsm = chr.getTemporaryStatManager();
        if (tsm.hasStatBySkillId(HYPER_BODY)) {
            var max = chr.getHPPerc(chr.getSkillStatValue(y, DARKNESS_AURA));
            increaseDarknessAuraProtectiveShield(max);
        }
    }

    private void increaseDarknessAuraProtectiveShield(int shield) {
        var tsm = chr.getTemporaryStatManager();
        var newShield = shield;
        if (tsm.hasStat(ProtectiveShield)) {
            newShield += tsm.getOption(ProtectiveShield).nOption;
        }

        var opt = new Option(Math.max(0, Math.min(newShield, chr.getHPPerc(chr.getSkillStatValue(y, DARKNESS_AURA)))), 0, 40);
        tsm.putCharacterStatValue(ProtectiveShield, opt);
        tsm.sendSetStatPacket();
    }

    public int alterCooldownSkill(int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Skill skill = chr.getSkill(skillId);
        if (skill != null) {
            SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());

            switch (skillId) {
                case GUNGNIR_DESCENT:
                case HEXA_GUNGNIR_DESCENT:
                    if (tsm.hasStat(Reincarnation)) {
                        return 0;
                    }
            }
        }
        return super.alterCooldownSkill(skillId, slv, attackInfo, sui, source);
    }

    public void handleRemoveCTS(CharacterTemporaryStat cts, Option o) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (cts == IndieSummon && tsm.hasStat(Beholder)) {
            tsm.removeStat(Beholder);
        } else if (cts == DarknessAura) {
            chr.write(UserLocal.userBonusAttackRequest(DARKNESS_AURA_2));
            tsm.removeStat(ProtectiveShield);
        }
        super.handleRemoveCTS(cts, o);
    }

    @Override
    public void handleKeyDownSkill(Char chr, int skillID, InPacket inPacket) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o1 = new Option();
        if (skillID == CALAMITOUS_CYCLONE) {
            o1.nOption = SkillData.getSkillInfoById(CALAMITOUS_CYCLONE).getValue(x, 1); // speed change
            o1.rOption = skillID;
            tsm.putCharacterStatValue(KeyDownMoving, o1);
            tsm.sendSetStatPacket();
        }
        super.handleKeyDownSkill(chr, skillID, inPacket);
    }

    // Hit related methods ---------------------------------------------------------------------------------------------

    @Override
    public void handleHit(Client c, InPacket inPacket, HitInfo hitInfo) {
        super.handleHit(c, inPacket, hitInfo);
    }

    private void reduceDarkResonanceCooldown(AttackInfo attackInfo) {
        SkillInfo si = SkillData.getSkillInfoById(DARK_RESONANCE);
        if (si == null || attackInfo.summonID != 0 || !chr.hasSkillOnCooldown(DARK_RESONANCE)
                || !si.getSkillList(1).contains(attackInfo.skillId)) {
            return;
        }
        chr.reduceSkillCoolTime(DARK_RESONANCE, (int) (si.getValueD(t, chr.getSkillLevel(DARK_RESONANCE)) * 1000));
    }

    private void revengeOfTheEvilEye(AttackInfo attackInfo) {
        if (!chr.hasSkill(REVENGE_OF_THE_EVIL_EYE) || chr.hasSkillOnCooldown(REVENGE_OF_THE_EVIL_EYE)
                || net.swordie.ms.constants.SkillConstants.isSummon(attackInfo.skillId)) {
            return;
        }
        Summon evilEye = getEvilEye();
        Mob mob = attackInfo.mobAttackInfo.stream().map(mai -> mai.mob).filter(java.util.Objects::nonNull)
                .findFirst().orElse(null);
        if (evilEye == null || mob == null) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(REVENGE_OF_THE_EVIL_EYE);
        int slv = chr.getSkillLevel(REVENGE_OF_THE_EVIL_EYE);
        chr.write(Summoned.summonBeholderRevengeAttack(evilEye, mob.getObjectId()));
        chr.addSkillCoolTime(REVENGE_OF_THE_EVIL_EYE, Math.max(1, si.getValue(cooltime, slv)) * 1000);
    }

    /** @return whether Final Pact kept the Dark Knight alive */
    public boolean reviveByFinalPact() {
        var skill = chr.getSkill(FINAL_PACT_INFO);
        if (skill == null || chr.hasSkillOnCooldown(FINAL_PACT_INFO)) {
            return false;
        }

        var skillId = skill.getSkillId();
        var slv = skill.getCurrentLevel();
        var si = SkillData.getSkillInfoById(skillId);

        var tsm = chr.getTemporaryStatManager();
        // the accepted pact (Lesser/Moderate/Greater) sets invincibility, cooldown and the mission
        int pactId = getAcceptedPact();
        SkillInfo pactSi = SkillData.getSkillInfoById(pactId);
        if (pactSi != null) {
            si = pactSi;
        }
        var mobsToDefeat = si.getValue(z, slv);

        var o1 = new Option();
        var o2 = new Option();
        var o3 = new Option();
        var o4 = new Option();
        var o5 = new Option();

        chr.heal(chr.getMaxHP(), false, true);
        chr.healMP(chr.getMaxMP());

        var eff = Effect.showFinalPactEffect(FINAL_PACT, slv, 0, true);
        chr.write(UserPacket.effect(eff));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), eff), chr);

        o1.nOption = 1;
        o1.rOption = FINAL_PACT;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(Reincarnation, o1);
        // mission: defeat z monsters (or hit a boss z times) within u seconds to cut the cooldown by y seconds
        var mission = new Option();
        mission.nOption = 1;
        mission.rOption = pactId;
        mission.tOption = Math.max(si.getValue(time, slv), si.getValue(u, slv));
        mission.xOption = (int) (chr.hasSkill(FINAL_PACT_REDUCE_TARGET) ? mobsToDefeat * 0.7F : mobsToDefeat);
        tsm.putCharacterStatValue(ReincarnationMission, mission);
        o2.nOption = 1;
        o2.rOption = FINAL_PACT;
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieNotDamaged, o2);
        var damR = chr.getSkillStatValue(damage, FINAL_PACT_DAMAGE);
        if (damR > 0) {
            o3.rOption = FINAL_PACT;
            o3.nOption = damR;
            o3.tOption = si.getValue(time, slv);
            tsm.putCharacterStatValue(IndiePMdR, o3);
        }
        o4.nOption = 100; // hardcode-ok: full
        o4.rOption = FINAL_PACT;
        o4.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IgnoreAllImmune, o4);
        o5.nOption = 100; // hardcode-ok: full
        o5.rOption = FINAL_PACT;
        o5.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IgnoreAllCounter, o5);
        tsm.sendSetStatPacket();

        chr.addSkillCoolTime(FINAL_PACT_INFO, si.getValue(cooltime, slv) * 1000);
        chr.resetSkillCoolTime(GUNGNIR_DESCENT);
        return true;
    }

    public void decreaseFinalPactCount(AttackInfo attackInfo) {
        var tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(ReincarnationMission)) {
            return;
        }
        var opt = tsm.getOption(ReincarnationMission);
        long done = attackInfo.mobAttackInfo.stream().filter(mai -> mai.mobDies || (mai.mob != null && mai.mob.isBoss())).count();
        if (done <= 0) {
            return;
        }
        opt.xOption = (int) Math.max(0, opt.xOption - done);
        if (opt.xOption == 0) {
            SkillInfo pactSi = SkillData.getSkillInfoById(opt.rOption);
            int slv = Math.max(1, chr.getSkillLevel(FINAL_PACT_INFO));
            if (pactSi != null) {
                chr.reduceSkillCoolTime(FINAL_PACT_INFO, pactSi.getValue(y, slv) * 1000);
            }
            tsm.removeStat(ReincarnationMission);
        } else {
            tsm.updateBuff(ReincarnationMission, opt);
        }
    }

    // Accept Final Pact picks the pact; each use moves to the next one (Lesser -> Moderate -> Greater)
    private int getAcceptedPact() {
        var tsm = chr.getTemporaryStatManager();
        int mode = tsm.hasStat(ReincarnationOnOff) ? tsm.getOption(ReincarnationOnOff).nOption : 1;
        return switch (mode) {
            case 2 -> MODERATE_PACT;
            case 3 -> GREATER_PACT;
            default -> LESSER_PACT;
        };
    }

    private void acceptFinalPact(InPacket inPacket) {
        var tsm = chr.getTemporaryStatManager();
        int mode = tsm.hasStat(ReincarnationOnOff) ? tsm.getOption(ReincarnationOnOff).nOption % 3 + 1 : 1;
        if (inPacket != null && inPacket.getUnreadAmount() > 0) {
            org.apache.logging.log4j.LogManager.getLogger().debug("[FinalPact] accept pact packet tail: " + inPacket);
        }
        tsm.putCharacterStatValue(ReincarnationOnOff, new Option(mode, ACCEPT_FINAL_PACT, 0));
        tsm.sendSetStatPacket();
    }


    @Override
    public void stopTimers() {

        super.stopTimers();
    }
}


