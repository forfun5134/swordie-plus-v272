package net.swordie.ms.client.jobs.anima;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.JobPathModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.debuff.DebuffUtil;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SecondAtomInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.shootobject.ShootObjectSkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.SkillBuffs;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.user.AttackHandler;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.loaders.FinalAttackData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Ren (Anima warrior, sword 1215xxx). Job ids 16002, 16100-16112.
 * Mechanics from the v265.3 reference tree's Ren: Riotous Heart charges, Serpent's Blessing, Raining Blossoms,
 * Thousand Blossom Flurry, Soul Immeasurable, Blade of the Unbound Heart and Heartbound Verse.
 */
public class Ren extends Job {

    // Beginner
    public static final int SPIRIT_AFFINITY = 160020000;
    public static final int GROUNDED_BODY = 160020001;
    public static final int EXCLUSIVE_SPELL = 160021005;
    public static final int RETURN_TO_SERPENT_HEARTWATERS = 160021074;
    public static final int SHAPESHIFT = 160021075;

    // 1st - 4th job
    public static final int PLUM_BLOSSOM_SWORD_SLICE = 161001000;
    public static final int PLUM_BLOSSOM_SWORD_STRIKE = 161101000;
    public static final int PLUM_BLOSSOM_SWORD_SLASH = 161111000;
    public static final int LILTING_PETAL = 161001003;
    public static final int BLOSSOMING_BLADE = 161101005; // booster
    public static final int RAINING_BLOSSOMS = 161110001;
    public static final int SPIRIT_STRIKE_I_SKILL = 161100003;
    public static final int SPIRIT_STRIKE_II_SKILL = 161110003;
    public static final int SPIRIT_STRIKE_III_SKILL = 161120001;
    public static final int SPIRIT_STRIKE_I = 161101004;
    public static final int SPIRIT_STRIKE_II = 161111004;
    public static final int SPIRIT_STRIKE_III = 161121002;
    public static final int HEXA_SPIRIT_STRIKE = 161141001;
    /** The Spirit Strike a Ren learned, best first, and the hidden skill its strike is made as. */
    private static final int[][] SPIRIT_STRIKES = {
            {HEXA_SPIRIT_STRIKE, HEXA_SPIRIT_STRIKE},
            {SPIRIT_STRIKE_III_SKILL, SPIRIT_STRIKE_III},
            {SPIRIT_STRIKE_II_SKILL, SPIRIT_STRIKE_II},
            {SPIRIT_STRIKE_I_SKILL, SPIRIT_STRIKE_I},
    };
    public static final int RAINING_BLOSSOMS_ATOM = 161111002;
    public static final int SERPENT_BLESSING = 161110005;
    // Contributed by Arixal (from GitLab).
    public static final int BURROWING_EARTH = 161110007; // the one a Ren learns; it has no cooltime of its own
    public static final int BURROWING_EARTH_EFF = 161111008; // hidden, nobody learns it; holds the 20s cooltime
    public static final int WISH_UNENDING = 161111006; // the client sends its chain steps, never this id
    public static final int SERPENT_FANG = 161120006; // final attack
    public static final int RAVENOUS_SPIRIT = 161120003;
    public static final int RAVENOUS_SPIRIT_EFF = 161121004; // hidden, what a Wish Unending press attacks as
    public static final int PLUM_BLOSSOM_SWORD_STORM = 161121000;
    public static final int RIOTOUS_HEART = 161121005;
    public static final int UNBOWED_BLADE = 161121007;
    public static final int UNBOWED_BLADE_BUFF = 161121008; // the invisible skill the buff is filed under
    public static final int ANIMA_WARRIOR = 161121009;
    public static final int ANIMA_HERO_WILL = 161121010;
    public static final int HEARTS_UNITED = 161121014;
    public static final int UNITY = 161121015;
    public static final int SUBLIMATION = 161121041;
    public static final int PLUM_BRANCH_SNARE = 161121042;
    public static final int YEARS_UNCOUNTED = 161121043;

    // V skills
    public static final int THOUSAND_BLOSSOM_FLURRY = 400011147;
    public static final int THOUSAND_BLOSSOM_FLURRY_EX = 400011148;
    public static final int THOUSAND_BLOSSOM_FLURRY_ATOM = 400011149;
    public static final int SOUL_IMMEASURABLE = 400011150;
    public static final int SOUL_IMMEASURABLE_ATT = 400011151;
    public static final int SOUL_IMMEASURABLE_SPE = 400011152;
    public static final int DANCING_ANNIHILATION = 400011153;
    public static final int BLADE_OF_THE_UNBOUND_HEART = 400011154;
    public static final int BLADE_OF_THE_UNBOUND_HEART_ATT = 400011155;
    public static final int BLADE_OF_THE_UNBOUND_HEART_CORE = 400011157; // the V core's skill (Etc.wz VCore 10010057)

