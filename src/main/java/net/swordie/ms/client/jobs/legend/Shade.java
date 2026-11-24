package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.jobs.SkillBuffs;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.debuff.DebuffInfo;
import net.swordie.ms.client.character.skills.debuff.DebuffUtil;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.info.*;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.SkillChangeConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.DeathType;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class Shade extends Job {
    private static final Logger log = LogManager.getLogger(Shade.class);
    // job advancement quests completed with an advancement that skips them
    private static final int THE_RETURN_QUEST = 38030;
    private static final int[] THIRD_JOB_QUESTS = {38074, 38075, 38076};
    private static final int FOURTH_JOB_QUEST = 38073;
    public static final int FOX_GODS_FAVOR = 25001007; // booster
    public static final int LIVER = 2434851;

    public static final int SPIRIT_BOND_I = 20050285;
    public static final int FOX_TROT = 20051284;

    public static final int FOX_SPIRITS = 25101009; //Buff (ON/OFF)
    public static final int HEXA_FOX_SPIRITS = 25141001; // Buff (ON/OFF), replaces Fox Spirits on the quickslot
    public static final int FOX_SPIRITS_ATOM = 25100010;
    public static final int GROUND_POUND_FIRST = 25101000; //Special Attack (Slow Debuff)
    public static final int BLADE_IMP_FORWARD = 25101004;
    public static final int BLADE_IMP_DOWNWARD = 25101003;

    public static final int SUMMON_OTHER_SPIRIT = 25111209; //Passive Buff (Icon)
    public static final int SPIRIT_TRAP = 25111206; //Tile
    public static final int WEAKEN = 25110210; //Passive Debuff
    public static final int SPIRIT_FRENZY = 25111005; // summon (a wall of spirits)
    public static final int HEXA_SPIRIT_FRENZY = 25141007;

    public static final int SPIRIT_WARD = 25121209; //Special Buff
    public static final int SPIRIT_WARD_V271 = 25120017; // what the v271 client sends for Spirit Ward
    public static final int SPIRIT_FRENZY_V271 = 25120018; // the v271 Spirit Frenzy (GMS summons with this id)
    public static final int MAPLE_WARRIOR_SH = 25121108; //Buff
    public static final int BOMB_PUNCH = 25121000;
    public static final int DEATH_MARK = 25121006; //Special Attack (Mark Debuff)
    public static final int FIRE_FOX_SPIRIT_SUMMON_CHANCE = 25120154;
    public static final int FIRE_FOX_SPIRIT_REPEAT_ATTACK = 25120153;
    public static final int HEROS_WILL_SH = 25121211;

    public static final int HEROIC_MEMORIES_SH = 25121132;
    public static final int SPIRIT_BOND_MAX = 25121131; // Fox Marble Fusion
    public static final int SPIRIT_INCARNATION = 25121030;
    public static final int SPIRIT_INCARNATION_AA = 25121055;

    public static final int SPIRIT_FLOW = 400051010; // Fox God Flash
    public static final int FOXLIGHT = 400051100; // the attack the client fires while Foxlights are active
    public static final int SPIRITGATE_SUMMONER = 400051022;
    public static final int SPIRITGATE_SUMMONS = 400051023;
    private static final int SPIRITGATE_ATOMS_PER_TRIGGER = 2; // guess: no GMS sample, the old summon count
    public static final int TRUE_SPIRIT_CLAW = 400051043;
    public static final int SMASHING_MULTIPUNCH_KEYDOWN = 400051078;
    public static final int SMASHING_MULTIPUNCH_FINALE = 400051079;
    public static final int HEXA_DEATH_MARK = 25141006; // HEXA Death Mark
    public static final int SPIRIT_REDEMPTION = 25111211;
    public static final int BLUE_FOX_MARBLE = 1353100;
    /** HiddenHyperLinkMaximization x: Fox Marble Fusion's one free Spirit Ward is still unused */
    private static final int FOX_MARBLE_FREE_WARD_READY = 1;
    private static final int FOX_MARBLE_FREE_WARD_USED = 0;
    public static final int TEMPLE_OF_TIME_FIELD = 927030050;

    private static final int[] addedSkills = new int[]{
    };

    private long spiritWardTimer;
    private final Foxlights foxlights = new Foxlights();

    public Shade(Char chr) {
        super(chr);
        if (chr.getId() != 0 && isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(addedSkills, false);
            if (chr.getLevel() >= 200) {
                QuestManager qm = chr.getQuestManager();
                qm.completeQuest(QuestConstants.SPIRIT_BOND_MAX_QUEST_ID);
            }
        }
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isShade(id);
    }


    public void summonSpiritgateSummons(Position position) {
        if (!chr.hasSkill(SPIRITGATE_SUMMONER)) {
            return;
        }
        Field field = chr.getField();
        Skill skill = chr.getSkill(SPIRITGATE_SUMMONER);
        int slv = skill.getCurrentLevel();

        // v271: the gate's spirits are second atoms (400051023 has SecondAtom data and no summon node; spawning
        // summons for it crashed the client)
        SkillInfo si = SkillData.getSkillInfoById(SPIRITGATE_SUMMONS);
        if (field.getSummonByChrAndSkillId(chr, SPIRITGATE_SUMMONER) == null || si == null
                || si.getSecondAtomInfos().isEmpty()) {
            return;
        }
        Mob target = field.getMobs().stream()
                .min(Comparator.comparingDouble(m -> m.getPosition().distanceTo(position)))
                .orElse(null);
        List<SecondAtom> atoms = new ArrayList<>();
        for (int i = 0; i < SPIRITGATE_ATOMS_PER_TRIGGER; i++) {
            SecondAtom atom = SecondAtom.createFromInfo(chr, SPIRITGATE_SUMMONS, si.getSecondAtomInfos().get(0));
            atom.setKey(i);
            atom.setTargetId(target != null ? target.getObjectId() : 0);
            atom.setPosition(position.deepCopy());
            atoms.add(atom);
        }
        chr.spawnSecondAtoms(atoms);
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
            if (attackInfo.skillId != FOX_SPIRITS_ATOM
                    && attackInfo.skillId != SPIRIT_BOND_MAX
                    && Util.succeedProp(getFoxSpiritProc())) {
                createFoxSpiritAtom();
            }
            if (attackInfo.skillId != FOX_SPIRITS_ATOM && attackInfo.skillId != SPIRIT_BOND_MAX) {
                foxMarbleOrbs(attackInfo);
            }
            applyWeakenOnMob(attackInfo, chr.getSkillLevel(WEAKEN));
            deathMarkDoTHeal(attackInfo);
        }
        if (hasHitMobs && attackInfo.skillId != FOXLIGHT && attackInfo.skillId != FOX_SPIRITS_ATOM
                && attackInfo.skillId != SPIRITGATE_SUMMONS
                && attackInfo.skillId != SPIRIT_TRAP) {
            extendFoxlights();
        }

        if (isFoxMarbleFusionActive()) {
            dropLiver(attackInfo, skillID == SPIRIT_FRENZY);
        }

        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Field field = chr.getField();
        switch (attackInfo.skillId) {
            case DEATH_MARK:
            case HEXA_DEATH_MARK:
                int healrate = si.getValue(x, slv);
                chr.heal((int) (chr.getMaxHP() / ((double) 100 / healrate)));
                o1.nOption = 1;
                o1.rOption = skill.getSkillId();
                o1.tOption = si.getValue(dotTime, slv);
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = mai.mob;
                    if (mob == null) {
                        continue;
                    }
                    MobTemporaryStat mts = mob.getTemporaryStat();
                    mts.addStatOptionsAndBroadcast(chr, MobStat.DebuffHealing, o1);
                    mts.createAndAddBurnedInfo(chr, skill);
                }
                break;
            case SPIRIT_INCARNATION:
                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieNotDamaged, o1);
                tsm.putCharacterStatValue(KeyDownEnable, o1.deepCopy());
                tsm.sendSetStatPacket();
                if (!chr.hasSkillOnCooldown(SPIRIT_INCARNATION)) {
                    chr.setSkillCooldown(SPIRIT_INCARNATION, slv);
                }
                break;
            case SPIRITGATE_SUMMONS:
                si = SkillData.getSkillInfoById(SPIRITGATE_SUMMONER);
                slv = (byte) chr.getSkillLevel(SPIRITGATE_SUMMONER);
                o1.rOption = SPIRITGATE_SUMMONS;
                o1.tOption = si.getValue(s2, slv);
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                    if (mob == null) {
                        continue;
                    }
                    MobTemporaryStat mts = mob.getTemporaryStat();
                    int stack = 0;
                    if (mts.hasCurrentMobStat(MobStat.SpiritGate)) {
                        stack = mts.getCurrentOptionsByMobStat(MobStat.SpiritGate).nOption;
                    }
                    if (stack < si.getValue(q2, slv)) {
                        stack++;
                    }
                    o1.nOption = stack * si.getValue(v2, slv);
                    o1.xOption = stack * si.getValue(q, slv);
                    mts.addStatOptionsAndBroadcast(chr, MobStat.SpiritGate, o1);
                }
                break;
            case SMASHING_MULTIPUNCH_KEYDOWN:
                createFoxSpiritAtom();
                break;
            case SMASHING_MULTIPUNCH_FINALE:
                if (attackInfo.sui.multiAttackInfoSequenceCounter == 1 && hasHitMobs) { // Last Attack Register from Finale
                    // Spawn 15 Fox Spirits
                    si = SkillData.getSkillInfoById(SMASHING_MULTIPUNCH_KEYDOWN);
                    slv = chr.getSkillLevel(SMASHING_MULTIPUNCH_KEYDOWN);
                    var foxSpiritsSummoned = si.getValue(v2, slv);
                    for (int i = 0; i < foxSpiritsSummoned; i++) {
                        createFoxSpiritAtom();
                    }
                }
                break;
        }
        super.handleAttack(c, attackInfo);
    }

    @Override
    public void handleRemoveMobStat(MobStat mobStat, Mob mob, Option option) {
        if (mobStat == MobStat.SeperateSoulC && mob != null) {
            mob.getField().broadcastPacket(MobPool.leaveField(mob.getObjectId(), DeathType.ANIMATION_DEATH));
            mob.getField().removeLife(mob.getObjectId());
        }
        super.handleRemoveMobStat(mobStat, mob, option);
    }

    /** A landed attack adds v2 s of Foxlights, once every v s, up to u times. */
    private void extendFoxlights() {
        var tsm = chr.getTemporaryStatManager();
        var si = SkillData.getSkillInfoById(SPIRIT_FLOW);
        if (si == null || tsm.getOptByCTSAndSkill(ElementalFocus, SPIRIT_FLOW) == null) {
            return;
        }
        int slv = chr.getSkillLevel(SPIRIT_FLOW);
        if (foxlights.extend(Util.getCurrentTimeLong(), si.getValue(v2, slv) * 1000, si.getValue(v, slv) * 1000)) {
            putElementalFocus(si, slv);
            tsm.sendSetStatPacket();
        }
    }

    /** The client asks every second while Fox God Flash is on: x s heals y% HP, and the Foxlight time is resent. */
    @Override
    public void updateBlessingVSkill(int skillId) {
        if (skillId != SPIRIT_FLOW) {
            super.updateBlessingVSkill(skillId);
            return;
        }
        var tsm = chr.getTemporaryStatManager();
        var si = SkillData.getSkillInfoById(SPIRIT_FLOW);
        var focus = tsm.getOptByCTSAndSkill(ElementalFocus, SPIRIT_FLOW);
        if (si == null || focus == null) {
            return;
        }
        int slv = chr.getSkillLevel(SPIRIT_FLOW);
        if (!chr.hasSkillOnCooldown(-SPIRIT_FLOW)) {
            chr.addSkillCoolTime(-SPIRIT_FLOW, Math.max(1, si.getValue(x, slv)) * 1000);
            chr.heal(chr.getHPPerc(si.getValue(y, slv)));
        }
        if (focus.xOption != foxlights.remaining(Util.getCurrentTimeLong())) {
            putElementalFocus(si, slv);
            tsm.sendSetStatPacket();
        }
    }

    /** ElementalFocus n 1 for the buff's time left, x = Foxlight time left in ms (0: the client stops firing). */
    private void putElementalFocus(SkillInfo si, int slv) {
        var tsm = chr.getTemporaryStatManager();
        long left = tsm.hasStat(ElementalFocus) ? tsm.getRemainingTime(ElementalFocus, SPIRIT_FLOW)
                : si.getValue(time, slv) * 1000L;
        if (left <= 0) {
            return;
        }
        Option o = new Option(1, SPIRIT_FLOW, (int) left);
        o.xOption = foxlights.remaining(Util.getCurrentTimeLong());
        o.setInMillis(true);
        tsm.putCharacterStatValue(ElementalFocus, o, true);
    }

    private void createFoxSpiritAtom() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (getFoxSpiritSkill() <= 0 || !tsm.hasStat(HiddenPossession)) {
            return;
        }
        SkillInfo atomInfo = SkillData.getSkillInfoById(FOX_SPIRITS_ATOM);
        if (atomInfo == null || atomInfo.getSecondAtomInfos().isEmpty()) {
            return;
        }
        int attacks = 1 + atomInfo.getValue(y, Math.max(1, chr.getSkillLevel(FOX_SPIRITS)));
        if (chr.hasSkill(FIRE_FOX_SPIRIT_REPEAT_ATTACK)) {
            attacks += chr.getSkillStatValue(z, FIRE_FOX_SPIRIT_REPEAT_ATTACK);
        }
        chr.spawnSecondAtoms(List.of(FoxAtoms.spirit(chr::getNewSecondAtomKey, chr.getId(), FOX_SPIRITS_ATOM,
                atomInfo.getSecondAtomInfos().get(0), attacks, chr.getPosition())));
    }

    private void createFoxMarbleAtoms(SkillInfo marble, int slv) {
        if (marble.getSecondAtomInfos().isEmpty()) {
            return;
        }
        int attacks = 1 + marble.getValue(w, slv);
        chr.spawnSecondAtoms(FoxAtoms.marble(chr::getNewSecondAtomKey, chr.getId(), SPIRIT_BOND_MAX,
                marble.getSecondAtomInfos().get(0), marble.getValue(bulletCount, slv),
                SkillData.getSecondAtomIndexDelay(SPIRIT_BOND_MAX), attacks, chr.getPosition()));
    }

    public void applyWeakenOnMob(AttackInfo attackInfo, int slv) {
        if (chr.hasSkill(WEAKEN)) {
            Option o1 = new Option();
            Option o2 = new Option();
            Option o3 = new Option();
            SkillInfo si = SkillData.getSkillInfoById(WEAKEN);
            o1.nOption = si.getValue(x, slv);
            o1.rOption = WEAKEN;
            o1.tOption = si.getValue(time, slv);
            o2.nOption = si.getValue(y, slv);
            o2.rOption = WEAKEN;
            o2.tOption = si.getValue(time, slv);
            o3.nOption = si.getValue(z, slv);
            o3.rOption = WEAKEN;
            o3.tOption = si.getValue(time, slv);

            var msMap = Map.of(
                    MobStat.Weakness, o1,
                    MobStat.ACC, o2,
                    MobStat.EVA, o3
            );
            DebuffUtil.applyDebuffOnMobs(chr, msMap, attackInfo.getMobIds(), new DebuffInfo(si.getValue(prop, slv)));
        }
    }

    public void deathMarkDoTHeal(AttackInfo attackInfo) {
        Skill skill = chr.getSkill(DEATH_MARK);
        if (skill != null) {
            int slv = skill.getCurrentLevel();
            SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
            int healrate = si.getValue(x, slv);
            for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                if (mob == null) {
                    continue;
                }
                MobTemporaryStat mts = mob.getTemporaryStat();
                if (mts.hasBurnFromSkillAndOwner(DEATH_MARK, chr.getId())) {
                    chr.heal((int) (chr.getMaxHP() / ((double) 100 / healrate)));
                }
            }
        }
    }

    private int getFoxSpiritSkill() {
        if (chr.hasSkill(HEXA_FOX_SPIRITS)) {
            return HEXA_FOX_SPIRITS;
        } else if (chr.hasSkill(FOX_SPIRITS)) {
            return FOX_SPIRITS;
        }
        return 0;
    }

    private int getFoxSpiritProc() {
        int proc = 0;
        if (getFoxSpiritSkill() == 0) {
            return proc;
        }
        proc = chr.getSkillStatValue(prop, getFoxSpiritSkill());
        if (chr.hasSkill(FIRE_FOX_SPIRIT_SUMMON_CHANCE)) {
            proc += chr.getSkillStatValue(prop, FIRE_FOX_SPIRIT_SUMMON_CHANCE);
        }
        return Math.min(100, proc);
    }

    private void dropLiver(AttackInfo attackInfo, boolean applyCooltime) {
        if (SkillChangeConstants.SBM_TIME_INSTEAD_LIVER || attackInfo.mobCount <= 0 || chr.hasSkillOnCooldown(LIVER) || !Util.succeedProp(10)) {
            return;
        }
        Item liver = ItemData.getItemDeepCopy(LIVER);
        Field field = chr.getField();
        Mob mob = Util.getRandomFromCollection(attackInfo.mobAttackInfo).mob;
        if (mob == null) {
            return;
        }
        Drop drop = new Drop(-1, liver, true);
        drop.setOwnerID(chr.getId());
        drop.setCanBePickedUpByPet(true);
        field.drop(drop, mob.getPosition(), mob.getPosition(), true);
        if (applyCooltime) {
            chr.addSkillCoolTime(LIVER, 1200);
        }
    }


    // Skill related methods -------------------------------------------------------------------------------------------

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillID, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillID, slv, inPacket, skillUseInfo);
        Skill skill = chr.getSkill(skillID);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillID);
        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        Option o5 = new Option();
        Option o6 = new Option();
        Option o7 = new Option();
        switch (skillID) {
            case FOX_GODS_FAVOR:
                SkillBuffs.giveBooster(chr, skillID, slv);
                break;
            case SPIRIT_TRAP:
                SkillInfo fci = SkillData.getSkillInfoById(skillID);
                AffectedArea aa = AffectedArea.getPassiveAA(chr, skillID, slv);
                aa.setPosition(chr.getPosition());
                aa.setRect(aa.getPosition().getRectAround(fci.getRects().get(0)));
                aa.setDelay((short) 4);
                chr.getField().spawnAffectedArea(aa);
                break;
            case FOX_SPIRITS:
            case HEXA_FOX_SPIRITS:
                if (tsm.hasStat(HiddenPossession)) {
                    tsm.removeStatsBySkill(skillID);
                } else {
                    o1.nOption = 1;
                    o1.rOption = skillID;
                    tsm.putCharacterStatValue(HiddenPossession, o1);
                }
                break;
            case SUMMON_OTHER_SPIRIT:
                // on/off (the cooldown starts at the revive)
                if (tsm.getOptByCTSAndSkill(ReviveOnce, SUMMON_OTHER_SPIRIT) != null) {
                    tsm.removeStatsBySkill(SUMMON_OTHER_SPIRIT);
                    break;
                }
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(ReviveOnce, o1, true);
                break;
            case SPIRIT_WARD:
            case SPIRIT_WARD_V271:
                boolean v271Cast = skillID == SPIRIT_WARD_V271;
                if (v271Cast) {
                    // the v271 client casts 25120017; GMS's SpiritGuard still carries 25121209 and its time
                    skillID = SPIRIT_WARD;
                    si = SkillData.getSkillInfoById(SPIRIT_WARD);
                    slv = Math.max(slv, chr.getSkillLevel(SPIRIT_WARD));
                }
                if (slv <= 0 || si == null) {
                    return;
                }
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(SpiritGuard, o1);
                spiritWardTimer = System.currentTimeMillis() + (si.getValue(time, slv) * 1000);
                if (hasFreeSpiritWard()) {
                    useFreeSpiritWard();
                }
                if (v271Cast) {
                    tsm.sendSetStatPacket();
                    chr.write(UserPacket.effect(Effect.skillSpecial(SPIRIT_WARD)));
                    chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillSpecial(SPIRIT_WARD)), chr);
                }
                break;
            case SPIRIT_FRENZY:
            case SPIRIT_FRENZY_V271:
            case HEXA_SPIRIT_FRENZY: {
                Summon frenzy = Summon.getSummonBy(chr, skillID, slv);
                frenzy.setFlyMob(false);
                frenzy.setMoveAbility(MoveAbility.Stop);
                chr.getField().spawnSummonAndRemoveOld(frenzy);
                break;
            }
            case SPIRIT_INCARNATION_AA:
                si = SkillData.getSkillInfoById(skillID);
                slv = chr.getSkillLevel(SPIRIT_INCARNATION);
                aa = AffectedArea.getPassiveAA(chr, skillID, slv);
                aa.setRect(aa.getRectAround(si.getFirstRect()));
                aa.setDelay((short) 4);
                chr.getField().spawnAffectedArea(aa);
                break;
            case HEROIC_MEMORIES_SH:
                o1.rOption = skillID;
                o1.nOption = si.getValue(indieDamR, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
            case SPIRIT_BOND_MAX: // Fox Marble Fusion
                var newTime = SkillChangeConstants.SBM_TIME_INSTEAD_LIVER
                        ? SkillChangeConstants.SBM_TIME
                        : si.getValue(time, slv);
                if (SkillChangeConstants.PRE_PORT_CUSTOMS) { // v265 data has no attack speed on it
                    o4.rOption = skillID;
                    o4.nOption = SkillChangeConstants.SBM_BOOSTER;
                    o4.tOption = newTime;
                    tsm.putCharacterStatValue(IndieBooster, o4);
                }
                o6.nOption = 1;
                o6.rOption = skillID;
                o6.tOption = newTime;
                o6.xOption = FOX_MARBLE_FREE_WARD_READY;
                o6.yOption = si.getValue(w, slv);
                tsm.putCharacterStatValue(HiddenHyperLinkMaximization, o6);
                break;
            case SPIRIT_FLOW:
                if (tsm.getOptByCTSAndSkill(ElementalFocus, skillID) != null) {
                    foxlights.stop(); // a recast ends it
                    tsm.removeStatsBySkill(skillID);
                    break;
                }
                // the first Foxlight time: v3 s (not a loaded stat), the same 4000 ms the Foxlight attack has as u
                var foxlight = SkillData.getSkillInfoById(FOXLIGHT);
                foxlights.start(Util.getCurrentTimeLong(), foxlight == null ? 0 : foxlight.getValue(u, slv),
                        si.getValue(u, slv));
                putElementalFocus(si, slv);
                o2.rOption = skillID;
                o2.nOption = si.getValue(indiePMdR, slv);
                o2.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePMdR, o2);
                for (var skillId : chr.getSkillCoolTimes().keySet()) {
                    if (!SkillConstants.isNoCooltimeResetSkill(skillId)) {
                        chr.resetSkillCoolTime(skillId);
                    }
                }
                break;
            case SPIRITGATE_SUMMONER:
                Summon summon = Summon.getSummonBy(chr, skillID, slv);
                summon.setMoveAbility(MoveAbility.Stop);
                summon.setAssistType(AssistType.Summon);
                chr.getField().spawnSummonAndRemoveOld(summon);
                break;
        }
        tsm.sendSetStatPacket();
    }

    public void extendSpiritBondMax() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!isFoxMarbleFusionActive()) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(SPIRIT_BOND_MAX);
        int slv = Math.max(1, chr.getSkillLevel(SPIRIT_BOND_MAX));
        var extensionTime = 4000; // ms
        int remainingTime = (int) tsm.getRemainingTime(HiddenHyperLinkMaximization, SPIRIT_BOND_MAX);
        int tOpt = Math.max(50, Math.min((remainingTime + extensionTime), (si.getValue(time, slv) * 1000 * 2)));

        Option o4 = new Option();
        o4.rOption = SPIRIT_BOND_MAX;
        o4.nOption = SkillChangeConstants.SBM_BOOSTER; // [Shade] Custom Skill Change
        o4.tOption = tOpt;
        o4.setInMillis(true);
        if (SkillChangeConstants.PRE_PORT_CUSTOMS) {
            tsm.putCharacterStatValue(IndieBooster, o4, true);
        }
        Option o6 = new Option();
        o6.nOption = 1;
        o6.rOption = SPIRIT_BOND_MAX;
        o6.tOption = tOpt;
        o6.xOption = tsm.getOptByCTSAndSkill(HiddenHyperLinkMaximization, SPIRIT_BOND_MAX).xOption;
        o6.yOption = si.getValue(w, slv);
        o6.setInMillis(true);
        tsm.putCharacterStatValue(HiddenHyperLinkMaximization, o6, true);
        tsm.sendSetStatPacket();
    }

    private boolean isFoxMarbleFusionActive() {
        return chr.getTemporaryStatManager().getOptByCTSAndSkill(HiddenHyperLinkMaximization, SPIRIT_BOND_MAX) != null;
    }

    private boolean hasFreeSpiritWard() {
        Option fusion = chr.getTemporaryStatManager().getOptByCTSAndSkill(HiddenHyperLinkMaximization, SPIRIT_BOND_MAX);
        return fusion != null && fusion.xOption == FOX_MARBLE_FREE_WARD_READY;
    }

    /** Fox Marble Fusion's one Spirit Ward: the client casts it, it costs no cooldown and the fusion stat is sent again */
    private void useFreeSpiritWard() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option fusion = tsm.getOptByCTSAndSkill(HiddenHyperLinkMaximization, SPIRIT_BOND_MAX);
        Option left = fusion.withRemainingTime();
        left.xOption = FOX_MARBLE_FREE_WARD_USED;
        tsm.putCharacterStatValue(HiddenHyperLinkMaximization, left, true);
    }

    // during Fox Marble Fusion, direct attacks can call extra empowered Fox Spirits
    private void foxMarbleOrbs(AttackInfo attackInfo) {
        if (!isFoxMarbleFusionActive()) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(SPIRIT_BOND_MAX);
        int slv = Math.max(1, chr.getSkillLevel(SPIRIT_BOND_MAX));
        int chance = si.getValue(prop, slv);
        if (attackInfo.skillId == BOMB_PUNCH && attackInfo.mobAttackInfo.stream().anyMatch(m -> m.mob != null && m.mob.isBoss())) {
            chance = Math.max(chance, si.getValue(u2, slv));
        }
        if (!Util.succeedProp(chance)) {
            return;
        }
        createFoxMarbleAtoms(si, slv);
    }

    @Override
    public void handleKeyDownSkill(Char chr, int skillID, InPacket inPacket) {
        switch (skillID) {
            case SMASHING_MULTIPUNCH_KEYDOWN:
                TemporaryStatManager tsm = chr.getTemporaryStatManager();
                Option o = new Option();
                o.nOption = chr.getSkillStatValue(w, skillID);
                o.rOption = skillID;
                o.tOption = 3;
                tsm.putCharacterStatValue(IndieDamReduceR, o);
                tsm.sendSetStatPacket();
                break;
        }

        super.handleKeyDownSkill(chr, skillID, inPacket);
    }

    @Override
    public void handleCancelKeyDownSkill(Char chr, int skillID) {
        if (skillID != SPIRIT_INCARNATION) {
            super.handleCancelKeyDownSkill(chr, skillID);
            return;
        }
        // its cooldown already started with the first attack; every whole x seconds of hold time left take y seconds off
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int slv = chr.getSkillLevel(SPIRIT_INCARNATION);
        SkillInfo si = SkillData.getSkillInfoById(SPIRIT_INCARNATION);
        if (si == null) {
            log.error("Skill.wz has no Spirit Incarnation {}; character {} keeps its cooldown", SPIRIT_INCARNATION, chr.getId());
            tsm.removeStat(IndieKeyDownTime);
            tsm.removeStat(KeyDownAreaMoving);
            return;
        }
        long holdLeft = tsm.getRemainingTime(KeyDownEnable, SPIRIT_INCARNATION);
        int perMs = si.getValue(x, slv) * 1000;
        if (perMs > 0 && holdLeft >= perMs && chr.hasSkillOnCooldown(SPIRIT_INCARNATION)) {
            long cut = holdLeft / perMs * si.getValue(y, slv) * 1000L;
            chr.addSkillCoolTime(SPIRIT_INCARNATION, (int) Math.max(0, chr.getRemainingCoolTime(SPIRIT_INCARNATION) - cut));
        }
        tsm.removeStat(IndieKeyDownTime);
        tsm.removeStat(KeyDownAreaMoving);
    }

    @Override
    public void handleSkillPrepareStop(Char chr, int skillId, SkillUseInfo sui) {
        if (skillId == SMASHING_MULTIPUNCH_KEYDOWN) {
            chr.getJobHandler().handleSkillRemove(chr, skillId, new HashMap<>());
            return;
        }
        super.handleSkillPrepareStop(chr, skillId, sui);
    }

    // Hit related methods ---------------------------------------------------------------------------------------------

    @Override
    public void handleHit(Client c, InPacket inPacket, HitInfo hitInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm.hasStat(SpiritGuard) && hitInfo.hpDamage > 0) {
            deductSpiritWard();
            hitInfo.hpDamage = 0;
            hitInfo.mpDamage = 0;
        }
        super.handleHit(c, inPacket, hitInfo);
    }

    private void deductSpiritWard() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!chr.hasSkill(SPIRIT_WARD)) {
            return;
        }
        Skill skill = chr.getSkill(SPIRIT_WARD);
        Option o = new Option();
        if (tsm.hasStat(SpiritGuard)) {
            int spiritWardCount = tsm.getOption(SpiritGuard).nOption;

            if (spiritWardCount > 0) {
                spiritWardCount--;
            }

            if (spiritWardCount <= 0) {
                tsm.removeStatsBySkill(skill.getSkillId());
                tsm.sendResetStatPacket();
            } else {
                o.setInMillis(true);
                o.nOption = spiritWardCount;
                o.rOption = skill.getSkillId();
                o.tOption = (int) (spiritWardTimer - System.currentTimeMillis());
                tsm.putCharacterStatValue(SpiritGuard, o);
                tsm.sendSetStatPacket();
            }
        }
    }

    @Override
    public void handleMobDebuffSkill(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm.hasStat(SpiritGuard)) {
            tsm.removeAllDebuffs();
            deductSpiritWard();
        }
    }

    @Override
    public BypassCooldownCheckType canBypassCooldownCheck(int skillId,
            AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        // the cooldown starts at the revive, not at the toggle
        if (skillId == SUMMON_OTHER_SPIRIT && !chr.hasSkillOnCooldown(SUMMON_OTHER_SPIRIT)) {
            return BypassCooldownCheckType.BypassCheckAndCooldown;
        }
        if ((skillId == SPIRIT_WARD_V271 || skillId == SPIRIT_WARD) && hasFreeSpiritWard()) {
            return BypassCooldownCheckType.BypassCheckAndCooldown;
        }
        return super.canBypassCooldownCheck(skillId, attackInfo, sui, source);
    }

    public void reviveBySummonOtherSpirit() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        chr.heal(chr.getMaxHP(), false, true);
        tsm.removeStatsBySkill(SUMMON_OTHER_SPIRIT);
        tsm.sendResetStatPacket();
        chr.chatMessage("You have been revived by Summon Other Spirit.");
        // invincible for y sec (the client checks NotDamaged with this skill)
        int lv = Math.max(1, chr.getSkillLevel(SUMMON_OTHER_SPIRIT));
        chr.setSkillCooldown(SUMMON_OTHER_SPIRIT, lv); // hardcode-ok
        tsm.putCharacterStatValue(NotDamaged, new Option(1, SUMMON_OTHER_SPIRIT,
                Math.max(1, SkillData.getSkillInfoById(SUMMON_OTHER_SPIRIT).getValue(y, lv))));
        tsm.sendSetStatPacket();
        chr.write(UserPacket.effect(Effect.skillSpecial(SUMMON_OTHER_SPIRIT)));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillSpecial(SUMMON_OTHER_SPIRIT)));

        chr.write(UserPacket.effect(Effect.skillUse(SPIRIT_REDEMPTION, chr.getLevel(), (byte) 1, 0)));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillUse(SPIRIT_REDEMPTION, chr.getLevel(), (byte) 1, 0)));
    }

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        chr.getAvatarData().getCharacterStat().setPosMap(TEMPLE_OF_TIME_FIELD);
        Item item = ItemData.getItemDeepCopy(BLUE_FOX_MARBLE); // Secondary
        chr.addItemToInventory(item);
    }
    @Override
    public void handleLevelUp() {
        super.handleLevelUp();
        var level = chr.getLevel();
        boolean classAdv = net.swordie.ms.client.character.JobPathModule.classHandlesAdvancement(chr);
        if (classAdv && level == 10) {
            chr.advanceJob(JobConstants.JobEnum.SHADE_1.getJobId()); // + its advancement SP
            chr.addStatAndSendPacket(Stat.ap, 5);

            chr.addSkill(SPIRIT_BOND_I, 0, 10);
        } else if (!classAdv && level == 30 && chr.getJob() == JobConstants.JobEnum.SHADE_1.getJobId()
                && !net.swordie.ms.client.character.JobPathModule.isManaged(chr)
                && chr.getQuestManager().hasQuestCompleted(38030)) {
            // official (v232): the 2nd job comes with "The Return" (38030, back in Maple World) at level 30; Shade
            // has no 2nd job quest of its own. If 38030 is done at 30+, its script advances instead.
            chr.advanceJob(JobConstants.JobEnum.SHADE_2.getJobId()); // + its advancement SP
            chr.addStatAndSendPacket(Stat.ap, 5);
        } else if (classAdv && level == 30) {
            chr.advanceJob(JobConstants.JobEnum.SHADE_2.getJobId()); // + its advancement SP
            chr.addStatAndSendPacket(Stat.ap, 5);
            chr.getQuestManager().completeQuest(THE_RETURN_QUEST);
        } else if (classAdv && level == 60) {
            chr.advanceJob(JobConstants.JobEnum.SHADE_3.getJobId()); // + its advancement SP
            chr.addStatAndSendPacket(Stat.ap, 5);
            for (int quest : THIRD_JOB_QUESTS) {
                chr.getQuestManager().completeQuest(quest);
            }
        } else if (classAdv && level == 100) {
            chr.advanceJob(JobConstants.JobEnum.SHADE_4.getJobId()); // + its advancement SP
            chr.addStatAndSendPacket(Stat.ap, 5);
            chr.getQuestManager().completeQuest(FOURTH_JOB_QUEST);
        } else if (level == 200) {
            QuestManager qm = chr.getQuestManager();
            qm.completeQuest(QuestConstants.SPIRIT_BOND_MAX_QUEST_ID);
        }
    }
}
