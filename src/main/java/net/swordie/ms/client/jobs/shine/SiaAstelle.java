package net.swordie.ms.client.jobs.shine;

import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.handlers.executors.EventManager;
import java.util.concurrent.TimeUnit;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.SkillBuffs;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import org.apache.logging.log4j.LogManager;
import net.swordie.ms.life.ImmovableObj;
import net.swordie.ms.life.Summon;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.debuff.DebuffUtil;
import net.swordie.ms.life.mob.MobStat;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.EMAD;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieBuffIcon;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieNotDamaged;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieSummon;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ShineMageShine;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ShineMageHourglass;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ShineMageStarlight;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ConstelEagle;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ConstelHornedWhelk;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.RabbitStack;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ShineMageAppear;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ShineMageButterfly;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ShineMageTrophy;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.MarkingStella;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ShineMageCircleOfSaviour;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ShineMageWitchHat;
import static net.swordie.ms.client.character.skills.BypassCooldownCheckType.BypassCheckAndCooldown;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;

/**
 * Sia Astelle (Shine magician, Celestial Light). Job ids 18000, 18200-18212.
 * Attacks use the generic handling in {@link Job}; the buffs below follow Skill.wz (the v265.3 reference tree has no
 * class mechanics for it).
 */
public class SiaAstelle extends Job {
    public static final int START_FIELD = 867172055;

    public static final int CELESTIAL_ALIGNMENT = 182101005; // indieCD, party
    public static final int STELLAR_ALCHIBA = 182111001; // indieIgnoreMobpdpR, party
    public static final int STELLAR_ALCHIBA_FUSION = 182111002; // + emad
    public static final int LINK = 182121000; // heal hp%, mass spell
    public static final int SADALMELIK = 182121007;
    public static final int SADALMELIK_FUSION = 182121009;
    public static final int STELLAR_BELLATRIX = 182111003; // damR, party
    public static final int STELLAR_BELLATRIX_2 = 182111004;
    public static final int APPEAR = 182121011; // indiePMdR, party
    public static final int PULSE = 182121013; // Hero's Will
    public static final int APPEAR_ENHANCE = 182120037;
    public static final int APPEAR_PERSIST = 182120038;
    public static final int STELLAR_CAPELLA = 182121043; // indieCr + indieCD
    public static final int STELLAR_CAPELLA_2 = 182121044;
    public static final int OBSERVE = 182121045; // indieDamR
    public static final int STELLAR_XI_SIRIUS_FUSION = 400021145; // wolf summon (fusion version)
    public static final int ASTRAL_MAGIC_GUARD = 182000000; // passive: y% of damage to MP
    public static final int STARRY_WAVE = 180001001; // gliding
    public static final int STELLAR_MARKING = 180000000;
    public static final int STELLAR_RESET = 180001002;
    public static final int IN_SEARCH_OF_ANTARES_QUEST = 67290;
    private static final int[] STORY_SKILLS = {STELLAR_MARKING, STARRY_WAVE, STELLAR_RESET};
    public static final int RAY = 182001000;
    public static final int BOOM = 182101000;
    /** The direct constellation casts GMS sends with this set delay (ms): Bellatrix, Fomalhaut, Sadalmelik. */
    private static final int CAST_SET_DELAY_MS = 389;
    private static final int SADALMELIK_SHIELD = 182121008; // the Indie shield's own id
    private static final int SADALMELIK_TROPHY_N = 20;
    private static final int SADALMELIK_TROPHY_MS = 11999;
    private static final int SADALMELIK_SHIELD_MS = 2000;
    private static final int MARK_DIGITS = 4;
    public static final int RETURN_TO_OORT = 180001000;
    public static final int STARLIGHT = 182001003; // on/off: ShineMageStarlight; the client adds the Starlight attacks

    /*
     * Stellagram: the client keeps the record itself (Ray 1, Boom 2, Pole 3, Link 4, Shine 5; the sorted digits pick the
     * constellation) and casts the fusion id through a normal skill use. It skips a constellation whose fusion lock is
     * set in quest-ex 21770 sm<index>, and clears the record when MarkingStella arrives with n 0, r Ray-reset.
     */
    private static final int[][] COMMAND_LOCKS = {{STARRY_WAVE, 0}, {182001001, 1}, {182141001, 1}, {182101001, 2},
            {STELLAR_ALCHIBA, 3}, {STELLAR_BELLATRIX, 4}, {SiaAstelle.STELLAR_FOMALHAUT, 5}, {SiaAstelle.STELLAR_IZAR, 6}, {SiaAstelle.STELLAR_VEGA, 7}, {SADALMELIK, 8},
            {SiaAstelle.STELLAR_CANOPUS, 9}, {STELLAR_CAPELLA, 10}, {SiaAstelle.STELLAR_XI_SIRIUS, 11}, {SiaAstelle.STELLAR_XII_SADALSUUD, 12}};

    /** The client's lock slot for a skill (0x141070320), -1 if it has none. */
    public static int getCommandLockIndex(int skillId) {
        for (int[] lock : COMMAND_LOCKS) {
            if (lock[0] == skillId) {
                return lock[1];
            }
        }
        return -1;
    }

    // summons (second id = the Stellagram fusion version)
    public static final int STELLAR_ANTARES = 182001001; // rabbit holes, up to x at once
    public static final int STELLAR_ANTARES_FUSION = 182001002;
    public static final int SHINE_STELLAR_ANTARES = 182141001;
    public static final int SHINE_STELLAR_ANTARES_FUSION = 182141002;
    public static final int STELLAR_ALGOL = 182101001; // lizard
    public static final int STELLAR_ALGOL_FUSION = 182101002;
    public static final int HEXA_ALGOL = 182141004; // the client casts these in place of the base ids once they are upgraded
    public static final int HEXA_ALGOL_FUSION = 182141005;
    public static final int POLE = 182111000; // starlight tower
    public static final int POLE_2 = 182111010;
    public static final int STELLAR_CANOPUS = 182121041; // anchor
    public static final int STELLAR_CANOPUS_FUSION = 182121042;