    // HEXA
    public static final int HEXA_RAINING_BLOSSOMS = 161140007;
    public static final int HEXA_RAINING_BLOSSOMS_ATOM = 161141008;
    public static final int HEXA_SERPENT_FANG = 161140010;
    public static final int HEXA_BURROWING_EARTH = 161141002;
    public static final int HEXA_RAVENOUS_SPIRIT = 161141003;
    public static final int HEXA_YEARS_UNCOUNTED = 161141004;
    public static final int HEXA_RIOTOUS_HEART = 161141009;
    public static final int HEXA_HEARTS_UNITED = 161141013;
    public static final int HEXA_WISH_UNENDING = 161140005;
    public static final int HEXA_WISH_UNENDING_BLAST = 161141006;
    public static final int HEXA_BURROWING_EARTH_2 = 161141011;
    public static final int BURROWING_EARTH_2 = 161111011;
    public static final int HEARTBOUND_VERSE_FALLING_FLOWER = 161141502;
    public static final int HEARTBOUND_VERSE_CLIMBING_SERPENT = 161141503;
    public static final int HEARTBOUND_VERSE = 161141506;
    public static final int HEARTBOUND_VERSE_SOARING_DRAGON = 161141504;
    public static final int HEXA_PLUM_BLOSSOM_SWORD_STORM = 161141000; // HEXA Plum Blossom Sword: Storm
    public static final int DIVIDED_HEAVENS = 161141500;
    public static final int DIVIDED_HEAVENS_2 = 161141501;
    /** Skill.wz 400011150 skillList: the direct attacks that make a divine and a blossom strike each time they land. */
    private static final Set<Integer> DIRECT_STRIKE_SKILLS = Set.of(PLUM_BLOSSOM_SWORD_SLICE, PLUM_BLOSSOM_SWORD_STRIKE,
            PLUM_BLOSSOM_SWORD_SLASH, BURROWING_EARTH_EFF, BURROWING_EARTH_2, UNBOWED_BLADE, RAVENOUS_SPIRIT_EFF,
            PLUM_BRANCH_SNARE, YEARS_UNCOUNTED, HEXA_BURROWING_EARTH, HEXA_BURROWING_EARTH_2, HEXA_RAVENOUS_SPIRIT,
            HEXA_YEARS_UNCOUNTED, DIVIDED_HEAVENS, DIVIDED_HEAVENS_2, BLADE_OF_THE_UNBOUND_HEART,
            BLADE_OF_THE_UNBOUND_HEART_ATT);
    /** Skill.wz 400011150 skillList2: the attacks that make one strike every u hits. */
    private static final Set<Integer> HELD_STRIKE_SKILLS = Set.of(PLUM_BLOSSOM_SWORD_STORM, DANCING_ANNIHILATION,
            HEXA_PLUM_BLOSSOM_SWORD_STORM, RIOTOUS_HEART, HEARTS_UNITED, HEXA_RIOTOUS_HEART, HEXA_HEARTS_UNITED);
    /** Skill.wz 161121015 selectSkill and the HEXA changeSkill of each: the forms Unity picks between. */
    private static final Set<Integer> UNITY_FORMS = Set.of(RIOTOUS_HEART, HEARTS_UNITED, HEXA_RIOTOUS_HEART,
            HEXA_HEARTS_UNITED);
    /** Spirit Strike follows only the founding Plum Blossom Sword techniques and Dancing Annihilation. */
    private static final Set<Integer> SPIRIT_STRIKE_TRIGGERS = Set.of(PLUM_BLOSSOM_SWORD_SLICE, PLUM_BLOSSOM_SWORD_STRIKE,
            PLUM_BLOSSOM_SWORD_SLASH, PLUM_BLOSSOM_SWORD_STORM, HEXA_PLUM_BLOSSOM_SWORD_STORM, DANCING_ANNIHILATION);
    /** Skill.wz Raining Blossoms skillList: the attacks whose hits can shower petals. */
    private static final int RAINING_BLOSSOMS_TRIGGER_LIST = 1;
    public static final int START_FIELD = 993267320;
    private static final int STORY_FIRST_QUEST = 36821;
    private static final int STORY_SECOND_JOB_PREPARATION_QUEST = 36832;
    private static final int STORY_SECOND_JOB_QUEST = 36833;
    private static final int STORY_LAST_QUEST = 36839;
    private static final int FIRST_JOB_STR = 35;
    private static final int FIRST_JOB_OTHER_STAT = 4;
    private static final int SECOND_JOB_LEVEL = 30;
    private static final int THIRD_JOB_LEVEL = 60;
    private static final int FOURTH_JOB_LEVEL = 100;
    private static final int THIRD_JOB_QUEST = 36840;
    private static final int FOURTH_JOB_QUEST = 36844;
    public static final int PLUM_BLOSSOM_INITIATE_QUEST = 36850;
    public static final int PLUM_BLOSSOM_INITIATE_MEDAL = 1143454;

    private static final int[] addedSkills = new int[]{
            RETURN_TO_SERPENT_HEARTWATERS,
            SPIRIT_AFFINITY,
            SHAPESHIFT,
            EXCLUSIVE_SPELL,
            GROUNDED_BODY,
    };

    /** Thousand Blossom Flurry: the hit count at which a petal barrage goes off, and its petals (the skill's dummyStr2-7) */
    private static final int[][] FLURRY_BURSTS = {{30, 20}, {70, 40}, {125, 65}};
    /** Shapeshift's looks, stepped through in QuestEx 7786 "fl": ears, headpiece without ears, neither */
    private static final int SHAPESHIFT_LOOKS = 3;
    private static final int SHAPESHIFT_NO_EARS_NO_HEADPIECE = 2;
    private static final int SOUL_AWAKENING_RELEASED = 1;
    private static final int SOUL_AWAKENING_CHARGING = 2;

    static final int KEY_DOWN_MOVING_X = 1;
    private static final int EXTRA_ATTACK_UNK = 1;
    private static final int HALF_TURN = 180;

    private int flurryBullets;
    private int heldStrikeHits;
    private boolean sublimationUse;
    private ScheduledFuture riotousRecharge;

    public Ren(Char chr) {
        super(chr);
        if (chr.getId() != 0 && isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(addedSkills, false);
        }
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isRen(id);
    }

    // region Attack ---------------------------------------------------------------------------------------------------

