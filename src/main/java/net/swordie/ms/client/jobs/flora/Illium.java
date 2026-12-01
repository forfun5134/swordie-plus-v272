package net.swordie.ms.client.jobs.flora;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtomCollisionInfo;
import net.swordie.ms.client.character.skills.info.*;
import net.swordie.ms.client.character.skills.shootobject.ShootObjectSkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.MobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.SkillChangeConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.enums.RemoveForceAtomType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.ImmovableObj;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.*;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * @author Sjonnie
 * Created on 6/25/2018.
 */
public class Illium extends Job {
    private static final int LONGINUS_ZONE_DISTANCE = 500;
    private static final int JAVELIN_IMPACT = 50;
    private static final int JAVELIN_START_DELAY = 390;
    private static final int JAVELIN_OFFSET_X = -48;
    private static final int JAVELIN_OFFSET_Y = 7;
    private static final int GLORY_WING_FIRST_IMPACT = 41;
    private static final int GLORY_WING_SECOND_IMPACT = 60;
    private static final int GLORY_WING_ANGLE = 173;
    private static final int GLORY_WING_START_DELAY = 420;
    private static final int GLORY_WING_FORCED_X = 200;
    private static final int RESONANT_WINGS_FORCED_X = 200;

    public static final int SHELTER_RETURN = 150001021; // requires Complete QuestId  34900
    public static final int MAGIC_CONVERSION = 150000079;

    public static final int EX = 152001003;
    public static final int RADIANT_ORB = 152001002;
    public static final int RADIANT_JAVELIN = 152001001;
    public static final int CRYSTALLINE_WINGS = 152001004;
    public static final int CRYSTALLINE_WINGS_FLY = 152001005;
    public static final int LUCENT_BRAND = 152000007;

    public static final int REACTION_DESTRUCTION = 152100001;
    public static final int REACTION_DOMINATION = 152100002;
    public static final int DEPLOY_CRYSTAL = 152101000;
    public static final int REPOSITION_CRYSTAL = 152101003;
    public static final int REPOSITION_CRYSTAL_2 = 152101004;
    public static final int CRYSTAL_BATTERY = 152100010;
    public static final int VORTEX_OF_LIGHT = 152101006;
    public static final int UMBRAL_BRAND = 152100012;
    private static final int UMBRAL_BRAND_STAT_REASON = 152000010;
    public static final int GAUNTLET_FRENZY = 152101007;
    public static final int MACHINA = 152101008;
    public static final int AEGIS_OF_LIGHT = 152100011;

    public static final int CRYSTAL_BATTERY_II = 152110008;
    public static final int LUCENT_BRAND_II = 152110009;
    public static final int UMBRAL_BRAND_II = 152110010;
    public static final int RESONANCE = 152111007;
    public static final int REACTION_DESTRUCTION_II = 152110001;
    public static final int REACTION_DOMINATION_II = 152110002;
    public static final int RADIANT_JAVELIN_ENHANCED = 152110004;

    public static final int RADIANT_ORB_II = 152120003;
    public static final int CRYSTAL_BATTERY_III = 152120014;
    public static final int LUCENT_BRAND_III = 152120012;
    public static final int UMBRAL_BRAND_III = 152120013;
    public static final int CRYSTAL_SKILL_DEUS = 152121005;
    public static final int HERO_OF_THE_FLORA = 152121009;
    public static final int FLORAN_HERO_WILL = 152121010;
    public static final int FLASH_CRYSTAL_BATTERY = 152121011;
    public static final int RADIANT_JAVELIN_II = 152120001;
    public static final int RADIANT_JAVELIN_II_SPLIT = 152120002;
    public static final int HEXA_RADIANT_JAVELIN = 152141000;
    public static final int HEXA_RADIANT_JAVELIN_SPLIT = 152141001;
    public static final int HEXA_RADIANT_ENCHANTED_JAVELIN = 152141002;
    public static final int HEXA_WINGED_JAVELIN = 152141004;
    public static final int HEXA_WINGED_ENCHANTED_JAVELIN = 152141005;
    public static final int HEXA_WINGED_JAVELIN_SPLIT = 152141006;
    public static final int HEXA_REACTION_DESTRUCTION = 152141007;
    public static final int HEXA_REACTION_DOMINATION = 152141008;
    public static final int HEXA_DEUS_SUB = 152141013;
    public static final int MYTOCRYSTAL_EXPANSE = 152141500;
    public static final int MYTOCRYSTAL_EXPANSE_SUMMON = 152141501;
    public static final int LONGINUS_SPEAR = 152121004;
    public static final int WINGS_OF_GLORY = 152111003;
    public static final int DEUS_SUB = 152121006;
    public static final int RESONANT_WINGS = 152120008;
    public static final int RESONANT_WINGS_ATOM = 152120017;
    public static final int VORTEX_WINGS = 152121007;

    public static final int DIVINE_WRATH = 152121042;
    public static final int CRYSTALLINE_BULWARK = 152121043;
    public static final int LONGINUS_ZONE = 152121041;

    // V skills
    public static final int CRYSTAL_IGNITION = 400021061;
    public static final int REFLECTION_SPECTRAL_BLAST = 400021062;
    public static final int TEMPLAR_KNIGHT = 400021063;
    public static final int TEMPLAR_KNIGHT_SHOOT_OBJECT = 400021064;
    public static final int TEMPLAR_KNIGHT_SHOOT_OBJECT_2 = 400021065;
    public static final int CRYSTALLINE_SPIRIT = 400021068;
    public static final int CRYSTAL_ATTUNEMENT = 400021150;
    public static final int CRYSTALLINE_ESSENCE = 400021151;
    private static final String ATTUNEMENT_KEY = String.valueOf(CRYSTAL_ATTUNEMENT);
    private static final int MAX_CRYSTALLINE_SPIRITS = 2;
    /** The Reaction whose Crystalline Essence copy the client still has to report (0: none) */
    private int pendingImitation;
    private static final int STAGE_RESET_REACTION = 3;
    private static final int EFFECT_REACTION = 4;

    public static final int CRYSTAL_GATE = 400021099;
    public static final int CRYSTAL_GATE_PORTAL = 400021100;
    public static final int CRYSTAL_GATE_PORTAL_ATTACK = 400021111;


    public static final int CRYSTAL_SKILL_ID_VORTEX_OF_LIGHT = 1;
    public static final int CRYSTAL_SKILL_ID_RESONANCE = 2;
    public static final int CRYSTAL_SKILL_ID_DEUS = 3;
    public static final int CRYSTAL_SKILL_ID_WINGS_OF_GLORY = 4;
    public static final int CRYSTAL_SKILL_ID_VORTEX_WINGS = 5;
    public static final int HEXA_LONGINUS_SPEAR = 152141014; // HEXA Longinus Spear
    public static final int HEXA_LONGINUS_ZONE = 152141015; // HEXA Longinus Zone
    public static final int HEXA_VORTEX_WINGS = 152141009; // HEXA Vortex Wings
    public static final int HEXA_EX = 152141010; // HEXA Ex
    public static final int HEXA_MACHINA = 152141011; // HEXA Machina
    public static final int HEXA_CRYSTAL_SKILL_DEUS = 152141012; // HEXA Crystal Skill - Deus

    public static final int ILLIUM_TIDE_OF_BATTLE = 150000017;
    public static final int INFILTRATE = 150001001;
    private static final long ACADEMY_RETURN_DELAY_MS = 1500;
    public static final int BASIC_LUCENT_WINGS = 1353500;
    public static final int GARBAGE_DUMP_DEPTHS_FIELD = 940202013;

    private static final int[] lucentSkills = new int[]{
            LUCENT_BRAND,
            LUCENT_BRAND_II,
            LUCENT_BRAND_III
    };

    private static final int[] umbralSkills = new int[]{
            UMBRAL_BRAND,
            UMBRAL_BRAND_II,
            UMBRAL_BRAND_III
    };

    public Map<Integer, Boolean> crystalSkillMap = new HashMap<>() {{
        put(CRYSTAL_SKILL_ID_VORTEX_OF_LIGHT, true);
        put(CRYSTAL_SKILL_ID_RESONANCE, true);
        put(CRYSTAL_SKILL_ID_DEUS, true);
        put(CRYSTAL_SKILL_ID_WINGS_OF_GLORY, true);
        put(CRYSTAL_SKILL_ID_VORTEX_WINGS, true);
    }};

    private static final int[] addedSkills = new int[]{
            SHELTER_RETURN,
            MAGIC_CONVERSION,
    };

    private ScheduledFuture resonantWingsTimer;
    private int swLonginusDecreaseCDCount;