    // orbiting blades / conches: force atoms the server creates on the client's skill use
    public static final int STELLAR_IZAR = 182121001; // bulletCount blades, x hits each
    public static final int STELLAR_IZAR_FUSION = 182121002;
    public static final int STELLAR_FOMALHAUT = 182111005; // ConstelHornedWhelk: the client attacks with it every attackDelay
    public static final int STELLAR_FOMALHAUT_FUSION = 182111006; // + homing conches (the client uses 182111007)
    public static final int FOMALHAUT_CONCH = 182111007;
    public static final int HEXA_FOMALHAUT = 182141008;
    public static final int HEXA_FOMALHAUT_FUSION = 182141009;
    public static final int HEXA_FOMALHAUT_CONCH = 182141010;
    public static final int STELLAR_VEGA = 182121003; // ConstelEagle: Starlight Wings, the client attacks with 182121004
    public static final int STELLAR_VEGA_FUSION = 182121005;
    public static final int VEGA_WINGS = 182121004;
    public static final int VEGA_FUSION_WINGS = 182121006;

    // Etc/ForceAtomInfo.img start points (centres of the lt/rb boxes), one per atom
    private static final Position[] IZAR_START = {new Position(390, -330), new Position(340, -160),
            new Position(210, -50), new Position(30, -20), new Position(-160, -80)};
    private static final Position[] CONCH_START = {new Position(95, 95), new Position(95, -95),
            new Position(-95, -95), new Position(-95, 95)};

    private long fomalhautCastTime;

    private static final int FOMALHAUT_RECAST_GAP_MS = 3000; // its conches' hits end this long after its time

    // V skills
    public static final int TREE_OF_STARS = 400001100;
    public static final int SHINE_TREE_OF_STARS_A = 500001143; // the two Erda Link versions; the client attacks with the extra skill each names
    public static final int SHINE_TREE_OF_STARS_B = 500001144;
    public static final int SHINE = 400021142;
    public static final int HEXA_SHINE = 500061074; // the client casts this in place of Shine once its boost node is learned
    public static final int STELLAR_XI_SIRIUS = 400021143;
    public static final int SIRIUS_HOWL = 400021144; // the wolf's howl when it ends: its own skill, 6 s of Ignore Defense
    public static final int SIRIUS_HOWL_FUSION = 400021146;
    public static final int STELLAR_XII_SADALSUUD = 400021147;
    public static final int STELLAR_XII_SADALSUUD_FUSION = 400021148;
    public static final int SADALSUUD_BURST = 400021153; // the client's attack when the hourglass ends
    public static final int SAVIOR_CIRCLE = 400021149;
    public static final int TIME_BINDER = 400021152; // Sadalsuud's sub skill: binds what it hits
    public static final int STELLAR_ENHANCEMENT_II = 182120000;
    public static final int EMPOWERED_RAY = 182121014; // no SP: Stellar Enhancement II's level
    public static final int ENHANCED_BOOM = 182121015; // no SP: Stellar Enhancement II's level
    /** Server-only record: "1" once the SP put into Empowered Ray and Enhanced Boom before they followed Stellar
     * Enhancement II was given back. */
    public static final int ENHANCED_SP_REFUNDED_QR = 89999945;

