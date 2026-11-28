package net.swordie.ms.client.jobs.shine;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.JobPathModule;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.SkillBuffs;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.util.Position;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Erel Light (18001, 18100-18112): its summons; the buffs come from the data (SkillBuffs).
 */
public class ErelLight extends Job {
    private static final Logger log = LogManager.getLogger(ErelLight.class);
    public static final int SHIELD_OF_CHULAINN = 181121012;
    public static final int LIGHTS_BLESSING = 181121016;
    private static final int START_MAP = 693007000; // hardcode-ok: map with no String.wz name
    private static final int CREATION_MP = 5;
    private static final int FIRST_JOB_LEVEL = 10;
    private static final int QUEST_GRACE_LEVELS = 10;
    public static final int KEIR = 1352880;
    public static final int RETURN_TO_HELIA = 180011000;
    /** The Keir and medal ids a full Equip tab held back at an advancement. */
    static final int OWED_QR = 89999965;

    public ErelLight(Char chr) {
        super(chr);
    }

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        super.handleAttack(c, attackInfo);
        if (ROAN_ATTACKS.contains(attackInfo.skillId)) {
            countGuardiansGaze(chr.getTemporaryStatManager(), attackInfo);
        }
        registerExtraSkills(attackInfo);
        if (attackInfo.skillId == SPEAR_OF_LUGH) {
            countLughStack();
        }
        if (attackInfo.skillId == DESTRUCTION_OF_ROAN) {
            // one hit per cast; the handler has just put the skill on cooldown for it (skill-cooldown-start.tsv)
            destructionShield();
        }
        if (completesRoanCombo(attackInfo.skillId) && chr.getSkillLevel(SHIELD_OF_CHULAINN) > 0) {
            lightsBlessing();
        }
    }

    /**
     * Shield of Chulainn's barrier comes when Fury of Roan and Sting of Roan have both been used after a Spear of Lugh
     * (Skill.wz): true for the attack that completes the combo, which starts it over.
     */
    boolean completesRoanCombo(int skillId) {
        if (skillId == SPEAR_OF_LUGH) {
            afterLugh = true;
        } else if (afterLugh && FURY_ATTACKS.contains(skillId)) {
            furyAfterLugh = true;
        } else if (afterLugh && STING_ATTACKS.contains(skillId)) {
            stingAfterLugh = true;
        }
        if (furyAfterLugh && stingAfterLugh) {
            afterLugh = furyAfterLugh = stingAfterLugh = false;
            return true;
        }
        return false;
    }

    /** Light's Blessing: a shield of x% of max HP for y s, buff duration not applied (Skill.wz 181121016). */
    private void lightsBlessing() {
        SkillInfo si = SkillData.getSkillInfoById(LIGHTS_BLESSING);
        if (si == null) {
            return;
        }
        int slv = Math.min(si.getMaxLevel(), chr.getSkillLevel(SHIELD_OF_CHULAINN));
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndieProtectiveShield, lightsBlessingShield(chr.getId(), chr.getMaxHP(),
                si.getValue(SkillStat.x, slv), si.getValue(SkillStat.y, slv)), true);
        tsm.sendSetStatPacket();
    }

    /** As GMS v272 sends the shield: its first value map holds 1 = 0 and 2 = the shielded character. */
    public static Option lightsBlessingShield(int charId, int maxHp, int hpR, int seconds) {
        Option o = inMillis(new Option((int) ((long) maxHp * hpR / 100), LIGHTS_BLESSING, seconds * 1000));
        o.indieValues.put(1, 0);
        o.indieValues.put(2, charId);
        return o;
    }

    /** Destruction of Roan: its hit gives the shield while the key is held. */
    private void destructionShield() {
        SkillInfo si = SkillData.getSkillInfoById(DESTRUCTION_OF_ROAN);
        int slv = Math.max(1, chr.getSkillLevel(DESTRUCTION_OF_ROAN));
        if (si == null) {
            return;
        }
        int holdMs = si.getValue(SkillStat.updatableTime, slv);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndieBuffIcon, inMillis(new Option(1, DESTRUCTION_OF_ROAN, holdMs)));
        tsm.putCharacterStatValue(IndieDamReduceR, inMillis(new Option(si.getValue(SkillStat.s5, slv), DESTRUCTION_OF_ROAN, holdMs + SHIELD_LINGER_MS)));
        tsm.putCharacterStatValue(IndieAntiMagicShell, inMillis(new Option(1, DESTRUCTION_OF_ROAN, holdMs + SHIELD_LINGER_MS)));
        tsm.sendSetStatPacket();
    }

    /** Guardian's Gaze: a Roan attack landing while it is up adds its hit count on one enemy (not on every enemy) to
     * the count; its end time stays. */
    static void countGuardiansGaze(TemporaryStatManager tsm, AttackInfo attackInfo) {
        int hits = attackInfo.mobAttackInfo.stream().mapToInt(m -> m.damages == null ? 0 : m.damages.length).max().orElse(0);
        if (hits == 0 || !tsm.hasStat(ShineWarriorEternalGuardian)) {
            return;
        }
        Option gaze = tsm.getOption(ShineWarriorEternalGuardian);
        if (gaze.getRemainingTime() <= 0) {
            return;
        }
        Option counted = gaze.withRemainingTime();
        counted.nOption = gaze.nOption + hits;
        tsm.putCharacterStatValue(ShineWarriorEternalGuardian, counted, true);
        tsm.sendSetStatPacket();
    }

    private static Option inMillis(Option o) {
        o.setInMillis(true);
        return o;
    }

    @Override
    public void handleSkillPrepareStop(Char chr, int skillId, SkillUseInfo sui) {
        super.handleSkillPrepareStop(chr, skillId, sui);
        if (skillId == DESTRUCTION_OF_ROAN) {
            chr.getTemporaryStatManager().sendResetStatPacket();
        }
    }

    private static List<Integer> extraSkillsOf(int skillId) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        List<Integer> extras = new ArrayList<>();
        if (si != null) {
            si.getExtraSkillInfo().forEach(entry -> extras.addAll(entry.keySet()));
        }
        return extras;
    }

    @Override
    public boolean registersExtraSkills(int skillId) {
        return !Collections.disjoint(extraSkillsOf(skillId), OWN_EXTRA_SKILLS);
    }

    /**
     * As GMS: the client fires these itself, so each is a separate packet and an unplaced one (no position, no facing).
     * Eternal Light's Radiant Sentinel also comes at the hit mob; the Fury/Sting attacks bring their Sentinel Captain
     * (Sentinel Rise's, so only with it learned) together with the Sentinel, at the caster.
     */
    private void registerExtraSkills(AttackInfo attackInfo) {
        int skillId = attackInfo.skillId;
        List<Integer> extras = extraSkillsOf(skillId);
        if (Collections.disjoint(extras, OWN_EXTRA_SKILLS)) {
            return;
        }
        if (extras.contains(STELLAR_STRIKE) && skillId == SPEAR_OF_LUGH && lughStacks() >= LUGH_MAX_STACKS) {
            chr.write(FieldPacket.registerExtraSkill(skillId, ExtraSkillInfo.unplaced(STELLAR_STRIKE)));
        }
        if (extras.contains(ETERNAL_LIGHT) && chr.hasSkill(ETERNAL_LIGHT)) {
            chr.write(FieldPacket.registerExtraSkill(skillId, ExtraSkillInfo.unplaced(ETERNAL_LIGHT)));
        }
        if (extras.contains(RADIANT_SENTINEL_ETERNAL_LIGHT)) {
            Position target = attackInfo.mobAttackInfo.isEmpty() ? chr.getPosition()
                    : new Position(attackInfo.mobAttackInfo.get(0).hitX, attackInfo.mobAttackInfo.get(0).hitY);
            chr.write(FieldPacket.registerExtraSkill(skillId, new ExtraSkillInfo(RADIANT_SENTINEL_ETERNAL_LIGHT,
                    target, chr.isLeft(), 0, 1)));
            chr.write(FieldPacket.registerExtraSkill(skillId, ExtraSkillInfo.unplaced(RADIANT_SENTINEL_ETERNAL_LIGHT)));
        }
        List<Integer> sentinels = extras.stream().filter(SENTINEL_SUMMONS::contains).toList();
        List<Integer> captains = extras.stream().filter(e -> !OWN_EXTRA_SKILLS.contains(e) && chr.hasSkill(SENTINEL_RISE)).toList();
        if (!sentinels.isEmpty()) {
            chr.write(FieldPacket.registerExtraSkill(chr.getPosition(), skillId,
                    Stream.concat(captains.stream(), sentinels.stream()).toList(), chr.isLeft()));
        }
        for (int sentinel : sentinels) {
            chr.write(FieldPacket.registerExtraSkill(skillId, ExtraSkillInfo.unplaced(sentinel)));
        }
    }

    public static final int SHINING_SENTINEL_FURY = 181101002; // Shining Sentinel (Fury of Roan)
    public static final int SHINING_SENTINEL_STING = 181121003; // Shining Sentinel (Sting of Roan)
    public static final int PATH_OF_FIONN = 181121009;
    public static final int PATH_OF_FIONN_FOLLOW_UP = 181121010;
    public static final int SPEAR_OF_LIGHT = 181121014;
    public static final int SPEAR_OF_LUGH = 181141000; // SHINE Spear of Lugh
    public static final int FURY_OF_ROAN = 181101000;
    public static final int STING_OF_ROAN = 181121001;
    public static final int ENHANCED_FURY_OF_ROAN_I = 181121004;
    public static final int SHINE_FURY_OF_ROAN_ONE = 181141002;
    public static final int SHINE_FURY_OF_ROAN_TWO = 181141003;
    public static final int SHINE_STING_OF_ROAN_ONE = 181141004;
    public static final int SHINE_STING_OF_ROAN_TWO = 181141005;
    public static final int STELLAR_STRIKE = 181141001;
    public static final int ETERNAL_LIGHT = 400011165;
    public static final int RADIANT_SENTINEL_ETERNAL_LIGHT = 400011166;
    public static final int SENTINEL_RISE = 400011167;
    public static final int ETERNAL_GUARDIAN = 400011168;
    public static final int GUARDIANS_GAZE = 400011169;
    public static final int DESTRUCTION_OF_ROAN = 400011176;
    public static final int FURY_OF_ROAN_TWO = 181101001;
    public static final int STING_OF_ROAN_TWO = 181121002;
    public static final int CAPTAIN_FURY_OF_ROAN = 400011171;
    public static final int CAPTAIN_STING_OF_ROAN = 400011172;
    public static final int CAPTAIN_DESTRUCTION_OF_ROAN = 400011173;
    public static final int CAPTAIN_SHINE_FURY_OF_ROAN = 400011174;
    public static final int CAPTAIN_SHINE_STING_OF_ROAN = 400011175;
    private static final Set<Integer> ROAN_ATTACKS = Set.of(FURY_OF_ROAN, FURY_OF_ROAN_TWO, STING_OF_ROAN,
            STING_OF_ROAN_TWO, SHINE_FURY_OF_ROAN_ONE, SHINE_FURY_OF_ROAN_TWO, SHINE_STING_OF_ROAN_ONE,
            SHINE_STING_OF_ROAN_TWO, DESTRUCTION_OF_ROAN, CAPTAIN_FURY_OF_ROAN, CAPTAIN_STING_OF_ROAN,
            CAPTAIN_DESTRUCTION_OF_ROAN, CAPTAIN_SHINE_FURY_OF_ROAN, CAPTAIN_SHINE_STING_OF_ROAN);
    private static final Set<Integer> FURY_ATTACKS = Set.of(FURY_OF_ROAN, FURY_OF_ROAN_TWO, SHINE_FURY_OF_ROAN_ONE,
            SHINE_FURY_OF_ROAN_TWO);
    private static final Set<Integer> STING_ATTACKS = Set.of(STING_OF_ROAN, STING_OF_ROAN_TWO, SHINE_STING_OF_ROAN_ONE,
            SHINE_STING_OF_ROAN_TWO);
    private static final int SHIELD_LINGER_MS = 1000;
    private boolean afterLugh;
    private boolean furyAfterLugh;
    private boolean stingAfterLugh;
    private static final int LUGH_MAX_STACKS = 8;
    private static final Set<Integer> SENTINEL_SUMMONS = Set.of(SHINING_SENTINEL_FURY, SHINING_SENTINEL_STING);
    private static final Set<Integer> OWN_EXTRA_SKILLS = Set.of(ETERNAL_LIGHT, STELLAR_STRIKE,
            RADIANT_SENTINEL_ETERNAL_LIGHT, SHINING_SENTINEL_FURY, SHINING_SENTINEL_STING);

    private int lughStacks() {
        Option cur = chr.getTemporaryStatManager().getOptByCTSAndSkill(ShineWarriorSixthSpearOfLugh, SPEAR_OF_LUGH);
        return cur == null ? 0 : cur.nOption;
    }

    /**
     * As GMS: every Spear of Lugh hit adds a stack (stat 1094, no end time); the hit after the 8th gives Stellar Strike
     * and starts over.
     */
    private void countLughStack() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int stacks = lughStacks();
        if (stacks >= LUGH_MAX_STACKS) {
            tsm.removeStat(ShineWarriorSixthSpearOfLugh);
        } else {
            tsm.putCharacterStatValue(ShineWarriorSixthSpearOfLugh, new Option(stacks + 1, SPEAR_OF_LUGH, 0));
            tsm.sendSetStatPacket();
        }
    }

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        switch (skillId) {
            // summons as GMS creates them: the sentinels walk the footholds and attack, the spear stands and attacks
            case SHINING_SENTINEL_FURY, SHINING_SENTINEL_STING -> spawn(skillId, slv,
                    MoveAbility.WalkAcrossFootHold, AssistType.Attack,
                    sentinelDistance(skillId, slv));
            case SPEAR_OF_LIGHT -> spawn(skillId, slv, MoveAbility.Stop);
            case RADIANT_SENTINEL_ETERNAL_LIGHT -> spawn(skillId, slv,
                    MoveAbility.WalkAcrossFootHold);
            case SENTINEL_RISE -> sentinelRise(skillId, slv);
            case SiaAstelle.SHINE_TREE_OF_STARS_B -> registerTreeOfStars(skillId, slv);
            case PATH_OF_FIONN -> {
                // GMS: x uses in all, the cast being the first; each follow-up takes one, the stat goes with the last
                SkillInfo si = SkillData.getSkillInfoById(PATH_OF_FIONN);
                int uses = si == null ? 0 : si.getValue(SkillStat.x, slv) - 1;
                if (uses > 0) {
                    tsm.putCharacterStatValue(ShineWarriorPathOfFionn, new Option(uses, PATH_OF_FIONN, 0));
                    tsm.sendSetStatPacket();
                }
            }
            case PATH_OF_FIONN_FOLLOW_UP -> {
                Option o = tsm.getOption(ShineWarriorPathOfFionn);
                if (o != null && o.nOption > 1) {
                    tsm.putCharacterStatValue(ShineWarriorPathOfFionn, new Option(o.nOption - 1, PATH_OF_FIONN_FOLLOW_UP, 0));
                    tsm.sendSetStatPacket();
                } else if (tsm.hasStat(ShineWarriorPathOfFionn)) {
                    tsm.removeStat(ShineWarriorPathOfFionn);
                }
            }
            case ETERNAL_GUARDIAN -> {
                // as GMS: the Guardian's Gaze stat first (n 1, the int after the Indie section is 1, buff duration
                // not applied), then the Fury and Sting of Roan cooldowns end, then the Captain comes
                SkillInfo si = SkillData.getSkillInfoById(GUARDIANS_GAZE);
                int time = si == null ? 0 : si.getValue(SkillStat.time, slv);
                if (time > 0) {
                    Option o = new Option(1, GUARDIANS_GAZE, time);
                    o.xOption = 1;
                    tsm.putCharacterStatValue(ShineWarriorEternalGuardian, o, true);
                    tsm.sendSetStatPacket();
                }
                chr.resetSkillCoolTime(FURY_OF_ROAN);
                chr.resetSkillCoolTime(STING_OF_ROAN);
                spawn(skillId, slv, MoveAbility.WalkAcrossFootHold,
                        AssistType.None); // GMS: assist 0
            }
            default -> {
            }
        }
    }

    /** As GMS: the buff goes out first, then the meteors the client fires. */
    private void registerTreeOfStars(int skillId, int slv) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null) {
            return;
        }
        SkillBuffs.giveTreeOfStars(chr, skillId, slv);
        int strikes = si.getValue(SkillStat.dummyStr3, slv);
        for (int extra : extraSkillsOf(skillId)) {
            ExtraSkillInfo info = ExtraSkillInfo.unplaced(extra);
            info.unk = strikes;
            chr.write(FieldPacket.registerExtraSkill(skillId, info));
        }
    }

    /** Where the Sentinels stand around the caster: s apart, one to each side in turn, the nearest pair first. */
    static List<Integer> sentinelOffsets(int count, int spacing) {
        List<Integer> offsets = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int step = i / 2 + 1;
            offsets.add(i % 2 == 0 ? -spacing * step : spacing * step);
        }
        return offsets;
    }

    /** As GMS: x Sentinels (data) spaced s apart on both sides of the caster, all out for the skill's time. */
    private void sentinelRise(int skillId, int slv) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null || chr.getField() == null) {
            return;
        }
        var field = chr.getField();
        new ArrayList<>(field.getSummons()).stream()
                .filter(s -> s.getChr() == chr && s.getSkillID() == skillId)
                .forEach(field::removeSummon);
        for (int dx : sentinelOffsets(si.getValue(SkillStat.x, slv), si.getValue(SkillStat.s, slv))) {
            var summon = Summon.getSummonByNoCTS(chr, skillId, slv);
            placeOnGround(summon, dx);
            summon.setMoveAbility(MoveAbility.WalkAcrossFootHold);
            summon.setFlyMob(false);
            field.spawnSummon(summon);
        }
    }

    /** A Shining Sentinel appears s (Skill.wz: Fury in front, Sting behind) from the caster, which way the caster faces. */
    private int sentinelDistance(int skillId, int slv) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        return si == null ? 0 : si.getValue(SkillStat.s, slv) * (chr.isLeft() ? -1 : 1);
    }

    /** Moves the summon dx sideways and down onto the ground there. */
    private void placeOnGround(Summon summon, int dx) {
        Position pos = summon.getPosition();
        pos.setX(pos.getX() + dx);
        var foothold = chr.getField().findFootHoldBelow(pos);
        if (foothold != null) {
            pos.setY(foothold.getYFromX(pos.getX()));
            summon.setCurFoothold((short) foothold.getId());
        }
    }

    private void spawn(int skillId, int slv, MoveAbility moveAbility) {
        spawn(skillId, slv, moveAbility, AssistType.Attack, 0);
    }

    private void spawn(int skillId, int slv, MoveAbility moveAbility,
                       AssistType assistType) {
        spawn(skillId, slv, moveAbility, assistType, 0);
    }

    private void spawn(int skillId, int slv, MoveAbility moveAbility,
                       AssistType assistType, int dx) {
        if (chr.getField() == null) {
            return;
        }
        var summon = Summon.getSummonBy(chr, skillId, slv);
        if (dx != 0) {
            placeOnGround(summon, dx);
        }
        summon.setMoveAbility(moveAbility);
        summon.setAssistType(assistType);
        summon.setFlyMob(false);
        chr.getField().spawnSummonAndRemoveOld(summon);
    }

    @Override
    public void handleHit(Client c, InPacket inPacket, HitInfo hitInfo) {
        super.handleHit(c, inPacket, hitInfo);
    }

    /** GMS starts Erel Light in Helia (Erel's Office), where the story choice comes first; MP 5 as GMS makes it. */
    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setPosMap(START_MAP);
        cs.setMp(CREATION_MP);
        cs.setMaxMp(CREATION_MP);
    }

    /**
     * GMS: the 1st job comes with the story's first scene (enter_693007000), the 2nd-4th with quests 61740-61742
     * (q6174Xs). A character that hasn't taken the quest 10 levels later, and bots, advance here.
     */
    @Override
    public void handleLevelUp() {
        super.handleLevelUp();
        if (JobPathModule.isManaged(chr)) {
            return;
        }
        int level = chr.getLevel();
        if (chr.getJob() == JobConstants.JobEnum.EREL_LIGHT.getJobId() && level >= FIRST_JOB_LEVEL) {
            chr.getScriptManager().jobAdvance((short) JobConstants.JobEnum.EREL_LIGHT_1.getJobId());
        }
        int grace = ServerHooks.isAutomated(chr) ? 0 : QUEST_GRACE_LEVELS;
        for (Advancement a : ADVANCEMENTS) {
            if (chr.getJob() == a.from().getJobId() && level >= a.level() + grace) {
                chr.getScriptManager().questJobAdvance(a.quest(), a.from().getJobId(), a.to().getJobId());
                giveAdvancementExtras(chr, a.to().getJobId());
            }
        }
    }

    /** A 2nd-4th job's quest, level, Keir and medal (the 3rd/4th Keir and medal come from the data, not GMS). */
    private record Advancement(JobConstants.JobEnum from, JobConstants.JobEnum to, int level, int quest, int keir,
                               int medal) {
    }

    private static final List<Advancement> ADVANCEMENTS = List.of(
            new Advancement(JobConstants.JobEnum.EREL_LIGHT_1, JobConstants.JobEnum.EREL_LIGHT_2, 30, 61740,
                    1352881, 1143541),
            new Advancement(JobConstants.JobEnum.EREL_LIGHT_2, JobConstants.JobEnum.EREL_LIGHT_3, 60, 61741,
                    1352882, 1143542),
            new Advancement(JobConstants.JobEnum.EREL_LIGHT_3, JobConstants.JobEnum.EREL_LIGHT_4, 100, 61742,
                    1352883, 1143543));

    /**
     * As GMS q61740s: the new Keir replaces the worn one, and the job's medal (its medal quest completes from the
     * client). Used by the quests, the level-up fallback, the story skip and job paths. One that finds no free slot is
     * owed ({@link #OWED_QR}) and given by {@link #giveOwedExtras} at a later login or level up.
     */
    public static void giveAdvancementExtras(Char chr, int job) {
        for (Advancement a : ADVANCEMENTS) {
            if (a.to().getJobId() != job) {
                continue;
            }
            List<Integer> owed = owedIds(chr);
            List<Integer> skipped = new ArrayList<>();
            if (!giveKeir(chr, a)) {
                skipped.add(a.keir());
            }
            if (!giveMedal(chr, a)) {
                skipped.add(a.medal());
            }
            for (int id : skipped) {
                if (!owed.contains(id)) {
                    owed.add(id);
                }
                chr.chatMessage("Your Equip inventory is full. " + StringData.getItemStringById(id)
                        + " will be given at your next login or level up with a free slot.");
            }
            setOwed(chr, owed);
        }
    }

    /**
     * Gives the Keir and medal a full Equip tab held back. A Keir is only given while its job is the character's
     * job: a later advancement brought a newer one.
     */
    public static void giveOwedExtras(Char chr) {
        List<Integer> owed = owedIds(chr);
        if (owed.isEmpty()) {
            return;
        }
        owed.removeIf(id -> settled(chr, id));
        setOwed(chr, owed);
    }

    /** @return whether an owed id is given now or no longer owed */
    private static boolean settled(Char chr, int id) {
        for (Advancement a : ADVANCEMENTS) {
            if (a.keir() == id) {
                return a.to().getJobId() != chr.getJob() || giveKeir(chr, a);
            }
            if (a.medal() == id) {
                return giveMedal(chr, a);
            }
        }
        return true;
    }

    /** Wearing it needs no slot, except to take another shield off into the Equip tab. @return whether it is held */
    private static boolean giveKeir(Char chr, Advancement a) {
        var sm = chr.getScriptManager();
        if (sm.isEquipped(a.keir()) || sm.hasItem(a.keir())) {
            return true;
        }
        Item worn = chr.getEquippedItemByBodyPart(BodyPart.Shield);
        boolean wornKeir = worn != null && isKeir(worn.getItemId());
        if (!wornKeir && worn != null && !chr.canHold(a.keir(), 1)) {
            return false;
        }
        if (wornKeir) {
            chr.consumeItemFull(worn);
        }
        sm.giveAndEquip(a.keir());
        return true;
    }

    /** @return whether the medal is held */
    private static boolean giveMedal(Char chr, Advancement a) {
        var sm = chr.getScriptManager();
        if (sm.isEquipped(a.medal()) || sm.hasItem(a.medal())) {
            return true;
        }
        if (!chr.canHold(a.medal(), 1)) {
            return false;
        }
        sm.giveItem(a.medal());
        return true;
    }

    private static List<Integer> owedIds(Char chr) {
        List<Integer> ids = new ArrayList<>();
        String value = chr.getQuestManager() == null ? null : chr.getQuestManager().getHiddenRecord(OWED_QR);
        if (value == null || value.isEmpty()) {
            return ids;
        }
        for (String s : value.split(",")) {
            try {
                ids.add(Integer.parseInt(s.trim()));
            } catch (NumberFormatException e) {
                log.warn("Character " + chr.getId() + ": owed Erel Light item '" + s + "' is no number");
            }
        }
        return ids;
    }

    private static void setOwed(Char chr, List<Integer> ids) {
        var qm = chr.getQuestManager();
        if (qm == null || ids.isEmpty() && qm.getHiddenRecord(OWED_QR) == null) {
            return;
        }
        qm.setHiddenRecord(OWED_QR, ids.stream().map(String::valueOf).collect(Collectors.joining(",")));
    }

    /** What GMS's story skip gives besides the 1st job: Return to Helia (its medal is in job-medals.tsv). */
    public static void giveSkippedStart(Char chr) {
        var have = chr.getSkill(RETURN_TO_HELIA);
        var skill = SkillData.getSkillDeepCopyById(RETURN_TO_HELIA);
        if ((have == null || have.getCurrentLevel() <= 0) && skill != null) {
            chr.addSkill(RETURN_TO_HELIA, 1, skill.getMaxLevel());
        }
    }

    private static boolean isKeir(int itemId) {
        return itemId == KEIR || ADVANCEMENTS.stream().anyMatch(a -> a.keir() == itemId);
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isErelLight(id);
    }
}