    @Override
    public boolean sendsFinalAttackRequest() {
        return true;
    }

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int skillId = attackInfo.skillId;
        hitProcs(attackInfo);
        if (skillId == UNBOWED_BLADE) {
            int slv = chr.getSkillLevel(skillId);
            tsm.putCharacterStatValue(IndieNotDamaged, new Option(1, UNBOWED_BLADE_BUFF,
                    SkillData.getSkillInfoById(skillId).getValue(time, slv)), true);
            tsm.sendSetStatPacket();
        }
        super.handleAttack(c, attackInfo);
    }

    /**
     * What an attack sets off, in the order GMS sends it: the chain step, the debuffs on the monsters, Spirit Strike and
     * the Wish Unending blast, the final attack request, Raining Blossoms, Serpent's Blessing's cooldown, the blossom and
     * divine strikes, the Wish Unending count's reset, then the stats.
     */
    void hitProcs(AttackInfo attackInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int skillId = attackInfo.skillId;
        int slv = chr.getSkillLevel(skillId);
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        boolean hasHitMobs = !attackInfo.mobAttackInfo.isEmpty();

        startRiotousRecharge();
        confirmChainStep(skillId);
        if (sublimationUse && SkillConstants.getCorrectCooltimeSkillID(skillId) == BURROWING_EARTH_EFF) {
            sublimationUse = false;
            spendSublimationUse();
        }
        debuffHitMobs(attackInfo, si, slv);
        if (hasHitMobs && SPIRIT_STRIKE_TRIGGERS.contains(skillId)) {
            spiritStrike(attackInfo);
        }
        boolean wishBlast = hasHitMobs && isFinalImugiTechnique(skillId) && wishUnending();
        if (!FinalAttackData.after(skillId).isEmpty()) {
            AttackHandler.sendFinalAttackRequest(chr, attackInfo);
        }
        if (hasHitMobs) {
            rainingBlossoms(skillId);
        }
        boolean blessed = hasHitMobs && !isProcSkill(skillId) && serpentBlessing();
        boolean strikeSkill = hasHitMobs && (DIRECT_STRIKE_SKILLS.contains(skillId) || HELD_STRIKE_SKILLS.contains(skillId));
        boolean strike = strikeSkill && countStrike(skillId);
        if (strike) {
            flurryFlowering();
            divineStrike();
        }
        boolean blossom = strikeSkill && blossomStrike(attackInfo);
        if (wishBlast) {
            tsm.removeStatsBySkill(HEXA_WISH_UNENDING);
        }
        if (blessed) {
            serpentBlessingStats();
        }
        if (blossom) {
            growBlossom(strike);
        }
        if (strikeSkill && HELD_STRIKE_SKILLS.contains(skillId)) {
            heldHitsLeft();
        }
        if (skillId == SOUL_IMMEASURABLE_ATT && hasHitMobs) {
            divineStrikeLanded();
        }
        tsm.sendSetStatPacket();
    }

    private void debuffHitMobs(AttackInfo attackInfo, SkillInfo si, int slv) {
        boolean hasHitMobs = !attackInfo.mobAttackInfo.isEmpty();
        switch (attackInfo.skillId) {
            case PLUM_BRANCH_SNARE:
                if (si != null && hasHitMobs) {
                    Option stun = new Option();
                    stun.nOption = 1;
                    stun.rOption = attackInfo.skillId;
                    stun.tOption = si.getValue(time, slv);
                    DebuffUtil.applyDebuffOnMobs(chr, MobStat.Stun, stun, attackInfo.getMobIds());
                }
                break;
            case YEARS_UNCOUNTED:
            case HEXA_YEARS_UNCOUNTED:
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                    if (mob != null && mob.getHp() > 0) {
                        mob.getTemporaryStat().createAndAddBurnedInfo(chr, attackInfo.skillId, slv);
                    }
                }
                break;
        }
    }

    /**
     * Contributed by Arixal (from GitLab).
     *
     * Wish Unending: after each step the client refuses the next one until the server confirms this one. Blade of the
     * Unbound Heart is the last step and has nothing after it to hold, so it isn't confirmed. Years Uncounted is cast
     * before it attacks and GMS confirms it once, on the cast.
     */
    void confirmChainStep(int skillId) {
        switch (skillId) {
            case BURROWING_EARTH_EFF:
            case RAVENOUS_SPIRIT_EFF:
            case HEXA_BURROWING_EARTH:
            case HEXA_RAVENOUS_SPIRIT:
                chr.write(WvsContext.skillChainResult(skillId, true));
                break;
        }
    }

    void confirmCastChainStep(int skillId) {
        if (skillId == YEARS_UNCOUNTED || skillId == HEXA_YEARS_UNCOUNTED) {
            chr.write(WvsContext.skillChainResult(skillId, true));
        }
    }

    /** Sublimation: while it lasts, Wish Unending can be used w times during its cooldown, and those uses set none. */
    @Override
    public BypassCooldownCheckType canBypassCooldownCheck(int skillId, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        BypassCooldownCheckType type = super.canBypassCooldownCheck(skillId, attackInfo, sui, source);
        if (skillId != BURROWING_EARTH_EFF || !source.isAttackRequest()) {
            return type;
        }
        Option sublimation = chr.getTemporaryStatManager().getOptByCTSAndSkill(Sublimation, SUBLIMATION);
        sublimationUse = type == BypassCooldownCheckType.Check && sublimation != null && sublimation.nOption > 0
                && chr.hasSkillOnCooldown(BURROWING_EARTH_EFF);
        return sublimationUse ? BypassCooldownCheckType.BypassCheckAndCooldown : type;
    }

    /** GMS sends the uses left with the attack's stats and takes the buff off with the last one. */
    void spendSublimationUse() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option sublimation = tsm.getOptByCTSAndSkill(Sublimation, SUBLIMATION);
        if (sublimation == null) {
            return;
        }
        if (sublimation.nOption <= 1) {
            tsm.removeStatsBySkill(SUBLIMATION);
            return;
        }
        Option left = sublimation.deepCopy();
        left.nOption--;
        left.tOption = (int) Math.max(1, sublimation.getRemainingTime());
        left.setInMillis(true);
        left.restart();
        tsm.putCharacterStatValue(Sublimation, left, true);
    }

    public static boolean isSpiritStrike(int skillId) {
        return skillId == SPIRIT_STRIKE_I || skillId == SPIRIT_STRIKE_II || skillId == SPIRIT_STRIKE_III
                || skillId == HEXA_SPIRIT_STRIKE;
    }

    /** Attacks made by Ren's own procs, which don't trigger the procs again. */
    private static boolean isProcSkill(int skillId) {
        return skillId == RAINING_BLOSSOMS_ATOM || skillId == HEXA_RAINING_BLOSSOMS_ATOM || isSpiritStrike(skillId)
                || skillId == THOUSAND_BLOSSOM_FLURRY_EX || skillId == THOUSAND_BLOSSOM_FLURRY_ATOM
                || skillId == SOUL_IMMEASURABLE_ATT || skillId == SOUL_IMMEASURABLE_SPE;
    }

    /**
     * The petal barrage comes only when the tree flowers, the Wish Unending blasts only from the techniques' count and
     * Blade of the Unbound Heart's strike only with its cast.
     */
    @Override
    public boolean registersExtraSkills(int skillId) {
        return skillId == THOUSAND_BLOSSOM_FLURRY_EX || skillId == HEXA_WISH_UNENDING_BLAST
                || skillId == BLADE_OF_THE_UNBOUND_HEART;
    }

    @Override
    public int getFinalAttackSkill() {
        if (chr.hasSkill(HEXA_SERPENT_FANG)) {
            return HEXA_SERPENT_FANG;
        }
        if (chr.hasSkill(SERPENT_FANG)) {
            return SERPENT_FANG;
        }
        return super.getFinalAttackSkill();
    }

    /** First Imugi Spirit Sword: Serpent's Blessing: prop% on a hit, then its cooltime; true when it went off. */
    private boolean serpentBlessing() {
        if (!chr.hasSkill(SERPENT_BLESSING) || chr.hasSkillOnCooldown(SERPENT_BLESSING)) {
            return false;
        }
        SkillInfo si = SkillData.getSkillInfoById(SERPENT_BLESSING);
        int slv = chr.getSkillLevel(SERPENT_BLESSING);
        if (!Util.succeedProp(si.getValue(prop, slv))) {
            return false;
        }
        chr.setSkillCooldown(SERPENT_BLESSING, slv);
        return true;
    }

    /** Serpent's Blessing's status resistance, which goes out with the attack's other stats. */
    private void serpentBlessingStats() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        SkillInfo si = SkillData.getSkillInfoById(SERPENT_BLESSING);
        int slv = chr.getSkillLevel(SERPENT_BLESSING);
        int sec = si.getValue(time, slv) / 1000;
        tsm.putCharacterStatValue(IndieAsrR, new Option(si.getValue(x, slv), SERPENT_BLESSING, sec), true);
        tsm.putCharacterStatValue(IndieFloating, new Option(1, SERPENT_BLESSING, sec), true); // T: IndieCheckTimeByClient
    }

    static boolean isFinalImugiTechnique(int skillId) {
        return switch (skillId) {
            case BURROWING_EARTH_EFF, BURROWING_EARTH_2, RAVENOUS_SPIRIT_EFF, YEARS_UNCOUNTED, HEXA_BURROWING_EARTH,
                 HEXA_BURROWING_EARTH_2, HEXA_RAVENOUS_SPIRIT, HEXA_YEARS_UNCOUNTED, BLADE_OF_THE_UNBOUND_HEART,
                 BLADE_OF_THE_UNBOUND_HEART_ATT -> true;
            default -> false;
        };
    }

    /**
     * HEXA Wish Unending: each Final Imugi Spirit Sword technique that lands counts; at y the count resets and the client
     * gets the blasts of the blast skill's extraSkillInfo.
     */
    boolean wishUnending() {
        if (!chr.hasSkill(HEXA_WISH_UNENDING)) {
            return false;
        }
        SkillInfo blast = SkillData.getSkillInfoById(HEXA_WISH_UNENDING_BLAST);
        int needed = chr.getSkillStatValue(y, HEXA_WISH_UNENDING);
        if (blast == null || needed <= 0) {
            return false;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option held = tsm.getOptByCTSAndSkill(RenSpiritSwordExStack, HEXA_WISH_UNENDING);
        int landed = (held == null ? 0 : held.nOption) + 1;
        if (landed < needed) {
            tsm.putCharacterStatValue(RenSpiritSwordExStack, new Option(landed, HEXA_WISH_UNENDING, 0), true);
            return false;
        }
        List<ExtraSkillInfo> blasts = new ArrayList<>();
        for (var entry : blast.getExtraSkillInfo()) {
            for (int skillId : entry.keySet()) {
                blasts.add(ExtraSkillInfo.unplaced(skillId).withDataIndex(blasts.size()));
            }
        }
        chr.write(FieldPacket.registerExtraSkill(HEXA_WISH_UNENDING_BLAST, blasts));
        return true;
    }

    private ExtraSkillInfo centeredExtra(int skillId) {
        return new ExtraSkillInfo(skillId, chr.getPosition(), false, 0, EXTRA_ATTACK_UNK).withoutFacing();
    }

    private ExtraSkillInfo extraAttack(int skillId) {
        return new ExtraSkillInfo(skillId, chr.getPosition(), chr.isLeft(), 0, EXTRA_ATTACK_UNK);
    }

    /** Imugi Spirit Sword: Spirit Strike (the best one learned): prop% on a hit, the client makes its own strike at the hit enemy. */
    private void spiritStrike(AttackInfo attackInfo) {
        for (int[] strike : SPIRIT_STRIKES) {
            int learned = strike[0];
            if (!chr.hasSkill(learned)) {
                continue;
            }
            if (Util.succeedProp(chr.getSkillStatValue(prop, learned))) {
                ExtraSkillInfo info = extraAttack(strike[1]).withTargets(List.of(attackInfo.mobAttackInfo.get(0).mobId));
                chr.write(FieldPacket.registerExtraSkill(strike[1], info));
            }
            return;
        }
    }

    /**
     * Second Plum Blossom Sword: Raining Blossoms: prop% on a hit of a skill of its skillList, the client makes its own
     * cast, which the petals answer.
     */
    private void rainingBlossoms(int attackSkillId) {
        if (!chr.hasSkill(RAINING_BLOSSOMS)) {
            return;
        }
        boolean hexa = chr.hasSkill(HEXA_RAINING_BLOSSOMS);
        int originalSkillId = hexa ? HEXA_RAINING_BLOSSOMS : RAINING_BLOSSOMS;
        SkillInfo si = SkillData.getSkillInfoById(originalSkillId);
        if (si == null || !si.getSkillList(RAINING_BLOSSOMS_TRIGGER_LIST).contains(attackSkillId)
                || !Util.succeedProp(chr.getSkillStatValue(prop, originalSkillId))) {
            return;
        }
        int atomSkillId = hexa ? HEXA_RAINING_BLOSSOMS_ATOM : RAINING_BLOSSOMS_ATOM;
        chr.write(FieldPacket.registerExtraSkill(hexa ? HEXA_RAINING_BLOSSOMS : RAINING_BLOSSOMS, extraAttack(atomSkillId)));
    }

    /** The petals of a Raining Blossoms cast: bulletCount of them around Ren, each at a random enemy in range. */
    List<SecondAtom> blossomPetals(int skillId, SkillInfo si) {
        List<SecondAtomInfo> infos = si.getSecondAtomInfos();
        List<Rect> rects = si.getRects();
        if (infos.isEmpty() || rects.size() < 2) {
            return List.of();
        }
        SecondAtomInfo sai = infos.get(0);
        List<Integer> shapes = sai.getCustomList();
        List<Mob> mobs = chr.getField().getMobsInRect(chr.getRectAround(rects.get(0)));
        Rect scatter = rects.get(1);
        int bullets = si.getValue(bulletCount, 1);
        List<SecondAtom> atoms = new ArrayList<>();
        for (int i = 0; i < bullets; i++) {
            int angle = Util.getRandom(-HALF_TURN, HALF_TURN);
            Position pos = new Position(chr.getPosition().getX() + Util.getRandomInclUpperBound(scatter.getLeft(), scatter.getRight()),
                    chr.getPosition().getY() + Util.getRandomInclUpperBound(scatter.getTop(), scatter.getBottom()));
            int targetId = mobs.isEmpty() ? 0 : Util.getRandomFromCollection(mobs).getObjectId();
            atoms.add(new SecondAtom(chr.getNewSecondAtomKey(), Util.getRandomFromCollection(shapes), i, chr.getId(),
                    targetId, skillId, sai.getCreateDelay(), sai.getEnableDelay(), angle, sai.getExpire(), angle,
                    sai.getAttackableCount(), pos, shapes).withoutGroup());
        }
        return atoms;
    }

    /**
     * A direct attack makes a strike each time it lands; Storm, Dancing Annihilation and the Riotous Heart forms make one
     * every u (Thousand Blossom Flurry: dummyStr) hits. The count starts over with each Flurry or Soul Immeasurable cast.
     */
    boolean countStrike(int skillId) {
        if (DIRECT_STRIKE_SKILLS.contains(skillId)) {
            return true;
        }
        heldStrikeHits++;
        if (heldStrikeHits < heldHitsPerStrike()) {
            return false;
        }
        heldStrikeHits = 0;
        return true;
    }

    private int heldHitsPerStrike() {
        int hits = chr.getSkillStatValue(u, SOUL_IMMEASURABLE);
        return hits > 0 ? hits : Math.max(1, chr.getSkillStatValue(dummyStr, THOUSAND_BLOSSOM_FLURRY));
    }

    /** Thousand Blossom Flurry: asks the client for its attack after a hit; false without the Flurry buff. */
    private boolean blossomStrike(AttackInfo attackInfo) {
        if (!chr.getTemporaryStatManager().hasStat(RenPlumSwordEx)) {
            return false;
        }
        List<Integer> mobIds = new ArrayList<>();
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
            if (mob != null && mob.getHp() > 0) {
                mobIds.add(mob.getObjectId());
            }
        }
        chr.write(UserLocal.userBonusAttackRequestFrom(THOUSAND_BLOSSOM_FLURRY_EX, mobIds, attackInfo.skillId));
        return true;
    }

    /** Each strike grows a blossom on the tree; the hits a held attack still needs ride along. */
    private void growBlossom(boolean strike) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = tsm.getOption(RenPlumSwordEx);
        if (strike && chr.getField().getSummonByChrAndSkillId(chr, THOUSAND_BLOSSOM_FLURRY) != null) {
            o.nOption++;
        }
        o.rOption = THOUSAND_BLOSSOM_FLURRY_EX;
        o.yOption = heldStrikeHits;
        tsm.putCharacterStatValue(RenPlumSwordEx, o, true);
    }

    /** At 30/70/125 blossom strikes the tree flowers: the client casts the petal barrage from the tree. */
    private void flurryFlowering() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Summon tree = chr.getField().getSummonByChrAndSkillId(chr, THOUSAND_BLOSSOM_FLURRY);
        if (!tsm.hasStat(RenPlumSwordEx) || tree == null) {
            return;
        }
        Option o = tsm.getOption(RenPlumSwordEx);
        for (int[] burst : FLURRY_BURSTS) {
            if (o.nOption + 1 == burst[0]) {
                flurryBullets = burst[1];
                o.xOption++;
                chr.write(FieldPacket.registerExtraSkill(THOUSAND_BLOSSOM_FLURRY_EX,
                        new ExtraSkillInfo(THOUSAND_BLOSSOM_FLURRY_ATOM, tree.getPosition(), false, 0, EXTRA_ATTACK_UNK).withoutFacing()));
            }
        }
    }

    /** The petals of a Thousand Blossom Flurry barrage: above Ren, each at an enemy in range, at a random angle. */
    List<SecondAtom> flurryPetals(SkillInfo si, int bullets) {
        List<SecondAtomInfo> infos = si.getSecondAtomInfos();
        List<Rect> rects = si.getRects();
        if (infos.isEmpty() || rects.size() < 2) {
            return List.of();
        }
        SecondAtomInfo sai = infos.get(0);
        List<Mob> mobs = chr.getField().getMobsInRect(chr.getRectAround(rects.get(0)));
        Rect scatter = rects.get(1);
        List<SecondAtom> atoms = new ArrayList<>();
        for (int i = 0; i < bullets; i++) {
            Position pos = new Position(chr.getPosition().getX() + Util.getRandomInclUpperBound(scatter.getLeft(), scatter.getRight()),
                    chr.getPosition().getY() + Util.getRandomInclUpperBound(scatter.getTop(), scatter.getBottom()));
            int angle = Util.getRandomInclUpperBound(sai.getFirstAngleStart(), sai.getFirstAngleStart() + sai.getFirstAngleRange());
            int targetId = mobs.isEmpty() ? 0 : Util.getRandomFromCollection(mobs).getObjectId();
            atoms.add(new SecondAtom(chr.getNewSecondAtomKey(), sai.getDataIndex(), i, chr.getId(), targetId,
                    THOUSAND_BLOSSOM_FLURRY_ATOM, sai.getCreateDelay(), sai.getEnableDelay(), sai.getRotate(),
                    sai.getExpire(), angle, sai.getAttackableCount(), pos, sai.getCustomList()).withoutGroup());
        }
        return atoms;
    }

    /** Soul Immeasurable: a strike makes the client attack with a divine strike while divine strikes are left. */
    private void divineStrike() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm.hasStat(SpiritAwakeningStack) && tsm.getOption(SpiritAwakeningStack).nOption > 0) {
            chr.write(FieldPacket.registerExtraSkill(SOUL_IMMEASURABLE, centeredExtra(SOUL_IMMEASURABLE_ATT)));
        }
    }

    /** The hits a Storm-type attack still needs for the next strike ride on the divine strike count. */
    private void heldHitsLeft() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(SpiritAwakeningStack)) {
            return;
        }
        Option o = tsm.getOption(SpiritAwakeningStack);
        o.xOption = heldHitsPerStrike() - heldStrikeHits;
        tsm.putCharacterStatValue(SpiritAwakeningStack, o, true);
    }

    /** A divine strike that lands counts the u2 strikes down; the last one calls the divine serpent. */
    private void divineStrikeLanded() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(SpiritAwakeningStack)) {
            return;
        }
        Option o = tsm.getOption(SpiritAwakeningStack);
        if (o.nOption <= 0) {
            return;
        }
        o.nOption--;
        if (o.nOption == 0) {
            chr.write(FieldPacket.registerExtraSkill(SOUL_IMMEASURABLE, centeredExtra(SOUL_IMMEASURABLE_SPE)));
        }
        tsm.putCharacterStatValue(SpiritAwakeningStack, o, true);
    }

    // endregion

    // region Skills ---------------------------------------------------------------------------------------------------

    /** GMS puts the flower and its icon out before the cast's invincibility and Holding. */
    private void spawnFallingFlower(int skillId, int slv) {
        Summon summon = Summon.getSummonBy(chr, skillId, slv);
        summon.setMoveAbility(MoveAbility.Stop);
        summon.setAssistType(AssistType.ExplosionAttack);
        summon.setMoveAction((byte) 4);
        chr.getField().spawnSummonAndRemoveOld(summon);
        SkillBuffs.giveSummonBuffIcon(chr, skillId, slv);
    }

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        if (skillId == HEARTBOUND_VERSE_FALLING_FLOWER) {
            spawnFallingFlower(skillId, slv);
        }
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        confirmCastChainStep(skillId);
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null) {
            return;
        }
        Field field = chr.getField();
        Option o1 = new Option();
        Option o2 = new Option();
        Summon summon;
        switch (skillId) {
            case BLOSSOMING_BLADE:
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(Booster, o1);
                break;
            case SUBLIMATION:
                o1.nOption = si.getValue(w, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(Sublimation, o1);
                chr.resetSkillCoolTime(BURROWING_EARTH_EFF);
                chr.write(WvsContext.skillChainReset(WISH_UNENDING));
                break;
            case RIOTOUS_HEART:
            case HEXA_RIOTOUS_HEART:
                o1.nOption = tsm.hasStat(RenPlumSwordForm3Stack)
                        ? Math.max(0, tsm.getOption(RenPlumSwordForm3Stack).nOption - 1) : 0;
                o1.rOption = skillId;
                tsm.putCharacterStatValue(RenPlumSwordForm3Stack, o1);
                o2.nOption = si.getValue(x, slv);
                o2.rOption = skillId;
                tsm.putCharacterStatValue(RenPlumSwordForm3Shoot, o2);
                startRiotousRecharge();
                break;
            case ANIMA_HERO_WILL:
                tsm.removeAllDebuffs();
                break;
            case SHAPESHIFT:
                shapeshift();
                break;
            case THOUSAND_BLOSSOM_FLURRY:
                resetFlurryBuff(tsm);
                summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setMoveAbility(MoveAbility.Stop);
                summon.setAssistType(AssistType.None);
                field.spawnSummonAndRemoveOld(summon);
                AffectedArea aa = AffectedArea.getPassiveAA(chr, skillId, slv);
                aa.setDelay((short) 8);
                field.spawnAffectedArea(aa);
                o1.nOption = 0;
                o1.rOption = THOUSAND_BLOSSOM_FLURRY_EX;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(RenPlumSwordEx, o1);
                heldStrikeHits = 0;
                break;
            case SOUL_IMMEASURABLE:
                o1.nOption = SOUL_AWAKENING_CHARGING;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(SpiritAwakening, o1);
                o2.nOption = si.getValue(u2, slv);
                o2.rOption = skillId;
                o2.tOption = si.getValue(time, slv);
                o2.xOption = si.getValue(u, slv);
                tsm.putCharacterStatValue(SpiritAwakeningStack, o2);
                heldStrikeHits = 0;
                break;
            case BLADE_OF_THE_UNBOUND_HEART:
                unboundHeart(si);
                break;
            case HEARTBOUND_VERSE_CLIMBING_SERPENT:
                tsm.removeStat(IndieBuffIcon);
                chr.resetSkillCoolTime(BLADE_OF_THE_UNBOUND_HEART);
                break;
            case SOUL_IMMEASURABLE_SPE:
                if (tsm.hasStat(SpiritAwakening)) {
                    Option awakening = tsm.getOption(SpiritAwakening);
                    awakening.nOption = SOUL_AWAKENING_RELEASED;
                    tsm.putCharacterStatValue(SpiritAwakening, awakening, true);
                }
                break;
            case THOUSAND_BLOSSOM_FLURRY_ATOM:
                chr.spawnSecondAtoms(flurryPetals(si, flurryBullets));
                break;
            case RAINING_BLOSSOMS_ATOM:
            case HEXA_RAINING_BLOSSOMS_ATOM:
                chr.spawnSecondAtoms(blossomPetals(skillId, si));
                break;
        }
        tsm.sendSetStatPacket();
    }

    private static boolean isHeldMoveSkill(int skillId) {
        return skillId == PLUM_BLOSSOM_SWORD_STORM || skillId == HEXA_PLUM_BLOSSOM_SWORD_STORM
                || skillId == LILTING_PETAL || skillId == DANCING_ANNIHILATION;
    }

    /** The client holds the skill's movement while the key is down; the stat comes on the press and goes on release. */
    private void holdMoving(Char chr, int skillId) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option(1, skillId, 0);
        o.xOption = KEY_DOWN_MOVING_X;
        tsm.putCharacterStatValue(KeyDownMoving, o);
        tsm.sendSetStatPacket();
    }

    private static final int DANCE_ICON_SEC = 5; // hardcode-ok
    private static final int DANCE_SHIELD_SEC = 6; // hardcode-ok
    private static final int DANCE_DAMAGE_REDUCE_R = 50; // hardcode-ok

    /** Dancing Annihilation: the cast puts the skill on cooldown and gives the guard buffs while the key is held. */
    private void danceShield(Char chr, int skillId) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si != null) {
            chr.addSkillCoolTime(skillId, si.getValue(cooltime, Math.max(1, chr.getSkillLevel(skillId))) * 1000);
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndieBuffIcon, new Option(1, skillId, DANCE_ICON_SEC));
        tsm.putCharacterStatValue(IndieDamReduceR, new Option(DANCE_DAMAGE_REDUCE_R, skillId, DANCE_SHIELD_SEC));
        tsm.putCharacterStatValue(IndieAntiMagicShell, new Option(1, skillId, DANCE_SHIELD_SEC));
        tsm.sendSetStatPacket();
    }

    private void releaseMoving(Char chr, int skillId) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.removeStatsBySkill(skillId);
        tsm.sendResetStatPacket();
    }

    void shapeshift() {
        Quest q = chr.getQuestManager().getOrCreateQuestById(QuestConstants.HO_YOUNG_SHAPESHIFT_QUEST_ID);
        int look = (q.getIntProperty("fl") + 1) % SHAPESHIFT_LOOKS;
        q.setProperty("fl", look);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
        boolean sw = look != SHAPESHIFT_NO_EARS_NO_HEADPIECE;
        q.setProperty("sw", sw ? 1 : 0);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
        chr.getField().broadcastPacket(UserPacket.hoYoungShapeshiftResult(chr.getId(), sw));
    }

    /** The Riotous Heart form picked with the arrow keys after Unity, kept in quest-ex 1544 where the client reads it. */
    public void selectUnity(int skillId) {
        if (!UNITY_FORMS.contains(skillId) || !chr.hasSkill(UNITY)) {
            return;
        }
        Quest quest = chr.getQuestManager().putExKeys(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2,
                Map.of(String.valueOf(UNITY), skillId));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    @Override
    public void handleSkillPrepareStart(Char chr, int skillId, SkillUseInfo sui) {
        super.handleSkillPrepareStart(chr, skillId, sui);
        if (isHeldMoveSkill(skillId)) {
            holdMoving(chr, skillId);
        }
    }

    @Override
    public void handleKeyDownSkill(Char chr, int skillId, InPacket inPacket) {
        super.handleKeyDownSkill(chr, skillId, inPacket);
        if (skillId == DANCING_ANNIHILATION && !chr.hasSkillOnCooldown(skillId)) {
            danceShield(chr, skillId);
        }
        if (isHeldMoveSkill(skillId)) {
            holdMoving(chr, skillId);
        }
    }

    @Override
    public void handleCancelKeyDownSkill(Char chr, int skillId) {
        super.handleCancelKeyDownSkill(chr, skillId);
        if (isHeldMoveSkill(skillId)) {
            releaseMoving(chr, skillId);
        }
    }

    @Override
    public void handleSkillPrepareStop(Char chr, int skillId, SkillUseInfo sui) {
        super.handleSkillPrepareStop(chr, skillId, sui);
        if (isHeldMoveSkill(skillId)) {
            releaseMoving(chr, skillId);
        }
    }

    void resetFlurryBuff(TemporaryStatManager tsm) {
        if (tsm.hasStat(RenPlumSwordEx)) {
            tsm.removeStat(RenPlumSwordEx);
            return;
        }
        tsm.getRemovedStats().put(RenPlumSwordEx, new ArrayList<>());
        tsm.sendResetStatPacket();
    }

    /** Final Imugi Spirit Sword: Blade of the Unbound Heart: the client makes its own strike, the skill's sword atoms circle Ren. */
    private void unboundHeart(SkillInfo si) {
        chr.write(FieldPacket.registerExtraSkill(BLADE_OF_THE_UNBOUND_HEART, ExtraSkillInfo.unplaced(BLADE_OF_THE_UNBOUND_HEART_ATT)));
        chr.spawnSecondAtoms(unboundHeartSwords(si));
    }

    /** The swords at the angles of the skill's SecondAtom data, turned the other way round when Ren faces left. */
    List<SecondAtom> unboundHeartSwords(SkillInfo si) {
        List<SecondAtom> atoms = new ArrayList<>();
        int key = 0;
        for (SecondAtomInfo sai : si.getSecondAtomInfos()) {
            int rotate = chr.isLeft() ? -sai.getRotate() : sai.getRotate();
            atoms.add(new SecondAtom(chr.getNewSecondAtomKey(), sai.getDataIndex(), key++, chr.getId(), 0,
                    BLADE_OF_THE_UNBOUND_HEART, sai.getCreateDelay(), sai.getEnableDelay(), rotate,
                    sai.getExpire(), 0, sai.getAttackableCount(), chr.getPosition().add(sai.getPosition()),
                    sai.getCustomList()).withoutGroup());
        }
        return atoms;
    }

    /** Riotous Heart: each throw uses a sword charge; Hearts United brings the charges back. */
    @Override
    public void handleShootObj(Char chr, ShootObjectSkillInfo sosi) {
        int skillId = sosi.getSkillId();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (skillId == RIOTOUS_HEART || skillId == HEXA_RIOTOUS_HEART) {
            int left = tsm.hasStat(RenPlumSwordForm3Shoot) ? tsm.getOption(RenPlumSwordForm3Shoot).nOption - 1 : 0;
            if (left <= 0) {
                tsm.removeStat(RenPlumSwordForm3Shoot);
            } else {
                Option o = tsm.getOption(RenPlumSwordForm3Shoot);
                o.nOption = left;
                tsm.putCharacterStatValue(RenPlumSwordForm3Shoot, o, true);
                tsm.sendSetStatPacket();
            }
        } else if (skillId == HEARTS_UNITED || skillId == HEXA_HEARTS_UNITED) {
            if (tsm.hasStat(RenPlumSwordForm3Shoot)) {
                tsm.removeStat(RenPlumSwordForm3Shoot);
            }
            refillRiotousHeart();
        }
        super.handleShootObj(chr, sosi);
    }

    private int riotousHeartSkill() {
        return chr.hasSkill(HEXA_RIOTOUS_HEART) ? HEXA_RIOTOUS_HEART : chr.hasSkill(RIOTOUS_HEART) ? RIOTOUS_HEART : 0;
    }

    /** Riotous Heart starts empty at login and prepares one sphere every v ms, up to u of them. */
    private void startRiotousRecharge() {
        int skillId = riotousHeartSkill();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (skillId == 0 || riotousRecharge != null) {
            return;
        }
        if (!tsm.hasStat(RenPlumSwordForm3Stack)) {
            tsm.putCharacterStatValue(RenPlumSwordForm3Stack, new Option(0, skillId, 0));
            tsm.sendSetStatPacket();
        }
        int interval = chr.getSkillStatValue(v, skillId);
        if (interval > 0 && tsm.getOption(RenPlumSwordForm3Stack).nOption < chr.getSkillStatValue(u, skillId)) {
            riotousRecharge = EventManager.addEvent(this::rechargeRiotousHeart, interval);
        }
    }

    private void rechargeRiotousHeart() {
        riotousRecharge = null;
        int skillId = riotousHeartSkill();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (skillId == 0 || chr.getClient() == null || !tsm.hasStat(RenPlumSwordForm3Stack)) {
            return;
        }
        Option o = tsm.getOption(RenPlumSwordForm3Stack);
        if (o.nOption < chr.getSkillStatValue(u, skillId)) {
            o.nOption++;
            o.rOption = skillId;
            tsm.putCharacterStatValue(RenPlumSwordForm3Stack, o, true);
            tsm.sendSetStatPacket();
        }
        startRiotousRecharge();
    }

    @Override
    public void onWarp(Field oldField, Field newField) {
        super.onWarp(oldField, newField);
        if (newField != null && isHandlerOfJob(chr.getJob())) {
            startRiotousRecharge();
        }
    }

    @Override
    public void stopTimers() {
        if (riotousRecharge != null) {
            riotousRecharge.cancel(false);
            riotousRecharge = null;
        }
        super.stopTimers();
    }

    @Override
    public void fillStacksOnWaitingRoomEntry() {
        super.fillStacksOnWaitingRoomEntry();
        refillRiotousHeart();
    }

    private void refillRiotousHeart() {
        int skillId = riotousHeartSkill();
        if (skillId == 0) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        o.nOption = chr.getSkillStatValue(u, skillId);
        o.rOption = skillId;
        tsm.putCharacterStatValue(RenPlumSwordForm3Stack, o);
        tsm.sendSetStatPacket();
        chr.write(WvsContext.stackSkillRequestResult(skillId, 1));
    }

    // endregion

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        chr.getAvatarData().getCharacterStat().setPosMap(START_FIELD);
    }

    /** A character made outside the tutorial (the bots, the test command) starts at its 1st job. */
    public static void startAtFirstJob(Char chr) {
        new Ren(chr).setFirstJobCreationStats(chr, JobEnum.REN_1.getJobId(), FIRST_JOB_STR, FIRST_JOB_OTHER_STAT,
                FIRST_JOB_OTHER_STAT, FIRST_JOB_OTHER_STAT);
    }

    /** The story's 2nd job comes with quest 36833 once the character is at Lv 30. */
    private boolean storyHoldsSecondJob() {
        var qm = chr.getQuestManager();
        return chr.getLevel() < THIRD_JOB_LEVEL && qm.hasQuestCompleted(STORY_FIRST_QUEST)
                && !qm.hasQuestCompleted(STORY_SECOND_JOB_QUEST);
    }

    private boolean playingStory() {
        var qm = chr.getQuestManager();
        return qm.hasQuestCompleted(STORY_FIRST_QUEST) && !qm.hasQuestCompleted(STORY_LAST_QUEST);
    }

    @Override
    public void handleLevelUp() {
        super.handleLevelUp();
        boolean byQuest = !JobPathModule.isManaged(chr);
        if (storyHoldsSecondJob()) {
            advanceByLevel(JobEnum.REN_1.getJobId());
        } else if (byQuest) {
            advanceByLevel(JobEnum.REN_1.getJobId(), JobEnum.REN_2.getJobId());
        } else {
            advanceByLevel(JobEnum.REN_1.getJobId(), JobEnum.REN_2.getJobId(), JobEnum.REN_3.getJobId(),
                    JobEnum.REN_4.getJobId());
        }
        // the skipped tutorial (through the 2nd job) and the 3rd/4th job quests, as the reference tree completes them
        int level = chr.getLevel();
        // Lv. 10: the Plum Blossom Initiate medal, which its medal quest (36850) then completes on
        if (level >= 10 && !chr.getQuestManager().hasQuestCompleted(PLUM_BLOSSOM_INITIATE_QUEST)
                && !chr.hasItem(PLUM_BLOSSOM_INITIATE_MEDAL) && chr.canHold(PLUM_BLOSSOM_INITIATE_MEDAL, 1)) {
            chr.addItemToInventory(PLUM_BLOSSOM_INITIATE_MEDAL, 1);
        }
        if (level >= SECOND_JOB_LEVEL && (!playingStory() || level >= THIRD_JOB_LEVEL)) {
            completeQuestRangeIfNeeded(STORY_FIRST_QUEST, STORY_LAST_QUEST);
        }
        if (level >= THIRD_JOB_LEVEL && !byQuest) {
            completeQuestsIfNeeded(THIRD_JOB_QUEST);
        }
        if (level >= FOURTH_JOB_LEVEL && !byQuest) {
            completeQuestsIfNeeded(FOURTH_JOB_QUEST);
        }
    }
}