    public Illium(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(addedSkills, false);
            if (!chr.getQuestManager().hasQuestCompleted(34900)) {
                chr.getQuestManager().completeQuest(34900); // required to get quests
            }
            offerAcademyReturn(5000); // on login
        }
    }

    private static final int STATUE_REMODELING = 34817; // the 2nd job quest, at the Illium Statue (Practice Lab)

    /**
     * The tutorial skip leaves out the Crystal Academy story (34800-34816) that leads to the 2nd job quest. From Lv. 30
     * an Illium still on his 1st job who isn't at the academy is offered the way back to the Practice Lab
     * (scripts/quest/illium_academy_return.py), which also marks the skipped academy quests done. Not for an Illium
     * on a job path (@job advances it).
     */
    private void offerAcademyReturn(long delayMs) {
        if (chr.getJob() != JobConstants.JobEnum.ILLIUM_1.getJobId() || chr.getLevel() < 30
                || chr.getQuestManager().hasQuestCompleted(STATUE_REMODELING)
                || net.swordie.ms.client.character.JobPathModule.isManaged(chr)) {
            return;
        }
        var qm = chr.getQuestManager();
        boolean skipped = !qm.hasQuestCompleted(34816) && !qm.hasQuestInProgress(34800)
                && !qm.hasQuestCompleted(34800);
        if (!skipped && !qm.hasQuestCompleted(34816)) {
            return; // still playing the academy story
        }
        EventManager.addEvent(() -> {
            int field = chr.getFieldID();
            boolean atAcademy = field / 100 == 4020005 || field / 1000 == 940202; // hardcode-ok
            if (chr.getField() == null || !chr.isOnline() || chr.getJob() != JobConstants.JobEnum.ILLIUM_1.getJobId()
                    || atAcademy || chr.getInstance() != null || chr.getHP() <= 0 || chr.isTalkingToNpc()
                    || chr.getShop() != null || chr.getMiniRoom() != null || chr.isInTrunk()) {
                return;
            }
            chr.getScriptManager().startScript(STATUE_REMODELING, "illium_academy_return",
                    net.swordie.ms.scripts.ScriptType.Quest,
                    Map.<String, Object>of("startQuest", false, "resignQuest", false, "questNpc", 0));
        }, delayMs);
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isIllium(id);
    }


    public Summon getCrystal() {
        return chr.getField().getSummons().stream().filter(s -> s.getSkillID() == DEPLOY_CRYSTAL && s.getChr() == chr).findAny().orElse(null);
    }

    /** GMS: Machina appears on the Elder Crystal, wherever the caster stands, and with the attack byte clear. */
    void placeMachina(Summon summon) {
        summon.setAttackActive(false);
        Summon crystal = getCrystal();
        if (crystal == null || crystal.getPosition() == null) {
            return;
        }
        summon.setPosition(crystal.getPosition().deepCopy());
        summon.setCurFoothold(crystal.getCurFoothold());
    }

    // Crystal Skills can come in with no crystal on the field (map change, probe); there is then nothing to update
    private void broadcastCrystalState(Summon crystal, int type) {
        if (crystal != null) {
            chr.getField().broadcastPacket(Summoned.stateChanged(crystal, type, getReachedCrystalSkills(crystal.getCount())));
        }
    }

    /** As GMS lists them: the crystal skills of the forms the charge has reached, in order, each with whether it is still unused */
    private Map<Integer, Boolean> getReachedCrystalSkills(int charge) {
        int[] charges = getCrystalFormCharges();
        int[] skills = getCrystalFormSkills(charges.length);
        Map<Integer, Boolean> reached = new LinkedHashMap<>();
        for (int i = 0; i < charges.length && charge >= charges[i]; i++) {
            reached.put(skills[i], crystalSkillMap.getOrDefault(skills[i], false));
        }
        return reached;
    }

    /** The highest Crystal Battery learned (the crystal charges by it), 0 without one */
    private int getCrystalBatterySkillId() {
        for (int battery : new int[]{CRYSTAL_BATTERY_III, CRYSTAL_BATTERY_II, CRYSTAL_BATTERY}) {
            if (chr.hasSkill(battery)) {
                return battery;
            }
        }
        return 0;
    }

    /** The charges at which the crystal changes form: x, y, z and u of the battery (I 30; II 30/60/150; III 30/60/90/150) */
    private int[] getCrystalFormCharges() {
        int battery = getCrystalBatterySkillId();
        SkillInfo si = battery == 0 ? null : SkillData.getSkillInfoById(battery);
        if (si == null) {
            return new int[0];
        }
        int slv = Math.max(1, chr.getSkillLevel(battery));
        return Arrays.stream(new SkillStat[]{x, y, z, u}).mapToInt(stat -> si.getValue(stat, slv)).filter(c -> c > 0).toArray();
    }

    /** The crystal skill each form unlocks; Crystal Battery II has no Deus form (GMS: state 2 from 60 to 149, 4 at 150) */
    static int[] getCrystalFormSkills(int forms) {
        if (forms == 3) {
            return new int[]{CRYSTAL_SKILL_ID_VORTEX_OF_LIGHT, CRYSTAL_SKILL_ID_RESONANCE, CRYSTAL_SKILL_ID_WINGS_OF_GLORY};
        }
        return Arrays.copyOf(new int[]{CRYSTAL_SKILL_ID_VORTEX_OF_LIGHT, CRYSTAL_SKILL_ID_RESONANCE, CRYSTAL_SKILL_ID_DEUS,
                CRYSTAL_SKILL_ID_WINGS_OF_GLORY}, forms);
    }

    /** The crystal's form at this charge: the crystal skill of the last form reached, 0 before the first */
    static int getCrystalState(int charge, int[] formCharges) {
        int[] skills = getCrystalFormSkills(formCharges.length);
        int state = 0;
        for (int i = 0; i < formCharges.length && charge >= formCharges[i]; i++) {
            state = skills[i];
        }
        return state;
    }

    private void broadcastCrystalStage(Summon crystal, int stage) {
        if (crystal != null) {
            chr.getField().broadcastPacket(Summoned.summonUpgradeStage(crystal, stage, 0, 0));
        }
    }

    private int getCrystalCharge() {
        var crystal = getCrystal();
        if (crystal == null) {
            return 0;
        }
        return crystal.getCount();
    }

    private void setCrystalCharge(int charge) {
        var crystal = getCrystal();
        if (crystal != null) {
            crystal.setCount(charge);
        }
    }

    private void reduceCrystalCharge(int decCharge) {
        setCrystalCharge(Math.max(0, getCrystalCharge() - decCharge));
    }

    private int getCrystalChargeBySkill(int skillId) {
        switch (skillId) {
            case CRYSTAL_SKILL_ID_VORTEX_OF_LIGHT:
                return 30;
            case CRYSTAL_SKILL_ID_RESONANCE:
                return 60;
            case CRYSTAL_SKILL_ID_DEUS:
                return 90;
            case CRYSTAL_SKILL_ID_WINGS_OF_GLORY:
                return 150;
            case CRYSTAL_SKILL_ID_VORTEX_WINGS:
                return 30;
            default:
                return 0;
        }
    }

    private void resetCrystalBattery() {
        // [Illium] Custom Skill Change
        crystalSkillMap.put(CRYSTAL_SKILL_ID_VORTEX_OF_LIGHT, !SkillChangeConstants.CUSTOM_GAUGE_SYSTEM);
        crystalSkillMap.put(CRYSTAL_SKILL_ID_RESONANCE, !SkillChangeConstants.CUSTOM_GAUGE_SYSTEM);
        crystalSkillMap.put(CRYSTAL_SKILL_ID_DEUS, !SkillChangeConstants.CUSTOM_GAUGE_SYSTEM);
        crystalSkillMap.put(CRYSTAL_SKILL_ID_WINGS_OF_GLORY, !SkillChangeConstants.CUSTOM_GAUGE_SYSTEM);
        crystalSkillMap.put(CRYSTAL_SKILL_ID_VORTEX_WINGS, !SkillChangeConstants.CUSTOM_GAUGE_SYSTEM);
        var crystal = getCrystal();
        broadcastCrystalState(crystal, 2);
        broadcastCrystalStage(crystal, 3); // resets crystal attacks
    }

    public void doResonanceSkill() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        var crystal = getCrystal();
        broadcastCrystalState(crystal, 1);
        if (!chr.hasSkill(RESONANCE)) {
            return;
        }
        Skill skill = chr.getSkill(RESONANCE);
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = skill.getCurrentLevel();
        o.nOption = 1;
        o.rOption = skill.getSkillId();
        o.tOption = si.getValue(x, slv);
        // the client draws the beam (and reports its touches) while HarmonyLink with r Resonance is on
        tsm.putCharacterStatValue(HarmonyLink, o, true);
        tsm.sendSetStatPacket();

        // [Illium] Custom Skill Change
        if (SkillChangeConstants.CUSTOM_GAUGE_SYSTEM) {
            reduceCrystalCharge(getCrystalChargeBySkill(CRYSTAL_SKILL_ID_RESONANCE));
            changeCrystalCharge(getCrystalCharge());
        } else {
            crystalSkillMap.put(CRYSTAL_SKILL_ID_RESONANCE, false);
        }

        broadcastCrystalState(crystal, 2);
        broadcastCrystalStage(crystal, 3); // resets crystal attacks
    }

    public void giveResonanceBenefits(List<Mob> mobs, List<Char> chrs) {
        if (!chr.hasSkill(RESONANCE)) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(RESONANCE);
        int slv = chr.getSkillLevel(RESONANCE);

        for (Mob mob : mobs) {
            applyUmbralBrand(mob);
            chr.getField().broadcastPacket(MobPool.effectBySkill(mob, RESONANCE, chr.getId()));
        }
        for (Char pChr : chrs) {
            pChr.heal(pChr.getHPPerc(si.getValue(damage, slv)));
        }
        gainLucentBrand();
    }

    public void handleCrystalSkillRequest(int skillId) {
        var destructionSkill = getDestructionSkill();
        int increment = 0;
        switch (skillId) {
            case RADIANT_JAVELIN:
            case RADIANT_JAVELIN_II:
            case HEXA_RADIANT_JAVELIN:
            case HEXA_RADIANT_ENCHANTED_JAVELIN:
                if (!chr.hasSkillOnCooldown(destructionSkill) && isAdvancedDestruction(destructionSkill)) {
                    useCrystalSkill(destructionSkill, skillId, true);
                }
                increment = 1;
                break;
            case RADIANT_ORB:
            case RADIANT_ORB_II:
                // no cast here: the client fires Reaction - Domination itself on the orb's contact (onCrystalAttack)
                increment = 2;
                break;
            case LONGINUS_SPEAR:
            case HEXA_LONGINUS_SPEAR:
                if (!chr.hasSkillOnCooldown(destructionSkill) && isAdvancedDestruction(destructionSkill)) {
                    useCrystalSkill(destructionSkill, skillId, true);
                }
                increment = 3;
                break;

            // [Illium] Custom Skill Change
            case LONGINUS_ZONE:
            case HEXA_LONGINUS_ZONE:
                if (SkillChangeConstants.REACT_ON_LONGINUS_ZONE) {
                    if (isAdvancedDestruction(destructionSkill)) {
                        useCrystalSkill(destructionSkill, skillId, false);
                    }
                    increment = SkillChangeConstants.REACT_ON_LONGINUS_ZONE_INCREASE; // [Illium] Custom Skill Change
                }
                break;

            // [Illium] Custom Skill Change
            case TEMPLAR_KNIGHT:
                if (SkillChangeConstants.REACT_ON_TEMPLAR_KNIGHT) {
                    if (isAdvancedDestruction(destructionSkill)) {
                        useCrystalSkill(destructionSkill, skillId, false);
                    }
                    increment = SkillChangeConstants.REACT_ON_TEMPLAR_KNIGHT_INCREASE; // [Illium] Custom Skill Change
                }
                break;

        }
        if (hasFlashCrystalBattery()) {
            increment *= 2;
        }
        changeCrystalCharge(getCrystalCharge() + increment);

        // [Illium] Custom Skill Change
        if (SkillChangeConstants.DECREASE_LONGINUS_SPEAR_CD) {
            swDecreaseLonginusSpear(increment);
        }
    }

    public void useCrystalSkill(int skillid, int triggerSkillId, boolean applyCooltime) {
        var crystal = getCrystal();
        if (crystal == null) {
            return;
        }
        if (applyCooltime) {
            chr.addSkillCoolTime(skillid, chr.getSkillStatValue(cooltime, skillid) * 1000);
        }
        byte imitate = imitateFlag((byte) 0);
        pendingImitation = imitate != 0 ? skillid : 0;
        chr.write(Summoned.summonUseSpecifiedSkill(crystal, skillid, triggerSkillId, imitate));
        broadcastCrystalStage(crystal, STAGE_RESET_REACTION);
    }

    private static boolean isReactionSkill(int skillId) {
        return switch (skillId) {
            case REACTION_DESTRUCTION, REACTION_DESTRUCTION_II, HEXA_REACTION_DESTRUCTION,
                 REACTION_DOMINATION, REACTION_DOMINATION_II, HEXA_REACTION_DOMINATION -> true;
            default -> false;
        };
    }

    /**
     * A Reaction the crystal or a Crystalline Spirit fired by itself (In SUMMONED_SKILL_ATTACK, with the skill that set
     * it off). The client keeps that summon from reacting again until the stage 3 reset. For the crystal GMS gives the
     * owner the cooldown, the summon's cast and the reset and everyone else the
     * Reaction effect and the reset. A spirit keeps its own cooldown (stage 6).
     * <p>
     * With Crystalline Essence picked, the cast's imitation byte has the client fire a copy of the Reaction about 0.6 s
     * later (Skill.wz 400021151 x = 600) and report it with the last byte set; the client skips the cooldown check for
     * that report. The copy gets its cast and reset like the Reaction, but does not start the Reaction's cooldown again:
     * as its tooltip says, cooldown effects do not touch it.
     *
     * @return false when this is not a Reaction of this character's crystal or spirit
     */
    public boolean onSummonReaction(Summon summon, int skillId, int slv, int triggerSkillId, byte flag) {
        if (summon.getChr() != chr || !isReactionSkill(skillId)) {
            return false;
        }
        if (summon.getSkillID() == DEPLOY_CRYSTAL) {
            byte imitate = imitateFlag(flag);
            // only the one copy each imitating cast asked for
            boolean imitation = flag != 0 && pendingImitation == skillId;
            if (isAdvancedDestruction(skillId)) {
                if (imitation) {
                    pendingImitation = 0;
                } else {
                    chr.setSkillCooldown(skillId, slv);
                    pendingImitation = imitate != 0 ? skillId : 0;
                }
                chr.write(Summoned.summonUseSpecifiedSkill(summon, skillId, triggerSkillId, imitate));
            } else if (!imitation && !chr.hasSkillOnCooldown(skillId)) {
                chr.setSkillCooldown(skillId, slv);
            }
            chr.getField().broadcastPacket(Summoned.effect(summon, EFFECT_REACTION, skillId, imitate), chr);
            broadcastCrystalStage(summon, STAGE_RESET_REACTION);
            return true;
        }
        if (summon.getSkillID() == CRYSTALLINE_SPIRIT) {
            chr.write(Summoned.summonUpgradeStage(summon, Summoned.SUMMON_SKILL_COOLTIME_STAGE, skillId,
                    chr.getSkillStatValue(cooltime, skillId) * 1000));
            if (isAdvancedDestruction(skillId)) {
                chr.write(Summoned.summonUseSpecifiedSkill(summon, skillId, triggerSkillId, (byte) 0));
            }
            broadcastCrystalStage(summon, STAGE_RESET_REACTION);
            return true;
        }
        return false;
    }

    /** The crystal's cast byte: set while Crystal Attunement is on Crystalline Essence, so the client adds the imitation */
    private byte imitateFlag(byte flag) {
        return isEssenceAttunement() ? 1 : flag;
    }

    /** The client reads the pick from quest-ex 1544, key 400021150; no value is Crystalline Spirit */
    public boolean isEssenceAttunement() {
        Quest quest = chr.getQuestManager().getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2);
        return quest != null && String.valueOf(CRYSTALLINE_ESSENCE).equals(quest.getProperty(ATTUNEMENT_KEY));
    }

    /**
     * The arrow-key pick after Crystal Attunement (In 1164), kept in quest-ex 1544 where the client reads it back.
     * The pick forms no spirit (Crystalline Spirit is its own cast, Skill.wz 400021068 mpCon 500, time 65);
     * Crystalline Essence lets the spirits go.
     */
    public void selectAttunement(int skillId) {
        if (skillId != CRYSTALLINE_SPIRIT && skillId != CRYSTALLINE_ESSENCE
                || !chr.hasSkill(CRYSTAL_ATTUNEMENT) && !chr.hasSkill(CRYSTALLINE_SPIRIT)) {
            return;
        }
        Quest quest = chr.getQuestManager().putExKeys(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2,
                Map.of(ATTUNEMENT_KEY, skillId));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        if (skillId == CRYSTALLINE_ESSENCE) {
            removeCrystallineSpirits();
        }
    }

    private void removeCrystallineSpirits() {
        Field field = chr.getField();
        if (field == null) {
            return;
        }
        for (Summon spirit : new ArrayList<>(field.getSummons())) {
            if (spirit.getChr() == chr && spirit.getSkillID() == CRYSTALLINE_SPIRIT) {
                removeCrystallineSpirit(spirit);
            }
        }
    }

    /**
     * A spirit leaves with the summon stat that holds it: the field alone would let it go on the client, while the
     * character kept the summon and its stat until the spirit's time ran out.
     */
    private void removeCrystallineSpirit(Summon spirit) {
        Field field = chr.getField();
        if (spirit == null || field == null) {
            return;
        }
        field.removeSummon(spirit);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        for (Option held : new ArrayList<>(tsm.getOptions(IndieSummon))) {
            if (held.summon == spirit) {
                tsm.removeIndieStat(IndieSummon, held, false);
            }
        }
    }

    /** A Crystalline Spirit at the crystal, at most 2 (the oldest goes); none while Wings of Glory is on */
    void spawnCrystallineSpirit(int slv) {
        Summon crystal = getCrystal();
        if (crystal == null || chr.getTemporaryStatManager().hasStat(WingsOfGlory)) {
            return;
        }
        if (getCrystallineSpiritsCount() >= MAX_CRYSTALLINE_SPIRITS) {
            removeFirstCrystallineSpirit();
        }
        Summon summon = Summon.getSummonBy(chr, CRYSTALLINE_SPIRIT, slv);
        summon.setMoveAbility(MoveAbility.Crystal);
        summon.setAssistType(AssistType.AttackCounter);
        summon.setCurFoothold((short) 0);
        summon.setPosition(crystal.getPosition());
        chr.getField().spawnSummon(summon);
    }

    public void useCrystallineSpiritSkill(Summon crystallineSpirit, int skillID) {
        useCrystallineSpiritSkill(crystallineSpirit, skillID, true);
    }

    public void useCrystallineSpiritSkill(Summon crystallineSpirit, int skillID, boolean applyCooltime) {
        if (!chr.hasSkill(skillID)) {
            return;
        }
        var cd = 0;
        if (applyCooltime) {
            cd = chr.getSkillStatValue(cooltime, skillID) * 1000;
        }

        chr.write(Summoned.summonUpgradeStage(crystallineSpirit, Summoned.SUMMON_SKILL_COOLTIME_STAGE, skillID, cd));
        if (isAdvancedDestruction(skillID)) {
            chr.write(Summoned.summonUseSpecifiedSkill(crystallineSpirit, skillID, 0, (byte) 0));
        }
    }

    /** Reaction - Destruction II or its HEXA version (the crystal casts it by itself) */
    private static boolean isAdvancedDestruction(int skillId) {
        return skillId == REACTION_DESTRUCTION_II || skillId == HEXA_REACTION_DESTRUCTION;
    }

    public int getDestructionSkill() {
        if (chr.hasSkill(HEXA_REACTION_DESTRUCTION)) {
            return HEXA_REACTION_DESTRUCTION;
        } else if (chr.hasSkill(REACTION_DESTRUCTION_II)) {
            return REACTION_DESTRUCTION_II;
        } else if (chr.hasSkill(REACTION_DESTRUCTION)) {
            return REACTION_DESTRUCTION;
        }
        return 0;
    }

    public int getDominationSkill() {
        if (chr.hasSkill(HEXA_REACTION_DOMINATION)) {
            return HEXA_REACTION_DOMINATION;
        } else if (chr.hasSkill(REACTION_DOMINATION_II)) {
            return REACTION_DOMINATION_II;
        } else if (chr.hasSkill(REACTION_DOMINATION)) {
            return REACTION_DOMINATION;
        }
        return 0;
    }

    private void changeCrystalCharge(int charge) {
        var crystal = getCrystal();
        if (crystal == null) {
            return;
        }
        int curState = crystal.getState();
        int[] formCharges = getCrystalFormCharges();
        int maxCharge = getMaxCrystalCharge();

        charge = Math.max(0, Math.min(charge, maxCharge));
        setCrystalCharge(charge);
        crystal.setState(getCrystalState(charge, formCharges));
        boolean newForm = curState != crystal.getState();
        if (newForm) {
            broadcastCrystalState(crystal, 2); // the crystal skills of the forms reached
        }
        broadcastCrystalStage(crystal, 2); // change Crystal Summon State
        chr.getField().broadcastPacket(Summoned.effect(crystal, newForm ? 3 : 2, 0)); // new form or increment effect

        if (maxCharge > 0 && charge >= maxCharge && !chr.getTemporaryStatManager().hasStat(CrystalChargeBuffIcon)) {
            giveCrystalBatteryBuff();
        }
        // [Illium] Custom Skill Change
        if (SkillChangeConstants.CUSTOM_GAUGE_SYSTEM) {
            crystalSkillMap.put(CRYSTAL_SKILL_ID_VORTEX_OF_LIGHT, getCrystalCharge() >= 30);
            crystalSkillMap.put(CRYSTAL_SKILL_ID_RESONANCE, getCrystalCharge() >= 60);
            crystalSkillMap.put(CRYSTAL_SKILL_ID_DEUS, getCrystalCharge() >= 90);
            crystalSkillMap.put(CRYSTAL_SKILL_ID_WINGS_OF_GLORY, getCrystalCharge() >= 150);
            crystalSkillMap.put(CRYSTAL_SKILL_ID_VORTEX_WINGS, getCrystalCharge() >= 30);
            broadcastCrystalState(crystal, 2);
        }
    }

    private int getMaxCrystalCharge() {
        int[] formCharges = getCrystalFormCharges();
        return formCharges.length == 0 ? 0 : formCharges[formCharges.length - 1];
    }

    /**
     * Crystal Battery: while the crystal isn't full the client asks every s2 ms (In 1014) and the crystal gains s3 of
     * the highest battery (GMS 272: +3 a second with III, +1 with II). GMS answers a tick that leaves the crystal below
     * full with Out 595 and the one that fills it with the stack result, after which the client stops asking.
     */
    public void chargeCrystalByBattery(int requestSkillId) {
        var crystal = getCrystal();
        int battery = getCrystalBatterySkillId();
        if (crystal == null || battery == 0) {
            return;
        }
        int maxCharge = getMaxCrystalCharge();
        if (crystal.getCount() < maxCharge) {
            int slv = Math.max(1, chr.getSkillLevel(battery));
            changeCrystalCharge(crystal.getCount() + SkillData.getSkillInfoById(battery).getValue(s3, slv));
        }
        chr.write(crystal.getCount() >= maxCharge
                ? UserLocal.stackOverTimeSkillResult(requestSkillId)
                : UserLocal.stackOverTimeSkillTickResult(requestSkillId));
    }

    private boolean hasFlashCrystalBattery() {
        return chr.getTemporaryStatManager().hasStat(LefFastCharge);
    }

    /** The full-charge icon: GMS gives it for the battery's time (300 s, the TSS at 150 charges) */
    private void giveCrystalBatteryBuff() {
        int battery = getCrystalBatterySkillId();
        SkillInfo si = battery == 0 ? null : SkillData.getSkillInfoById(battery);
        if (si != null) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            Option o = new Option();
            o.nOption = 1;
            o.rOption = battery;
            o.tOption = si.getValue(time, Math.max(1, chr.getSkillLevel(battery)));
            tsm.putCharacterStatValue(CrystalChargeBuffIcon, o);
            tsm.sendSetStatPacket();
        }
    }

    // [Illium] Custom Skill Change
    private void swDecreaseLonginusSpear(int gaugeInc) {
        swLonginusDecreaseCDCount += gaugeInc;

        if (swLonginusDecreaseCDCount >= SkillChangeConstants.DEC_LONGINUS_GAUGE_COUNT) {
            chr.reduceSkillCoolTime(LONGINUS_SPEAR, 1000);
            swLonginusDecreaseCDCount = Math.max(0, swLonginusDecreaseCDCount - SkillChangeConstants.DEC_LONGINUS_GAUGE_COUNT);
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
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        if (hasHitMobs && attackInfo.skillId != CONVERSION_OVERDRIVE_ATTACK && !SkillConstants.isSummon(attackInfo.skillId)) {
            bonusConversionOverdriveAttack();

            // Crystal Gate
            if (tsm.hasStat(CrystalGate) && attackInfo.skillId != CRYSTAL_GATE_PORTAL_ATTACK) {
                doCrystalGateAttack();
            }
        }

        switch (attackInfo.skillId) {
            case DEPLOY_CRYSTAL:
                onCrystalAttack(attackInfo);
                break;
            case CRYSTALLINE_SPIRIT:
                int attackingSkillId = attackInfo.summonSpecialSkillId;
                if (attackInfo.summon == null || attackInfo.summon.getChr() != chr) {
                    return;
                }
                switch (attackingSkillId) {
                    case REACTION_DOMINATION:
                    case REACTION_DESTRUCTION:
                    case REACTION_DOMINATION_II:
                    case HEXA_REACTION_DOMINATION:
                        chr.write(Summoned.summonUpgradeStage(attackInfo.summon, Summoned.SUMMON_SKILL_COOLTIME_STAGE, attackingSkillId, chr.getSkillStatValue(cooltime, attackingSkillId) * 1000));
                        break;
                }
                break;
            case VORTEX_WINGS:
            case HEXA_VORTEX_WINGS:
                if (tsm.hasStat(WingsOfGlory)) {
                    o1.nOption = 1;
                    o1.rOption = WINGS_OF_GLORY;
                    o1.tOption = (int) tsm.getRemainingTime(WingsOfGlory, WINGS_OF_GLORY);
                    o1.xOption = tsm.getOption(WingsOfGlory).xOption - 1; // Vortex Wings
                    o1.cOption = chr.hasSkill(RESONANT_WINGS) ? 1 : 0; // Resonant Wings
                    o1.setInMillis(true);
                    tsm.putCharacterStatValue(WingsOfGlory, o1);
                    tsm.sendSetStatPacket();
                }
                break;
            case RADIANT_JAVELIN_II:
                createRadiantJavelinSplitForceAtoms(attackInfo);
                break;
            case RADIANT_JAVELIN_ENHANCED:
                createRadiantJavelinSplitGloryWingsForceAtoms(attackInfo);
                break;
            case HEXA_RADIANT_JAVELIN:
            case HEXA_RADIANT_ENCHANTED_JAVELIN:
                createHexaJavelinSplit(attackInfo, HEXA_RADIANT_JAVELIN_SPLIT, 55, mai -> mai.mob.getPosition());
                break;
            case HEXA_WINGED_JAVELIN:
            case HEXA_WINGED_ENCHANTED_JAVELIN:
                createHexaJavelinSplit(attackInfo, HEXA_WINGED_JAVELIN_SPLIT, 47, mai -> chr.getPosition());
                break;
        }
        super.handleAttack(c, attackInfo);
    }

    public void createResonantWingsForceAtoms() {
        Field field = chr.getField();
        Random random = new Random();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!chr.hasSkill(RESONANT_WINGS) || !tsm.hasStat(WingsOfGlory) || tsm.getOption(WingsOfGlory).cOption != 1) {
            resonantWingsTimer.cancel(true);
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(RESONANT_WINGS);
        int slv = chr.getSkillLevel(RESONANT_WINGS);
        ForceAtomEnum fae = ForceAtomEnum.GLORY_WING_WING_BEAT;

        List<Integer> targetList = new ArrayList<>();
        List<ForceAtomInfo> faiList = new ArrayList<>();
        List<Mob> mobList = field.getMobsInRect(chr.getRectAround(si.getFirstRect())).stream().filter(m -> !MobConstants.isFriendlyMob(m.getTemplateId())).collect(Collectors.toList());

        for (int i = 0; i < mobList.size() && i < si.getValue(mobCount, slv); i++) {
            ForceAtomInfo fai = new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), 40, 2,
                    random.nextInt(360), 0, Util.getCurrentTime(), 0, 0,
                    new Position());
            Mob mob = mobList.get(i);
            if (mob == null) {
                continue;
            }
            faiList.add(fai);
            targetList.add(mob.getObjectId());
        }

        ForceAtom fa = new ForceAtom(false, chr.getId(), chr.getId(), fae,
                true, targetList, RESONANT_WINGS_ATOM, faiList, si.getFirstRect(), 0, 0,
                new Position(RESONANT_WINGS_FORCED_X, 0), 0, new Position(), 0);
        chr.createForceAtom(fa);
    }

    @Override
    public void handleForceAtomCollision(ForceAtom fa, ForceAtomCollisionInfo faci) {
        var faKey = faci.forceAtomKey;
        var ownerId = faci.ownerId;

        Field field = chr.getField();
        if (fa != null) {
            switch (fa.getSkillId()) {
                case RESONANT_WINGS_ATOM:
                    Mob mob = (Mob) field.getLifeByObjectID(ownerId);
                    if (mob == null) {
                        return;
                    }
                    applyUmbralBrand(mob);
                    break;
            }
        }
        field.broadcastPacket(FieldPacket.removeForceAtom(RemoveForceAtomType.ByKeyAndChar, chr.getId(), faKey));

        super.handleForceAtomCollision(fa, faci);
    }

    /** HEXA javelins split into bulletCount small javelins (the split skill's data) on a hit that doesn't kill */
    private void createHexaJavelinSplit(AttackInfo attackInfo, int splitId, int firstImpact,
                                        java.util.function.Function<MobAttackInfo, Position> start) {
        SkillInfo si = SkillData.getSkillInfoById(splitId);
        if (si == null || attackInfo.mobAttackInfo.isEmpty()) {
            return;
        }
        var mai = attackInfo.mobAttackInfo.get(0);
        var mob = mai.mob;
        if (mob == null || mob.getHp() <= mai.totalDamage) {
            return;
        }
        ForceAtomEnum fae = ForceAtomEnum.GLORY_WING_JAVELIN_SMALL;
        int count = Math.max(1, si.getValue(bulletCount, 1));
        List<ForceAtomInfo> faiList = new ArrayList<>();
        List<Integer> targetList = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            faiList.add(new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), firstImpact, 6,
                    Util.getRandom(359), 250, Util.getCurrentTime(), 0, 0, start.apply(mai)));
            targetList.add(mob.getObjectId());
        }
        chr.createForceAtom(new ForceAtom(false, chr.getId(), chr.getId(), fae,
                true, targetList, splitId, faiList, si.getFirstRect(), 0, 0,
                mob.getPosition(), 0, mob.getPosition(), 0));
    }

    public void createRadiantJavelinSplitForceAtoms(AttackInfo attackInfo) {
        if (!chr.hasSkill(RADIANT_JAVELIN_II) || attackInfo.mobAttackInfo.isEmpty()) {
            return;
        }

        SkillInfo si = SkillData.getSkillInfoById(RADIANT_JAVELIN_II_SPLIT);
        ForceAtomEnum fae = ForceAtomEnum.GLORY_WING_JAVELIN_SMALL;
        var mai = attackInfo.mobAttackInfo.get(0);
        var mob = mai.mob;
        if (mob == null || mob.getHp() <= mai.totalDamage) {
            return;
        }

        List<ForceAtomInfo> faiList = new ArrayList<>();
        List<Integer> targetList = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            ForceAtomInfo fai = new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), 55, 6,
                    Util.getRandom(359), 250, Util.getCurrentTime(), 0, 0,
                    mob.getPosition());
            faiList.add(fai);
            targetList.add(mob.getObjectId());
        }
        ForceAtom fa = new ForceAtom(false, chr.getId(), chr.getId(), fae,
                true, targetList, RADIANT_JAVELIN_II_SPLIT, faiList, si.getFirstRect(), 0, 0,
                new Position(), 0, new Position(), 0);
        chr.createForceAtom(fa);
    }

    public void createRadiantJavelinSplitGloryWingsForceAtoms(AttackInfo attackInfo) {
        if (!chr.hasSkill(RADIANT_JAVELIN_II) || !chr.hasSkill(CRYSTAL_BATTERY_III) || attackInfo.mobAttackInfo.isEmpty()) {
            return;
        }

        SkillInfo si = SkillData.getSkillInfoById(RADIANT_JAVELIN_II_SPLIT);
        ForceAtomEnum fae = ForceAtomEnum.GLORY_WING_JAVELIN_SMALL;
        var mai = attackInfo.mobAttackInfo.get(0);
        var mob = mai.mob;
        if (mob == null || mob.getHp() <= mai.totalDamage) {
            return;
        }

        List<ForceAtomInfo> faiList = new ArrayList<>();
        List<Integer> targetList = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            ForceAtomInfo fai = new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), 47, 6,
                    Util.getRandom(359), 250, Util.getCurrentTime(), 0, 0,
                    chr.getPosition());
            faiList.add(fai);
            targetList.add(mob.getObjectId());
        }
        ForceAtom fa = new ForceAtom(false, chr.getId(), chr.getId(), fae,
                true, targetList, RADIANT_JAVELIN_II_SPLIT, faiList, si.getFirstRect(), 0, 0,
                mob.getPosition(), 0, mob.getPosition(), 0);
        chr.createForceAtom(fa);
    }

    /**
     * A hit of the crystal the client reports (In SUMMONED_ATTACK, the crystal's skill then the skill it used).
     * Reaction - Domination is the client's own at every level: it fires it when a Radiant Orb reaches the crystal and
     * reports only this hit (GMS: no cast from the server, unlike Destruction II). GMS answers a Domination hit with the
     * cooldown, an Umbral Brand stack on each monster hit, then the stage 3 reset.
     */
    void onCrystalAttack(AttackInfo attackInfo) {
        var crystal = getCrystal();
        int attackingSkillId = attackInfo.summonSpecialSkillId;
        switch (attackingSkillId) {
            case REACTION_DOMINATION_II:
            case HEXA_REACTION_DOMINATION:
            case REACTION_DOMINATION:
                chr.addSkillCoolTime(attackingSkillId, chr.getSkillStatValue(cooltime, attackingSkillId) * 1000);
                applyUmbralBrandFromAttack(attackInfo);
                break;
            case REACTION_DESTRUCTION:
                chr.addSkillCoolTime(attackingSkillId, chr.getSkillStatValue(cooltime, attackingSkillId) * 1000);
                break;
            case HEXA_REACTION_DESTRUCTION:
                applyUmbralBrandFromAttack(attackInfo);
                break;
            case VORTEX_OF_LIGHT:
                // [Illium] Custom Skill Change
                if (SkillChangeConstants.CUSTOM_GAUGE_SYSTEM) {
                    reduceCrystalCharge(getCrystalChargeBySkill(CRYSTAL_SKILL_ID_VORTEX_OF_LIGHT));
                    changeCrystalCharge(getCrystalCharge());
                } else {
                    crystalSkillMap.put(CRYSTAL_SKILL_ID_VORTEX_OF_LIGHT, false);
                    broadcastCrystalState(crystal, 2);
                }
                break;
            case REFLECTION_SPECTRAL_BLAST:
                chr.setSkillCooldown(attackingSkillId, chr.getSkillLevel(CRYSTAL_IGNITION)); // hardcode-ok
                break;
        }
        // Reaction - Destruction II's reset went out with its cast (onSummonReaction); GMS sends none after the hit
        if (!isAdvancedDestruction(attackingSkillId)) {
            broadcastCrystalStage(crystal, 3); // resets crystal attacks
        }
    }

    private void applyUmbralBrandFromAttack(AttackInfo attackInfo) {
        if (getUmbralBrandSkillID() == 0) {
            return;
        }

        Field field = chr.getField();
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = field.getLifeByObjectID(Mob.class, mai.mobId);
            if (mob == null) {
                continue;
            }

            applyUmbralBrand(mob);
        }
    }

    /**
     * One more Umbral Brand stack on the mob, up to the brand skill's x. GMS: n and y = the stacks, x = the DEF cut
     * (the stack tier's value per stack), z = the brand skill, r 152000010, then the status effect of the brand skill.
     */
    void applyUmbralBrand(Mob mob) {
        int brandId = getUmbralBrandSkillID();
        SkillInfo si = SkillData.getSkillInfoById(brandId);
        int slv = chr.getSkillLevel(brandId);
        if (brandId == 0 || si == null || slv <= 0) {
            return;
        }
        MobTemporaryStat mts = mob.getTemporaryStat();
        int stack = 1;
        if (mts.hasCurrentMobStat(MobStat.UmbralBrand)) {
            stack = Math.min(mts.getCurrentOptionsByMobStat(MobStat.UmbralBrand).nOption + 1,
                    Math.max(1, si.getValue(x, slv)));
        }
        Option o = new Option();
        o.nOption = stack;
        o.rOption = UMBRAL_BRAND_STAT_REASON;
        o.tOption = si.getValue(time, slv);
        o.xOption = umbralBrandDefCut(si, slv, stack);
        o.yOption = stack;
        o.zOption = brandId;
        mts.addStatOptionsAndBroadcast(chr, MobStat.UmbralBrand, o);
        chr.getField().broadcastPacket(MobPool.statusEffectBySkill(mob, brandId, chr.getId()));
    }

    // tooltip: 1 stack DEF -w%, 2-3 stacks -z%, 4-5 stacks -y%, per stack (GMS x = 4, 8, 12 at Umbral Brand III lv 10)
    private static int umbralBrandDefCut(SkillInfo si, int slv, int stack) {
        SkillStat tier = stack >= 4 ? y : stack >= 2 ? z : w;
        int perStack = si.getValue(tier, slv);
        if (perStack == 0) {
            perStack = si.getValue(w, slv);
        }
        return perStack * stack;
    }


    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        Skill skill = chr.getSkill(skillId);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Summon summon;
        Field field = chr.getField();
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        switch (skillId) {
            case REPOSITION_CRYSTAL:
                castRepositionCrystal(chr, tsm, skillId, slv, field, inPacket);
                break;
            case REPOSITION_CRYSTAL_2:
                castRepositionCrystal2(chr, tsm, skillId, slv, field, inPacket);
                break;
            case RADIANT_JAVELIN: {
                castRadiantJavelin(chr, tsm, skillId, slv, si);
                break;
            }
            case RADIANT_JAVELIN_ENHANCED: {
                castRadiantJavelinEnhanced(chr, tsm, skillId, slv, si);
                break;
            }
            case HEXA_WINGED_JAVELIN:
            case HEXA_WINGED_ENCHANTED_JAVELIN: {
                castHexaWingedJavelin(chr, tsm, skillId, slv);
                break;
            }
            case HEXA_RADIANT_JAVELIN:
            case HEXA_RADIANT_ENCHANTED_JAVELIN: {
                castHexaRadiantJavelin(chr, tsm, skillId, slv);
                break;
            }
            case RADIANT_JAVELIN_II: {
                castRadiantJavelinIi(chr, tsm, skillId, slv, si);
                break;
            }
            case CRYSTALLINE_WINGS_FLY: {
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = 1;
                tsm.putCharacterStatValue(NewFlying, o1);
                break;
            }
            case GAUNTLET_FRENZY: {
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieBooster, o1);
                break;
            }
            case DIVINE_WRATH: {
                o1.rOption = skillId;
                o1.nOption = si.getValue(indieDamR, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
            }
            case FLASH_CRYSTAL_BATTERY: {
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(LefFastCharge, o1);
                changeCrystalCharge(getMaxCrystalCharge()); // "immediately fully charges Crystal"
                break;
            }
            case WINGS_OF_GLORY: {
                Summon crystal;
                if (tsm.hasStat(WingsOfGlory)) {
                    return;
                }
                int dispersedSpirits = getCrystallineSpiritsCount();
                removeCrystallineSpirits();
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                // [Illium] Custom Skill Change
                o1.xOption = chr.hasSkill(VORTEX_WINGS) ? (SkillChangeConstants.PRE_PORT_CUSTOMS ? SkillChangeConstants.VORTEX_WINGS_USAGES : 1) : 0; // Vortex Wings uses (v265: one)
                o1.cOption = chr.hasSkill(RESONANT_WINGS) ? 1 : 0; // Resonant Wings
                tsm.putCharacterStatValue(WingsOfGlory, o1);
                tsm.putCharacterStatValue(NewFlying, o1);
                o2.nOption = si.getValue(indiePMdR, slv) + (dispersedSpirits * chr.getSkillStatValue(u, CRYSTALLINE_SPIRIT));
                o2.rOption = skillId;
                o2.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePMdR, o2);
                o3.nOption = si.getValue(indieBDR, slv);
                o3.rOption = skillId;
                o3.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieBDR, o3);
                o4.nOption = si.getValue(indieStance, slv);
                o4.rOption = skillId;
                o4.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieStance, o4);

                if (chr.hasSkill(RESONANT_WINGS)) {
                    int executions = o1.tOption / 2;
                    EventManager.stopTimer(resonantWingsTimer);
                    resonantWingsTimer = EventManager.addFixedRateEvent(this::createResonantWingsForceAtoms, 2000, 2000, executions);
                }
                // [Illium] Custom Skill Change
                if (SkillChangeConstants.CUSTOM_GAUGE_SYSTEM) {
                    reduceCrystalCharge(getCrystalChargeBySkill(CRYSTAL_SKILL_ID_WINGS_OF_GLORY));
                    changeCrystalCharge(getCrystalCharge());
                } else {
                    crystalSkillMap.put(CRYSTAL_SKILL_ID_WINGS_OF_GLORY, false);
                }
                crystal = getCrystal();
                if (crystal != null) {
                    broadcastCrystalState(crystal, 2);
                    broadcastCrystalStage(crystal, 3); // resets crystal attacks
                    field.removeSummon(crystal);
                }
                break;
            }
            case EX:
            case HEXA_EX: {
                summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setMoveAbility(MoveAbility.Walk);
                summon.setAssistType(AssistType.AttackCounter);
                field.spawnSummonAndRemoveOld(summon);
                break;
            }
            case MACHINA:
            case HEXA_MACHINA: {
                summon = Summon.getSummonBy(chr, skillId, slv);
                placeMachina(summon);
                summon.setMoveAbility(MoveAbility.Fly);
                summon.setAssistType(AssistType.Attack);
                field.spawnSummonAndRemoveOld(summon);
                break;
            }
            case MYTOCRYSTAL_EXPANSE: {
                castMytocrystalExpanse(chr, tsm, skillId, slv, field);
                break;
            }
            case CRYSTAL_SKILL_DEUS:
            case HEXA_CRYSTAL_SKILL_DEUS:
                castCrystalSkillDeus(chr, tsm, skillId, slv, field);
                break;
            case DEPLOY_CRYSTAL: {
                deployCrystal();
                break;
            }
            case CONVERSION_OVERDRIVE: {
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(ConversionOverdrive, o1);
                break;
            }
            case TEMPLAR_KNIGHT: {
                summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setMoveAbility(MoveAbility.Stop);
                summon.setAssistType(AssistType.CreateShootObj);
                field.spawnSummonAndRemoveOld(summon);
                break;
            }
            case CRYSTALLINE_BULWARK: {
                int curLucentBrandStack = getCurLucentBrand();
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = (int) (si.getValue(time, slv) + curLucentBrandStack * si.getValueD(t, slv));
                tsm.putCharacterStatValue(IndieNotDamaged, o1, true);
                break;
            }
            case LONGINUS_ZONE:
            case HEXA_LONGINUS_ZONE:
                castLonginusZone(chr, tsm, skillId, slv, si, field, inPacket);
                break;
            case CRYSTALLINE_SPIRIT:
                spawnCrystallineSpirit(slv);
                break;
            case CRYSTAL_GATE: { // UserSkillType 7
                castCrystalGate(chr, tsm, skillId, slv, si, skillUseInfo);
                break;
            }
        }
        tsm.sendSetStatPacket();
    }

    private void castRepositionCrystal(Char chr, TemporaryStatManager tsm, int skillId, int slv, Field field, InPacket inPacket) {
        Summon crystal = getCrystal();
        if (crystal != null) {
            inPacket.decodeInt(); // unknown
            boolean isLeft = inPacket.decodeByte() != 0;
            Position position = inPacket.decodePosition();
            field.broadcastPacket(Summoned.repositionSummon(crystal, REPOSITION_CRYSTAL, position)); // move crystal
            crystal.setPosition(position);
        }
    }

    private void castRepositionCrystal2(Char chr, TemporaryStatManager tsm, int skillId, int slv, Field field, InPacket inPacket) {
        Summon crystal;
        crystal = getCrystal();
        if (crystal != null) {
            inPacket.decodeInt(); // unknown
            boolean isLeft = inPacket.decodeByte() != 0;
            Position position = inPacket.decodePosition();
            field.broadcastPacket(Summoned.summonedSetNewPosition(crystal, position)); // teleport crystal
            crystal.setPosition(position);
        }
    }

    private void castCrystalSkillDeus(Char chr, TemporaryStatManager tsm, int skillId, int slv, Field field) {
        Summon summon;
        Summon crystal;
        tsm.removeStatsBySkill(EX);
        tsm.removeStatsBySkill(MACHINA);
        tsm.removeStatsBySkill(HEXA_EX);
        tsm.removeStatsBySkill(HEXA_MACHINA);

        summon = Summon.getSummonBy(chr, skillId, slv);
        summon.setMoveAbility(MoveAbility.Walk);
        field.spawnSummonAndRemoveOld(summon);
        // GMS sets Deus (n 1, the summon's time) in the same packet as the summon's buff icon, and resets both together
        Option deus = new Option(1, skillId, summon.getSummonTerm());
        deus.setInMillis(true);
        tsm.putCharacterStatValue(Deus, deus, true); // the summon time already has the duration bonus

        int deusSub = skillId == HEXA_CRYSTAL_SKILL_DEUS ? HEXA_DEUS_SUB : DEUS_SUB;
        for (int i = 0; i < 5; i++) {
            summon = Summon.getSummonByNoCTS(chr, deusSub, slv);
            summon.setMoveAbility(MoveAbility.Fly);
            summon.setAssistType(AssistType.AttackCounter);
            field.spawnSummon(summon);
        }

        // [Illium] Custom Skill Change
        if (SkillChangeConstants.CUSTOM_GAUGE_SYSTEM) {
            reduceCrystalCharge(getCrystalChargeBySkill(CRYSTAL_SKILL_ID_DEUS));
            changeCrystalCharge(getCrystalCharge());
        } else {
            crystalSkillMap.put(CRYSTAL_SKILL_ID_DEUS, false);
        }
        crystal = getCrystal();
        broadcastCrystalState(crystal, 2);
        broadcastCrystalStage(crystal, 3); // resets crystal attacks
    }

    private void castLonginusZone(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, Field field, InPacket inPacket) {
        Option o1 = new Option();
        inPacket.decodeShort();
        short y = inPacket.decodeShort();
        inPacket.decodeByte();
        short x = inPacket.decodeShort();
        inPacket.decodeByte();
        boolean left = inPacket.decodeByte() != 0;
        Position position = chr.getPosition().deepCopy();
        position.setX(left ? position.getX() - LONGINUS_ZONE_DISTANCE : position.getX() + LONGINUS_ZONE_DISTANCE);

        AffectedArea aa = AffectedArea.getPassiveAA(chr, skillId, slv);
        aa.setPosition(position);
        aa.setRect(aa.getPosition().getRectAround(si.getFirstRect()));
        aa.setDuration(si.getValue(time, slv));
        field.spawnAffectedAreaAndRemoveOld(aa);
        o1.nOption = 1;
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        o1.setInMillis(true);
        tsm.putCharacterStatValue(IndieNotDamaged, o1, true);

        // [Illium] Custom Skill Change
        swReactOnLonginusZone(aa.getRect());
    }

    /** A Radiant Javelin's atom: it leaves from in front of Illium after the throw */
    private static ForceAtomInfo javelinAtomInfo(Char chr, ForceAtomEnum fae) {
        return new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), JAVELIN_IMPACT, JAVELIN_IMPACT,
                0, JAVELIN_START_DELAY, Util.getCurrentTime(), 0, 0,
                new Position(JAVELIN_OFFSET_X, JAVELIN_OFFSET_Y));
    }

    /** The Glory Wing javelin's atom */
    private static ForceAtomInfo gloryWingAtomInfo(Char chr, ForceAtomEnum fae) {
        return new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), GLORY_WING_FIRST_IMPACT,
                GLORY_WING_SECOND_IMPACT, GLORY_WING_ANGLE, GLORY_WING_START_DELAY, Util.getCurrentTime(), 0, 0,
                new Position());
    }

    private void castRadiantJavelin(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        ForceAtomEnum fae = ForceAtomEnum.RADIANT_JAVELIN;
        ForceAtomInfo fai = javelinAtomInfo(chr, fae);
        ForceAtom fa = new ForceAtom(false, chr.getId(), chr.getId(), fae,
                false, 0, skillId, fai, si.getFirstRect(), si.getValue(z, slv), si.getValue(range, slv),
                new Position(), 0, new Position(), 0);
        fa.setRect2(si.getRects().get(1));
        chr.createForceAtom(fa);
    }

    private void castRadiantJavelinEnhanced(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        ForceAtomEnum fae;
        ForceAtomInfo fai;
        ForceAtom fa;
        si = SkillData.getSkillInfoById(RADIANT_JAVELIN_ENHANCED);

        fae = ForceAtomEnum.GLORY_WING_JAVELIN;
        fai = gloryWingAtomInfo(chr, fae);
        fa = new ForceAtom(false, chr.getId(), chr.getId(), fae,
                false, 0, skillId, fai, si.getLastRect(), 0, 0,
                new Position(GLORY_WING_FORCED_X, 0), 0, new Position(), 0);
        chr.createForceAtom(fa);
    }

    private void castHexaWingedJavelin(Char chr, TemporaryStatManager tsm, int skillId, int slv) {
        ForceAtomEnum fae;
        ForceAtomInfo fai;
        ForceAtom fa;
        SkillInfo wsi = SkillData.getSkillInfoById(skillId);
        fae = ForceAtomEnum.GLORY_WING_JAVELIN;
        fai = gloryWingAtomInfo(chr, fae);
        fa = new ForceAtom(false, chr.getId(), chr.getId(), fae,
                false, 0, skillId, fai, wsi.getLastRect(), 0, 0,
                new Position(GLORY_WING_FORCED_X, 0), 0, new Position(), 0);
        chr.createForceAtom(fa);
    }

    private void castHexaRadiantJavelin(Char chr, TemporaryStatManager tsm, int skillId, int slv) {
        ForceAtomEnum fae;
        ForceAtomInfo fai;
        ForceAtom fa;
        SkillInfo jsi = SkillData.getSkillInfoById(skillId);
        fae = ForceAtomEnum.RADIANT_JAVELIN_2;
        fai = javelinAtomInfo(chr, fae);
        fa = new ForceAtom(false, chr.getId(), chr.getId(), fae,
                false, 0, skillId, fai, jsi.getFirstRect(), jsi.getValue(z, slv), jsi.getValue(range, slv),
                new Position(), 0, new Position(), 0);
        if (jsi.getRects().size() > 1) {
            fa.setRect2(jsi.getRects().get(1));
        }
        chr.createForceAtom(fa);
    }

    private void castRadiantJavelinIi(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        ForceAtomEnum fae;
        ForceAtomInfo fai;
        ForceAtom fa;
        fae = ForceAtomEnum.RADIANT_JAVELIN_2;
        fai = javelinAtomInfo(chr, fae);
        fa = new ForceAtom(false, chr.getId(), chr.getId(), fae,
                false, 0, skillId, fai, si.getFirstRect(), si.getValue(z, slv), si.getValue(range, slv),
                new Position(), 0, new Position(), 0);
        fa.setRect2(si.getRects().get(1));
        chr.createForceAtom(fa);
    }

    private void castMytocrystalExpanse(Char chr, TemporaryStatManager tsm, int skillId, int slv, Field field) {
        Summon summon;
        SkillInfo msi = SkillData.getSkillInfoById(skillId);
        int mlv = Math.max(1, slv);
        // used while Wings of Glory is up: Wings of Glory lasts s sec longer
        if (tsm.hasStat(WingsOfGlory) && msi.getValue(s, mlv) > 0) {
            Option wings = tsm.getOption(WingsOfGlory);
            Option ext = new Option();
            ext.nOption = wings.nOption;
            ext.rOption = wings.rOption;
            ext.xOption = wings.xOption;
            ext.cOption = wings.cOption;
            ext.tOption = (int) tsm.getRemainingTime(WingsOfGlory, wings.rOption) + msi.getValue(s, mlv) * 1000;
            ext.setInMillis(true);
            tsm.putCharacterStatValue(WingsOfGlory, ext);
        }
        // the infinite mytocrystals (summon 152141501) for time sec
        Summon myto = Summon.getSummonBy(chr, MYTOCRYSTAL_EXPANSE_SUMMON, mlv);
        myto.setMoveAbility(MoveAbility.Stop);
        field.spawnSummonAndRemoveOld(myto);
    }

    private void castCrystalGate(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, SkillUseInfo skillUseInfo) {
        Option o1 = new Option();
        if (tsm.hasStat(CrystalGate)) {
            createCrystalGate(skillUseInfo.targetPosition);
            var o = tsm.getOption(CrystalGate);
            o.xOption--;
            tsm.updateBuff(CrystalGate, o);
        } else {
            o1.nOption = 1;
            o1.rOption = skillId;
            o1.tOption = si.getValue(time, slv);
            o1.xOption = si.getValue(prop, slv) - 1; // -1 cuz we are immediately creating a gate  |  gatesRemaining
            tsm.putCharacterStatValue(CrystalGate, o1);

            createCrystalGate(skillUseInfo.targetPosition);

            chr.setSkillCooldown(skillId, slv); // hardcode-ok
        }
    }

    // [Illium] Custom Skill Change
    public void swReactOnLonginusZone(Rect rect) {
        for (var crystal : getAllCrystals()) {
            if (SkillChangeConstants.REACT_ON_LONGINUS_ZONE && crystal != null) {
                var isInZone = rect.hasPositionInside(crystal.getPosition());
                if (isInZone) {
                    if (crystal.getSkillID() == DEPLOY_CRYSTAL) {
                        handleCrystalSkillRequest(LONGINUS_ZONE);
                    } else {
                        useCrystallineSpiritSkill(crystal, getDestructionSkill(), false);
                    }
                }
            }
        }
    }

    public void swReactOnTemplarKnight(ShootObjectSkillInfo sosi) {
        var maxDelay = 600;
        var minDelay = 10;
        if (SkillChangeConstants.REACT_ON_TEMPLAR_KNIGHT) {
            var shootObj = sosi.getShootObjects().get(0);
            var flip = shootObj.isFlip();
            var templarKnight = chr.getField().getSummonByChrAndSkillId(chr, TEMPLAR_KNIGHT);
            if (templarKnight != null) {
                var templarPos = templarKnight.getPosition();
                Rect rect = templarPos.getRectAround(new Rect(-1200, -200, 20, 20));
                if (flip) {
                    rect = rect.horizontalFlipAround(templarPos.getX());
                }
                for (var crystal : getAllCrystals()) {
                    if (crystal != null) {
                        if (rect.hasPositionInside(crystal.getPosition())) {

                            // Math to make effect delays based on how far crystal is from templar knight
                            var xDiff = Math.abs(templarPos.getX() - crystal.getPosition().getX());
                            var xDiffMax = 1200;
                            var ratio = ((double) xDiff / xDiffMax);
                            var delay = Math.max(minDelay, Math.min((int) ((double) maxDelay * ratio), maxDelay)); // ms

                            if (crystal.getSkillID() == DEPLOY_CRYSTAL) {
                                EventManager.addEvent(() -> handleCrystalSkillRequest(TEMPLAR_KNIGHT), delay, TimeUnit.MILLISECONDS);
                            } else {
                                EventManager.addEvent(() -> useCrystallineSpiritSkill(crystal, getDestructionSkill(), false), delay, TimeUnit.MILLISECONDS);
                            }
                        }
                    }
                }
            }
        }
    }

    private void doCrystalGateAttack() {
        var skillId = CRYSTAL_GATE_PORTAL_ATTACK;
        if (chr.hasSkillOnCooldown(skillId)) {
            return;
        }

        chr.write(UserLocal.userBonusAttackRequest(skillId));
        chr.addSkillCoolTime(skillId, chr.getSkillStatValue(t, CRYSTAL_GATE) * 1000);
    }

    public void giveCrystalGateBuff(Position pos) {
        var rect = new Rect(-350, -350, 350, 350);
        var skillId = CRYSTAL_GATE_PORTAL;
        if (chr.hasSkillOnCooldown(skillId) ||
                chr.getField().getImmovableObjs()
                        .stream()
                        .filter(vp -> vp.getOwner().equals(chr)
                                && vp.getSkillId() == skillId
                                && vp.getRectAround(rect).hasPositionInside(pos))
                        .findFirst()
                        .orElse(null)
                        == null) {
            return;
        }
        var si = SkillData.getSkillInfoById(CRYSTAL_GATE);
        var slv = chr.getSkillLevel(CRYSTAL_GATE);

        var cooltime = 3000;
        var mattBuff = si.getValue(s, slv);
        var mattBuffTime = si.getValue(u2, slv);

        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndieMAD, new Option(mattBuff, skillId, mattBuffTime));
        tsm.sendSetStatPacket();
        chr.addSkillCoolTime(skillId, cooltime);
    }

    private void createCrystalGate(Position pos) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!chr.hasSkill(CRYSTAL_GATE) || !tsm.hasStat(CrystalGate)) {
            return;
        }
        var o = tsm.getOption(CrystalGate);
        var gatesRemaining = o.xOption;

        if (gatesRemaining <= 0) {
            return;
        }

        var immovableObj = ImmovableObj.getByInfo(chr, CRYSTAL_GATE_PORTAL, pos, o.tOption);
        chr.getField().spawnImmovableObj(immovableObj);
    }

    @Override
    public void onWarp(Field oldField, Field newField) {
        // chr.getField().getImmovableObjs().stream().filter(vp -> vp.getOwner().equals(chr) && vp.getSkillId() == CRYSTAL_GATE_PORTAL).forEach(vp -> vp.getField().removeImmovableObj(vp));
        super.onWarp(oldField, newField);
    }

    private int getCrystallineSpiritsCount() {
        Field field = chr.getField();
        return (int) field.getSummons().stream().filter(s -> s.getSkillID() == CRYSTALLINE_SPIRIT && s.getChr() == chr).count();
    }

    private void removeFirstCrystallineSpirit() {
        Field field = chr.getField();
        Summon firstCrystallineSpirit = field.getSummons().stream()
                .filter(s -> s.getSkillID() == CRYSTALLINE_SPIRIT && s.getChr() == chr)
                .min(Comparator.comparingInt(Life::getObjectId))
                .orElse(null);
        removeCrystallineSpirit(firstCrystallineSpirit);
    }

    private void deployCrystal() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o1 = new Option();
        Summon crystal = Summon.getSummonByNoCTS(chr, DEPLOY_CRYSTAL, 1);
        crystal.setMoveAbility(MoveAbility.Crystal);
        crystal.setAssistType(AssistType.AttackCounter);
        crystal.setCurFoothold((short) 0);
        crystal.setSummonTerm(0);
        o1.nOption = 1;
        o1.rOption = DEPLOY_CRYSTAL;
        o1.summon = crystal;
        tsm.putCharacterStatValue(IndieSummon, o1, true);
        chr.getField().spawnSummonAndRemoveOld(crystal);
        resetCrystalBattery();
    }

    public void handleShootObj(Char chr, ShootObjectSkillInfo sosi) {
        var skillId = sosi.getSkillId();
        var slv = sosi.getSlv();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        switch (skillId) {
            case RADIANT_ORB:
            case RADIANT_ORB_II:
                gainLucentBrand();

                SkillInfo si = SkillData.getSkillInfoById(skillId);
                slv = chr.getSkillLevel(skillId);
                Option o = new Option();
                Option o1 = new Option();
                o.nOption = si.getValue(y, slv);
                o.rOption = skillId;
                o.tOption = si.getValue(time, slv);
                o.setInMillis(true);
                tsm.putCharacterStatValue(RadiantOrb, o);

                o1.nOption = 1;//Job.MANA_OVERLOAD;
                o1.rOption = skillId;// == RADIANT_ORB_II ? RADIANT_JAVELIN_II : RADIANT_JAVELIN;
                o1.tOption = si.getValue(time, slv);
                o1.setInMillis(true);
                tsm.putCharacterStatValue(IndieFloating, o1);
                tsm.sendSetStatPacket();
                break;

            case TEMPLAR_KNIGHT_SHOOT_OBJECT:
            case TEMPLAR_KNIGHT_SHOOT_OBJECT_2:

                // [Illium] Custom Skill Change
                swReactOnTemplarKnight(sosi);
                break;
        }
        super.handleShootObj(chr, sosi);
    }

    public List<Summon> getAllCrystals() {
        return chr.getField().getSummons().stream().filter(s -> s.getChr() == chr && (s.getSkillID() == CRYSTALLINE_SPIRIT || s.getSkillID() == DEPLOY_CRYSTAL)).collect(Collectors.toList());
    }

    private void deductLucentBrand() {
        giveLucentBrand(getCurLucentBrand() - 1);
    }

    private void gainLucentBrand() {
        giveLucentBrand(getCurLucentBrand() + 1);
    }

    private void giveLucentBrand(int stack) {
        Skill skill = getLucentBrandSkill();
        if (skill == null) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        var curLucentBrand = tsm.getOption(LucentBrand).nOption;
        if (stack <= 0) {
            tsm.removeStatsBySkill(skill.getSkillId());
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = skill.getCurrentLevel();
        Option o1 = new Option();
        Option o2 = new Option();
        o1.nOption = Math.min(stack, getMaxLucentBrand());
        o1.rOption = skill.getSkillId();
        o1.tOption = si.getValue(time, slv);
        o1.xOption = curLucentBrand > stack ? 1 : 0; // 1 = decrease | 0 = increase
        o1.cOption = 0;
        tsm.putCharacterStatValue(LucentBrand, o1);
        o2.rOption = skill.getSkillId();
        o2.nOption = si.getValue(w, slv) * o1.nOption;
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndiePAD, o2);
        tsm.putCharacterStatValue(IndieMAD, o2);
        tsm.sendSetStatPacket();
    }

    private int getMaxLucentBrand() {
        int maxStack = 0;
        for (int lucentSkillId : lucentSkills) {
            if (chr.hasSkill(lucentSkillId)) {
                maxStack = chr.getSkillStatValue(x, lucentSkillId);
            }
        }
        return maxStack;
    }

    private int getCurLucentBrand() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        return tsm.hasStat(LucentBrand) ? tsm.getOption(LucentBrand).nOption : 0;
    }

    private Skill getLucentBrandSkill() {
        Skill skill = null;
        for (int lucentSkillId : lucentSkills) {
            if (chr.hasSkill(lucentSkillId)) {
                skill = chr.getSkill(lucentSkillId);
            }
        }
        return skill;
    }

    private int getUmbralBrandSkillID() {
        int skillID = 0;
        for (int umbralSkillId : umbralSkills) {
            if (chr.hasSkill(umbralSkillId)) {
                skillID = umbralSkillId;
            }
        }
        return skillID;
    }

    public void handleRemoveCTS(CharacterTemporaryStat cts, Option o) {
        if (cts == CrystalChargeBuffIcon) {
            if (getCrystal() != null) {
                changeCrystalCharge(0);
                resetCrystalBattery();
            }
        } else if (cts == WingsOfGlory) {
            deployCrystal();
        } else if (cts == CrystalGate) {
            chr.getField().getImmovableObjs().stream().filter(vp -> vp.getOwner().equals(chr) && vp.getSkillId() == CRYSTAL_GATE_PORTAL).forEach(vp -> vp.getField().removeImmovableObj(vp));
        } else if (cts == IndieSummon && (o.rOption == CRYSTAL_SKILL_DEUS || o.rOption == HEXA_CRYSTAL_SKILL_DEUS)) {
            chr.getTemporaryStatManager().removeStat(Deus);
            // Ex and Machina come back after Deus (their HEXA versions once learned)
            int ex = chr.getSkillLevel(HEXA_EX) > 0 ? HEXA_EX : EX;
            int machina = chr.getSkillLevel(HEXA_MACHINA) > 0 ? HEXA_MACHINA : MACHINA;
            handleSkill(chr, chr.getTemporaryStatManager(), ex, chr.getSkillLevel(ex), null, null);
            handleSkill(chr, chr.getTemporaryStatManager(), machina, chr.getSkillLevel(machina), null, null);
        }

        super.handleRemoveCTS(cts, o);
    }

    @Override
    public void handleHit(Client c, InPacket inPacket, HitInfo hitInfo) {
        if (chr.hasSkill(AEGIS_OF_LIGHT) && getCurLucentBrand() > 0) {
            SkillInfo si = SkillData.getSkillInfoById(AEGIS_OF_LIGHT);
            int slv = chr.getSkillLevel(AEGIS_OF_LIGHT);
            int dmgReduceR = si.getValue(x, slv);
            if (hitInfo.clientHpDamage < 0) { // the client cuts its reported hit itself while Lucent Brand is up
                hitInfo.hpDamage = (int) (hitInfo.hpDamage - (hitInfo.hpDamage * (dmgReduceR / 100F)));
            }
            deductLucentBrand();
            var effect = Effect.skillSpecial(AEGIS_OF_LIGHT);
            chr.write(UserPacket.effect(effect));
            chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), effect), chr);
        }
        super.handleHit(c, inPacket, hitInfo);
    }

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        var weaponItem = chr.getEquippedInventory().getFirstItemByBodyPart(BodyPart.Weapon);
        if (weaponItem instanceof Equip weapon) {
            weapon.setiMad(weapon.getiPad());
        }
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setPosMap(GARBAGE_DUMP_DEPTHS_FIELD);
        cs.setHp(250);
        var secondary = ItemData.getItemDeepCopy(BASIC_LUCENT_WINGS);
        secondary.setQuantity(100);
        secondary.setBagIndex(BodyPart.Shield.getVal());
        chr.getAvatarData().getAvatarLook().getHairEquips().add(secondary.getItemId());
        chr.getEquippedInventory().addItem(secondary);
    }

    @Override
    public void stopTimers() {
        if (resonantWingsTimer != null) {
            resonantWingsTimer.cancel(true);
        }
        super.stopTimers();
    }

    @Override
    public void handleLevelUp() {
        super.handleLevelUp();
        offerAcademyReturn(ACADEMY_RETURN_DELAY_MS);
    }
}
