package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.*;
import net.swordie.ms.client.character.skills.shootobject.ShootObjectSkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillChangeConstants;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

public class FirePoison extends Magician {
    public static final int MP_EATER_FP = 2100000;
    public static final int IGNITE = 2101010;
    public static final int POISON_BREATH = 2101005;
    public static final int MEDITATION_FP = 2101001;
    public static final int IGNITE_AA = 2100010;


    public static final int ELEMENTAL_ADAPTATION_FP = 2111011;
    public static final int BURNING_MAGIC = 2110000;
    public static final int POISON_MIST = 2111003;
    public static final int TELEPORT_MASTERY_FP = 2111007;


    public static final int PARALYZE = 2121006;
    public static final int MIST_ERUPTION = 2121003;
    public static final int FLAME_HAZE = 2121011;
    public static final int INFINITY_FP = 2120004; // v271 passive (v265 2121004)
    public static final int IFRIT = 2121005;
    public static final int MAPLE_WARRIOR_FP = 2121000;
    public static final int ELEMENTAL_DRAIN = 2100009;
    public static final int FERVENT_DRAIN = 2120014;
    public static final int METEOR_SHOWER = 2121007;
    public static final int METEOR_SHOWER_FA = 2120013;
    public static final int HEXA_METEOR_SHOWER = 2141012;
    public static final int HEXA_METEOR_SHOWER_FA = 2140013;
    public static final int ARCANE_AIM_FP = 2120010;
    public static final int HEROS_WILL_FP = 2121008;
    public static final int POISON_MIST_AFTERMATH = 2120044;
    public static final int POISON_MIST_CRIPPLE = 2120045;
    public static final int PARALYZE_CRIPPLE = 2120047;
    public static final int EPIC_ADVENTURE_FP = 2121053;
    public static final int INFERNO_AURA = 2121054;
    public static final int MEGIDDO_FLAME = 2121052;
    public static final int MEGIDDO_FLAME_ATOM = 2121055;


    // V skills
    public static final int DOT_PUNISHER = 400021001;
    public static final int POISON_NOVA = 400021028;
    public static final int POISON_NOVA_EXPLOSION = 400021029;
    public static final int ELEMENTAL_FURY = 400021066;
    public static final int POISON_CHAIN_1 = 400021101;
    public static final int POISON_CHAIN_2 = 400021102;
    public static final int POISON_CHAIN_3 = 400021103;
    public static final int HEXA_FLAME_HAZE = 2141003; // HEXA Flame Haze
    public static final int HEXA_PARALYZE = 2141000; // HEXA Flame Sweep
    public static final int HEXA_PARALYZE_2 = 2141001; // HEXA Flame Sweep, every 3rd cast
    public static final int INFERNAL_VENOM_BUFF = 2141501;
    public static final int HEXA_MIST_ERUPTION = 2141005; // HEXA Mist Eruption
    public static final int HEXA_IFRIT = 2141009; // HEXA Ifrit
    public static final int HEXA_MEGIDDO_FLAME = 2141010; // HEXA Megiddo Flame
    public static final int HEXA_IGNITE_2 = 2141007; // HEXA Ignite
    public static final int HEXA_INFERNO_AURA = 2141006; // HEXA Inferno Aura
    public static final int HEXA_POISON_MIST = 2141004;
    /** The mists Mist Eruption may detonate (the caster's own only). */
    public static final java.util.Set<Integer> ERUPTABLE_MISTS = java.util.Set.of(POISON_MIST, HEXA_POISON_MIST);
    public static final int CREEPING_TOXIN = 2111013;
    public static final int HEXA_CREEPING_TOXIN = 2141014;
    public static final int INFERNAL_VENOM = 2141500;




    private List<Integer> explodeShootObjList;
    private int ferventDrainStack;

    public FirePoison(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {

        }
    }

    public List<Integer> getExplodeShootObjList() {
        return explodeShootObjList;
    }

