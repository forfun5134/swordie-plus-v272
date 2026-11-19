package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.skills.SkillCooldownStart;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Hayato as rewritten in v266 (v271 data): MP instead of Sword Energy, Shinsoku and Battou skills, the Akatsuki
 * state that Battou skills start and extend, Noto, Reactive Focus and Deflection.
 * The Battou forms (41100009-41100012), Noto and Shin Quick Draw's stance are drawn by the client; the v271 client
 * has no named stat for them, so the server only keeps their timing for the effects it applies itself.
 */
public class Hayato extends Job {
    private static final Logger log = LogManager.getLogger();
    private static final int JOB_ADV_REQUIRED_QUEST = 57143; // the job advancements need it done

    // Beginner
    public static final int NATURAL_TALENT = 40010000;
    public static final int MOONLIT_BLADE_LEARNINGS = 40010001;
    public static final int MOONLIT_BLADE_LEARNINGS_LINK = 80000003;
    public static final int RETURN_OF_THE_FIVE_PLANETS = 40011227;

    // 1st
    public static final int MIST_SLASH = 41001000;
    public static final int GRAZING_CUT = 41001001;
    public static final int BATTOUJUTSU_DASH = 41001002;
    public static final int AORYU = 41000004;

    // 2nd
    public static final int AKATSUKI_SAMURAI = 41100005;
    public static final int BATTOU = 41100009;
    public static final int BATTOU_SHOGETSU = 41100010;
    public static final int BATTOU_BOOST = 41100011;
    public static final int BATTOU_SHOGETSU_BOOST = 41100012;
    public static final int CROSSING_DRAW = 41101002;
    public static final int CROSSING_DRAW_2 = 41101013;
    public static final int CROSSING_DRAW_3 = 41101014;
    public static final int CROSSING_DRAW_4 = 41101015;
    public static final int MUSHIN = 41101003;

    // 3rd
    public static final int WARRIORS_HEART = 41110008;
    public static final int REACTIVE_FOCUS = 41111001;
    public static final int REACTIVE_FOCUS_COUNTER = 41111010;
    public static final int DARK_MOON_CUT = 41111002;
    public static final int DARK_MOON_CUT_2 = 41111009;
    public static final int DARK_MOON_CUT_3 = 41111011;
    public static final int DARK_MOON_CUT_4 = 41111012;
    public static final int CRESCENT_MOON_CUT = 41111003;

    // 4th
    public static final int DEFLECTION = 41120012;
    public static final int NOTO = 41121001;
    public static final int AKATSUKI_WILL = 41121004;
    public static final int AKATSUKI_WARRIOR = 41121005;
    public static final int FULL_MOONS_RAGE = 41121006;
    public static final int FULL_MOONS_RAGE_2 = 41121007;
    public static final int FULL_MOONS_RAGE_3 = 41121014;
    public static final int FULL_MOONS_RAGE_4 = 41121015;
    public static final int REACTIVE_FOCUS_ENHANCE = 41120051;
    public static final int AFTERIMAGE_SLASH = 41121002;
    public static final int AFTERIMAGE_SLASH_RETURN = 41121003;
    public static final int AFTERIMAGE_SLASH_STRIKE = 41121013;

    // Hyper
    public static final int SILENT_ARC = 41121052;
    public static final int AKATSUKI_BLESSING = 41121053;
    public static final int BUSHIDO = 41121054;

    // HEXA / 6th
    public static final int HEXA_DARK_MOON_CUT = 41141006;
    public static final int HEXA_DARK_MOON_CUT_2 = 41141007;
    public static final int HEXA_DARK_MOON_CUT_3 = 41141010;
    public static final int HEXA_DARK_MOON_CUT_4 = 41141011;
    public static final int HEXA_FULL_MOONS_RAGE = 41141008;
    public static final int HEXA_FULL_MOONS_RAGE_2 = 41141009;
    public static final int HEXA_FULL_MOONS_RAGE_3 = 41141012;
    public static final int HEXA_FULL_MOONS_RAGE_4 = 41141013;
    public static final int SHIN_QUICK_DRAW = 41141500;
    public static final int HEXA_AFTERIMAGE_SLASH = 41141001;
    public static final int HEXA_AFTERIMAGE_SLASH_RETURN = 41141002;
    public static final int HEXA_AFTERIMAGE_SLASH_STRIKE = 41141003;
    public static final int HEXA_CRESCENT_MOON_CUT = 41141004;
    public static final int HEXA_SILENT_ARC = 41141005;

