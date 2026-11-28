package net.swordie.ms.client.jobs.nova;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtomCollisionInfo;
import net.swordie.ms.client.character.skills.atom.forceatom.StopForceAtom;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.debuff.DebuffInfo;
import net.swordie.ms.client.character.skills.debuff.DebuffUtil;
import net.swordie.ms.client.character.skills.info.*;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillChangeConstants;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.fieldeffect.GreyFieldType;

import java.util.*;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class Kaiser extends Job {
    private static final int GUARDIAN_SPREAD = 250;
    private static final int DRAGON_BLAZE_DEFAULT_TICK_MS = 250;

    /**
     * Ideas:
     *
     * Effect.wz / EventEff.img / HasteBooker / ScreenEff
     *
     */

    public static final int GUARDIANS_RETURN = 60001296;
    public static final int VERTICAL_GRAPPLE = 60001218;
    public static final int TRANSFIGURATION = 60000219;     // Morph Gauge (SmashStack) | Stage 1
    public static final int DRAGON_LINK = 60001225;

    public static final int TEMPEST_BLADES_THREE = 61101002;
    public static final int TEMPEST_BLADES_THREE_FF = 61110211;
    public static final int TEMPEST_BLADES_CHARGE = 61101009;
    /** GMS brings the swords out this long after Tempest Blades is switched on. */
    private static final int TEMPEST_BLADES_SUMMON_DELAY_MS = 560;
    public static final int BLAZE_ON = 61101004; //Buff

    public static final int FINAL_FORM_THIRD = 61111008; //Buff 3rd Job
    public static final int STONE_DRAGON = 61111002; //Summon (Speed Debuff)
    public static final int STONE_DRAGON_FINAL_FORM = 61111220; //Summon (Speed Debuff)
    public static final int CURSEBITE = 61111003; //Buff
    public static final int SELF_RECOVERY = 61110006;

    public static final int FINAL_FORM_FOURTH = 61120008; //Buff 4rd Job
    public static final int TEMPEST_BLADES_FIVE = 61120007;
    // Morph.wz ids of the Final Form looks
    private static final int FINAL_FORM_MORPH_THIRD = 1200;
    private static final int FINAL_FORM_MORPH_FOURTH = 1201;
    public static final int TEMPEST_BLADES_FIVE_FF = 61121217;
    public static final int GRAND_ARMOR = 61121009; //Buff
    public static final int NOVA_WARRIOR_KAISER = 61121014; //Buff
    public static final int NOVA_TEMPERANCE_KAISER = 61121015;
    public static final int DRACONIC_AEGIS = 61121027; // invincible for y sec; using it again ends it

    public static final int ANCESTRAL_PROMINENCE = 61121052;
    public static final int FINAL_TRANCE = 61121053;
    public static final int KAISERS_MAJESTY = 61121054;

    // V skills
    public static final int NOVA_GUARDIANS = 400011012;
    public static final int NOVA_GUARDIANS_2 = 400011013;
    public static final int NOVA_GUARDIANS_3 = 400011014;

    public static final int BLADEFALL_ATTACK = 400011058;
    public static final int BLADEFALL_ATTACK_FF = 400011059;
    public static final int BLADEFALL_TILE = 400011060;
    public static final int BLADEFALL_TILE_FF = 400011061;

    public static final int DRACO_SURGE_ATTACK = 400011079;
    public static final int DRACO_SURGE_ATTACK_FF = 400011080;
    public static final int DRACO_SURGE_SHOOTOBJ = 400011081;
    public static final int DRACO_SURGE_SHOOTOBJ_FF = 400011082;

    public static final int DRAGON_BLAZE = 400011118;
    public static final int DRAGON_BLAZE_FIRE_ENERY = 400011119;
    public static final int DRAGON_BLAZE_FIRE_ORB = 400011120;
    public static final int DRAGON_BLAZE_FIRE_ENERGY_EXPLOSION = 400011130;


    //Attacking Skills
    public static final int DRAGON_SLASH_1 = 61001000; //First Swing
    public static final int DRAGON_SLASH_2 = 61001004; //2nd Swing
    public static final int DRAGON_SLASH_3 = 61001005; //Last Swing
    public static final int DRAGON_SLASH_1_FINAL_FORM = 61120219; //Swing Final Form

    public static final int FLAME_SURGE = 61001101;
    public static final int FLAME_SURGE_FINAL_FORM = 61111215;

    public static final int IMPACT_WAVE = 61101100;
    public static final int IMPACT_WAVE_FINAL_FORM = 61111216;
    public static final int PIERCING_BLAZE = 61101101; //Special Attack (Stun Debuff)
    public static final int PIERCING_BLAZE_FINAL_FORM = 61111217;

    public static final int WING_BEAT = 61111100; //Special Attack (Speed Debuff)
    public static final int WING_BEAT_FINAL_FORM = 61111111;
    public static final int PRESSURE_CHAIN = 61111101; //Special Attack (Stun Debuff)
    public static final int PRESSURE_CHAIN_FINAL_FORM = 61111219;

    public static final int GIGA_WAVE = 61121100; //Special Attack (Speed Debuff)
    public static final int GIGA_WAVE_FINAL_FORM = 61121201;
    public static final int GIGA_WAVE_BURDEN = 61120044;
    public static final int INFERNO_BREATH = 61121105;
    public static final int INFERNO_BREATH_FINAL_FORM = 61121222;
    public static final int INFERNO_BREATH_BURN = 61120047;
    private static final short INFERNO_BREATH_AREA_DELAY = 10;
    private static final int INFERNO_BREATH_BURN_EXTRA_SEC = 10; // the hyper's longer flames; not in its data
    public static final int DRAGON_BARRAGE = 61121102;
    public static final int DRAGON_BARRAGE_FINAL_FORM = 61121203;
    public static final int BLADE_BURST = 61121104;
    public static final int BLADE_BURST_AIR = 61121124;
    public static final int BLADE_BURST_FF_AIR = 61121225;
    public static final int BLADE_BURST_FINAL_FORM = 61121221;


    //Realign Skills
    public static final int REALIGN_ATTACKER_MODE = 60001217; //Unlimited Duration
    public static final int REALIGN_DEFENDER_MODE = 60001216; //Unlimited Duration

    public static final int REALIGN_ATTACKER_MODE_I = 61100008;
    public static final int REALIGN_DEFENDER_MODE_I = 61100005;

    public static final int REALIGN_ATTACKER_MODE_II = 61110010;
    public static final int REALIGN_DEFENDER_MODE_II = 61110005;

    public static final int REALIGN_ATTACKER_MODE_III = 61120013;
    public static final int REALIGN_DEFENDER_MODE_III = 61120010;
    public static final int HEXA_WING_BEAT = 61141015; // HEXA Wing Beat
    public static final int HEXA_WING_BEAT_FINAL_FORM = 61141017;
    public static final int HEXA_GIGA_WAVE = 61141000; // HEXA Gigas Wave
    public static final int HEXA_STONE_DRAGON = 61141013; // HEXA Stone Dragon
    public static final int HEXA_INFERNO_BREATH = 61141009; // HEXA Inferno Breath
    public static final int HEXA_INFERNO_BREATH_FINAL_FORM = 61141010;
    public static final int HEXA_GIGA_WAVE_FINAL_FORM = 61141001;
    public static final int HEXA_STONE_DRAGON_FINAL_FORM = 61141014;
    public static final int HEXA_BLADE_BURST = 61141002; // HEXA Blade Burst

    private ScheduledFuture selfRecoveryTimer;
    private ScheduledFuture dragonBlazeFireEnergyTimer;
    private String curFireEffectResolution = "";

    /** Pressure Chain has no stun time in Skill.wz: GMS sends its stun with t 0 and lifts it on its next mob tick. */
    private static final int PRESSURE_CHAIN_STUN_MS = 1;
    // no Skill.wz stat for this
    private static final int BLADEFALL_AREA_MS = 1000; // hardcode-ok
    public static final int INFILTRATE = 60001001;
    public static final int HEXA_TEMPEST_BLADES = 61141006;
    public static final int HEXA_TEMPEST_BLADES_2 = 61141007;
    public static final int NOVAS_ESSENCE = 1352500;
    public static final int GREAT_TEMPLE_INTERIOR_FIELD = 940001000;

    private static final int[] addedSkills = new int[]{
            REALIGN_ATTACKER_MODE,
            REALIGN_DEFENDER_MODE,
            VERTICAL_GRAPPLE,
            TRANSFIGURATION,
            GUARDIANS_RETURN,
    };

    public Kaiser(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(addedSkills, false);
            removeDragonLink(chr);
            startSelfRecovery();
        }
    }

    /**
     * Dragon Link is gone from v272: Skill.wz 6000.img keeps 60001225 as invisible and String.wz has no text for it,
     * so the skill window showed a blank tooltip (#bug-reports). Characters given it before lose it.
     */
    static boolean removeDragonLink(Char chr) {
        net.swordie.ms.client.character.skills.Skill dragonLink = chr.getSkill(DRAGON_LINK);
        if (dragonLink == null) {
            return false;
        }
        chr.removeSkill(DRAGON_LINK);
        if (chr.getField() != null) { // in game already (a job change): the client drops it too
            dragonLink.setCurrentLevel(-1);
            dragonLink.setMasterLevel(-1);
            chr.write(net.swordie.ms.connection.packet.WvsContext.changeSkillRecordResult(java.util.List.of(dragonLink)));
        }
        return true;
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isKaiser(id);
    }

    /** GMS makes a new Kaiser at Lv. 1 in the Great Temple, where the story's first question comes. */
    @Override
    public boolean setTutorialCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        Item secondary = ItemData.getItemDeepCopy(NOVAS_ESSENCE);
        secondary.setBagIndex(10);
        chr.getAvatarData().getAvatarLook().getHairEquips().add(secondary.getItemId());
        chr.getEquippedInventory().addItem(secondary);
        chr.getAvatarData().getCharacterStat().setPosMap(GREAT_TEMPLE_INTERIOR_FIELD);
        return true;
    }

    @Override
    public void raiseToClassStart(Char chr) {
        levelTo(chr, CLASS_START_LEVEL);
        firstJob(chr, JobConstants.JobEnum.KAISER_1.getJobId());
    }

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        chr.setSpToCurrentJob(5);
        cs.setLevel(10);
        cs.setJob(6100);
        cs.setStr(5);
        cs.setDex(5);
        cs.setInt(5);
        cs.setLuk(5);
        cs.setAp(4 + cs.getLevel() * 5);
        // made at level 10: the HP and MP its nine level-ups would have given
        int[] perLevel = net.swordie.ms.constants.GameConstants.getHpMpPerLevel((short) 6100);
        cs.setMaxHp(cs.getMaxHp() + 9 * perLevel[0]);
        cs.setHp(cs.getMaxHp());
        cs.setMaxMp(cs.getMaxMp() + 9 * perLevel[1]);
        cs.setMp(cs.getMaxMp());
        Item secondary = ItemData.getItemDeepCopy(NOVAS_ESSENCE);
        secondary.setBagIndex(10);
        chr.getAvatarData().getAvatarLook().getHairEquips().add(secondary.getItemId());
        chr.getEquippedInventory().addItem(secondary);
        chr.getAvatarData().getCharacterStat().setPosMap(GREAT_TEMPLE_INTERIOR_FIELD); // the tutorial (kaiser_tuto_0_0), which ends in Pantheon
    }


    public void giveRealignAttackBuffs(boolean inFinalForm) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        int[] realignattacks = new int[]{
                REALIGN_ATTACKER_MODE,
                REALIGN_ATTACKER_MODE_I,
                REALIGN_ATTACKER_MODE_II,
                REALIGN_ATTACKER_MODE_III,
        };
        int zPadX = sumSkillStat(padX, realignattacks);
        int zCr = sumSkillStat(cr, realignattacks);
        int zBdR = sumSkillStat(bdR, realignattacks)
                + (inFinalForm ? chr.getSkillStatValue(x, REALIGN_ATTACKER_MODE_III) : 0);
        o1.nOption = zPadX;
        o1.rOption = REALIGN_ATTACKER_MODE;
        tsm.putCharacterStatValue(IndiePAD, o1);
        o2.nOption = zCr;
        o2.rOption = REALIGN_ATTACKER_MODE;
        tsm.putCharacterStatValue(IndieCr, o2);
        o3.nOption = zBdR;
        o3.rOption = REALIGN_ATTACKER_MODE;
        tsm.putCharacterStatValue(IndieBDR, o3);
        // the client reads the current mode from ReshuffleSwitch's r
        tsm.putCharacterStatValue(ReshuffleSwitch, new Option(1, REALIGN_ATTACKER_MODE, 0), true);
        tsm.sendSetStatPacket();
    }

    public void giveRealignDefendBuffs(boolean inFinalForm) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        int[] realigndefends = new int[]{
                REALIGN_DEFENDER_MODE,
                REALIGN_DEFENDER_MODE_I,
                REALIGN_DEFENDER_MODE_II,
                REALIGN_DEFENDER_MODE_III,
        };
        int zDef = sumSkillStat(pddX, realigndefends);
        int zAcc = sumSkillStat(accX, realigndefends);
        int zMHPR = sumSkillStat(mhpR, realigndefends);
        int dmgR = chr.getSkillStatValue(x, REALIGN_DEFENDER_MODE_III);
        o1.nOption = zDef;
        o1.rOption = REALIGN_DEFENDER_MODE;
        tsm.putCharacterStatValue(IndieDEF, o1);
        o2.nOption = zAcc;
        o2.rOption = REALIGN_DEFENDER_MODE;
        tsm.putCharacterStatValue(IndieACC, o2);
        o3.nOption = zMHPR;
        o3.rOption = REALIGN_DEFENDER_MODE;
        tsm.putCharacterStatValue(IndieMHPR, o3);
        if (dmgR > 0) {
            o4.nOption = dmgR;
            o4.rOption = REALIGN_DEFENDER_MODE;
            tsm.putCharacterStatValue(IndieDamReduceR, o4);
        }
        tsm.putCharacterStatValue(ReshuffleSwitch, new Option(1, REALIGN_DEFENDER_MODE, 0), true);
        tsm.sendSetStatPacket();
    }


    // Attack related methods ------------------------------------------------------------------------------------------

    public static final int NOVA_TRIUMPHANT = 61141500; // 6th job Origin
    private long finalFormExtendedAt;

    // Nova Triumphant: an active Final Form lasts u2 sec longer (once per cast; the Origin sends several attacks)
    private void extendFinalForm() {
        long now = System.currentTimeMillis();
        int lv = chr.getSkillLevel(NOVA_TRIUMPHANT);
        if (lv <= 0 || now - finalFormExtendedAt < 30_000) {
            return;
        }
        int add = SkillData.getSkillInfoById(NOVA_TRIUMPHANT).getValue(u2, lv);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        boolean extended = false;
        for (int ff : new int[]{FINAL_FORM_THIRD, FINAL_FORM_FOURTH, FINAL_TRANCE}) {
            for (Map.Entry<CharacterTemporaryStat, List<Option>> e : new ArrayList<>(tsm.getCurrentStats().entrySet())) {
                for (Option o : new ArrayList<>(e.getValue())) {
                    if (o.rOption != ff || o.tOption <= 0) {
                        continue;
                    }
                    Option longer = o.deepCopy();
                    longer.setInMillis(false);
                    longer.tOption = (int) (Math.max(0, o.getRemainingTime()) / 1000) + add;
                    tsm.putCharacterStatValue(e.getKey(), longer, true);
                    extended = true;
                }
            }
        }
        if (extended) {
            finalFormExtendedAt = now;
            tsm.sendSetStatPacket();
        }
    }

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
        if (attackInfo.skillId == NOVA_TRIUMPHANT) {
            extendFinalForm();
        }
        if (hasHitMobs) {
            si = SkillData.getSkillInfoById(attackInfo.skillId);
            if (si != null) {
                incMorphGauge(si.getNormalGauge());
            }
            countDragonLinkPractice(attackInfo);

            if (canProcDragonBlazeFireEnergyExplosion(attackInfo)) {
                doDragonBlazeFireEnergyExplosion();
            }

            if (canProcDragonBlazeFireOrb()) {
                doDragonBlazeFireOrb();
            }
        }

        var proc = 0;
        if (si != null) {
            proc = si.getValue(prop, slv);
        }

        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (attackInfo.skillId) {
            case PIERCING_BLAZE_FINAL_FORM:
                skillID = PIERCING_BLAZE;
                si = SkillData.getSkillInfoById(skillID);
                slv = attackInfo.slv;
                proc = 100;
                // fall through
            case PIERCING_BLAZE:
                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);

                DebuffUtil.applyDebuffOnMobs(chr, MobStat.Stun, o1, attackInfo.getMobIds(), new DebuffInfo(true, proc));
                break;


            case WING_BEAT_FINAL_FORM:
                skillID = WING_BEAT;
                slv = attackInfo.slv;
                proc = 100;
                // fall through
            case WING_BEAT:
            case HEXA_WING_BEAT:
            case HEXA_WING_BEAT_FINAL_FORM:
                int wingSkill = skillID == WING_BEAT ? WING_BEAT : attackInfo.skillId;
                SkillInfo wing = SkillData.getSkillInfoById(wingSkill);
                int wingLv = Math.max(1, slv > 0 ? slv : attackInfo.slv);
                slowSurvivors(attackInfo, wingSkill, -wing.getValue(z, wingLv), wing.getValue(subTime, wingLv), proc, false);
                break;


            case PRESSURE_CHAIN_FINAL_FORM:
                skillID = PRESSURE_CHAIN;
                si = SkillData.getSkillInfoById(skillID);
                slv = attackInfo.slv;
                proc = 100;
                // fall through
            case PRESSURE_CHAIN:
                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = PRESSURE_CHAIN_STUN_MS;
                o1.setInMillis(true);

                DebuffUtil.applyDebuffOnMobs(chr, MobStat.Stun, o1, attackInfo.getMobIds(), new DebuffInfo(true, proc));
                break;


            case BLADEFALL_TILE:
            case BLADEFALL_TILE_FF:
                castBladefallTile(attackInfo, chr, tsm, si, slv);
                break;
            case DRACO_SURGE_ATTACK_FF:
            case GIGA_WAVE:
            case HEXA_GIGA_WAVE:
            case HEXA_GIGA_WAVE_FINAL_FORM:
            case GIGA_WAVE_FINAL_FORM:
            case DRACO_SURGE_ATTACK:
                SkillInfo giga = SkillData.getSkillInfoById(GIGA_WAVE);
                o1.nOption = giga.getValue(x, 1);
                o1.rOption = GIGA_WAVE;
                o1.tOption = giga.getValue(time, 1) + chr.getSkillStatValue(time, GIGA_WAVE_BURDEN);

                DebuffUtil.applyDebuffOnMobs(chr, MobStat.Speed, o1, attackInfo.getMobIds());
                break;


            case STONE_DRAGON_FINAL_FORM:
                skillID = STONE_DRAGON;
                si = SkillData.getSkillInfoById(skillID);
                slv = attackInfo.slv;
                proc = 100;
            // fall through
            case STONE_DRAGON:
            case HEXA_STONE_DRAGON:
                slowSurvivors(attackInfo, skillID, -si.getValue(x, slv), si.getValue(subTime, slv), proc, true);
                break;


            case INFERNO_BREATH_FINAL_FORM:
                skillID = INFERNO_BREATH;
                si = SkillData.getSkillInfoById(skillID);
                slv = attackInfo.slv;
            // fall through
            case HEXA_INFERNO_BREATH_FINAL_FORM:
            case INFERNO_BREATH:
            case HEXA_INFERNO_BREATH:
                castHexaInfernoBreathFinalForm(attackInfo, chr, tsm, skillID, si, slv);
                break;
        }
        super.handleAttack(c, attackInfo);
    }

    private void castBladefallTile(AttackInfo attackInfo, Char chr, TemporaryStatManager tsm, SkillInfo si, int slv) {
        Option o1 = new Option();
        si = SkillData.getSkillInfoById(BLADEFALL_ATTACK);
        slv = chr.getSkillLevel(BLADEFALL_ATTACK);
        var dracoSurgeCount = si.getValue(q2, slv);
        o1.nOption = dracoSurgeCount;
        o1.xOption = dracoSurgeCount;
        o1.yOption = dracoSurgeCount;
        o1.rOption = si.getSkillId();
        o1.tOption = (int) chr.getRemainingCoolTime(BLADEFALL_ATTACK);
        o1.setInMillis(true);
        tsm.putCharacterStatValue(DracoSurgeBypassCounter, o1, true);
        tsm.sendSetStatPacket();
        if (attackInfo.mobCount > 0) {
            chr.resetSkillCoolTime(DRACO_SURGE_ATTACK);
            chr.resetSkillCoolTime(DRACO_SURGE_ATTACK_FF);
        }
    }

    private void castHexaInfernoBreathFinalForm(AttackInfo attackInfo, Char chr, TemporaryStatManager tsm, int skillID, SkillInfo si, int slv) {
        if (attackInfo.skillId == HEXA_INFERNO_BREATH || attackInfo.skillId == HEXA_INFERNO_BREATH_FINAL_FORM) {
            // every 2nd HEXA Inferno Breath adds its follow-up breath (id + 2)
            int casts = tsm.hasStat(EnhanceInfernalBreath) ? tsm.getOption(EnhanceInfernalBreath).nOption + 1 : 1;
            if (casts >= 2) {
                casts = 0;
                chr.write(UserLocal.userBonusAttackRequest(attackInfo.skillId + 2));
            }
            tsm.putCharacterStatValue(EnhanceInfernalBreath, new Option(casts, attackInfo.skillId, 0));
            tsm.sendSetStatPacket();
            if (si == null) {
                return;
            }
        }
        for (Position position : attackInfo.positions) {
            AffectedArea aa = AffectedArea.getAffectedArea(chr, attackInfo);
            aa.setDuration((si.getValue(cooltime, slv) + (chr.hasSkill(INFERNO_BREATH_BURN) ? INFERNO_BREATH_BURN_EXTRA_SEC : 0)) * 1000);
            aa.setSkillID(skillID);
            aa.setPosition(position);
            Rect rect = aa.getPosition().getRectAround(si.getLastRect());
            aa.setRect(rect);
            aa.setDelay(INFERNO_BREATH_AREA_DELAY);
            chr.getField().spawnAffectedArea(aa);
        }
    }

    /** One IndieSlow entry per skill on each enemy that survives the hit, lasting subTime from the hit's delay on. */
    private void slowSurvivors(AttackInfo attackInfo, int skillId, int slow, int subTimeSec, int proc, boolean sparesBosses) {
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null || mai.mobDies || (sparesBosses && mob.isBoss()) || !Util.succeedProp(proc)) {
                continue;
            }
            MobTemporaryStat mts = mob.getTemporaryStat();
            mts.removeIndieOptionsBySkill(MobStat.IndieSlow, skillId);
            Option o = new Option(slow, skillId, (int) TimeUnit.SECONDS.toMillis(subTimeSec) + mai.hitDelay);
            o.setInMillis(true);
            mts.addStatOptionsAndBroadcast(chr, MobStat.IndieSlow, o, mai.hitDelay);
        }
    }

    public void activateDragonLink() {
        // TODO Server-sided tracking, if this is active  next skill (not just attack) will have 15%fd added to it.

        if (SkillChangeConstants.PRE_PORT_CUSTOMS) {
            incMorphGauge(SkillChangeConstants.DRAGON_LINK_BONUS_GAUGE); // More Gauge Generation
        }
    }

    /** Dragon Link Practice (25723): Flame Surge on Sleepy Grobblers, counted on record 25700 (command1) up to 10. */
    private void countDragonLinkPractice(AttackInfo attackInfo) {
        final int quest = 25723, record = 25700, sleepyGrobbler = 2400000, needed = 10; // hardcode-ok
        ScriptManagerImpl sm = chr.getScriptManager();
        if (attackInfo.skillId != FLAME_SURGE || !sm.hasQuest(quest)) {
            return;
        }
        boolean hitGrobbler = false;
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            if (chr.getField().getLifeByObjectID(mai.mobId) instanceof Mob mob && mob.getTemplateId() == sleepyGrobbler) {
                hitGrobbler = true;
                break;
            }
        }
        String cur = sm.getQRValue(record, "command1");
        int count = cur != null && Util.isNumber(cur) ? Integer.parseInt(cur) : 0;
        if (!hitGrobbler || count >= needed) {
            return;
        }
        sm.setQRValue(record, "0", "0");
        sm.setQRValue(record, "command1", String.valueOf(count + 1));
    }

    /** Failed Transformation (25724): the Morph Gauge reaching its first stage sets record 25700 morph=1. */
    private void countFailedTransformation() {
        final int quest = 25724, record = 25700;
        ScriptManagerImpl sm = chr.getScriptManager();
        if (!sm.hasQuest(quest) || "1".equals(sm.getQRValue(record, "morph"))) {
            return;
        }
        sm.setQRValue(record, "0", "0");
        sm.setQRValue(record, "morph", "1");
    }

    public int getCurGauge() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(SmashStack)) {
            return 0;
        }
        return tsm.getOption(SmashStack).nOption;
    }

    private void incMorphGauge(int inc) {
        if (inc == 0 || isInFinalForm()) {
            return;
        }
        setMorphGauge(getCurGauge() + inc, 0);
    }

    private boolean isInFinalForm() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(Morph)) {
            return false;
        }
        int morph = tsm.getOption(Morph).nOption;
        return morph == FINAL_FORM_MORPH_THIRD || morph == FINAL_FORM_MORPH_FOURTH;
    }

    private void decMorphGauge(int dec) {
        incMorphGauge(-dec);
    }

    private void setMorphGauge(int gauge, int reason) {
        gauge = Math.max(0, Math.min(gauge, getMaxGauge()));
        var stage = getCurStageByGauge(gauge);

        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();

        if (stage > 0) {
            countFailedTransformation();
        }

        o.nOption = gauge;
        o.rOption = reason;
        // GMS: x is the gauge's stage, 0 below s, 1 below u, 2 from u on (also when full); the client lets Final Form
        // be used by it, so with x always 0 the gauge never counted as filled. The stage's speed, jump and booster come
        // from the client's own passive, GMS sends only the gauge
        o.xOption = Math.min(stage, 2);
        tsm.putCharacterStatValue(SmashStack, o);
        tsm.sendSetStatPacket();
    }

    public int getMaxGauge() {
        var job = chr.getJob();
        var si = SkillData.getSkillInfoById(TRANSFIGURATION);
        if (job == JobConstants.JobEnum.KAISER_1.getJobId()) {
            return si.getValue(s, 1);
        } else if (job == JobConstants.JobEnum.KAISER_2.getJobId()) {
            return si.getValue(u, 1);
        } else if (job == JobConstants.JobEnum.KAISER_3.getJobId() || job == JobConstants.JobEnum.KAISER_4.getJobId()) {
            return si.getValue(v, 1);
        }
        return 0;
    }

    public int getCurStageByGauge(int gauge) {
        SkillInfo si = SkillData.getSkillInfoById(TRANSFIGURATION);
        var stage1 = si.getValue(s, 1);
        var stage2 = si.getValue(u, 1);
        var stage3 = si.getValue(v, 1);

        return gauge < stage1 ? 0
                : gauge < stage2 ? 1
                : gauge < stage3 ? 2
                : 3;
    }

    @Override
    public int alterCooldownSkill(int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (isTempestBlades(skillId)) {
            return 0;
        }
        if (skillId == DRACO_SURGE_ATTACK || skillId == DRACO_SURGE_ATTACK_FF) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            if (tsm.hasStat(DracoSurgeBypassCounter)) { // Whilst this CTS is active, Draco Surges have no cooldown.
                var nOpt = tsm.getOption(DracoSurgeBypassCounter).nOption;
                var newNOpt = nOpt - 1;
                if (newNOpt > 0) {
                    int remainingTime = (int) tsm.getRemainingTime(DracoSurgeBypassCounter, BLADEFALL_ATTACK);
                    Option o = new Option(newNOpt, BLADEFALL_ATTACK, remainingTime);
                    o.setInMillis(true);
                    tsm.putCharacterStatValue(DracoSurgeBypassCounter, o, true);
                    tsm.sendSetStatPacket();
                } else {
                    tsm.removeStatsBySkill(BLADEFALL_ATTACK);
                }
                return 0;
            }
        }
        // Kaiser's Majesty: 4th job and lower skills x% shorter cooldown while it lasts (hypers excluded)
        int job = skillId / 10000;
        if (skillId != KAISERS_MAJESTY && JobConstants.isKaiser(job)
                && chr.getTemporaryStatManager().hasStatBySkillId(KAISERS_MAJESTY)) {
            SkillInfo si = SkillData.getSkillInfoById(skillId);
            SkillInfo msi = SkillData.getSkillInfoById(KAISERS_MAJESTY);
            if (si != null && msi != null && si.getHyper() == 0) {
                int cd = si.getValue(cooltime, slv) * 1000;
                if (cd <= 0) {
                    cd = si.getValue(cooltimeMS, slv);
                }
                if (cd > 0) {
                    return cd * (100 - msi.getValue(x, 1)) / 100;
                }
            }
        }
        return super.alterCooldownSkill(skillId, slv, attackInfo, sui, source);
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
        Summon summon;
        Field field = chr.getField();
        Item item = chr.getEquippedItemByBodyPart(BodyPart.Weapon);
        int weaponID = 0;
        if (item != null) {
            weaponID = item.getItemId();
        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        Option o5 = new Option();
        Option o6 = new Option();
        Option o7 = new Option();
        switch (skillID) {
            case REALIGN_ATTACKER_MODE:
                castRealignAttackerMode(chr, tsm, skillID, slv);
                break;
            case REALIGN_DEFENDER_MODE:
                castRealignDefenderMode(chr, tsm, skillID, slv);
                break;
            case BLAZE_ON:
                castBlazeOn(chr, tsm, skillID, slv, si);
                break;
            case CURSEBITE:
                castCursebite(chr, tsm, skillID, slv, si);
                break;
            case GRAND_ARMOR: {
                // GMS: PartyBarrier, n = x (damage absorbed %)
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(PartyBarrier, o1);
                break;
            }
            case TEMPEST_BLADES_THREE:
            case TEMPEST_BLADES_THREE_FF:
            case TEMPEST_BLADES_FIVE:
            case TEMPEST_BLADES_FIVE_FF:
            case HEXA_TEMPEST_BLADES:
            case HEXA_TEMPEST_BLADES_2: {
                castTempestBladesThree(chr, tsm, skillID, slv);
                break;
            }
            case FINAL_FORM_THIRD:
            case FINAL_TRANCE:
            case FINAL_FORM_FOURTH:
                castFinalFormThird(chr, tsm, skillID, slv, si, weaponID);
                break;
            case KAISERS_MAJESTY: {
                // no ATT/attack speed or cooldown reset any more: ignore immune/reflect + shorter
                // cooldowns (alterCooldownSkill)
                // GMS: IgnorePImmune and the indie ignore-counter stat (v271 index 68), both n = 1
                o3.nOption = 1;
                o3.rOption = skillID;
                o3.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IgnorePImmune, o3);
                tsm.putCharacterStatValue(IndieInfiniteMDF, new Option(1, skillID, si.getValue(time, slv)));
                break;
            }
            case DRACONIC_AEGIS:
                castDraconicAegis(chr, tsm, skillID, slv, si);
                break;
            case STONE_DRAGON:
            case HEXA_STONE_DRAGON:
            case STONE_DRAGON_FINAL_FORM:
            case HEXA_STONE_DRAGON_FINAL_FORM: {
                castStoneDragon(chr, tsm, skillID, slv, field, inPacket);
                break;
            }
            case NOVA_GUARDIANS:
                castNovaGuardians(chr, tsm, skillID, slv, field);
                break;
            case DRAGON_BLAZE:
                castDragonBlaze(chr, tsm, skillID, slv, si);
                break;
        }
        tsm.sendSetStatPacket();
    }

    private void castRealignAttackerMode(Char chr, TemporaryStatManager tsm, int skillID, int slv) {
        if (tsm.hasStatBySkillId(skillID)) {
            tsm.removeStatsBySkill(skillID);
        } else {
            tsm.removeStatsBySkill(REALIGN_DEFENDER_MODE);
            giveRealignAttackBuffs(false);
        }
    }

    private void castRealignDefenderMode(Char chr, TemporaryStatManager tsm, int skillID, int slv) {
        if (tsm.hasStatBySkillId(skillID)) {
            tsm.removeStatsBySkill(skillID);
        } else {
            tsm.removeStatsBySkill(REALIGN_ATTACKER_MODE);
            giveRealignDefendBuffs(false);
        }
    }

    private void castBlazeOn(Char chr, TemporaryStatManager tsm, int skillID, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        o1.nOption = si.getValue(x, slv);
        o1.rOption = skillID;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieBooster, o1);
        o2.nOption = si.getValue(indiePad, slv);
        o2.rOption = skillID;
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndiePAD, o2);
    }

    private void castCursebite(Char chr, TemporaryStatManager tsm, int skillID, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        o1.nOption = si.getValue(asrR, slv);
        o1.rOption = skillID;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(AsrR, o1);
        o2.nOption = si.getValue(terR, slv);
        o2.rOption = skillID;
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(TerR, o2);
    }

    private void castFinalFormThird(Char chr, TemporaryStatManager tsm, int skillID, int slv, SkillInfo si, int weaponID) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        Option o5 = new Option();
        Option o6 = new Option();
        si = SkillData.getSkillInfoById(FINAL_FORM_THIRD);
        slv = (byte) chr.getSkillLevel(FINAL_FORM_THIRD);
        setMorphGauge(getCurGauge(), skillID);
        if (tsm.hasStat(StopForceAtomInfo)) {
            tsm.removeStat(StopForceAtomInfo);
            tsm.sendResetStatPacket();
        }
        if (tsm.hasStat(WillOfSword)) {
            putTempestBlades(tsm, finalFormBlades(tsm.getOption(WillOfSword).rOption), weaponID, 0);
        }
        o6.nOption = skillID == FINAL_FORM_THIRD ? FINAL_FORM_MORPH_THIRD : FINAL_FORM_MORPH_FOURTH;
        o6.rOption = skillID;
        o6.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(Morph, o6);
        o1.nOption = skillID == FINAL_FORM_THIRD ? si.getValue(cr, slv) : si.getValue(v, slv);
        o1.rOption = skillID;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(CriticalBuff, o1); // GMS: CriticalBuff and Stance, not the indie ones
        o2.rOption = skillID;
        o2.nOption = skillID == FINAL_FORM_THIRD ? si.getValue(indiePMdR, slv) : si.getValue(w, slv);
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndiePMdR, o2);
        o3.nOption = si.getValue(jump, slv);
        o3.rOption = skillID;
        o3.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(Jump, o3);
        o4.nOption = si.getValue(prop, slv);
        o4.rOption = skillID;
        o4.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(Stance, o4);
        o5.nOption = si.getValue(speed, slv);
        o5.rOption = skillID;
        o5.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(Speed, o5);

        if (tsm.hasStatBySkillId(REALIGN_ATTACKER_MODE)) {
            tsm.removeStatsBySkill(REALIGN_ATTACKER_MODE);
            giveRealignAttackBuffs(true);
        }
        else if (tsm.hasStatBySkillId(REALIGN_DEFENDER_MODE)) {
            tsm.removeStatsBySkill(REALIGN_DEFENDER_MODE);
            giveRealignDefendBuffs(true);
        }
    }

    private void castDraconicAegis(Char chr, TemporaryStatManager tsm, int skillID, int slv, SkillInfo si) {
        Option o1 = new Option();
        if (tsm.hasStatBySkillId(DRACONIC_AEGIS)) {
            tsm.removeStatsBySkill(DRACONIC_AEGIS);
            return;
        }
        o1.nOption = 1;
        o1.rOption = skillID;
        o1.tOption = si.getValue(y, slv);
        tsm.putCharacterStatValue(IndieNotDamaged, o1, true);
        tsm.sendSetStatPacket();
    }

    private void castNovaGuardians(Char chr, TemporaryStatManager tsm, int skillID, int slv, Field field) {
        Summon summon;
        Option o1 = new Option();
        List<Integer> skillList = Arrays.asList(NOVA_GUARDIANS, NOVA_GUARDIANS_2, NOVA_GUARDIANS_3);

        var tOption = 0;
        for (int skillId : skillList) {
            summon = Summon.getSummonByNoCTS(chr, skillId, slv);
            tOption = summon.getSummonTerm() / 1000;
            summon.setFlyMob(false);
            summon.setMoveAbility(MoveAbility.FixVMove);
            summon.setAssistType(AssistType.TeleportToMobs);
            int random = new Random().nextInt(2 * GUARDIAN_SPREAD) - GUARDIAN_SPREAD;
            Position position2 = new Position(chr.getPosition().getX() + random, chr.getPosition().getY());
            summon.setCurFoothold((short) chr.getField().findFootHoldIdBelow(position2));
            summon.setPosition(position2);
            field.spawnSummonAndRemoveOld(summon);

            o1.summons.add(summon); // add summon to summon list in o1
        }

        o1.nOption = 1;
        o1.rOption = skillID;
        o1.tOption = tOption;
        tsm.putCharacterStatValue(IndieSummon, o1);
    }

    private void castDragonBlaze(Char chr, TemporaryStatManager tsm, int skillID, int slv, SkillInfo si) {
        Option o1 = new Option();
        var tOpt = si.getValue(time, slv);
        o1.nOption = slv;
        o1.rOption = skillID;
        o1.tOption = tOpt;
        tsm.putCharacterStatValue(DevilishPower, o1);
        EventManager.stopTimer(dragonBlazeFireEnergyTimer);
        var interval = dragonBlazeTickMs(si.getValue(subTime, slv));
        var executes = (tOpt * 1000) / interval;
        dragonBlazeFireEnergyTimer = EventManager.addFixedRateEvent(this::doDragonBlazeFireEnergy, interval, interval, executes);
    }

    /** Dragonflare's Fire Energy comes every subTime ms of its skill data (240). */
    static int dragonBlazeTickMs(int skillDataSubTime) {
        return skillDataSubTime > 0 ? skillDataSubTime : DRAGON_BLAZE_DEFAULT_TICK_MS;
    }

    private void castTempestBladesThree(Char chr, TemporaryStatManager tsm, int skillID, int slv) {
        if (tsm.hasStat(StopForceAtomInfo) && heldBladeSet(tsm) != bladeSet(skillID)) {
            tsm.removeStat(StopForceAtomInfo);
            tsm.sendResetStatPacket();
        }
        int bladeSkill = skillID;
        tsm.putCharacterStatValue(WillOfSword, new Option(1, bladeSkill, 0));
        tsm.sendSetStatPacket();
        EventManager.addEvent(() -> summonTempestBlades(bladeSkill, equippedWeaponId()), TEMPEST_BLADES_SUMMON_DELAY_MS);
    }

    private void castStoneDragon(Char chr, TemporaryStatManager tsm, int skillID, int slv, Field field, InPacket inPacket) {
        Summon summon;
        Position position = inPacket.decodePosition();
        summon = Summon.getSummonBy(chr, skillID, slv);
        summon.setFlyMob(false);
        summon.setMoveAction((byte) 0);
        summon.setMoveAbility(MoveAbility.Stop);
        summon.setPosition(position);
        summon.setCurFoothold((short) chr.getField().findFootHoldIdBelow(position));
        field.spawnSummonAndRemoveOld(summon);
    }

    @Override
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option option) {

        // [Kaiser] Custom Skill Change
        if (cts == Morph && (option.nOption == FINAL_FORM_MORPH_THIRD || option.nOption == FINAL_FORM_MORPH_FOURTH)) {
            deactivateCustomEffect();

            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            boolean bladesHeld = tsm.hasStat(StopForceAtomInfo);
            tsm.inOneReset(() -> {
                if (bladesHeld) {
                    tsm.removeStat(StopForceAtomInfo);
                }
                tsm.removeStatsBySkill(option.rOption);
            });
            if (bladesHeld && tsm.hasStat(WillOfSword)) {
                putTempestBlades(tsm, bladeLevelSkill(tsm.getOption(WillOfSword).rOption), equippedWeaponId(), 0);
                tsm.sendSetStatPacket();
            }
            if (tsm.hasStatBySkillId(REALIGN_ATTACKER_MODE)) {
                tsm.removeStatsBySkill(REALIGN_ATTACKER_MODE);
                giveRealignAttackBuffs(false);
            }
            else if (tsm.hasStatBySkillId(REALIGN_DEFENDER_MODE)) {
                tsm.removeStatsBySkill(REALIGN_DEFENDER_MODE);
                giveRealignDefendBuffs(false);
            }
        }

        super.handleRemoveCTS(cts, option);
    }

    // [Kaiser] Custom Skill Change
    public void activateCustomEffect(String res, int fadeDuration) {
        FieldEffect colourEff = FieldEffect.setFieldColor(GreyFieldType.Field, (short) 255, (short) 190, (short) 190, fadeDuration);
        chr.write(FieldPacket.fieldEffect(colourEff));

        FieldEffect fireEffect = FieldEffect.onOffLayer(0, fadeDuration, res,
                0, 0, 12, String.format("Effect/EventEffect.img/HasteBooster/screenEff/%s", res), 0, true,
                -1, true);
        fireEffect.setArg10(8000);
        chr.write(FieldPacket.fieldEffect(fireEffect));
        resolution = res;
    }

    // [Kaiser] Custom Skill Change
    public void deactivateCustomEffect() {
        if (resolution.isEmpty()) {
            return;
        }
        FieldEffect colourEff = FieldEffect.setFieldColor(GreyFieldType.Field, (short) 255, (short) 255, (short) 255, 750);
        chr.write(FieldPacket.fieldEffect(colourEff));

        FieldEffect fireEffect = FieldEffect.onOffLayer(2, 600, resolution,
                0, 0, 12, String.format("Effect/EventEffect.img/HasteBooster/screenEff/%s", resolution), 0, true,
                -1, true);
        chr.write(FieldPacket.fieldEffect(fireEffect));
        resolution = "";
    }

    private boolean canProcDragonBlazeFireOrb() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        return chr.hasSkill(DRAGON_BLAZE) // Must have skill
                && chr.hasSkillOnCooldown(DRAGON_BLAZE) // Dragon Blaze must be on cooldown
                && tsm.getOptByCTSAndSkill(DevilishPower, DRAGON_BLAZE) == null // Does not currently have the Dragon Blaze Buff
                && !chr.hasSkillOnCooldown(DRAGON_BLAZE_FIRE_ORB); // Fire Orb is not on cooldown
    }

    private boolean canProcDragonBlazeFireEnergyExplosion(AttackInfo attackInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        return attackInfo.skillId != DRAGON_BLAZE && attackInfo.skillId != DRAGON_BLAZE_FIRE_ENERGY_EXPLOSION
                && tsm.getOptByCTSAndSkill(DevilishPower, DRAGON_BLAZE) != null
                && !chr.hasSkillOnCooldown(DRAGON_BLAZE_FIRE_ENERGY_EXPLOSION);
    }

    private void doDragonBlazeFireEnergyExplosion() {
        chr.write(UserLocal.userBonusAttackRequest(DRAGON_BLAZE_FIRE_ENERGY_EXPLOSION));
        chr.addSkillCoolTime(DRAGON_BLAZE_FIRE_ENERGY_EXPLOSION, chr.getSkillStatValue(t, DRAGON_BLAZE) * 1000);
    }

    private void doDragonBlazeFireEnergy() {
        var skillId = DRAGON_BLAZE;
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!chr.hasSkill(skillId) || tsm.getOptByCTSAndSkill(DevilishPower, DRAGON_BLAZE) == null) {
            EventManager.stopTimer(dragonBlazeFireEnergyTimer);
            return;
        }

        var sa = new SecondAtom(chr.getNewSecondAtomKey(), 11, 1, chr.getId(), 0,
                DRAGON_BLAZE_FIRE_ENERY, 0, 0, 0, 5000, 0, -1, chr.getPosition(), new ArrayList<>());
        sa.setCollisionCheck(0);

        chr.spawnSecondAtoms(Collections.singletonList(sa));
    }

    private void doDragonBlazeFireOrb() {
        SkillInfo si = SkillData.getSkillInfoById(DRAGON_BLAZE_FIRE_ORB);
        var slv = chr.getSkillLevel(DRAGON_BLAZE);

        if (si == null || slv <= 0) {
            return;
        }

        SecondAtomInfo sai = si.getSecondAtomInfos().get(0);

        var dataIndex = sai.getDataIndex();
        var enableDelay = sai.getEnableDelay();
        var createDelay = sai.getCreateDelay();
        var rotate = sai.getRotate();
        var expire = sai.getExpire();
        var attackableCount = sai.getAttackableCount();

        var customsList = sai.getCustomList();

        var secondAtomsCreated = si.getValue(mobCount, slv);
        var rect = chr.getRectAround(new Rect(-800, -800, 800, 800));
        List<SecondAtom> saList = new ArrayList<>();
        for (int i = 0; i < secondAtomsCreated; i++) {
            var angle = ((360 / secondAtomsCreated) * i) + 30; // calculate angle with 30* offset
            var angleInRadian = (angle * Math.PI / 180);
            var radius = 200;
            var hTranslation = (int) (Math.sin(angleInRadian) * radius);
            var vTranslation = (int) (Math.cos(angleInRadian) * radius);
            Position pos = chr.getPosition().add(new Position(hTranslation, vTranslation));
            Mob mob = Util.getRandomFromCollection(chr.getField().getMobsInRect(rect));
            SecondAtom sa = new SecondAtom(chr.getNewSecondAtomKey(), dataIndex, 1, chr.getId(), mob == null ? 0 : mob.getObjectId(),
                    DRAGON_BLAZE_FIRE_ORB, createDelay, enableDelay, rotate, expire, 0, attackableCount, pos, customsList);
            saList.add(sa);
        }
        chr.spawnSecondAtoms(saList);
        chr.addSkillCoolTime(DRAGON_BLAZE_FIRE_ORB, si.getValue(w, slv) * 1000);
    }

    /** Tempest Blades is a toggle: its cooltimeMS is the time between sword summons, not a cooldown. */
    private static boolean isTempestBlades(int skillId) {
        return switch (skillId) {
            case TEMPEST_BLADES_THREE, TEMPEST_BLADES_THREE_FF, TEMPEST_BLADES_FIVE, TEMPEST_BLADES_FIVE_FF,
                    HEXA_TEMPEST_BLADES, HEXA_TEMPEST_BLADES_2 -> true;
            default -> false;
        };
    }

    /** The client's sword set of a Tempest Blades skill (the StopForceAtom index). */
    private static int bladeSet(int skillId) {
        return switch (skillId) {
            case TEMPEST_BLADES_THREE -> 1;
            case TEMPEST_BLADES_FIVE, HEXA_TEMPEST_BLADES -> 2;
            case TEMPEST_BLADES_THREE_FF -> 3;
            default -> 4;
        };
    }

    private static int heldBladeSet(TemporaryStatManager tsm) {
        StopForceAtom held = tsm.getStopForceAtom();
        return held == null ? 0 : held.getIdx();
    }

    /** The skill whose level the swords of a Tempest Blades skill use, also their form outside Final Form. */
    private static int bladeLevelSkill(int skillId) {
        return switch (skillId) {
            case TEMPEST_BLADES_THREE, TEMPEST_BLADES_THREE_FF -> TEMPEST_BLADES_THREE;
            case HEXA_TEMPEST_BLADES, HEXA_TEMPEST_BLADES_2 -> HEXA_TEMPEST_BLADES;
            default -> TEMPEST_BLADES_FIVE;
        };
    }

    private static int finalFormBlades(int skillId) {
        return switch (bladeLevelSkill(skillId)) {
            case TEMPEST_BLADES_THREE -> TEMPEST_BLADES_THREE_FF;
            case HEXA_TEMPEST_BLADES -> HEXA_TEMPEST_BLADES_2;
            default -> TEMPEST_BLADES_FIVE_FF;
        };
    }

    private int equippedWeaponId() {
        Item weapon = chr.getEquippedItemByBodyPart(BodyPart.Weapon);
        return weapon == null ? 0 : weapon.getItemId();
    }

    /** The swords come out while Tempest Blades is on, with Will of Sword in the same packet. */
    private void summonTempestBlades(int skillID, int weaponID) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (chr.getClient() == null || !tsm.hasStat(WillOfSword) || tsm.hasStat(StopForceAtomInfo)) {
            return;
        }
        int bladeSkill = tsm.hasStat(Morph) ? finalFormBlades(skillID) : bladeLevelSkill(skillID);
        SkillInfo si = SkillData.getSkillInfoById(bladeSkill);
        if (si == null) {
            return;
        }
        Rect rect = si.getFirstRect();
        List<Char> chrs;
        if (chr.getParty() != null && SkillChangeConstants.TEMPEST_BLADE_ON_PARTY_MEMBERS) { // [Kaiser] Custom Skill Change
            chrs = chr.getParty().getPartyMembersInField(chr).stream().filter(pChr -> chr.getRectAround(rect).hasPositionInside(pChr.getPosition())).collect(Collectors.toList());
        } else {
            chrs = Collections.singletonList(chr);
        }
        for (Char pChr : chrs) {
            boolean self = pChr.equals(chr);
            if (!self && JobConstants.isKaiser(pChr.getJob())) {
                continue;
            }
            TemporaryStatManager pTsm = pChr.getTemporaryStatManager();
            if (pTsm.hasStat(StopForceAtomInfo)) {
                continue;
            }
            int duration = self ? 0 : SkillChangeConstants.TEMPEST_BLADE_ON_PARTY_MEMBER_DURATION;
            putTempestBlades(pTsm, bladeSkill, weaponID, duration);
            if (self) {
                pTsm.putCharacterStatValue(WillOfSword, pTsm.getOption(WillOfSword), true);
            }
            if (SkillChangeConstants.TEMPEST_BLADE_ON_PARTY_MEMBERS) {
                Option damR = new Option(SkillChangeConstants.TEMPEST_BLADE_DAMR
                        + chrs.size() * SkillChangeConstants.TEMPEST_BLADE_DAMR_PER_PARTY_MEMBER, bladeSkill, duration);
                damR.chr = chr;
                pTsm.putCharacterStatValue(IndieDamR, damR, true);
            }
            pTsm.sendSetStatPacket();
        }
    }

    /** n = the swords' skill level, r = the skill; the sword set, count and weapon go in the StopForceAtom. */
    private void putTempestBlades(TemporaryStatManager pTsm, int bladeSkill, int weaponID, int duration) {
        SkillInfo si = SkillData.getSkillInfoById(bladeSkill);
        int slv = chr.getSkillLevel(bladeLevelSkill(bladeSkill));
        int count = si == null ? 0 : si.getValue(bulletCount, slv);
        StopForceAtom stopForceAtom = new StopForceAtom();
        stopForceAtom.setCount(count);
        stopForceAtom.setIdx(bladeSet(bladeSkill));
        stopForceAtom.setWeaponId(weaponID);
        stopForceAtom.setAngleInfo(new ArrayList<>(Collections.nCopies(count, 0)));
        pTsm.setStopForceAtom(stopForceAtom);
        Option o = new Option(slv, bladeSkill, duration);
        o.chr = chr;
        pTsm.putCharacterStatValue(StopForceAtomInfo, o, true);
    }

    public void createFlyingSwordForceAtom(int skillId, List<Integer> targetList) {

        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int heldSet = heldBladeSet(tsm);
        boolean charge = skillId < BLADEFALL_ATTACK;
        if (charge && tsm.hasStat(StopForceAtomInfo)) {
            chr.applyMpCon(TEMPEST_BLADES_CHARGE, 1, new AttackInfo(), new SkillUseInfo(), SkillUseSource.SkillUseRequest);
            chr.setSkillCooldown(TEMPEST_BLADES_CHARGE, 1);
        }

        ForceAtomEnum fae = skillId < BLADEFALL_ATTACK ? ForceAtomEnum.KAISER_WEAPON_THROW_1 : ForceAtomEnum.KAISER_V_WEAPON_THROW_1;
        int atomSkillId = TEMPEST_BLADES_THREE;

        switch (heldSet) {
            case 3:
                fae = skillId < BLADEFALL_ATTACK ? ForceAtomEnum.KAISER_WEAPON_THROW_MORPH_1 : ForceAtomEnum.KAISER_V_WEAPON_THROW_MORPH_1;
                atomSkillId = TEMPEST_BLADES_THREE_FF;
                break;
            case 2:
                fae = skillId < BLADEFALL_ATTACK ? ForceAtomEnum.KAISER_WEAPON_THROW_2 : ForceAtomEnum.KAISER_V_WEAPON_THROW_2;
                atomSkillId = TEMPEST_BLADES_FIVE;
                break;
            case 4:
                fae = skillId < BLADEFALL_ATTACK ? ForceAtomEnum.KAISER_WEAPON_THROW_MORPH_2 : ForceAtomEnum.KAISER_V_WEAPON_THROW_MORPH_2;
                atomSkillId = TEMPEST_BLADES_FIVE_FF;
                break;
        }

        Random random = new Random();

        Field field = chr.getField();
        List<Char> chrs;
        SkillInfo si = SkillData.getSkillInfoById(TEMPEST_BLADES_FIVE);
        Rect rect = si.getFirstRect();
        if (chr.getParty() != null && SkillChangeConstants.TEMPEST_BLADE_ON_PARTY_MEMBERS && (skillId != BLADEFALL_ATTACK && skillId != BLADEFALL_ATTACK_FF)) { // [Kaiser] Custom Skill Change
            chrs = chr.getParty().getPartyMembersInField(chr).stream().filter(pChr -> chr.getRectAround(rect).hasPositionInside(pChr.getPosition())).collect(Collectors.toList());
        } else {
            chrs = Collections.singletonList(chr);
        }
        for (Char pChr : chrs) {
            TemporaryStatManager pTsm = pChr.getTemporaryStatManager();
            if (!pTsm.hasStat(StopForceAtomInfo) || !pTsm.getOption(StopForceAtomInfo).chr.equals(chr)) {
                continue;
            }
            Position position = new Position();
            if (!pChr.equals(chr)) {
                var chrPosX = chr.getPosition().getX();
                var chrPosY = chr.getPosition().getY();

                var otherPosX = pChr.getPosition().getX();
                var otherPosY = pChr.getPosition().getY();


                var xPos = otherPosX - chrPosX;
                var yPos = otherPosY - chrPosY;

                if (!chr.isLeft()) {
                    xPos = -xPos;
                }

                position = new Position(xPos, yPos);
            }
            List<Integer> targets = new ArrayList<>();
            List<ForceAtomInfo> faiList = new ArrayList<>();
            for (int mobId : targetList) {

                if (!pChr.equals(chr)) {
                    var targetId = 0;
                    Mob mob = Util.getRandomFromCollection(field.getMobsInRect(pChr.getRectAround(rect)));
                    if (mob != null) {
                        targetId = mob.getObjectId();
                    }
                    targets.add(targetId);
                }
                int firstImpact = random.nextInt(5) + 20;
                int secondImpact = random.nextInt(5) + 25;
                ForceAtomInfo fai = new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), firstImpact, secondImpact,
                        0, 600, Util.getCurrentTime(), 0, 0,
                        position);

                if (skillId >= BLADEFALL_ATTACK) {
                    fai.setDisappearDelay(2000);
                }
                faiList.add(fai);
            }
            int bladeSkill = pTsm.getOption(StopForceAtomInfo).rOption;
            pTsm.removeStatsBySkillExcept(bladeSkill, WillOfSword);
            chr.createForceAtom(new ForceAtom(false, 0, chr.getId(), fae,
                    true, pChr.equals(chr) ? targetList : targets, skillId < BLADEFALL_ATTACK ? atomSkillId : skillId, faiList, new Rect(), 0, 300,
                    new Position(), skillId < BLADEFALL_ATTACK ? atomSkillId : skillId, new Position(), 0));
            if (pChr.equals(chr) && pTsm.hasStat(WillOfSword)) {
                SkillInfo bsi = SkillData.getSkillInfoById(bladeSkill);
                int respawn = bsi == null ? 0 : bsi.getValue(cooltimeMS, chr.getSkillLevel(bladeLevelSkill(bladeSkill)));
                EventManager.addEvent(() -> summonTempestBlades(bladeSkill, equippedWeaponId()), respawn);
            }

            if (skillId == BLADEFALL_ATTACK || skillId == BLADEFALL_ATTACK_FF) {
                chr.setSkillCooldown(BLADEFALL_ATTACK, chr.getSkillLevel(BLADEFALL_ATTACK)); // hardcode-ok
            }
        }
    }

    private void createBladeFallTiles(ForceAtomCollisionInfo faci) {
        int skillId = faci.bladeFallSkillId;
        Position position = faci.position;
        int option = faci.bladeFallOption;

        SkillInfo si = SkillData.getSkillInfoById(BLADEFALL_ATTACK);
        int slv = (byte) chr.getSkillLevel(BLADEFALL_ATTACK);

        AffectedArea aa = AffectedArea.getPassiveAA(chr, skillId + 2, slv);
        aa.setPosition(position);
        aa.setRect(aa.getPosition().getRectAround(si.getFirstRect()));
        aa.setDuration(BLADEFALL_AREA_MS);
        aa.setOption(option);
        chr.getField().spawnAffectedArea(aa);
    }

    public void handleForceAtomCollision(ForceAtom fa, ForceAtomCollisionInfo faci) {
        if (fa.getSkillId() == BLADEFALL_ATTACK || fa.getSkillId()== BLADEFALL_ATTACK_FF) {
            createBladeFallTiles(faci);
        }

        super.handleForceAtomCollision(fa, faci);
    }

    private void startSelfRecovery() {
        if (!chr.hasSkill(SELF_RECOVERY)) {
            return;
        }
        Skill skill = chr.getSkill(SELF_RECOVERY);
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = skill.getCurrentLevel();
        int interval = si.getValue(w, slv);
        EventManager.stopTimer(selfRecoveryTimer);
        if (interval > 0) {
            selfRecoveryTimer = EventManager.addFixedRateEvent(this::selfRecovery, interval, interval, TimeUnit.SECONDS);
        }
    }

    private void selfRecovery() {
        if (chr != null && chr.getField() != null && chr.hasSkill(SELF_RECOVERY)) {
            Skill skill = chr.getSkill(SELF_RECOVERY);
            SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
            int slv = skill.getCurrentLevel();
            int healHP = (int) ((double) (chr.getMaxHP() * si.getValue(x, slv)) / 100F);
            int healMP = (int) ((double) (chr.getMaxMP() * si.getValue(x, slv)) / 100F);

            chr.heal(healHP, true, false);
            chr.healMP(healMP);
        } else if (selfRecoveryTimer != null && !selfRecoveryTimer.isDone()) {
            selfRecoveryTimer.cancel(true);
        }
    }

    public void recallNovaGuardians() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        List<Integer> skillList = Arrays.asList(NOVA_GUARDIANS, NOVA_GUARDIANS_2, NOVA_GUARDIANS_3);
        Field field = chr.getField();

        var remainingTime = (int) ((tsm.getRemainingTime(IndieSummon, NOVA_GUARDIANS)) / 1000);
        if (remainingTime <= 2) {
            return;
        }

        for (int skillId : skillList) {
            Summon summon = Summon.getSummonByNoCTS(chr, skillId, (byte) chr.getSkillLevel(NOVA_GUARDIANS));
            summon.setFlyMob(false);
            summon.setMoveAbility(MoveAbility.FixVMove);
            summon.setAssistType(AssistType.TeleportToMobs);
            int random = new Random().nextInt(2 * GUARDIAN_SPREAD) - GUARDIAN_SPREAD;
            Position position2 = new Position(chr.getPosition().getX() + random, chr.getPosition().getY());
            summon.setCurFoothold((short) chr.getField().findFootHoldIdBelow(position2));
            summon.setPosition(position2);
            summon.setSummonTerm(Math.max(1, remainingTime));
            field.spawnSummonAndRemoveOld(summon);
        }
    }


    // Hit related methods ---------------------------------------------------------------------------------------------

    @Override
    public void stopTimers() {
        if (selfRecoveryTimer != null) {
            selfRecoveryTimer.cancel(true);
        }
        super.stopTimers();
    }

    @Override
    public void updateTimerSkill() {
        EventManager.stopTimer(selfRecoveryTimer);
        startSelfRecovery();
        super.updateTimerSkill();
    }
}