    public SiaAstelle(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob()) && (chr.getJob() != JobEnum.SIA_ASTELLE.getJobId()
                || chr.getQuestManager().hasQuestCompleted(IN_SEARCH_OF_ANTARES_QUEST))) {
            giveStorySkills(chr);
        }
        if (isHandlerOfJob(chr.getJob())) {
            syncEnhancedSkills(chr);
        }
    }

    /**
     * Empowered Ray and Enhanced Boom take no SP: both have Stellar Enhancement II's level. SP that was put into them
     * before (auto-assign spent 30 on each) goes back to the 4th job once; then both get Stellar Enhancement II's level.
     * Runs when the character loads, before the skills are sent.
     */
    public static void syncEnhancedSkills(Char chr) {
        var qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        if (!"1".equals(qm.getHiddenRecord(ENHANCED_SP_REFUNDED_QR))) {
            int spent = 0;
            for (int id : new int[]{EMPOWERED_RAY, ENHANCED_BOOM}) {
                var have = chr.getSkill(id);
                if (have != null) {
                    spent += Math.max(0, have.getCurrentLevel());
                }
            }
            if (spent > 0) {
                chr.addSpToJobOfSkill(STELLAR_ENHANCEMENT_II, spent);
                LogManager.getLogger().info(String.format("[SP] %s got back %d SP put into Empowered Ray / Enhanced Boom", chr.getName(), spent));
            }
            qm.setHiddenRecord(ENHANCED_SP_REFUNDED_QR, "1");
        }
        int level = Math.max(0, chr.getSkillLevel(STELLAR_ENHANCEMENT_II));
        for (int id : new int[]{EMPOWERED_RAY, ENHANCED_BOOM}) {
            var have = chr.getSkill(id);
            if (have == null && level > 0) {
                have = chr.getSkill(id, true);
            }
            if (have != null) {
                have.setCurrentLevel(level);
            }
        }
    }

    /** The hidden skills Sia learns when the story quest In Search of Antares completes (level 1, from Skill.wz). */
    public static void giveStorySkills(Char chr) {
        for (int id : STORY_SKILLS) {
            if (!chr.hasSkill(id)) {
                var skill = SkillData.getSkillDeepCopyById(id);
                if (skill == null) {
                    continue;
                }
                skill.setCurrentLevel(1);
                skill.setMasterLevel(1);
                chr.addSkill(skill);
                if (chr.getField() != null) {
                    chr.write(WvsContext.changeSkillRecordResult(skill));
                }
            }
        }
    }

    /** The story skip's 1st job extras: Ray and Stellar I - Antares at 1 (2 of the job's 5 SP), Return to Oort. */
    public static void giveSkippedStart(Char chr) {
        for (int id : new int[]{RAY, STELLAR_ANTARES, RETURN_TO_OORT}) {
            var have = chr.getSkill(id);
            var skill = SkillData.getSkillDeepCopyById(id);
            if ((have == null || have.getCurrentLevel() <= 0) && skill != null) {
                chr.addSkill(id, 1, skill.getMaxLevel());
            }
        }
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isSiaAstelle(id);
    }

    /**
     * Stellar marking: the stat's n is the record of marks, one digit each from the left (Ray 1, Boom 2, Pole 3, Link 4,
     * Shine 5): GMS sends 2000 after Enhanced Boom, 2200 after the next, 2230 after Pole. A constellation cast resets it.
     */
    private static int markOf(int skillId) {
        return switch (skillId) {
            case RAY, 182001006, EMPOWERED_RAY, 182141000 -> 1;
            case BOOM, ENHANCED_BOOM, 182141003 -> 2;
            case POLE -> 3;
            case LINK -> 4;
            case SHINE, HEXA_SHINE -> 5;
            default -> 0;
        };
    }

    private static boolean isConstellation(int skillId) {
        return getCommandLockIndex(skillId) > 0 && skillId != STARRY_WAVE || switch (skillId) {
            case STELLAR_ANTARES_FUSION, SHINE_STELLAR_ANTARES, SHINE_STELLAR_ANTARES_FUSION, STELLAR_ALGOL_FUSION,
                 HEXA_ALGOL, HEXA_ALGOL_FUSION, STELLAR_ALCHIBA_FUSION, STELLAR_BELLATRIX_2, STELLAR_FOMALHAUT_FUSION,
                 HEXA_FOMALHAUT, HEXA_FOMALHAUT_FUSION, STELLAR_IZAR_FUSION, STELLAR_VEGA_FUSION, SADALMELIK_FUSION,
                 STELLAR_CANOPUS_FUSION, STELLAR_CAPELLA_2, STELLAR_XI_SIRIUS_FUSION, STELLAR_XII_SADALSUUD_FUSION -> true;
            default -> false;
        };
    }

    void addMark(int skillId) {
        int mark = markOf(skillId);
        var tsm = chr.getTemporaryStatManager();
        if (mark == 0) {
            return;
        }
        int record = tsm.hasStat(MarkingStella) ? tsm.getOption(MarkingStella).nOption : 0;
        int place = 1;
        for (int i = 1; i < MARK_DIGITS; i++) {
            place *= 10;
        }
        while (place > 0 && record / place % 10 != 0) { // the next free digit
            place /= 10;
        }
        if (place == 0) {
            return; // the record holds four marks
        }
        tsm.putCharacterStatValue(MarkingStella, new Option(record + mark * place, STELLAR_MARKING, 0), true);
        tsm.sendSetStatPacket();
    }

    private void clearMarks() {
        var tsm = chr.getTemporaryStatManager();
        if (tsm.hasStat(MarkingStella)) {
            tsm.removeStat(MarkingStella, false);
            tsm.sendResetStatPacket();
        }
    }

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        if (SkillData.getSkillInfoById(skillId) == null) {
            return;
        }
        if (tsm == chr.getTemporaryStatManager()) {
            if (isConstellation(skillId)) {
                clearMarks();
            } else {
                addMark(skillId);
            }
        }
        switch (skillId) {
            case CELESTIAL_ALIGNMENT, STELLAR_CAPELLA, STELLAR_CAPELLA_2, OBSERVE
                    -> SkillBuffs.giveIndieBuff(chr, skillId, slv);
            case STELLAR_ALCHIBA, STELLAR_ALCHIBA_FUSION -> putAlchiba(tsm, skillId, slv);
            case SAVIOR_CIRCLE -> { // the circle and the extra Antares/Algol/Sirius hits come from its stat
                SkillBuffs.giveIndieBuff(chr, skillId, slv);
                putFlagStat(chr.getTemporaryStatManager(), ShineMageCircleOfSaviour, skillId, slv, 0);
            }
            case STELLAR_XI_SIRIUS, STELLAR_XI_SIRIUS_FUSION -> putSirius(skillId, slv);
            case STELLAR_BELLATRIX, STELLAR_BELLATRIX_2 -> {
                // Starlight Link comes from ShineMageButterfly, the caster's own; GMS sends it with the Damage %
                if (tsm == chr.getTemporaryStatManager()) {
                    tsm.putCharacterStatValue(ShineMageButterfly, new Option(1, skillId, SkillData.getSkillInfoById(skillId).getValue(time, slv)));
                    tsm.setNextSetDelay(CAST_SET_DELAY_MS);
                }
                SkillBuffs.giveIndieBuff(chr, skillId, slv, true, 0, 0);
            }
            case APPEAR -> {
                int persist = chr.getSkillStatValue(time, APPEAR_PERSIST);
                // the marking skills' Appear look is the caster's own; GMS sends it with the Final Damage
                if (tsm == chr.getTemporaryStatManager()) {
                    tsm.putCharacterStatValue(ShineMageAppear, SkillBuffs.buffOption(tsm, 1, skillId,
                            SkillData.getSkillInfoById(skillId).getValue(time, slv), persist));
                }
                SkillBuffs.giveIndieBuff(chr, skillId, slv, false, persist, chr.getSkillStatValue(indiePMdR, APPEAR_ENHANCE));
            }
            case PULSE -> tsm.removeAllDebuffs();
            case SHINE -> { // fusion effects always on for time (the client's part)
                var boosted = chr.getSkill(HEXA_SHINE);
                var shineInfo = SkillData.getSkillInfoById(boosted != null ? HEXA_SHINE : skillId);
                tsm.putCharacterStatValue(ShineMageShine, new Option(1, skillId,
                        shineInfo.getValue(time, boosted != null ? boosted.getCurrentLevel() : slv)));
                tsm.sendSetStatPacket();
            }
            case STELLAR_XII_SADALSUUD, STELLAR_XII_SADALSUUD_FUSION -> putHourglass(skillId, slv);
            case SHINE_TREE_OF_STARS_A, SHINE_TREE_OF_STARS_B -> registerExtraSkills(skillId);
            case LINK -> { // mass spell: called for each party member in range, through its own stat manager
                var si = SkillData.getSkillInfoById(skillId);
                Char target = tsm.getChr() != null ? tsm.getChr() : chr;
                target.heal((int) ((long) target.getMaxHP() * si.getValue(hp, slv) / 100));
            }
            case SADALMELIK, SADALMELIK_FUSION -> sadalmelik(skillId, slv);
            case STELLAR_ANTARES, STELLAR_ANTARES_FUSION, SHINE_STELLAR_ANTARES, SHINE_STELLAR_ANTARES_FUSION ->
                    spawnRabbitHole(skillId, slv);
            case STELLAR_ALGOL, STELLAR_ALGOL_FUSION, HEXA_ALGOL, HEXA_ALGOL_FUSION -> putAlgol(skillId, slv);
            case POLE, POLE_2, STELLAR_CANOPUS, STELLAR_CANOPUS_FUSION -> {
                Summon summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setMoveAbility(MoveAbility.Stop);
                chr.getField().spawnSummonAndRemoveOld(summon);
            }
            case STELLAR_IZAR, STELLAR_IZAR_FUSION -> {
                if (fusionOnCooldown(skillId, STELLAR_IZAR_FUSION, STELLAR_IZAR)) {
                    return;
                }
                createIzarBlades(skillId, slv);
            }
            // the cast already paid the base skill's cooldown (SkillConstants.getCorrectCooltimeSkillID), and a cast on
            // cooldown never gets here: asking for it again here refused every fusion
            case STELLAR_FOMALHAUT, STELLAR_FOMALHAUT_FUSION, HEXA_FOMALHAUT, HEXA_FOMALHAUT_FUSION ->
                    putFomalhaut(skillId, slv);
            case FOMALHAUT_CONCH, HEXA_FOMALHAUT_CONCH -> createConches();
            case STELLAR_VEGA, STELLAR_VEGA_FUSION -> putVega(skillId, slv);
            case STARLIGHT -> { // the client cancels it itself while it is on; a second use turns it off too
                if (tsm.hasStat(ShineMageStarlight) && tsm.getOption(ShineMageStarlight).rOption == STARLIGHT) {
                    tsm.removeStatsBySkill(STARLIGHT);
                    tsm.sendResetStatPacket();
                } else if (!tsm.hasStat(ShineMageStarlight)) {
                    tsm.putCharacterStatValue(ShineMageStarlight, new Option(slv, STARLIGHT, 0));
                    tsm.sendSetStatPacket();
                }
            }
        }
    }

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        int skillId = attackInfo.skillId;
        addMark(skillId);
        if (skillId == SADALMELIK || skillId == SADALMELIK_FUSION) {
            sadalmelik(skillId, attackInfo.slv); // in case the cast comes only as an attack
        } else if (skillId == STELLAR_VEGA || skillId == STELLAR_VEGA_FUSION) {
            putVega(skillId, attackInfo.slv); // the Starlit Gust is an attack; the wings come with it
        } else if (skillId == TIME_BINDER) {
            bindMobs(attackInfo);
        } else if (skillId == SADALSUUD_BURST && chr.getTemporaryStatManager().hasStat(ShineMageHourglass)) {
            LogManager.getLogger().info(String.format("[Sia] %s: Sadalsuud burst %d hit %d monsters", chr.getName(),
                    skillId, attackInfo.mobAttackInfo.size()));
            chr.getTemporaryStatManager().removeStat(ShineMageHourglass);
            chr.getTemporaryStatManager().sendResetStatPacket();
        } else if (isFomalhaut(skillId) && !chr.getTemporaryStatManager().hasStat(ConstelHornedWhelk)) {
            // the conches' own hits carry this id too: only a cast well after the last one starts it
            var si = SkillData.getSkillInfoById(skillId);
            int lv = attackInfo.slv > 0 ? attackInfo.slv : chr.getSkillLevel(STELLAR_FOMALHAUT);
            if (si != null && System.currentTimeMillis() - fomalhautCastTime > si.getValue(time, lv) * 1000L + FOMALHAUT_RECAST_GAP_MS) {
                putFomalhaut(skillId, lv);
            }
        }
        super.handleAttack(c, attackInfo);
    }

    // the client swaps in the fusion id itself; that id is not learned, so its cooldown goes on the base skill
    private boolean fusionOnCooldown(int skillId, int fusionId, int baseId) {
        if (skillId != fusionId) {
            return false;
        }
        if (chr.hasSkillOnCooldown(baseId)) {
            return true;
        }
        if (chr.hasSkill(baseId)) {
            chr.setSkillCooldown(baseId, chr.getSkillLevel(baseId)); // hardcode-ok
        }
        return false;
    }

    // Izar: bulletCount blades orbit and home in (bosses first, client side); each hits up to x times
    private void createIzarBlades(int skillId, int slv) {
        var si = SkillData.getSkillInfoById(skillId);
        int lv = slv > 0 ? slv : chr.getSkillLevel(STELLAR_IZAR);
        if (si == null || lv <= 0) {
            return;
        }
        int count = Math.min(IZAR_START.length, Math.max(1, si.getValue(bulletCount, lv)));
        int hits = Math.max(1, si.getValue(x, lv));
        Rect range = si.getFirstRect() != null ? si.getFirstRect() : new Rect(-500, -400, 500, 10);
        List<Integer> targets = pickTargets(chr.getRectAround(range), count);
        List<ForceAtomInfo> atoms = new ArrayList<>();
        ForceAtomEnum fae = ForceAtomEnum.SIA_IZAR_BLADE;
        for (int i = 0; i < count; i++) {
            atoms.add(new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), Util.getRandomInclUpperBound(15, 20),
                    Util.getRandomInclUpperBound(20, 35), Util.getRandomInclUpperBound(30, 70), 810,
                    Util.getCurrentTime(), hits, 0, IZAR_START[i]));
        }
        chr.createForceAtom(new ForceAtom(false, 0, chr.getId(), fae, true, targets, skillId, atoms, new Rect(),
                0, 0, null, 0, chr.getPosition(), 0));
    }

    private static boolean isFomalhaut(int skillId) {
        return skillId == STELLAR_FOMALHAUT || skillId == STELLAR_FOMALHAUT_FUSION
                || skillId == HEXA_FOMALHAUT || skillId == HEXA_FOMALHAUT_FUSION;
    }

    private static boolean isFomalhautFusion(int skillId) {
        return skillId == STELLAR_FOMALHAUT_FUSION || skillId == HEXA_FOMALHAUT_FUSION;
    }

    /**
     * Sirius: the wolf stays for the skill's time and attacks. Its Ignore Defense comes as the howl after it ends (Skill.wz:
     * "When the fusion duration expires, the wolf will let out a howl that buffs you for a set duration"; the howl is
     * 400021144 / 400021146, 6 s). The fusion version's own stat holds while the wolf is out.
     */
    private void putSirius(int skillId, int slv) {
        boolean fusion = skillId == STELLAR_XI_SIRIUS_FUSION;
        Summon wolf = Summon.getSummonBy(chr, skillId, slv);
        // Skill.wz footholdInstallSummoned, as Antares, which GMS spawns with move ability 0
        wolf.setMoveAbility(MoveAbility.Stop);
        chr.getField().spawnSummonAndRemoveOld(wolf);
        cancelHowl();
        if (fusion) {
            giveFusionHowl(slv);
        } else if (wolf.getSummonTerm() > 0) {
            siriusHowl = EventManager.addEvent(() -> howl(wolf, SIRIUS_HOWL, slv), wolf.getSummonTerm());
        }
    }

    // Skill.wz h: the fusion "Grants the Howl buff while the wolf is active", and players see its icon for the wolf's
    // time plus the howl's x seconds with no howl at the end. 400021145 is invisible=1, so the buff goes under the
    // visible Sirius id or the client draws no icon
    void giveFusionHowl(int slv) {
        var fusion = SkillData.getSkillInfoById(STELLAR_XI_SIRIUS_FUSION);
        var sirius = SkillData.getSkillInfoById(STELLAR_XI_SIRIUS);
        if (fusion == null || sirius == null) {
            return;
        }
        int value = fusion.getValue(indieIgnoreMobpdpR, slv);
        int duration = fusion.getValue(time, slv) + sirius.getValue(x, slv);
        if (value <= 0 || duration <= 0) {
            return;
        }
        var tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieIgnoreMobpdpR, new Option(value, STELLAR_XI_SIRIUS, duration));
        tsm.sendSetStatPacket();
    }

    /** The howl has its own summon (Skill.wz 400021144 / 400021146: summoned, stand, attack1, 6 s): it stands where the wolf was. */
    void howl(Summon wolf, int howlId, int slv) {
        siriusHowl = null;
        Field field = chr.getField();
        if (field != null && field == wolf.getField()) {
            Summon howl = Summon.getSummonBy(chr, howlId, slv);
            howl.setPosition(wolf.getPosition().deepCopy());
            howl.setCurFoothold(wolf.getCurFoothold());
            howl.setMoveAbility(wolf.getMoveAbility());
            field.spawnSummonAndRemoveOld(howl);
        }
        giveHowl(howlId, slv);
    }

    void giveHowl(int howlId, int slv) {
        SkillBuffs.giveIndieBuff(chr, howlId, slv);
    }

    // the wolf's extra skill is its howl, which comes only when the wolf's time ends
    @Override
    public boolean registersExtraSkills(int skillId) {
        return skillId == STELLAR_XI_SIRIUS || skillId == STELLAR_XI_SIRIUS_FUSION;
    }

    // the howl is given when the wolf leaves, never on the client's own request
    @Override
    public boolean refusesSkillUse(int skillId) {
        return skillId == SIRIUS_HOWL || skillId == SIRIUS_HOWL_FUSION;
    }

    private void cancelHowl() {
        if (siriusHowl != null) {
            siriusHowl.cancel(false);
            siriusHowl = null;
        }
    }

    // Algol: the lizard walks and dashes on its own; GMS spawns it as WalkSmart with the shoot-object assist type,
    // and the upgraded one hands the client its hit skill through extraSkillInfo.
    // The fusion's lizard is Algol's own lizard for the fusion's time: the client only attacks with a lizard of a skill
    // it has learned, and the fusion ids are never learned (GMS: an Algol lizard of 120 s with the summon time bonus)
    private void putAlgol(int skillId, int slv) {
        boolean fusion = skillId == STELLAR_ALGOL_FUSION || skillId == HEXA_ALGOL_FUSION;
        int lizardId = lizardOf(skillId);
        removeAlgols(lizardId);
        Summon summon = Summon.getSummonByNoCTS(chr, lizardId, slv);
        if (fusion) {
            summon.setSummonTermMs(Summon.withSummonTime(chr, SkillData.getSkillInfoById(skillId).getValue(time, slv)));
        }
        Summon.putSummonStat(chr, summon);
        summon.setMoveAbility(MoveAbility.WalkSmart);
        summon.setAssistType(AssistType.CreateB2BodyRequests);
        chr.getField().spawnSummonAndRemoveOld(summon);
        registerExtraSkills(lizardId);
        if (fusion) {
            // the fusion version is invisible and pairs with Algol (Skill.wz pairskill 182101001): the buff icon is Algol's,
            // as the Antares fusion's is Antares'
            var tsm = chr.getTemporaryStatManager();
            Option icon = new Option(1, STELLAR_ALGOL, summon.getSummonTerm());
            icon.setInMillis(true);
            tsm.putCharacterStatValue(IndieBuffIcon, icon, true);
            tsm.sendSetStatPacket();
        }
    }

    /** The lizard a cast of Algol summons: a fusion summons its plain form's lizard. */
    static int lizardOf(int skillId) {
        return switch (skillId) {
            case STELLAR_ALGOL_FUSION -> STELLAR_ALGOL;
            case HEXA_ALGOL_FUSION -> HEXA_ALGOL;
            default -> skillId;
        };
    }

    private static boolean isAlgol(int skillId) {
        return skillId == STELLAR_ALGOL || skillId == STELLAR_ALGOL_FUSION || skillId == HEXA_ALGOL || skillId == HEXA_ALGOL_FUSION;
    }

    // one lizard at a time, whichever form cast it
    void removeAlgols() {
        removeAlgols(0);
    }

    // the lizard leaves with its summon stat: a new lizard of the same form puts its own in that stat's place, one of
    // another form doesn't, so the old form's stat (and the summon it holds) would stay on the character until its time ran out
    private void removeAlgols(int nextSkillId) {
        Field field = chr.getField();
        if (field == null) {
            return;
        }
        var tsm = chr.getTemporaryStatManager();
        for (Summon s : new ArrayList<>(field.getSummons())) {
            if (s.getChr() == chr && isAlgol(s.getSkillID())) {
                field.removeSummon(s);
                if (s.getSkillID() != nextSkillId) {
                    for (Option held : new ArrayList<>(tsm.getOptions(IndieSummon))) {
                        if (held.summon == s) {
                            tsm.removeIndieStat(IndieSummon, held, false);
                        }
                    }
                }
            }
        }
    }

    // the fusion lizard's icon is Algol's, so ending that icon early sends it away too
    @Override
    public void handleSkillRemove(Char chr, int skillID, Map<CharacterTemporaryStat, Option> removedOptions) {
        if (skillID == STELLAR_ALGOL || skillID == HEXA_ALGOL) {
            removeAlgols();
        }
        super.handleSkillRemove(chr, skillID, removedOptions);
    }

    private void registerExtraSkills(int skillId) {
        var si = SkillData.getSkillInfoById(skillId);
        if (si == null) {
            return;
        }
        List<Integer> extra = new ArrayList<>();
        si.getExtraSkillInfo().forEach(m -> extra.addAll(m.keySet()));
        if (!extra.isEmpty()) {
            chr.write(FieldPacket.registerExtraSkill(chr, skillId, extra));
        }
    }

    // Fomalhaut: the conches spin around her for time sec; the client draws them and attacks from this stat (GMS: n 1, time not stretched)
    private void putFomalhaut(int skillId, int slv) {
        var si = SkillData.getSkillInfoById(skillId);
        int lv = slv > 0 ? slv : chr.getSkillLevel(STELLAR_FOMALHAUT);
        if (si == null || lv <= 0) {
            return;
        }
        var tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(ConstelHornedWhelk, new Option(1, skillId, si.getValue(time, lv)), true);
        tsm.setNextSetDelay(CAST_SET_DELAY_MS);
        tsm.sendSetStatPacket();
        fomalhautCastTime = System.currentTimeMillis();
    }

    // Fomalhaut fusion: w homing conches, each hits up to w2 times
    private void createConches() {
        var tsm = chr.getTemporaryStatManager();
        Option o = tsm.getOption(ConstelHornedWhelk);
        int conchId = o != null && o.rOption == HEXA_FOMALHAUT_FUSION ? HEXA_FOMALHAUT_CONCH : FOMALHAUT_CONCH;
        var si = SkillData.getSkillInfoById(conchId);
        var fusion = SkillData.getSkillInfoById(conchId == HEXA_FOMALHAUT_CONCH ? HEXA_FOMALHAUT : STELLAR_FOMALHAUT);
        int lv = chr.getSkillLevel(STELLAR_FOMALHAUT);
        if (o == null || !isFomalhautFusion(o.rOption) || si == null || fusion == null || lv <= 0) {
            return;
        }
        int count = Math.min(CONCH_START.length, Math.max(1, fusion.getValue(w, lv)));
        int hits = Math.max(1, fusion.getValue(w2, lv));
        Rect range = si.getFirstRect() != null ? si.getFirstRect() : new Rect(-500, -400, 500, 10);
        List<Integer> targets = pickTargets(chr.getRectAround(range), count);
        List<ForceAtomInfo> atoms = new ArrayList<>();
        ForceAtomEnum fae = ForceAtomEnum.SIA_HORNED_CONCH;
        for (int i = 0; i < count; i++) {
            atoms.add(new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), Util.getRandomInclUpperBound(15, 20),
                    Util.getRandomInclUpperBound(20, 35), Util.getRandomInclUpperBound(30, 70),
                    Util.getRandomInclUpperBound(240, 300), Util.getCurrentTime(), hits, 0, CONCH_START[i]));
        }
        chr.createForceAtom(new ForceAtom(false, 0, chr.getId(), fae, true, targets, conchId, atoms, new Rect(),
                0, 0, null, 0, chr.getPosition(), 0));
    }

    // Vega: Starlight Wings for the wings skill's time (not stretched); the client attacks around her with the stat's skill
    private void putVega(int skillId, int slv) {
        int wingsId = skillId == STELLAR_VEGA_FUSION ? VEGA_FUSION_WINGS : VEGA_WINGS;
        var si = SkillData.getSkillInfoById(wingsId);
        int lv = slv > 0 ? slv : chr.getSkillLevel(STELLAR_VEGA);
        if (si == null || lv <= 0) {
            return;
        }
        var tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(ConstelEagle, new Option(1, wingsId, si.getValue(time, lv)), true);
        tsm.sendSetStatPacket();
    }

    // one target per atom: bosses with the most max HP first, then the rest; 0 lets the client pick
    private List<Integer> pickTargets(Rect rect, int count) {
        List<Mob> mobs = new ArrayList<>(chr.getField().getMobsInRect(rect));
        mobs.sort(Comparator.comparing((Mob m) -> !m.isBoss()).thenComparing(Mob::getMaxHp, Comparator.reverseOrder()));
        List<Integer> targets = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            targets.add(mobs.isEmpty() ? 0 : mobs.get(i % mobs.size()).getObjectId());
        }
        return targets;
    }

    /** Astral Magic Guard (passive): y% of a hit goes to MP instead, as Magic Guard does; not for % HP attacks. */
    @Override
    public void handleHit(Client c, InPacket inPacket, net.swordie.ms.client.character.info.HitInfo hitInfo) {
        int lv = chr.getSkillLevel(ASTRAL_MAGIC_GUARD);
        var si = SkillData.getSkillInfoById(ASTRAL_MAGIC_GUARD);
        if (lv > 0 && si != null && hitInfo.fixDamR == 0 && hitInfo.hpDamage > 0
                && chr.getTotalStat(net.swordie.ms.enums.BaseStat.magicGuard) <= 0) {
            int mpDmg = (int) Math.min(Math.max(0, chr.getMP()), (long) hitInfo.hpDamage * si.getValue(y, lv) / 100);
            hitInfo.hpDamage -= mpDmg;
            hitInfo.mpDamage += mpDmg;
        }
        super.handleHit(c, inPacket, hitInfo);
    }

    // Sadalmelik: invincible x sec after casting (the fusion version's x is already 1 higher), damage taken -z% for y sec
    private void sadalmelik(int skillId, int slv) {
        var tsm = chr.getTemporaryStatManager();
        var si = SkillData.getSkillInfoById(skillId);
        int lv = slv > 0 ? slv : chr.getSkillLevel(SADALMELIK);
        if (si == null || lv <= 0 || tsm.hasAOptByCTSAndSkill(ShineMageTrophy, skillId)) {
            return;
        }
        // GMS: the shield (its own id, 2 s) is its own set, then the Trophy with the cast's delay, unstretched
        Option shield = new Option(1, SADALMELIK_SHIELD, SADALMELIK_SHIELD_MS);
        shield.setInMillis(true);
        tsm.putCharacterStatValue(IndieNotDamaged, shield, true);
        tsm.sendSetStatPacket();
        Option trophy = new Option(SADALMELIK_TROPHY_N, skillId, SADALMELIK_TROPHY_MS);
        trophy.setInMillis(true);
        tsm.putCharacterStatValue(ShineMageTrophy, trophy, true);
        tsm.setNextSetDelay(CAST_SET_DELAY_MS);
        tsm.sendSetStatPacket();
    }

    // Antares: up to x rabbit holes stay out; a new one replaces the oldest
    private static final int RABBIT_RECHARGE_SECONDS = 15;
    private java.util.concurrent.ScheduledFuture<?> rabbitRecharge;

    private ScheduledFuture<?> siriusHowl;

    @Override
    public void stopTimers() {
        cancelHowl();
        if (rabbitRecharge != null) {
            rabbitRecharge.cancel(false);
            rabbitRecharge = null;
        }
        super.stopTimers();
    }

    private void spawnRabbitHole(int skillId, int slv) {
        var si = SkillData.getSkillInfoById(skillId);
        useRabbitHoleCharge();
        int max = Math.max(1, si.getValue(x, slv));
        List<Summon> holes = chr.getField().getSummons().stream()
                .filter(s -> s.getChr() == chr && (s.getSkillID() == STELLAR_ANTARES || s.getSkillID() == STELLAR_ANTARES_FUSION
                        || s.getSkillID() == SHINE_STELLAR_ANTARES || s.getSkillID() == SHINE_STELLAR_ANTARES_FUSION))
                .sorted(Comparator.comparingLong(Summon::getSpawnTime))
                .toList();
        for (int i = 0; i <= holes.size() - max; i++) {
            chr.getField().removeSummon(holes.get(i));
        }
        Summon hole = Summon.getSummonBy(chr, skillId, slv);
        hole.setMoveAbility(MoveAbility.Stop);
        chr.getField().spawnSummon(hole);
        if (skillId == STELLAR_ANTARES_FUSION) {
            var tsm = chr.getTemporaryStatManager();
            tsm.putCharacterStatValue(IndieBuffIcon, new Option(1, STELLAR_ANTARES, si.getValue(time, slv)));
            tsm.sendSetStatPacket();
        }
    }

    // Alchiba: the witch hat (ShineMageWitchHat), the fusion's Magic ATT and the Ignore Defense go out in one set, as on GMS
    private void putAlchiba(TemporaryStatManager tsm, int skillId, int slv) {
        var si = SkillData.getSkillInfoById(skillId);
        if (si == null) {
            return;
        }
        int duration = si.getValue(time, slv);
        if (skillId == STELLAR_ALCHIBA_FUSION) {
            tsm.putCharacterStatValue(EMAD, new Option(si.getValue(emad, slv), skillId, duration));
        }
        tsm.putCharacterStatValue(ShineMageWitchHat, new Option(1, skillId, duration));
        if (tsm == chr.getTemporaryStatManager()) {
            SkillBuffs.giveIndieBuff(chr, skillId, slv);
        } else {
            SkillBuffs.giveIndieBuff(tsm, skillId, slv);
        }
    }

    // a flag stat the client draws from (value 1, the skill, its time plus any extra seconds)
    private void putFlagStat(TemporaryStatManager tsm, CharacterTemporaryStat cts, int skillId, int slv, int extraTime) {
        var si = SkillData.getSkillInfoById(skillId);
        if (si == null || tsm == null) {
            return;
        }
        int duration = si.getValue(time, slv) + extraTime;
        if (duration <= 0) {
            return;
        }
        tsm.putCharacterStatValue(cts, new Option(1, skillId, duration));
        tsm.sendSetStatPacket();
    }

    // Sadalsuud: n = explosions (v; the fusion data's v already has +w); the client draws no hourglass while x is 0
    private void putHourglass(int skillId, int slv) {
        var si = SkillData.getSkillInfoById(skillId);
        int lv = slv > 0 ? slv : chr.getSkillLevel(skillId);
        if (si == null || lv <= 0) {
            return;
        }
        Option o = new Option(Math.max(1, si.getValue(v, lv)), skillId, si.getValue(time, lv));
        o.xOption = 1;
        placeHourglass(skillId, si.getValue(time, lv) * 1000); // before the stat: the client checks for it when the stat arrives
        var tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(ShineMageHourglass, o);
        tsm.sendSetStatPacket();
        registerTimedBurst(si);
    }

    // GMS sends an extra skill's place in the main skill's extraSkillInfo, and the client takes its delay from there:
    // the burst then goes off by itself when the hourglass runs out (Skill.wz delay 20000), or on a second press
    private void registerTimedBurst(SkillInfo si) {
        List<ExtraSkillInfo> entries = new ArrayList<>();
        var infos = si.getExtraSkillInfo();
        for (int i = 0; i < infos.size(); i++) {
            for (int extraSkillId : infos.get(i).keySet()) {
                entries.add(new ExtraSkillInfo(extraSkillId, chr.getPosition(), chr.isLeft(), 0, 1).withDataIndex(i));
            }
        }
        if (!entries.isEmpty()) {
            chr.write(FieldPacket.registerExtraSkill(si.getSkillId(), entries));
        }
    }

    // the client draws the hourglass only while she owns an immovable object (see ImmovableObjType.ShineMageHourglass)
    private void placeHourglass(int skillId, int durationMs) {
        Field field = chr.getField();
        if (field == null) {
            return;
        }
        removeHourglass(field);
        field.spawnImmovableObj(ImmovableObj.getByInfo(chr, skillId, chr.getPosition().deepCopy(), durationMs));
    }

    private void removeHourglass(Field field) {
        if (field == null) {
            return;
        }
        field.getImmovableObjs().stream()
                .filter(io -> io.getOwner() == chr && io.getIoType() == ImmovableObj.ImmovableObjType.ShineMageHourglass)
                .toList()
                .forEach(field::removeImmovableObj);
    }

    @Override
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option option) {
        if (cts == ShineMageHourglass) {
            removeHourglass(chr.getField());
        }
        super.handleRemoveCTS(cts, option);
    }

    @Override
    public void onWarp(Field oldField, Field newField) {
        removeHourglass(oldField);
        super.onWarp(oldField, newField);
    }

    // Time Binder: binds every monster it hits for time sec; one already stunned or bound is left alone
    private void bindMobs(AttackInfo attackInfo) {
        var si = SkillData.getSkillInfoById(TIME_BINDER);
        int lv = chr.getSkillLevel(TIME_BINDER);
        if (si == null || lv <= 0 || chr.getField() == null) {
            return;
        }
        int duration = si.getValue(time, lv);
        List<Integer> mobs = new ArrayList<>();
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = chr.getField().getLifeByObjectID(Mob.class, mai.mobId);
            if (mob != null && mob.getHp() > 0 && !mob.getTemporaryStat().hasCurrentMobStat(MobStat.Stun)
                    && !mob.getTemporaryStat().hasCurrentMobStat(MobStat.Freeze)) {
                mobs.add(mob.getObjectId());
            }
        }
        if (!mobs.isEmpty() && duration > 0) {
            DebuffUtil.applyDebuffOnMobs(chr, MobStat.Freeze, new Option(1, TIME_BINDER, duration), mobs);
        }
    }

    private static boolean isAntares(int skillId) {
        return skillId == STELLAR_ANTARES || skillId == SHINE_STELLAR_ANTARES;
    }

    /** Antares charges: one more, up to z; a request without a skill id counts for the Antares she has. */
    public void addRabbitHoleCharge(int skillId) {
        int id = isAntares(skillId) ? skillId
                : skillId > 0 ? 0 : chr.hasSkill(SHINE_STELLAR_ANTARES) ? SHINE_STELLAR_ANTARES : STELLAR_ANTARES;
        var si = id == 0 ? null : SkillData.getSkillInfoById(id);
        int lv = id == 0 ? 0 : chr.getSkillLevel(id);
        if (si == null || lv <= 0) {
            return;
        }
        var tsm = chr.getTemporaryStatManager();
        int have = tsm.hasStat(RabbitStack) ? tsm.getOption(RabbitStack).nOption : 0;
        int max = Math.max(1, si.getValue(z, lv));
        if (have >= max) {
            return;
        }
        tsm.putCharacterStatValue(RabbitStack, new Option(have + 1, id, 0));
        tsm.sendSetStatPacket();
        if (rabbitRecharge != null) {
            rabbitRecharge.cancel(false);
            rabbitRecharge = null;
        }
        if (have + 1 < max) {
            scheduleRabbitRecharge(id);
        }
    }

    @Override
    public void fillStacksOnWaitingRoomEntry() {
        super.fillStacksOnWaitingRoomEntry();
        int id = chr.hasSkill(SHINE_STELLAR_ANTARES) ? SHINE_STELLAR_ANTARES : STELLAR_ANTARES;
        if (!chr.hasSkill(id)) {
            return;
        }
        if (rabbitRecharge != null) {
            rabbitRecharge.cancel(false);
            rabbitRecharge = null;
        }
        var tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(RabbitStack, new Option(Math.max(1, chr.getSkillStatValue(z, id)), id, 0));
        tsm.sendSetStatPacket();
    }

    // the client asks for each charge itself after 10 s; this is only the backstop if its request never comes
    private void scheduleRabbitRecharge(int skillId) {
        if (rabbitRecharge != null && !rabbitRecharge.isDone()) {
            return;
        }
        rabbitRecharge = EventManager.addEvent(() -> {
            rabbitRecharge = null;
            if (chr.getField() != null && chr.getClient() != null) {
                addRabbitHoleCharge(skillId);
            }
        }, RABBIT_RECHARGE_SECONDS, TimeUnit.SECONDS);
    }

    // a rabbit hole uses one charge; the client starts recharging it
    private void useRabbitHoleCharge() {
        var tsm = chr.getTemporaryStatManager();
        Option o = tsm.hasStat(RabbitStack) ? tsm.getOption(RabbitStack) : null;
        int id = o != null ? o.rOption : chr.hasSkill(SHINE_STELLAR_ANTARES) ? SHINE_STELLAR_ANTARES : STELLAR_ANTARES;
        var si = SkillData.getSkillInfoById(id);
        int lv = chr.getSkillLevel(id);
        if (si == null || lv <= 0) {
            return;
        }
        // no stat yet means full charges
        int have = o != null ? o.nOption : Math.max(1, si.getValue(z, lv));
        if (have <= 0) {
            return;
        }
        tsm.putCharacterStatValue(RabbitStack, new Option(have - 1, id, 0));
        tsm.sendSetStatPacket();
        scheduleRabbitRecharge(id);
    }

    // Fomalhaut's conches attack with its id while ConstelHornedWhelk is on
    private boolean isConchHit(int skillId, SkillUseSource source) {
        return isFomalhaut(skillId) && source == SkillUseSource.AttackUseRequest
                && chr.getTemporaryStatManager().hasStat(ConstelHornedWhelk);
    }

    // the cast already set the cooldown
    @Override
    public BypassCooldownCheckType canBypassCooldownCheck(int skillId, AttackInfo attackInfo, SkillUseInfo sui,
                                                          SkillUseSource source) {
        if (isConchHit(skillId, source)) {
            return BypassCheckAndCooldown;
        }
        return super.canBypassCooldownCheck(skillId, attackInfo, sui, source);
    }

    // the cast paid: GMS takes no MP for the conches' hits
    @Override
    public int alterMpCon(int mpCon, int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (isConchHit(skillId, source)) {
            return 0;
        }
        return super.alterMpCon(mpCon, skillId, slv, attackInfo, sui, source);
    }

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        chr.getAvatarData().getCharacterStat().setPosMap(START_FIELD);
    }

    /** A character made outside the tutorial (the bots, the test command) starts at its 1st job. */
    public static void startAtFirstJob(Char chr) {
        new SiaAstelle(chr).setFirstJobCreationStats(chr, JobEnum.SIA_ASTELLE_1.getJobId(), 4, 4, 25, 4);
    }

    @Override
    public void handleLevelUp() {
        super.handleLevelUp();
        advanceByLevel(JobEnum.SIA_ASTELLE_1.getJobId(), JobEnum.SIA_ASTELLE_2.getJobId(), JobEnum.SIA_ASTELLE_3.getJobId(),
                JobEnum.SIA_ASTELLE_4.getJobId());
    }
}