    // V
    public static final int SHOGETSU_FORM = 400011026;
    public static final int HEXA_SHOGETSU_FORM = 500061081;
    public static final int CRASHING_TIDE = 400011029;
    public static final int LIGHT_CUTTER = 400011104;
    public static final int WAILING_HEAVENS = 400011138;
    public static final int WAILING_HEAVENS_2 = 400011159;
    public static final int WAILING_HEAVENS_3 = 400011160;
    public static final int WAILING_HEAVENS_4 = 400011161;

    public static final int HONNOU_JI_EASTERN_WALL_FIELD = 807100000;

    /** Akatsuki: seconds a Battou skill adds (common/incMoonBuffSecondsOnUse; not a loaded skill stat). */
    private static final Map<Integer, Integer> AKATSUKI_SECONDS = Map.ofEntries(
            Map.entry(CROSSING_DRAW, 5), Map.entry(CROSSING_DRAW_2, 5),
            Map.entry(DARK_MOON_CUT, 10), Map.entry(DARK_MOON_CUT_2, 10),
            Map.entry(FULL_MOONS_RAGE, 15), Map.entry(FULL_MOONS_RAGE_2, 15),
            Map.entry(HEXA_DARK_MOON_CUT, 10), Map.entry(HEXA_DARK_MOON_CUT_2, 10),
            Map.entry(HEXA_FULL_MOONS_RAGE, 15), Map.entry(HEXA_FULL_MOONS_RAGE_2, 15),
            Map.entry(WAILING_HEAVENS, 40), Map.entry(WAILING_HEAVENS_2, 40),
            Map.entry(CROSSING_DRAW_3, 5), Map.entry(CROSSING_DRAW_4, 5), Map.entry(DARK_MOON_CUT_3, 10), Map.entry(DARK_MOON_CUT_4, 10),
            Map.entry(FULL_MOONS_RAGE_3, 15), Map.entry(FULL_MOONS_RAGE_4, 15), Map.entry(WAILING_HEAVENS_3, 40), Map.entry(WAILING_HEAVENS_4, 40),
            Map.entry(HEXA_DARK_MOON_CUT_3, 10), Map.entry(HEXA_DARK_MOON_CUT_4, 10), Map.entry(HEXA_FULL_MOONS_RAGE_3, 15), Map.entry(HEXA_FULL_MOONS_RAGE_4, 15)
    );
    /**
     * Battou skills open with USER_SKILL_PREPARE_START. GMS answers with the MP cost, the cooldown (on the id below) and
     * a 2 s draw stance: IndieBuffIcon = the Battou form skill, IndieAntiMagicShell 1. The attack follows without
     * cost or cooldown check. In Shogetsu Form the client draws the hidden form ids instead (272 0x14122c7e0 counts
     * them as Battou), with the cooldown of their CooltimeCheckSkillID.
     */
    private static final Map<Integer, Integer> BATTOU_PREPARE = Map.ofEntries(
            Map.entry(CROSSING_DRAW, CROSSING_DRAW), Map.entry(DARK_MOON_CUT, DARK_MOON_CUT),
            Map.entry(FULL_MOONS_RAGE, FULL_MOONS_RAGE), Map.entry(HEXA_DARK_MOON_CUT, DARK_MOON_CUT),
            Map.entry(HEXA_FULL_MOONS_RAGE, FULL_MOONS_RAGE),
            Map.entry(DARK_MOON_CUT_2, DARK_MOON_CUT), Map.entry(FULL_MOONS_RAGE_2, FULL_MOONS_RAGE),
            Map.entry(HEXA_DARK_MOON_CUT_2, DARK_MOON_CUT), Map.entry(HEXA_FULL_MOONS_RAGE_2, FULL_MOONS_RAGE),
            Map.entry(WAILING_HEAVENS, WAILING_HEAVENS), Map.entry(WAILING_HEAVENS_2, WAILING_HEAVENS));
    private static final int BATTOU_STANCE_MS = 2000;
    private static final int WAILING_GUARD_MS = 3000;
    /** How late past the drawn id's updatableTime its slashes may still arrive (inferred; kept under the 20 s Battou cooldown). */
    private static final long BATTOU_LATE_DRAW_MS = 15_000;
    private static final Set<Integer> AFTERIMAGE_FIRST = Set.of(AFTERIMAGE_SLASH, HEXA_AFTERIMAGE_SLASH);
    private static final Map<Integer, Integer> AFTERIMAGE_RETURN = Map.of(
            AFTERIMAGE_SLASH_RETURN, AFTERIMAGE_SLASH, HEXA_AFTERIMAGE_SLASH_RETURN, HEXA_AFTERIMAGE_SLASH);
    private static final Map<Integer, Integer> AFTERIMAGE_STRIKE = Map.of(
            AFTERIMAGE_SLASH_RETURN, AFTERIMAGE_SLASH_STRIKE, HEXA_AFTERIMAGE_SLASH_RETURN, HEXA_AFTERIMAGE_SLASH_STRIKE);
    /** autoChargeStack skills (v271 data): id, max charges, ms per charge. Shown with IndieAutoChargeStack. */
    private static final int[][] CHARGE_SKILLS = {{GRAZING_CUT, 5, 1000}, {LIGHT_CUTTER, 3, 15000}};
    private static final long CHARGE_REQUEST_SLACK_MS = 200;
    /** Reactive Focus: how long the guard stat lasts after the cast (GMS sends 1100 in every cast, next to the x ms icon). */
    private static final int REACTIVE_FOCUS_GUARD_MS = 1100;
    public static final int WHITE_TIGER_BLADE = 1352804;