    public void setExplodeShootObjList(List<Integer> explodeShootObjList) {
        this.explodeShootObjList = explodeShootObjList;
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isFirePoison(id);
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
        // Ignite
        applyIgniteOnMob(attackInfo, tsm);
        if (attackInfo.skillId == HEXA_PARALYZE) {
            hexaFlameSweep();
        } else if (attackInfo.skillId == INFERNAL_VENOM_BUFF && !tsm.hasStat(SixthDotBasedBuff)) {
            // Infernal Venom: Elemental Drain limit +x stacks for time sec
            SkillInfo venomSi = SkillData.getSkillInfoById(INFERNAL_VENOM);
            int venomLv = Math.max(1, chr.getSkillLevel(INFERNAL_VENOM));
            Option venom = new Option();
            venom.nOption = venomSi.getValue(x, venomLv);
            venom.rOption = INFERNAL_VENOM_BUFF;
            venom.tOption = venomSi.getValue(time, venomLv);
            tsm.putCharacterStatValue(SixthDotBasedBuff, venom);
            tsm.sendSetStatPacket();
        }

        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        Field field = chr.getField();
        switch (attackInfo.skillId) {
            case POISON_BREATH: {
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    if (mai.mob != null) {
                        mai.mob.getTemporaryStat().createAndAddBurnedInfo(chr, skillID, slv);
                    }
                }
                break;
            }
            case POISON_MIST:
            case HEXA_POISON_MIST: {
                AffectedArea aa = AffectedArea.getAffectedArea(chr, attackInfo);
                aa.setPosition(new Position(attackInfo.forcedXSh, attackInfo.forcedYSh));
                aa.setRect(aa.getPosition().getRectAround(si.getFirstRect()));
                aa.setDelay((short) 9);
                field.spawnAffectedArea(aa);
                break;
            }
            case TELEPORT_MASTERY_FP:
                castTeleportMasteryFp(attackInfo, chr, skill, skillID, si, slv);
                break;
            case FLAME_HAZE:
            case HEXA_FLAME_HAZE:
                castFlameHaze(attackInfo, chr, skill, skillID, si, slv);
                break;
            case PARALYZE:
            case HEXA_PARALYZE:
                castParalyze(attackInfo, chr, skillID, si, slv);
                break;
            case MIST_ERUPTION:
            case HEXA_MIST_ERUPTION:
                castMistEruption(attackInfo, chr, skillID, si, slv, field);
                break;
            case MEGIDDO_FLAME_ATOM:
                castMegiddoFlameAtom(attackInfo, chr, skillID, slv);
                break;
            case IFRIT:
            case HEXA_IFRIT:
                castIfrit(attackInfo, chr, skillID, slv);
                break;
            case DOT_PUNISHER:
                castDotPunisher(attackInfo, chr, skillID, slv);
                break;
            case POISON_NOVA:
            case POISON_NOVA_EXPLOSION:
                castPoisonNova(attackInfo, chr, skillID, slv);
                break;
            case POISON_CHAIN_1:
                castPoisonChain1(attackInfo, chr, slv);
                break;
        }
        super.handleAttack(c, attackInfo);
        giveFerventDrain();
    }

    private void castTeleportMasteryFp(AttackInfo attackInfo, Char chr, Skill skill, int skillID, SkillInfo si, int slv) {
        Option o1 = new Option();
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            if (Util.succeedProp(si.getValue(prop, slv))) {
                Mob mob = mai.mob;
                if (mob == null) {
                    continue;
                }
                MobTemporaryStat mts = mob.getTemporaryStat();
                if (!mob.isBoss() && !mob.getMobInfo().isMoveStopImmune() && Util.succeedProp(si.getValue(subProp, slv))) {
                    o1.nOption = 1;
                    o1.rOption = skill.getSkillId();
                    o1.tOption = si.getValue(time, slv);
                    mts.addStatOptions(MobStat.Stun, o1);
                }
                mts.createAndAddBurnedInfo(chr, skillID, slv);
            }
        }
    }

    private void castFlameHaze(AttackInfo attackInfo, Char chr, Skill skill, int skillID, SkillInfo si, int slv) {
        Option o1 = new Option();
        Option o2 = new Option();
        o1.nOption = 1;
        o1.rOption = skill.getSkillId();
        o1.tOption = si.getValue(time, slv);

        o2.nOption = si.getValue(x, slv); // already negative in si
        o2.rOption = skill.getSkillId();
        o2.tOption = si.getValue(time, slv);
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null) {
                continue;
            }
            if (Util.succeedProp(si.getValue(prop, slv))) {
                MobTemporaryStat mts = mob.getTemporaryStat();
                if (!mob.isBoss()) {
                    mts.addStatOptionsAndBroadcast(chr, MobStat.DodgeBodyAttack, o1); //Untouchable (physical dmg) Mob Stat
                }
                mts.addStatOptionsAndBroadcast(chr, MobStat.Speed, o2);
                mts.createAndAddBurnedInfo(chr, skillID, slv);
            }
        }
    }

    private void castParalyze(AttackInfo attackInfo, Char chr, int skillID, SkillInfo si, int slv) {
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null) {
                continue;
            }
            MobTemporaryStat mts = mob.getTemporaryStat();
            int dotDmg = si.getValue(dot, slv);
            if (chr.hasSkill(PARALYZE_CRIPPLE)) {
                dotDmg += chr.getSkillStatValue(dot, PARALYZE_CRIPPLE);
            }
            mts.createAndAddBurnedInfo(chr, skillID, slv, 1, dotDmg);
        }
    }

    private void castMistEruption(AttackInfo attackInfo, Char chr, int skillID, SkillInfo si, int slv, Field field) {
        if (getExplodeShootObjList() != null && getExplodeShootObjList().size() > 0) {
            chr.write(UserPacket.shootObjectExplodeResult(chr.getId(), getExplodeShootObjList()));
            getExplodeShootObjList().clear();
        }
        var hasHitMobWith5DotCount = false;
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null) {
                continue;
            }
            var dotCount = mob.getTemporaryStat().getBurnsFromOwner(chr.getId()).size();
            if (dotCount >= si.getValue(s, slv)) {
                hasHitMobWith5DotCount = true;
                break;
            }
        }
        if (hasHitMobWith5DotCount) {
            chr.reduceSkillCoolTime(skillID, si.getValue(s2, slv));
        }
        boolean erupted = false;
        for (int id : attackInfo.mists) {
            erupted |= field.removeAffectedAreaByMistEruption(chr, id, ERUPTABLE_MISTS, false);
        }
        if (erupted) {
            chr.resetSkillCoolTime(FLAME_HAZE);
        }
    }

    private void castMegiddoFlameAtom(AttackInfo attackInfo, Char chr, int skillID, int slv) {
        skillID = MEGIDDO_FLAME;
        slv = chr.getSkillLevel(MEGIDDO_FLAME);
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null) {
                continue;
            }
            MobTemporaryStat mts = mob.getTemporaryStat();
            mts.createAndAddBurnedInfo(chr, skillID, slv, SkillChangeConstants.PRE_PORT_CUSTOMS ? SkillChangeConstants.MEGIDDO_FLAME_DOT_STACK : 1); // [Fire Poison] Custom Skill Change
        }
    }

    private void castIfrit(AttackInfo attackInfo, Char chr, int skillID, int slv) {
        if (attackInfo.skillId == MEGIDDO_FLAME_ATOM) {
            skillID = MEGIDDO_FLAME;
            slv = chr.getSkillLevel(MEGIDDO_FLAME);
        }
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null) {
                continue;
            }
            MobTemporaryStat mts = mob.getTemporaryStat();
            mts.createAndAddBurnedInfo(chr, skillID, slv);
        }
    }

    private void castDotPunisher(AttackInfo attackInfo, Char chr, int skillID, int slv) {
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null) {
                continue;
            }
            MobTemporaryStat mts = mob.getTemporaryStat();
            mts.createAndAddBurnedInfo(chr, skillID, slv);
        }
    }

    private void castPoisonNova(AttackInfo attackInfo, Char chr, int skillID, int slv) {
        skillID = POISON_NOVA;
        slv = chr.getSkillLevel(POISON_NOVA);
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null) {
                continue;
            }
            MobTemporaryStat mts = mob.getTemporaryStat();
            mts.createAndAddBurnedInfo(chr, skillID, slv);
        }
    }

    private void castPoisonChain1(AttackInfo attackInfo, Char chr, int slv) {
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null) {
                continue;
            }
            MobTemporaryStat mts = mob.getTemporaryStat();
            mts.createAndAddBurnedInfo(chr, POISON_CHAIN_2, slv);
        }
    }

    private void createMegiddoFlameForceAtom(List<Mob> mobs) {
        if (mobs.size() == 0) {
            return;
        }

        for (Mob mob : mobs) {
            ForceAtomEnum fae = ForceAtomEnum.MEGIDDO_FLAME;
            ForceAtomInfo forceAtomInfo = new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), 20, 40,
                    0, 500, Util.getCurrentTime(), 1, 0,
                    new Position(0, -100));
            ForceAtom fa = new ForceAtom(chr.getId(), fae, mob.getObjectId(), MEGIDDO_FLAME_ATOM, forceAtomInfo);
            fa.setMaxRecreationCount(5);
            fa.setRecreationChance(80);
            chr.createForceAtom(fa);
        }
    }

    private void createDoTPunisherForceAtom() {
        Field field = chr.getField();
        if (!chr.hasSkill(DOT_PUNISHER)) {
            return;
        }
        Skill skill = chr.getSkill(DOT_PUNISHER);
        SkillInfo si = SkillData.getSkillInfoById(DOT_PUNISHER);
        int slv = skill.getCurrentLevel();
        int forceAtomCount = si.getValue(x, slv);
        ForceAtomEnum fae = ForceAtomEnum.DOT_PUNISHER;
        List<Integer> targetList = new ArrayList<>();
        List<ForceAtomInfo> faiList = new ArrayList<>();
        int doTMobs = field.getMobs().stream().mapToInt(m -> m.getTemporaryStat().getBurnsFromOwner(chr.getId()).size()).sum();
        var c = forceAtomCount + doTMobs;
        int circleRadii = c < 25 ? 150 : c < 40 ? 200 : c < 70 ? 260 : 390;
        int height = c < 25 ? 250 : c < 40 ? 300 : c < 70 ? 340 : 400;
        int circleRadiiDecPer = circleRadii / c;
        for (int i = 0; i < c; i++) {
            int angle = (360 / c) * i;
            int hTranslation = (int) (Math.sin(angle) * circleRadii);
            int vTranslation = (int) (Math.cos(angle) * circleRadii);
            circleRadii -= circleRadiiDecPer;

            Mob mob = Util.getRandomFromCollection(field.getMobs());
            ForceAtomInfo forceAtomInfo = new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), 43, 6,
                    angle, 2000 + (i * 20), Util.getCurrentTime(), 1, 0,
                    new Position(chr.getPosition().getX() + hTranslation, chr.getPosition().getY() + vTranslation - height));
            targetList.add(mob != null ? mob.getObjectId() : 0);
            faiList.add(forceAtomInfo);
        }
        ForceAtom fa = new ForceAtom(chr.getId(), fae, targetList, DOT_PUNISHER, faiList);
        fa.setRect(chr.getPosition().getRectAround(si.getFirstRect()));
        chr.createForceAtom(fa);
    }

    private void applyIgniteOnMob(AttackInfo attackInfo, TemporaryStatManager tsm) {
        SkillInfo si = SkillData.getSkillInfoById(attackInfo.skillId);
        if (si == null || !si.getElemAttr().contains("f") || attackInfo.skillId == IGNITE || attackInfo.skillId == IGNITE_AA || attackInfo.skillId == INFERNO_AURA) {
            return;
        }
        if (tsm.hasStat(WizardIgnite)) {
            SkillInfo igniteInfo = SkillData.getSkillInfoById(IGNITE);
            Skill skill = chr.getSkill(IGNITE);
            int slv = skill.getCurrentLevel();
            for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                if (mob == null) {
                    continue;
                }
                if (Util.succeedProp(igniteInfo.getValue(prop, slv))) {
                    AffectedArea aa = AffectedArea.getPassiveAA(chr, IGNITE_AA, slv);
                    aa.setPosition(mob.getPosition());
                    aa.setRect(aa.getRectAround(igniteInfo.getFirstRect()));
                    aa.setDelay((short) 3);
                    chr.getField().spawnAffectedArea(aa);
                }
            }
        }
    }//Elemental/Fervent Drain - FP

    private int getFerventDrainStack() {
        return ferventDrainStack;
    }

    private void setFerventDrainStack(int ferventDrainStack) {
        this.ferventDrainStack = ferventDrainStack;
    }


    private void updateElementDrain() {
        if (!chr.hasSkill(ELEMENTAL_DRAIN) || chr.hasSkillOnCooldown(ELEMENTAL_DRAIN)) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (getFerventDrainStack() <= 0) {
            if (tsm.hasStatBySkillId(ELEMENTAL_DRAIN)) {
                tsm.removeStatsBySkill(ELEMENTAL_DRAIN);
            }
            return;
        }
        Option o = new Option();
        o.nOption = Math.min(getFerventDrainStack(), tsm.hasStat(SixthDotBasedBuff) ? 10 : 5);
        o.rOption = ELEMENTAL_DRAIN;
        tsm.putCharacterStatValue(DotBasedBuff, o);
        tsm.sendSetStatPacket();
        chr.addSkillCoolTime(ELEMENTAL_DRAIN, 250);
    }

    // HEXA Flame Sweep: every third cast also sweeps with the giant flame
    private void hexaFlameSweep() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int count = tsm.hasStat(FlameSweep) ? tsm.getOption(FlameSweep).nOption + 1 : 1;
        if (count > 2) {
            count = 0;
            chr.write(UserLocal.userBonusAttackRequest(HEXA_PARALYZE_2));
        }
        Option o = new Option();
        o.nOption = count;
        o.rOption = HEXA_PARALYZE;
        tsm.putCharacterStatValue(FlameSweep, o);
        tsm.sendSetStatPacket();
    }

    private void giveFerventDrain() {
        Field field = chr.getField();
        if (field != null) {
            setFerventDrainStack(field.getMobs().stream().mapToInt(m -> m.getTemporaryStat().getBurnsFromOwner(chr.getId()).size()).sum());
            updateElementDrain();
        }
    }

    @Override
    public int alterCooldownSkill(int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        // the cooldown starts once the barrier has blocked its last status, not on the cast
        if (skillId == ELEMENTAL_ADAPTATION_FP && sui != null && sui.skillID == ELEMENTAL_ADAPTATION_FP) {
            return 0;
        }
        return super.alterCooldownSkill(skillId, slv, attackInfo, sui, source);
    }

    @Override
    public int getFinalAttackSkill() {
        if (chr.hasSkill(HEXA_METEOR_SHOWER)) {
            SkillInfo hsi = SkillData.getSkillInfoById(HEXA_METEOR_SHOWER_FA);
            return hsi != null && Util.succeedProp(hsi.getValue(prop, chr.getSkillLevel(HEXA_METEOR_SHOWER))) ? HEXA_METEOR_SHOWER_FA : 0;
        }
        SkillInfo si = SkillData.getSkillInfoById(METEOR_SHOWER_FA);
        if (chr.getSkill(METEOR_SHOWER) != null && chr.hasSkillOnCooldown(METEOR_SHOWER)) {
            int slv = chr.getSkill(METEOR_SHOWER).getCurrentLevel();
            if (Util.succeedProp(si.getValue(prop, slv))) {
                return METEOR_SHOWER_FA;
            }
        }
        return super.getFinalAttackSkill();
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
        Field field = chr.getField();
        switch (skillId) {
            case CREEPING_TOXIN:
            case HEXA_CREEPING_TOXIN: {
                // the totem; its toxic pools and their explosions are the client's
                Summon totem = Summon.getSummonBy(chr, skillId, slv);
                totem.setMoveAbility(net.swordie.ms.enums.MoveAbility.Stop);
                totem.setAssistType(net.swordie.ms.enums.AssistType.None);
                field.spawnSummonAndRemoveOld(totem);
                break;
            }
            case MEGIDDO_FLAME:
            case HEXA_MEGIDDO_FLAME:
                byte mobCount = inPacket.decodeByte();
                List<Mob> mobs = new ArrayList<>();
                for (int i = 0; i < mobCount; i++) {
                    int mobId = inPacket.decodeInt();
                    Mob mob = (Mob) field.getLifeByObjectID(mobId);
                    if (mob != null) {
                        mobs.add(mob);
                    }
                }
                createMegiddoFlameForceAtom(mobs);
                break;
            case DOT_PUNISHER:
                createDoTPunisherForceAtom();
                break;
            case IGNITE:
            case HEXA_IGNITE_2:
                if (tsm.hasStat(WizardIgnite)) {
                    tsm.removeStatsBySkill(skillId);
                    tsm.sendResetStatPacket();
                } else {
                    o1.nOption = 1;
                    o1.rOption = skillId;
                    tsm.putCharacterStatValue(WizardIgnite, o1);
                }
                break;
            case ELEMENTAL_ADAPTATION_FP:
                o1.nOption = si.getValue(y, slv);
                o1.rOption = skillId;
                o1.bOption = 1;
                tsm.putCharacterStatValue(AntiMagicShell, o1);
                break;
            case INFERNO_AURA:
            case HEXA_INFERNO_AURA:
                if (tsm.hasStat(FireAura)) {
                    tsm.removeStatsBySkill(skillId);
                } else {
                    o1.nOption = 1;
                    o1.rOption = skillId;
                    tsm.putCharacterStatValue(FireAura, o1);
                }
                break;
        }
        tsm.sendSetStatPacket();
        giveFerventDrain();
    }

    @Override
    public void handleRemoveMobStat(MobStat mobStat, Mob mob, Option o) {
        if (mobStat.equals(MobStat.BurnedInfo)) {
            giveFerventDrain();
        }

        super.handleRemoveMobStat(mobStat, mob, o);
    }


    public void handleShootObj(Char chr, ShootObjectSkillInfo sosi) {
        var skillId = sosi.getSkillId();
        var slv = sosi.getSlv();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        switch (skillId) {
            case FirePoison.POISON_NOVA:
                chr.addSkillCoolTime(skillId, si.getValue(cooltime, slv) * 1000);
                break;

        }
        super.handleShootObj(chr, sosi);
    }


    // Hit related methods ---------------------------------------------------------------------------------------------

}