    private static final int[] addedSkills = new int[]{
            NATURAL_TALENT,
            RETURN_OF_THE_FIVE_PLANETS,
    };

    private long notoUntil;
    private int preparedBattou;
    /** Attack packets the draw still sends: Skill.wz dummyStr of the drawn id, however late they arrive. */
    private int preparedSlashes;
    private long preparedUntil;
    private boolean preparedUsed;
    LongSupplier clock = System::currentTimeMillis;
    private final int[] charges = new int[CHARGE_SKILLS.length];
    private final long[] chargeAt = new long[CHARGE_SKILLS.length];
    private final boolean[] chargeKnown = new boolean[CHARGE_SKILLS.length];

    public Hayato(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(addedSkills, false);
            if (!chr.getQuestManager().hasQuestCompleted(JOB_ADV_REQUIRED_QUEST)) {
                chr.getQuestManager().completeQuest(JOB_ADV_REQUIRED_QUEST, false);
            }
        }
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isHayato(id);
    }

    @Override
    public boolean setsCooltimeAfterSkill(int skillId) {
        return isClassJobSkill(skillId) || SkillConstants.getHexaBoostBaseSkill(skillId) == SHOGETSU_FORM || skillId == PRINCESS_SAKUNOS_BLESSING;
    }

    public static boolean isBattouSkill(int skillId) {
        return AKATSUKI_SECONDS.containsKey(skillId);
    }


    // Attack related methods ------------------------------------------------------------------------------------------

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        boolean hasHitMobs = attackInfo.mobAttackInfo.size() > 0;
        int skillId = attackInfo.skillId;
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        boolean prepared = isPreparedBattouAttack(skillId);
        if (isBattouSkill(skillId) && !(prepared && preparedUsed)) {
            // once per draw: a draw sends one attack per slash
            if (System.currentTimeMillis() < notoUntil) {
                notoUntil = 0; // a Battou skill uses up Noto
                tsm.removeStatsBySkill(NOTO);
            }
            boolean wailing = prepared && (preparedBattou == WAILING_HEAVENS || preparedBattou == WAILING_HEAVENS_2);
            if (prepared) {
                preparedUsed = true;
            }
            extendAkatsuki(AKATSUKI_SECONDS.get(skillId));
            if (wailing) {
                tsm.removeStatsBySkillExcept(preparedBattou, IndieNotDamaged);
                putWailingGuard(tsm, preparedBattou);
            } else if (prepared) {
                tsm.removeStatsBySkill(preparedBattou);
            }
        }
        if (prepared) {
            preparedSlashes--;
        }
        if (skillId == GRAZING_CUT) {
            useCharge(0);
        }
        if (AFTERIMAGE_FIRST.contains(skillId) && tsm.getOptByCTSAndSkill(IndieCalcDamageStat, skillId) == null) {
            placeAfterimage(skillId, attackInfo.slv, attackInfo.chrPos);
        } else if (AFTERIMAGE_RETURN.containsKey(skillId)) {
            registerAfterimageStrike(tsm, skillId);
            tsm.removeStatsBySkill(AFTERIMAGE_RETURN.get(skillId));
            tsm.sendResetStatPacket();
        }
        if (hasHitMobs) {
            warriorsHeart();
        }
        super.handleAttack(c, attackInfo);
    }

    /** Moonlit Blade Learnings: +indieCD% Critical Damage while Critical Rate is at least x% and Critical Damage at least y%. */
    public static int moonlitBladeCritDamage(Char chr, double critRate, double critDamage) {
        int slv = Math.max(chr.getSkillLevel(MOONLIT_BLADE_LEARNINGS), chr.getSkillLevel(MOONLIT_BLADE_LEARNINGS_LINK));
        if (slv <= 0) {
            return 0;
        }
        SkillInfo si = SkillData.getSkillInfoById(MOONLIT_BLADE_LEARNINGS);
        if (si == null || critRate < si.getValue(x, slv) || critDamage < si.getValue(y, slv)) {
            return 0;
        }
        return si.getValue(indieCD, slv);
    }

    /** Akatsuki: Final Damage / Ignore Defense from Akatsuki Samurai, extended per Battou skill up to subTime sec. */
    private void extendAkatsuki(int seconds) {
        int slv = chr.getSkillLevel(AKATSUKI_SAMURAI);
        SkillInfo si = SkillData.getSkillInfoById(AKATSUKI_SAMURAI);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (slv <= 0 || si == null) {
            return;
        }
        int max = si.getValue(subTime, slv) * 1000;
        long left = tsm.getRemainingTime(IndiePMdR, AKATSUKI_SAMURAI);
        int duration = (int) Math.min(max > 0 ? max : 60000, left + seconds * 1000L);
        Option fd = new Option(si.getValue(indiePMdR, slv), AKATSUKI_SAMURAI, duration);
        fd.setInMillis(true);
        Option ied = new Option(si.getValue(indieIgnoreMobpdpR, slv), AKATSUKI_SAMURAI, duration);
        ied.setInMillis(true);
        tsm.putCharacterStatValue(IndiePMdR, fd, true);
        tsm.putCharacterStatValue(IndieIgnoreMobpdpR, ied, true);
        if (!isAkatsukiEffectLocked()) {
            Option loop = new Option(chr.getId(), AKATSUKI_SAMURAI, duration);
            loop.setInMillis(true);
            tsm.putCharacterStatValue(IndieLoopEffect, loop, true);
        }
        tsm.sendSetStatPacket();
    }

    /** Akatsuki Samurai's right-click (In 1151) locks its activation effect; kept in quest-ex 1544. */
    private boolean isAkatsukiEffectLocked() {
        var q = chr.getQuestManager() == null ? null
                : chr.getQuestManager().getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2);
        if (q == null) {
            return false;
        }
        q.convertQRValueToProperties();
        return q.hasProperty(String.valueOf(AKATSUKI_SAMURAI));
    }

    /**
     * Afterimage Slash leaves its afterimage where the dash starts, the position the attack reports: GMS sets
     * IndieCheckTimeByClient (IndieFloating) 1, IndieLoopEffect and IndieCalcDamageStat = the position (x low short,
     * y high short) for the skill's time. The client allows the return slash while they last.
     */
    private void placeAfterimage(int skillId, int slv, Position p) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        int lv = slv > 0 ? slv : Math.max(1, chr.getSkillLevel(skillId));
        int dur = si == null ? 5 : Math.max(1, si.getValue(time, lv));
        int packed = (p.getX() & 0xFFFF) | (p.getY() << 16);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndieFloating, new Option(1, skillId, dur), true);
        tsm.putCharacterStatValue(IndieLoopEffect, new Option(packed, skillId, dur), true);
        tsm.putCharacterStatValue(IndieCalcDamageStat, new Option(packed, skillId, dur), true);
        tsm.sendSetStatPacket();
    }

    /** The return slash strikes at the afterimage's place: the client reads it from the extra skill packet. */
    private void registerAfterimageStrike(TemporaryStatManager tsm, int returnSkillId) {
        Option afterimage = tsm.getOptByCTSAndSkill(IndieCalcDamageStat, AFTERIMAGE_RETURN.get(returnSkillId));
        if (afterimage == null) {
            return;
        }
        Position place = new Position((short) afterimage.nOption, afterimage.nOption >> 16);
        chr.write(FieldPacket.registerExtraSkill(returnSkillId,
                new ExtraSkillInfo(AFTERIMAGE_STRIKE.get(returnSkillId), place, chr.isLeft(), 0, 1)));
    }

    @Override
    public boolean registersExtraSkills(int skillId) {
        return AFTERIMAGE_STRIKE.containsKey(skillId);
    }

    /** An attack of the drawn id (or the plain skill it draws as) while the draw has slashes and time left. */
    private boolean isPreparedBattouAttack(int skillId) {
        return preparedBattou != 0 && preparedSlashes > 0 && clock.getAsLong() <= preparedUntil
                && (skillId == preparedBattou || skillId == BATTOU_PREPARE.get(preparedBattou));
    }

    private void clearDraw() {
        preparedBattou = 0;
        preparedSlashes = 0;
        preparedUntil = 0;
        preparedUsed = false;
    }

    @Override
    public void onWarp(Field oldField, Field newField) {
        clearDraw();
        super.onWarp(oldField, newField);
    }

    @Override
    public void handleDeath() {
        clearDraw();
        super.handleDeath();
    }

    private static int slashesOf(int skillId, int slv) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        return si == null ? 0 : si.getValue(dummyStr, slv);
    }

    /** The draw's slashes may arrive until the drawn id's Skill.wz updatableTime plus the late-draw allowance. */
    private static long drawMsOf(int skillId, int slv) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        return (si == null ? 0 : si.getValue(updatableTime, slv)) + BATTOU_LATE_DRAW_MS;
    }

    private void putWailingGuard(TemporaryStatManager tsm, int skillId) {
        Option guard = new Option(1, skillId, WAILING_GUARD_MS);
        guard.setInMillis(true);
        tsm.putCharacterStatValue(IndieNotDamaged, guard, true);
        tsm.sendSetStatPacket();
    }

    @Override
    public void handleSkillPrepareStart(Char chr, int skillId, SkillUseInfo sui) {
        clearDraw();
        Integer cdSkill = BATTOU_PREPARE.get(skillId);
        if (cdSkill == null) {
            super.handleSkillPrepareStart(chr, skillId, sui);
            return;
        }
        int slv = sui.slv > 0 ? sui.slv : Math.max(chr.getSkillLevel(skillId), chr.getSkillLevel(cdSkill));
        if (slv <= 0 || chr.hasSkillOnCooldown(cdSkill)
                || !chr.applyMpCon(skillId, slv, new AttackInfo(), sui, SkillUseSource.SkillUseRequest)) {
            chr.dispose();
            return;
        }
        if (!chr.startCooldownsOn(skillId, SkillCooldownStart.Trigger.prepare)) {
            int cdLv = chr.getSkillLevel(cdSkill);
            chr.setSkillCooldown(cdSkill, cdLv > 0 ? cdLv : slv); // hardcode-ok
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (skillId == WAILING_HEAVENS || skillId == WAILING_HEAVENS_2) {
            putWailingGuard(tsm, skillId);
        }
        boolean shogetsu = tsm.getOptByCTSAndSkill(IndiePMdR, SHOGETSU_FORM) != null;
        boolean noto = System.currentTimeMillis() < notoUntil;
        int form = shogetsu ? (noto ? BATTOU_SHOGETSU_BOOST : BATTOU_SHOGETSU) : (noto ? BATTOU_BOOST : BATTOU);
        Option icon = new Option(form, skillId, BATTOU_STANCE_MS);
        icon.setInMillis(true);
        Option stance = new Option(1, skillId, BATTOU_STANCE_MS);
        stance.setInMillis(true);
        tsm.putCharacterStatValue(IndieBuffIcon, icon, true);
        tsm.putCharacterStatValue(IndieAntiMagicShell, stance, true);
        tsm.sendSetStatPacket();
        preparedBattou = skillId;
        preparedSlashes = slashesOf(skillId, slv);
        preparedUntil = clock.getAsLong() + drawMsOf(skillId, slv);
        if (preparedSlashes <= 0) {
            log.warn("[Hayato] {} drew {} (level {}), which has no Skill.wz dummyStr: its attacks get no draw",
                    chr.getName(), skillId, slv);
        }
        preparedUsed = false;
    }

    @Override
    public BypassCooldownCheckType canBypassCooldownCheck(int skillId, AttackInfo attackInfo, SkillUseInfo sui,
                                                          SkillUseSource source) {
        if (source.isAttackRequest() && isPreparedBattouAttack(skillId)) {
            return BypassCooldownCheckType.BypassCheckAndCooldown; // paid at the draw
        }
        return super.canBypassCooldownCheck(skillId, attackInfo, sui, source);
    }

    @Override
    public int alterMpCon(int mpCon, int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui,
                          SkillUseSource source) {
        if (source.isAttackRequest() && isPreparedBattouAttack(skillId)) {
            return 0;
        }
        return super.alterMpCon(mpCon, skillId, slv, attackInfo, sui, source);
    }

    // Charges ---------------------------------------------------------------------------------------------------------

    /**
     * GMS adds a charge only when the client asks (STACK_OVER_TIME_SKILL_INCREASE_REQUEST, once per interval until
     * the charges are full); the first request after login shows 0. False: not a charge skill.
     */
    public synchronized boolean addCharge(int skillId) {
        int i = chargeIndex(skillId);
        if (i < 0) {
            return false;
        }
        if (chr.getSkillLevel(skillId) <= 0) {
            return true;
        }
        long now = System.currentTimeMillis();
        dropLostCharges();
        if (!chargeKnown[i]) {
            chargeKnown[i] = true;
        } else if (charges[i] < CHARGE_SKILLS[i][1] && now - chargeAt[i] >= CHARGE_SKILLS[i][2] - CHARGE_REQUEST_SLACK_MS) {
            charges[i]++;
        } else {
            // the client only asks while it counts fewer than the maximum: whatever it counts is out of step, so it is told ours
            sendCharges();
            return true;
        }
        chargeAt[i] = now;
        sendCharges();
        return true;
    }

    private static int chargeIndex(int skillId) {
        for (int i = 0; i < CHARGE_SKILLS.length; i++) {
            if (CHARGE_SKILLS[i][0] == skillId) {
                return i;
            }
        }
        return -1;
    }

    /** A buff wipe (death, a class change) takes the stack stat away from the client: the count starts over at its next request. */
    private void dropLostCharges() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        for (int i = 0; i < CHARGE_SKILLS.length; i++) {
            if (chargeKnown[i] && tsm.getOptByCTSAndSkill(IndieAutoChargeStack, CHARGE_SKILLS[i][0]) == null) {
                chargeKnown[i] = false;
                charges[i] = 0;
            }
        }
    }

    /** A job advancement rewrites the skill records: the client gets its charges again, as it would after a map change. */
    @Override
    public synchronized void onJobChanged() {
        dropLostCharges();
        sendCharges();
    }

    @Override
    public synchronized void fillStacksOnWaitingRoomEntry() {
        super.fillStacksOnWaitingRoomEntry();
        long now = System.currentTimeMillis();
        for (int i = 0; i < CHARGE_SKILLS.length; i++) {
            if (chr.getSkillLevel(CHARGE_SKILLS[i][0]) > 0) {
                chargeKnown[i] = true;
                charges[i] = CHARGE_SKILLS[i][1];
                chargeAt[i] = now;
            }
        }
        sendCharges();
    }

    private synchronized void useCharge(int i) {
        dropLostCharges();
        if (!chargeKnown[i]) {
            return;
        }
        if (charges[i] >= CHARGE_SKILLS[i][1]) {
            chargeAt[i] = System.currentTimeMillis(); // refilling starts with the first use
        }
        if (charges[i] > 0) {
            charges[i]--;
        }
        sendCharges();
    }

    private void sendCharges() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        for (int i = 0; i < CHARGE_SKILLS.length; i++) {
            if (chargeKnown[i]) {
                Option o = new Option(charges[i], CHARGE_SKILLS[i][0], 0);
                o.setInMillis(true);
                tsm.putCharacterStatValue(IndieAutoChargeStack, o, true);
            }
        }
        tsm.sendSetStatPacket();
    }

    /** Warrior's Heart: prop% to heal x% of Max HP (the data ties it to critical hits; landed hits stand in). */
    private void warriorsHeart() {
        int slv = chr.getSkillLevel(WARRIORS_HEART);
        SkillInfo si = SkillData.getSkillInfoById(WARRIORS_HEART);
        if (slv <= 0 || si == null || chr.getHP() >= chr.getMaxHP()) {
            return;
        }
        if (Util.succeedProp(si.getValue(prop, slv))) {
            chr.heal(chr.getHPPerc(si.getValue(x, slv)));
        }
    }


    // Skill related methods -------------------------------------------------------------------------------------------

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null) {
            return;
        }
        switch (skillId) {
            case NOTO: {
                // GMS: IndieCheckTimeByClient (IndieFloating here) 1 for Noto's time
                int dur = si.getValue(time, slv);
                notoUntil = System.currentTimeMillis() + dur * 1000L;
                tsm.putCharacterStatValue(IndieFloating, new Option(1, NOTO, dur), true);
                tsm.sendSetStatPacket();
                break;
            }
            case LIGHT_CUTTER:
                useCharge(1);
                break;
            case REACTIVE_FOCUS:
                startReactiveFocus(tsm, si, slv);
                break;
            case SHOGETSU_FORM: {
                // replaces Akatsuki for its time and enters Noto
                tsm.removeStatsBySkill(AKATSUKI_SAMURAI);
                tsm.sendResetStatPacket();
                SkillInfo formInfo = HexaModule.getBoostedSkill(chr, HEXA_SHOGETSU_FORM) != null
                        ? SkillData.getSkillInfoById(HEXA_SHOGETSU_FORM) : si;
                int dur = formInfo.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePMdR, new Option(formInfo.getValue(indiePMdR, slv), skillId, dur));
                tsm.putCharacterStatValue(IndieIgnoreMobpdpR, new Option(formInfo.getValue(indieIgnoreMobpdpR, slv), skillId, dur));
                // GMS also: its loop effect, floating and no knock-back for the form's time
                tsm.putCharacterStatValue(IndieLoopEffect, new Option(chr.getId(), skillId, dur));
                tsm.putCharacterStatValue(IndieFloating, new Option(1, skillId, dur));
                tsm.putCharacterStatValue(IndieNoKnockBack, new Option(1, skillId, dur));
                int notoSec = formInfo.getValue(subTime, slv);
                tsm.putCharacterStatValue(IndieFloating, new Option(1, NOTO, notoSec), true);
                tsm.sendSetStatPacket();
                notoUntil = System.currentTimeMillis() + notoSec * 1000L;
                break;
            }
            case BUSHIDO: {
                int dur = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieLoopEffect, new Option(1, skillId, dur), true);
                tsm.sendSetStatPacket();
                tsm.putCharacterStatValue(IndiePAD, new Option(si.getValue(indiePad, slv), skillId, dur));
                tsm.putCharacterStatValue(IndieAsrR, new Option(si.getValue(indieAsrR, slv), skillId, dur));
                tsm.putCharacterStatValue(IndieTerR, new Option(si.getValue(indieTerR, slv), skillId, dur));
                tsm.putCharacterStatValue(IndieCrDmg, new Option(si.getValue(indieCD, slv), skillId, dur));
                tsm.putCharacterStatValue(IndieBDR, new Option(si.getValue(indieBDR, slv), skillId, dur));
                tsm.sendSetStatPacket();
                break;
            }
            case SHIN_QUICK_DRAW:
                notoUntil = System.currentTimeMillis() + Math.max(3, si.getValue(time, slv)) * 1000L;
                break;
        }
    }


    // Hit related methods ---------------------------------------------------------------------------------------------

    @Override
    public void handleHit(Client c, InPacket inPacket, HitInfo hitInfo) {
        if (hitInfo.hpDamage > 0) {
            deflect();
        }
        super.handleHit(c, inPacket, hitInfo);
    }

    /** Deflection: prop% on a hit to take x% less damage for its time, then on its cooldown. */
    private void deflect() {
        int slv = chr.getSkillLevel(DEFLECTION);
        SkillInfo si = SkillData.getSkillInfoById(DEFLECTION);
        if (slv <= 0 || si == null || chr.hasSkillOnCooldown(DEFLECTION) || !Util.succeedProp(si.getValue(prop, slv))) {
            return;
        }
        chr.setSkillCooldown(DEFLECTION, slv);
        int dur = si.getValue(time, slv);
        int reduction = si.getValue(x, slv);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndieDamReduceR, new Option(reduction, DEFLECTION, dur), true);
        tsm.putCharacterStatValue(IndieFloating, new Option(reduction, DEFLECTION, dur), true);
        tsm.putCharacterStatValue(IndieLoopEffect, new Option(reduction, DEFLECTION, dur), true);
        tsm.sendSetStatPacket();
    }

    /** Reactive Focus: the guard stat for the window, the icon and its loop effect for the skill's x ms. */
    private void startReactiveFocus(TemporaryStatManager tsm, SkillInfo si, int slv) {
        Option guard = new Option(1, REACTIVE_FOCUS, REACTIVE_FOCUS_GUARD_MS);
        guard.setInMillis(true);
        tsm.putCharacterStatValue(RoyalGuardPrepare, guard, true);
        tsm.sendSetStatPacket();
        int windowMs = si.getValue(x, slv);
        Option floating = new Option(1, REACTIVE_FOCUS, windowMs);
        floating.setInMillis(true);
        Option loop = new Option(1, REACTIVE_FOCUS, windowMs);
        loop.setInMillis(true);
        tsm.putCharacterStatValue(IndieFloating, floating, true);
        tsm.putCharacterStatValue(IndieLoopEffect, loop, true);
        tsm.sendSetStatPacket();
        chr.write(UserPacket.effect(Effect.skillUse(REACTIVE_FOCUS, chr.getLevel(), slv, 0)));
    }

    /**
     * The client reports its guard area while Reactive Focus guards: the guard is spent, the caster is invincible
     * for s sec and the client makes the counter attack (Reactive Focus 41111010).
     */
    @Override
    public void handleGuardAreaRequest() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(RoyalGuardPrepare)) {
            return;
        }
        int slv = chr.getSkillLevel(REACTIVE_FOCUS);
        SkillInfo si = SkillData.getSkillInfoById(REACTIVE_FOCUS);
        if (slv <= 0 || si == null) {
            return;
        }
        tsm.putCharacterStatValue(IndieNotDamaged, new Option(1, REACTIVE_FOCUS_COUNTER, si.getValue(s, slv)), true);
        tsm.sendSetStatPacket();
        Option loop = tsm.getOptByCTSAndSkill(IndieLoopEffect, REACTIVE_FOCUS);
        if (loop != null) {
            tsm.removeIndieStat(IndieLoopEffect, loop);
            tsm.sendResetStatPacket();
        }
        tsm.removeStat(RoyalGuardPrepare);
        tsm.sendResetStatPacket();
        chr.write(UserLocal.royalGuardAttack(false));
        chr.write(UserPacket.effect(Effect.reactiveFocus(chr.getId())));
    }

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setPosMap(HONNOU_JI_EASTERN_WALL_FIELD);
        startInTownIfNoTutorial(chr, HONNOU_JI_EASTERN_WALL_FIELD, JobConstants.JobEnum.HAYATO_1.getJobId());
        Item item = ItemData.getItemDeepCopy(WHITE_TIGER_BLADE); // Secondary
        item.setBagIndex(BodyPart.Shield.getVal());
        chr.getEquippedInventory().addItem(item);
    }

    /** Momijigaoka, where Hayato and Kanna start when the data has no tutorial for them. */
    public static final int SENGOKU_TOWN = 807000000;

    /**
     * v271 replaced the v265 Hayato/Kanna tutorial maps (807100000 / 807100100) with new ones that have no scripts here:
     * without the old map, the character starts in town at level 10 with its 1st job (as classes without a tutorial).
     */
    public static void startInTownIfNoTutorial(Char chr, int tutorialMap, int firstJob) {
        if (net.swordie.ms.loaders.FieldData.getFieldInfoById(tutorialMap) != null) {
            return;
        }
        startInTown(chr, firstJob);
    }

    /** The character starts in Momijigaoka at level 10 with its 1st job. */
    public static void startInTown(Char chr, int firstJob) {
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        chr.setJob(firstJob);
        chr.addSpToJobByCurrentJob(5);
        cs.setLevel(10);
        cs.setAp(4 + cs.getLevel() * 5);
        cs.setHp(450);
        cs.setMaxHp(450);
        cs.setMp(300);
        cs.setMaxMp(300);
        cs.setPosMap(SENGOKU_TOWN);
    }

    @Override
    public void handleLevelUp() {
        super.handleLevelUp();
        // v271 Hayato has no advancement quests (the 685xx story is done at creation): the job comes with the level,
        // also with job_advancement_by_quest_only
        advanceByLevel(JobConstants.JobEnum.HAYATO_1.getJobId(), JobConstants.JobEnum.HAYATO_2.getJobId(),
                JobConstants.JobEnum.HAYATO_3.getJobId(), JobConstants.JobEnum.HAYATO_4.getJobId());
    }
}
