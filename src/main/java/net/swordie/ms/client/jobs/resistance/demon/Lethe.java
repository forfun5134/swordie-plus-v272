package net.swordie.ms.client.jobs.resistance.demon;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.JobPathModule;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SecondAtomInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.adventurer.archer.AdventurerMark;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.Summoned;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.enums.UiStatusBarType;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.AntiMagicShell;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.Booster;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.DemonMageChainCommand;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.DemonMageCommandSummonStorm;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.DemonMageLinkSkill;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.DemonMageScatter;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.DemonMageSummonAttackStop;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieBuffIcon;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieDamR;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieFloating;

/**
 * Lethe (19000, 19200-19212), new in v272: job ids, creation, the advancement path and the skill ids, all from the
 * v272 game data; the start map, the creation stats and the items of each advancement are as GMS gives them. The
 * vassal summons (Fel, the Vargr, the Dread Knights, the Assize imps) enter the field with the values GMS sends; where
 * they stand is the server's choice, except for the Vargr, whose three spots the client sends.
 */
public class Lethe extends Job {
    public static final int COVENANT = 190000000;
    public static final int EVER_BURNING_EMBER = 190001005;
    public static final int SENESCHALS_SUMMONS = 190001006;
    public static final int CELERITY = 192000006;
    public static final int RESILIENCE = 192000007;
    public static final int BECKON_FEL = 192001000;
    public static final int BECKON_FEL_2 = 192001001;
    public static final int BECKON_FEL_3 = 192001002;
    public static final int SURFEIT = 192001003;
    public static final int TELEPORT = 192001004;
    public static final int ASCEND = 192001005;
    public static final int FEALTY = 192100006;
    public static final int PHYSICAL_TRAINING = 192100007;
    public static final int RESOLUTION = 192100008;
    public static final int POISE = 192100009;
    public static final int BECKON_VARGR = 192101000;
    public static final int BECKON_VARGR_2 = 192101001;
    public static final int BECKON_VARGR_3 = 192101002;
    public static final int HALT = 192101003;
    public static final int SPUR = 192101004;
    public static final int ARCANE_DOMINION = 192101005;
    public static final int FORWARD = 192101010;
    public static final int SPUR_2 = 192101011;
    public static final int ASSIZE = 192110001;
    public static final int EDICT_FEL_STORM = 192110005;
    public static final int SOVEREIGN_STEP = 192110007;
    public static final int LORDLY_WISDOM = 192110010;
    public static final int ARCANE_TRIBUTE = 192110011;
    public static final int BECKON_DREAD_KNIGHT = 192111000;
    public static final int ASSIZE_2 = 192111002;
    public static final int ASSIZE_3 = 192111003;
    public static final int ASSIZE_4 = 192111004;
    public static final int PROSCRIBE = 192111006;
    public static final int LEVITATE = 192111008;
    public static final int FORTIFY = 192111009;
    public static final int SALLY = 192111012;
    public static final int BECKON_DREAD_KNIGHT_II = 192120000;
    public static final int BECKON_DREAD_KNIGHT_II_2 = 192120001;
    public static final int MAJEURE = 192120002;
    public static final int FIDELITY = 192120008;
    public static final int RATIFY = 192120011;
    public static final int ROYAL_PREROGATIVE = 192120012;
    public static final int SOVEREIGN_SUPREMACY = 192120013;
    public static final int BECKON_VARGR_REINFORCE = 192120031;
    public static final int BECKON_VARGR_GUARDBREAK = 192120032;
    public static final int BECKON_VARGR_SPREAD = 192120033;
    public static final int BECKON_DREAD_KNIGHT_REINFORCE = 192120034;
    public static final int BECKON_DREAD_KNIGHT_GUARDBREAK = 192120035;
    public static final int BECKON_DREAD_KNIGHT_SPREAD = 192120036;
    public static final int EDICT_REINFORCE = 192120037;
    public static final int EDICT_GUARDBREAK = 192120038;
    public static final int EDICT_BOSS_RUSH = 192120039;
    public static final int MAJEURE_2 = 192121003;
    public static final int EDICT_DREAD_ADVANCE = 192121004;
    public static final int EDICT_DREAD_ADVANCE_2 = 192121005;
    public static final int EDICT_RAMPAGE = 192121006;
    public static final int EDICT_RAMPAGE_2 = 192121007;
    public static final int WARLORD_OF_TYNERUM = 192121009;
    public static final int DEMONS_WILL = 192121010;
    public static final int MAJEURE_3 = 192121014;
    public static final int TYNERAN_GRIT = 192121041;
    public static final int NULLIFICATION = 192121042;
    public static final int DOMINUS_FEL_TEMPEST = 192121043;
    public static final int HEXA_ASSIZE = 192140000;
    public static final int HEXA_EDICT_FELL_STORM = 192140004;
    public static final int HEXA_BECKON_DREAD_KNIGHT = 192140011;
    public static final int HEXA_BECKON_DREAD_KNIGHT_2 = 192140012;
    public static final int OATH_INCARNATE = 192140016;
    public static final int HEXA_ASSIZE_2 = 192141001;
    public static final int HEXA_ASSIZE_3 = 192141002;
    public static final int HEXA_ASSIZE_4 = 192141003;
    public static final int HEXA_BECKON_VARGR = 192141005;
    public static final int HEXA_BECKON_VARGR_2 = 192141006;
    public static final int HEXA_BECKON_VARGR_3 = 192141007;
    public static final int HEXA_EDICT_RAMPAGE = 192141008;
    public static final int HEXA_EDICT_RAMPAGE_2 = 192141009;
    public static final int HEXA_BECKON_DREAD_KNIGHT_3 = 192141010;
    public static final int HEXA_EDICT_DREAD_ADVANCE = 192141013;
    public static final int HEXA_EDICT_DREAD_ADVANCE_2 = 192141014;
    public static final int HEXA_MAJEURE = 192141015;
    public static final int OATH_INCARNATE_2 = 192141017;
    public static final int OATH_INCARNATE_3 = 192141018;
    public static final int HEXA_MAJEURE_2 = 192141019;
    public static final int DOMINUS_EYE_OF_ETERNITY = 192141500;
    public static final int DOMINUS_EYE_OF_ETERNITY_2 = 192141501;
    public static final int SOVEREIGN_EVERLASTING = 192141502;
    public static final int SOVEREIGN_EVERLASTING_2 = 192141503;
    public static final int DEVOURING_SHADOW = 192141504;
    public static final int DEVOURING_SHADOW_2 = 192141505;
    public static final int DOMINUS_DREAD_ONSLAUGHT = 400021168;
    public static final int DOMINUS_PACK_UNITED = 400021169;
    public static final int DOMINUS_AZRATH = 400021170;
    public static final int CHAINS_OF_COMMAND = 400021171;
    public static final int CHAINS_OF_COMMAND_FINAL_OATH = 400021172;
    public static final int CHAINS_OF_COMMAND_2 = 400021173;
    public static final int CHAINS_OF_COMMAND_3 = 400021174;
    public static final int DOMINUS_AZRATH_2 = 400021175;

    private static final int INTRO_MAP = 993299700;
    private static final int START_MP = 5;
    public static final int FIRST_QUILL = 1726010;
    public static final int PLAYED_FIRST_QUILL = 1726000;
    private static final int FIRST_WEAPON = 1216036;
    private static final int FIRST_JOB_POTION = 2000059;
    private static final int FIRST_JOB_POTION_COUNT = 100;

    private static final List<Integer> FELS = List.of(BECKON_FEL, BECKON_FEL_2, BECKON_FEL_3);
    private static final List<Integer> VARGR = List.of(BECKON_VARGR, BECKON_VARGR_2, BECKON_VARGR_3);
    private static final List<Integer> DREAD_KNIGHTS_II = List.of(BECKON_DREAD_KNIGHT_II, BECKON_DREAD_KNIGHT_II_2);
    private static final List<Integer> ASSIZE_IMPS = List.of(ASSIZE_2, ASSIZE_3, ASSIZE_4);
    private static final List<Integer> HEXA_VARGR = List.of(HEXA_BECKON_VARGR, HEXA_BECKON_VARGR_2, HEXA_BECKON_VARGR_3);
    private static final List<Integer> HEXA_DREAD_KNIGHTS_II = List.of(HEXA_BECKON_DREAD_KNIGHT, HEXA_BECKON_DREAD_KNIGHT_2);
    private static final List<Integer> HEXA_ASSIZE_IMPS = List.of(HEXA_ASSIZE_2, HEXA_ASSIZE_3, HEXA_ASSIZE_4);
    private static final List<Integer> ALL_VARGR = List.of(BECKON_VARGR, BECKON_VARGR_2, BECKON_VARGR_3,
            HEXA_BECKON_VARGR, HEXA_BECKON_VARGR_2, HEXA_BECKON_VARGR_3);
    private static final List<Integer> ALL_DREAD_KNIGHTS = List.of(BECKON_DREAD_KNIGHT, BECKON_DREAD_KNIGHT_II,
            BECKON_DREAD_KNIGHT_II_2, HEXA_BECKON_DREAD_KNIGHT_3, HEXA_BECKON_DREAD_KNIGHT, HEXA_BECKON_DREAD_KNIGHT_2);
    private static final List<Integer> DOMINUS_STEPS = List.of(DOMINUS_DREAD_ONSLAUGHT, DOMINUS_PACK_UNITED,
            DOMINUS_AZRATH);
    private static final Map<Integer, Integer> VASSAL_KINDS = Map.ofEntries(
            Map.entry(BECKON_FEL, AssizeMarks.IMP), Map.entry(BECKON_FEL_2, AssizeMarks.IMP), Map.entry(BECKON_FEL_3, AssizeMarks.IMP),
            Map.entry(ASSIZE_2, AssizeMarks.IMP), Map.entry(ASSIZE_3, AssizeMarks.IMP), Map.entry(ASSIZE_4, AssizeMarks.IMP),
            Map.entry(HEXA_ASSIZE_2, AssizeMarks.IMP), Map.entry(HEXA_ASSIZE_3, AssizeMarks.IMP), Map.entry(HEXA_ASSIZE_4, AssizeMarks.IMP),
            Map.entry(BECKON_VARGR, AssizeMarks.VARGR), Map.entry(BECKON_VARGR_2, AssizeMarks.VARGR), Map.entry(BECKON_VARGR_3, AssizeMarks.VARGR),
            Map.entry(HEXA_BECKON_VARGR, AssizeMarks.VARGR), Map.entry(HEXA_BECKON_VARGR_2, AssizeMarks.VARGR),
            Map.entry(HEXA_BECKON_VARGR_3, AssizeMarks.VARGR),
            Map.entry(BECKON_DREAD_KNIGHT, AssizeMarks.DREAD_KNIGHT), Map.entry(BECKON_DREAD_KNIGHT_II, AssizeMarks.DREAD_KNIGHT),
            Map.entry(BECKON_DREAD_KNIGHT_II_2, AssizeMarks.DREAD_KNIGHT), Map.entry(HEXA_BECKON_DREAD_KNIGHT, AssizeMarks.DREAD_KNIGHT),
            Map.entry(HEXA_BECKON_DREAD_KNIGHT_2, AssizeMarks.DREAD_KNIGHT), Map.entry(HEXA_BECKON_DREAD_KNIGHT_3, AssizeMarks.DREAD_KNIGHT));
    private static final Map<Integer, Integer> COMMAND_KINDS = Map.of(
            EDICT_FEL_STORM, AssizeMarks.IMP, HEXA_EDICT_FELL_STORM, AssizeMarks.IMP,
            EDICT_RAMPAGE_2, AssizeMarks.VARGR, HEXA_EDICT_RAMPAGE_2, AssizeMarks.VARGR, DOMINUS_PACK_UNITED, AssizeMarks.VARGR,
            EDICT_DREAD_ADVANCE_2, AssizeMarks.DREAD_KNIGHT, HEXA_EDICT_DREAD_ADVANCE_2, AssizeMarks.DREAD_KNIGHT,
            DOMINUS_DREAD_ONSLAUGHT, AssizeMarks.DREAD_KNIGHT,
            DOMINUS_AZRATH, AssizeMarks.AZRATH, DOMINUS_AZRATH_2, AssizeMarks.AZRATH);
    private static final List<Integer> EDICTS = List.of(EDICT_DREAD_ADVANCE, EDICT_RAMPAGE, HEXA_EDICT_RAMPAGE,
            HEXA_EDICT_DREAD_ADVANCE);
    private static final int[] CHAIN_STEP_ENTRY = {1, 0, 0, 1};
    private static final Supplier<Map<Integer, Integer>> ACTION_MS = DataTable.cached("skill-action-times",
            t -> t.rows().stream().collect(Collectors.toUnmodifiableMap(r -> r.i("skill"), r -> r.i("ms"))));
    private static final int[] FEL_DX = {-36, 130, -130};
    private static final int FEL_DY = -40;
    private static final int DREAD_KNIGHT_II_DX = 220;
    private static final int IMP_DX = 60;
    private static final int GROUND_SEARCH_UP = 10;
    private static final int CHAIN_STEPS = 4;
    private static final int COVENANT_CHECK_SLACK_MS = 1000;
    private static final int SECOND_MS = 1000;
    private static final int EDICT_EXTRA_VALUE = 3;

    private final AssizeMarks marks = new AssizeMarks();
    private ScheduledFuture<?> covenantCheck;
    private int nextImp;
    private long chainsUntil;
    private long empoweredUntil;
    private final Map<Integer, Long> oathReadyAt = new HashMap<>();

    public Lethe(Char chr) {
        super(chr);
    }

    /** The WZ-hidden active Majeure still needs a learned record for the client's key-binding UI. */
    public static void synchronizeMajeure(Char chr, boolean sendPacket) {
        if (!JobConstants.isLethe(chr.getJob())) {
            return;
        }
        Skill passive = chr.getSkill(MAJEURE);
        int level = passive == null ? 0 : Math.max(0, passive.getCurrentLevel());
        Skill active = chr.getSkill(MAJEURE_2);
        if (active == null && level == 0 || active != null && active.getCurrentLevel() == level) {
            return;
        }
        Skill updated = SkillData.getSkillDeepCopyById(MAJEURE_2);
        if (updated == null) {
            return;
        }
        updated.setCurrentLevel(Math.min(level, updated.getMaxLevel()));
        chr.addSkill(updated);
        if (sendPacket) {
            chr.write(WvsContext.changeSkillRecordResult(updated));
        }
    }

    @Override
    public void stopTimers() {
        if (covenantCheck != null) {
            covenantCheck.cancel(false);
            covenantCheck = null;
        }
        super.stopTimers();
    }

    /** GMS resets Covenant at the death, before the summons leave (Quanah Lethe.txt 18:05:51.150). */
    @Override
    public void handleDeath() {
        if (covenantCheck != null) {
            covenantCheck.cancel(false);
            covenantCheck = null;
        }
        chr.getTemporaryStatManager().removeStat(DemonMageLinkSkill);
    }

    @Override
    public void handleRevive() {
        covenant();
        super.handleRevive();
    }

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        // GMS sends the vassals' Majeure before the cast's own stats
        if (skillId == DOMINUS_EYE_OF_ETERNITY && chr.getField() != null) {
            eyeOfEternity(tsm, slv);
        }
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null || chr.getField() == null) {
            return;
        }
        switch (skillId) {
            case BECKON_FEL -> {
                List<Integer> order = IntStream.range(0, FELS.size()).boxed().collect(Collectors.toList());
                Collections.shuffle(order, Util.random);
                for (int i : order) {
                    beckon(FELS.get(i), slv, MoveAbility.Fly, offset(FEL_DX[i], FEL_DY), false);
                    if (FELS.get(i) == skillId) {
                        vassalIcon(tsm, skillId, false);
                    }
                }
            }
            case BECKON_VARGR -> beckonVargr(tsm, VARGR, slv, si, skillUseInfo);
            case HEXA_BECKON_VARGR -> beckonVargr(tsm, HEXA_VARGR, slv, si, skillUseInfo);
            case HEXA_BECKON_DREAD_KNIGHT_3 -> {
                beckon(skillId, slv, MoveAbility.Fly, offset(si.getValue(SkillStat.x, slv), 0), false);
                vassalIcon(tsm, skillId, false);
                beckon(HEXA_DREAD_KNIGHTS_II.get(0), slv, MoveAbility.Fly, offset(-DREAD_KNIGHT_II_DX, 0), false);
                beckon(HEXA_DREAD_KNIGHTS_II.get(1), slv, MoveAbility.Fly, offset(DREAD_KNIGHT_II_DX, 0), false);
            }
            case BECKON_DREAD_KNIGHT -> {
                beckon(skillId, slv, MoveAbility.Fly, offset(si.getValue(SkillStat.x, slv), 0), false);
                vassalIcon(tsm, skillId, false);
                int second = chr.getSkillLevel(BECKON_DREAD_KNIGHT_II);
                if (second > 0) {
                    beckon(DREAD_KNIGHTS_II.get(0), second, MoveAbility.Fly, offset(-DREAD_KNIGHT_II_DX, 0), false);
                    beckon(DREAD_KNIGHTS_II.get(1), second, MoveAbility.Fly, offset(DREAD_KNIGHT_II_DX, 0), false);
                }
            }
            case ARCANE_DOMINION -> {
                tsm.putCharacterStatValue(Booster, new Option(si.getValue(SkillStat.x, slv), skillId,
                        si.getValue(SkillStat.time, slv)));
                tsm.sendSetStatPacket();
            }
            case LEVITATE -> {
                tsm.putCharacterStatValue(IndieFloating, inMillis(new Option(1, skillId,
                        si.getValue(SkillStat.time, slv))));
                tsm.sendSetStatPacket();
            }
            case DOMINUS_FEL_TEMPEST -> {
                tsm.putCharacterStatValue(IndieBuffIcon,
                        new Option(1, skillId, si.getValue(SkillStat.time, slv)), false);
                tsm.sendSetStatPacket();
            }
            case CHAINS_OF_COMMAND -> {
                int ms = si.getValue(SkillStat.time, slv) * 1000;
                chainsUntil = Util.getCurrentTimeLong() + ms;
                int icon = si.getValue(SkillStat.s3, slv);
                if (icon > 0) {
                    Option oath = inMillis(new Option(icon, CHAINS_OF_COMMAND, ms));
                    oath.indieValues2.putAll(oathCounts(chr.getSkillLevel(DOMINUS_EYE_OF_ETERNITY) > 0));
                    tsm.putCharacterStatValue(IndieBuffIcon, oath, true);
                }
                int damR = si.getValue(SkillStat.indieDamR, slv);
                if (damR > 0) {
                    putChainsDamage(tsm, damR, ms);
                }
                tsm.putCharacterStatValue(DemonMageChainCommand, inMillis(new Option(1, CHAINS_OF_COMMAND, ms)));
                tsm.sendSetStatPacket();
            }
            case EDICT_DREAD_ADVANCE -> command(skillId, EDICT_DREAD_ADVANCE_2, ALL_DREAD_KNIGHTS);
            case HEXA_EDICT_DREAD_ADVANCE -> command(skillId, HEXA_EDICT_DREAD_ADVANCE_2, ALL_DREAD_KNIGHTS);
            case EDICT_RAMPAGE -> command(skillId, EDICT_RAMPAGE_2, ALL_VARGR);
            case HEXA_EDICT_RAMPAGE -> command(skillId, HEXA_EDICT_RAMPAGE_2, ALL_VARGR);
            case SPUR -> empowerVassals(si.getValue(SkillStat.time, slv) * SECOND_MS);
            case MAJEURE_2, HEXA_MAJEURE -> {
                empowerVassals(si.getValue(SkillStat.time, slv) * SECOND_MS, skillId == HEXA_MAJEURE);
                sustainVassals(tsm, si.getValue(SkillStat.v, slv) * SECOND_MS,
                        si.getValue(SkillStat.v2, slv) * SECOND_MS, false);
            }
            case SURFEIT -> sustainVassals(tsm, si.getValue(SkillStat.v, slv) * SECOND_MS,
                    si.getValue(SkillStat.v2, slv) * SECOND_MS, true);
            case HALT -> {
                tsm.putCharacterStatValue(DemonMageSummonAttackStop, new Option(1, HALT, 0));
                tsm.sendSetStatPacket();
            }
            case FORWARD -> {
                tsm.removeStat(DemonMageSummonAttackStop);
                tsm.sendResetStatPacket();
            }
            case SALLY -> {
                targetVassals(0);
                if (tsm.hasStat(DemonMageScatter)) {
                    tsm.removeStat(DemonMageScatter);
                    tsm.sendResetStatPacket();
                } else {
                    tsm.putCharacterStatValue(DemonMageScatter, new Option(1, SALLY, 0));
                    tsm.sendSetStatPacket();
                }
            }
            case PROSCRIBE -> {
                if (!skillUseInfo.mobIds.isEmpty()) {
                    int mobObjectId = skillUseInfo.mobIds.get(0);
                    chr.write(UserLocal.setTimedMobAdvMark(PROSCRIBE, mobObjectId, 0));
                    targetVassals(mobObjectId);
                }
            }
            case FORTIFY -> {
                tsm.putCharacterStatValue(AntiMagicShell, fortifyShield(si.getValue(SkillStat.y, slv)));
                tsm.sendSetStatPacket();
            }
            case EDICT_FEL_STORM -> felStormCast(tsm, si.getValue(SkillStat.x, slv));
            default -> {
            }
        }
        if (DOMINUS_STEPS.contains(skillId)) {
            int actionMs = ACTION_MS.get().getOrDefault(skillId, 0);
            empowerVassals((int) Math.max(0, empoweredUntil - Util.getCurrentTimeLong()) + actionMs);
            sustainVassals(tsm, actionMs, Integer.MAX_VALUE, false);
            stepChains(tsm, skillId);
        }
    }

    private void beckonVargr(TemporaryStatManager tsm, List<Integer> vargr, int slv, SkillInfo si, SkillUseInfo skillUseInfo) {
        int spacing = si.getValue(SkillStat.x, slv);
        for (int i = 0; i < vargr.size(); i++) {
            Position spot = i < skillUseInfo.positions.size() ? skillUseInfo.positions.get(i).deepCopy()
                    : offset(spacing * (i - 1), 0);
            beckon(vargr.get(i), slv, MoveAbility.WalkAcrossFootHold, spot, true);
            if (i == 0) {
                vassalIcon(tsm, vargr.get(i), false);
            }
        }
    }

    private void eyeOfEternity(TemporaryStatManager tsm, int slv) {
        SkillInfo eye = SkillData.getSkillInfoById(DOMINUS_EYE_OF_ETERNITY);
        SkillInfo majeure = SkillData.getSkillInfoById(MAJEURE);
        int majeureLevel = chr.getSkillLevel(MAJEURE);
        if (eye == null) {
            return;
        }
        empowerVassals(eye.getValue(SkillStat.x, slv) * SECOND_MS);
        if (majeure != null && majeureLevel > 0) {
            sustainVassals(tsm, majeure.getValue(SkillStat.v, majeureLevel) * SECOND_MS,
                    majeure.getValue(SkillStat.v2, majeureLevel) * SECOND_MS, false);
        }
    }

    private void eyeOfEternityWave() {
        SkillInfo eye = SkillData.getSkillInfoById(DOMINUS_EYE_OF_ETERNITY);
        int slv = chr.getSkillLevel(DOMINUS_EYE_OF_ETERNITY);
        if (eye == null || slv <= 0) {
            return;
        }
        sendEmpower(false, eye.getValue(SkillStat.x, slv) * SECOND_MS);
    }

    /** The attacks the oath's icon counts down: each Dominus skill's, and Eye of Eternity's once it is learned. */
    static Map<Integer, Integer> oathCounts(boolean eyeOfEternity) {
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        for (int dominus : DOMINUS_STEPS) {
            counts.put(dominus, waves(dominus, SkillStat.dummyStr));
        }
        counts.put(DOMINUS_AZRATH_2, waves(DOMINUS_AZRATH, SkillStat.dummyStr4));
        if (eyeOfEternity) {
            counts.put(DOMINUS_EYE_OF_ETERNITY, waves(DOMINUS_EYE_OF_ETERNITY, SkillStat.dummyStr));
            counts.put(DOMINUS_EYE_OF_ETERNITY_2, waves(DOMINUS_EYE_OF_ETERNITY, SkillStat.dummyStr4));
        }
        return counts;
    }

    private static int waves(int skillId, SkillStat stat) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        return si == null ? 0 : si.getValue(stat, 1);
    }

    /**
     * Covenant: its damage stat is on while a summon of the character is out, as GMS sets and resets it. The stat is
     * looked at again when the summon that lasts longest is due to leave.
     */
    private void covenant() {
        int level = chr.getSkillLevel(COVENANT);
        SkillInfo si = SkillData.getSkillInfoById(COVENANT);
        if (level <= 0 || si == null || chr.getField() == null) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        long now = Util.getCurrentTimeLong();
        long lastLeaves = chr.getField().getSummons().stream().filter(s -> s.getChr() == chr)
                .mapToLong(s -> s.getSpawnTime() + s.getSummonTerm()).max().orElse(0);
        if (lastLeaves > 0) {
            if (!tsm.hasStat(DemonMageLinkSkill)) {
                tsm.putCharacterStatValue(DemonMageLinkSkill, new Option(si.getValue(SkillStat.x, level), COVENANT, 0));
                tsm.sendSetStatPacket();
            }
            if (covenantCheck != null) {
                covenantCheck.cancel(false);
            }
            covenantCheck = EventManager.addEvent(this::covenant, Math.max(0, lastLeaves - now) + COVENANT_CHECK_SLACK_MS);
        } else if (tsm.hasStat(DemonMageLinkSkill)) {
            tsm.removeStat(DemonMageLinkSkill);
            tsm.sendResetStatPacket();
        }
    }

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        super.handleAttack(c, attackInfo);
        if (chr.getField() == null) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int skillId = attackInfo.skillId;
        boolean stormCalled = false;
        if (skillId == DOMINUS_EYE_OF_ETERNITY || skillId == DOMINUS_EYE_OF_ETERNITY_2) {
            eyeOfEternityWave();
        }
        countDominusWave(tsm, skillId);
        int slv = chr.getSkillLevel(ASSIZE);
        SkillInfo si = SkillData.getSkillInfoById(ASSIZE);
        if (slv <= 0 || si == null || attackInfo.mobAttackInfo.isEmpty()) {
            return;
        }
        Integer vassal = VASSAL_KINDS.get(skillId);
        Integer command = COMMAND_KINDS.get(skillId);
        if (vassal == null && command == null && skillId != ASSIZE) {
            return;
        }
        long now = Util.getCurrentTimeLong();
        int chargeChance = si.getValue(SkillStat.s, slv);
        List<Mob> charged = new ArrayList<>();
        boolean marked = false;
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            if (mai.mob == null || mai.mobDies) {
                continue;
            }
            marked = true;
            int mobObjectId = mai.mob.getObjectId();
            if (vassal != null) {
                if (marks.mark(mobObjectId, vassal, mai.hitDelay, now) && Util.succeedProp(chargeChance)) {
                    charged.add(mai.mob);
                }
            } else if (command != null) {
                if (marks.stack(mobObjectId, command, mai.hitDelay, now) && Util.succeedProp(chargeChance)) {
                    marks.consume(mobObjectId, command);
                    charged.add(mai.mob);
                }
            } else {
                marks.touch(mobObjectId, now);
            }
        }
        if (marked) {
            chr.write(UserLocal.mobAdvMark(AdventurerMark.vassals(ASSIZE, marks.entries(now))));
        }
        boolean tempest = tsm.getOptByCTSAndSkill(IndieBuffIcon, DOMINUS_FEL_TEMPEST) != null;
        SkillInfo tempestInfo = SkillData.getSkillInfoById(DOMINUS_FEL_TEMPEST);
        if (vassal != null && isVassal(skillId)) {
            int chance = si.getValue(SkillStat.prop, slv);
            if (tempest && tempestInfo != null) {
                chance += tempestInfo.getValue(SkillStat.prop, 1);
            }
            int most = si.getValue(SkillStat.dummyStr6, slv);
            long out = chr.getField().getSummons().stream()
                    .filter(s -> s.getChr() == chr && isImp(s.getSkillID())).count();
            if ((most <= 0 || out < most) && Util.succeedProp(chance)) {
                int hexaLevel = chr.getSkillLevel(HEXA_ASSIZE);
                List<Integer> imps = hexaLevel > 0 ? HEXA_ASSIZE_IMPS : ASSIZE_IMPS;
                int imp = imps.get(nextImp++ % imps.size());
                beckon(imp, hexaLevel > 0 ? hexaLevel : slv, MoveAbility.Fly,
                        offset(chr.isLeft() ? -IMP_DX : IMP_DX, FEL_DY), false);
                covenant();
                stormCalled = countImp(tsm, false);
            }
        }
        if (!charged.isEmpty()) {
            chargeImps(charged, si, slv, tempest && tempestInfo != null ? tempestInfo.getValue(SkillStat.x, 1) : 0);
            countImp(tsm, stormCalled);
        }
    }

    /** A skill whose data names itself as its extra skill (Edict: Fel Storm) is ordered by a count, never by its own hit. */
    @Override
    public boolean registersExtraSkills(int skillId) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        return si != null && si.getExtraSkillInfo().stream().anyMatch(extras -> extras.containsKey(skillId));
    }

    /**
     * Charging imps, one per marked mob (Dominus: Fel Tempest adds its x more): the shape is one of the skill's
     * shapes at random, the turn anywhere in the data's range. Where an imp starts around its mob is the server's
     * choice here (GMS starts it inside the mob's body).
     */
    private void chargeImps(List<Mob> targets, SkillInfo assize, int slv, int extraPerMob) {
        List<SecondAtomInfo> infos = assize.getSecondAtomInfos();
        if (infos.isEmpty() || infos.get(0).getCustomList().isEmpty()) {
            return;
        }
        SecondAtomInfo sai = infos.get(0);
        int halfTurn = SkillData.getSecondAtomRandRotate(ASSIZE) / 2;
        int reach = assize.getValue(SkillStat.u, slv);
        int hits = assize.getValue(SkillStat.mobCount, slv);
        List<SecondAtom> atoms = new ArrayList<>();
        for (Mob mob : targets) {
            for (int i = 0; i <= extraPerMob; i++) {
                int turn = halfTurn <= 0 ? 0 : Util.getRandom(-halfTurn, halfTurn - 1);
                Position from = new Position(mob.getPosition().getX() + Util.getRandom(-reach, reach),
                        mob.getPosition().getY() - Util.getRandom(0, reach));
                atoms.add(new SecondAtom(chr.getNewSecondAtomKey(), Util.getRandomFromCollection(sai.getCustomList()),
                        i, chr.getId(), mob.getObjectId(), ASSIZE, sai.getCreateDelay(), sai.getEnableDelay(), turn,
                        sai.getExpire(), turn, hits, from, sai.getCustomList()).withoutGroup()
                        .besideTarget(from.getX() >= mob.getPosition().getX()));
            }
        }
        chr.spawnSecondAtoms(atoms);
    }

    /**
     * One more imp or imp charge towards Edict: Fel Storm. From the skill's x on, the client is told to cast it, once
     * per attack, until a cast takes x off the count. Returns whether this attack has told it.
     */
    boolean countImp(TemporaryStatManager tsm, boolean stormCalled) {
        SkillInfo storm = SkillData.getSkillInfoById(EDICT_FEL_STORM);
        int stormLevel = chr.getSkillLevel(EDICT_FEL_STORM);
        if (storm == null || stormLevel <= 0) {
            return stormCalled;
        }
        int imps = impCount(tsm) + 1;
        boolean call = imps >= storm.getValue(SkillStat.x, stormLevel);
        if (call && !stormCalled) {
            chr.write(FieldPacket.registerExtraSkill(EDICT_FEL_STORM, new ExtraSkillInfo(EDICT_FEL_STORM,
                    chr.getPosition().deepCopy(), chr.isLeft(), 0, storm.getValue(SkillStat.dummyStr, stormLevel))));
        }
        sendImpCount(tsm, imps);
        return stormCalled || call;
    }

    void felStormCast(TemporaryStatManager tsm, int imps) {
        sendImpCount(tsm, Math.max(0, impCount(tsm) - imps));
    }

    /** The client reports marked mobs gone: their marks end, and with the last one the whole mark is cleared. */
    public void marksGone(Collection<Integer> mobObjectIds) {
        if (marks.isEmpty()) {
            return;
        }
        marks.remove(mobObjectIds);
        if (marks.isEmpty()) {
            chr.write(UserLocal.clearMobAdvMarks(ASSIZE));
        }
    }

    @Override
    public void onWarp(Field oldField, Field newField) {
        super.onWarp(oldField, newField);
        marks.clear();
    }

    @Override
    public int alterCooldownSkill(int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (fidelityResets(skillId, fidelityProp())) {
            resetCooldown(skillId);
            return 0;
        }
        return super.alterCooldownSkill(skillId, slv, attackInfo, sui, source);
    }

    void resetCooldown(int skillId) {
        chr.write(FieldPacket.uiStatusBarSkill(UiStatusBarType.SkillCooltimeReset, skillId));
        chr.addSkillCoolTime(skillId, 0);
        chr.write(UserLocal.skillCooltimeReset(skillId));
    }

    /** A vassal summon (Fel, Assize imp, Vargr, Dread Knight and their HEXA forms): the client's 0x141200ca0 set. */
    public static boolean isVassal(int skillId) {
        return VASSAL_KINDS.containsKey(skillId);
    }

    static boolean fidelityResets(int skillId, int prop) {
        return prop > 0 && EDICTS.contains(skillId) && Util.succeedProp(prop);
    }

    private int fidelityProp() {
        int level = chr.getSkillLevel(FIDELITY);
        SkillInfo si = SkillData.getSkillInfoById(FIDELITY);
        return level > 0 && si != null ? si.getValue(SkillStat.prop, level) : 0;
    }

    @Override
    public int alterMpCon(int mpCon, int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (skillId == SALLY && chr.getTemporaryStatManager().hasStat(DemonMageScatter)) {
            return 0;
        }
        return super.alterMpCon(mpCon, skillId, slv, attackInfo, sui, source);
    }

    @Override
    public BypassCooldownCheckType canBypassCooldownCheck(int skillId, AttackInfo attackInfo, SkillUseInfo sui,
                                                          SkillUseSource source) {
        if (skillId == FORTIFY && !chr.hasSkillOnCooldown(FORTIFY)) {
            return BypassCooldownCheckType.BypassCheckAndCooldown;
        }
        return super.canBypassCooldownCheck(skillId, attackInfo, sui, source);
    }

    private void command(int edict, int attack, List<Integer> vassals) {
        for (int vassalSkill : vassals) {
            Summon vassal = chr.getField().getSummonByChrAndSkillId(chr, vassalSkill);
            if (vassal != null) {
                chr.write(FieldPacket.registerExtraSkill(edict, new ExtraSkillInfo(attack,
                        chr.getPosition().deepCopy(), false, 0, EDICT_EXTRA_VALUE).withoutFacing()
                        .bySummon(vassal.getObjectId())));
            }
        }
    }

    private void sustainVassals(TemporaryStatManager tsm, int addedMs, int capMs, boolean shown) {
        Field field = chr.getField();
        List<Summon> vassals = vassalsOf(chr, field.getSummons());
        for (Summon vassal : vassals) {
            int left = (int) Math.max(0, vassal.getSpawnTime() + vassal.getSummonTerm() - Util.getCurrentTimeLong());
            vassal.setSpawnTime(Util.getCurrentTimeLong());
            vassal.setSummonTermMs(Math.max(left, (int) Math.min((long) left + addedMs, capMs)));
            field.rescheduleSummonRemoval(vassal);
            if (!isImp(vassal.getSkillID())) {
                vassalIcon(tsm, beckonOf(vassal.getSkillID()), true);
            }
        }
        if (!shown) {
            return;
        }
        for (Summon vassal : vassals) {
            Effect effect = Effect.surfeitOnVassal(vassal.getSkillID());
            chr.write(UserPacket.effect(effect));
            field.broadcastPacket(UserRemote.effect(chr.getId(), effect), chr);
        }
    }

    private static int beckonOf(int vassalSkill) {
        if (FELS.contains(vassalSkill)) {
            return BECKON_FEL;
        }
        if (HEXA_VARGR.contains(vassalSkill)) {
            return HEXA_BECKON_VARGR;
        }
        if (vassalSkill == HEXA_BECKON_DREAD_KNIGHT_3 || HEXA_DREAD_KNIGHTS_II.contains(vassalSkill)) {
            return HEXA_BECKON_DREAD_KNIGHT_3;
        }
        return VARGR.contains(vassalSkill) ? BECKON_VARGR : BECKON_DREAD_KNIGHT;
    }

    private static boolean isImp(int skillId) {
        return ASSIZE_IMPS.contains(skillId) || HEXA_ASSIZE_IMPS.contains(skillId);
    }

    private void targetVassals(int mobObjectId) {
        for (Summon vassal : vassalsOf(chr, chr.getField().getSummons())) {
            chr.write(Summoned.vassalTarget(vassal, mobObjectId));
        }
    }

    /** The character's vassals in the order GMS addresses them: by object id, the oldest first. */
    static List<Summon> vassalsOf(Char owner, Collection<Summon> summons) {
        return summons.stream()
                .filter(s -> s.getChr() == owner && isVassal(s.getSkillID()))
                .sorted(Comparator.comparingInt(Summon::getObjectId))
                .toList();
    }

    @Override
    public void handleMobDebuffSkill(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option shield = tsm.getOptByCTSAndSkill(AntiMagicShell, FORTIFY);
        if (shield == null) {
            return;
        }
        tsm.removeAllDebuffs();
        int left = shield.nOption - 1;
        if (left > 0) {
            tsm.putCharacterStatValue(AntiMagicShell, fortifyShield(left));
            tsm.sendSetStatPacket();
        } else {
            chr.setSkillCooldown(FORTIFY, chr.getSkillLevel(FORTIFY));
            tsm.removeStatsBySkill(FORTIFY);
            tsm.sendResetStatPacket();
        }
        chr.write(UserPacket.effect(Effect.skillSpecial(FORTIFY)));
    }

    static Option fortifyShield(int blocks) {
        Option shield = new Option(blocks, FORTIFY, 0);
        shield.bOption = 1;
        return shield;
    }

    private void empowerVassals(int millis) {
        empowerVassals(millis, false);
    }

    private void empowerVassals(int millis, boolean oath) {
        empoweredUntil = Util.getCurrentTimeLong() + millis;
        sendEmpower(true, millis, oath);
    }

    private void sendEmpower(boolean applied, int millis) {
        sendEmpower(applied, millis, false);
    }

    private void sendEmpower(boolean applied, int millis, boolean oath) {
        long now = Util.getCurrentTimeLong();
        oathReadyAt.values().removeIf(at -> at <= now);
        boolean granted = false;
        for (Summon vassal : vassalsOf(chr, chr.getField().getSummons())) {
            int auraMs = oath ? oathAura(vassal, now) : 0;
            granted |= auraMs > 0;
            chr.getField().broadcastPacket(Summoned.vassalEmpower(vassal, applied, millis, auraMs));
        }
        if (granted) {
            chr.getField().broadcastPacket(UserRemote.effect(chr.getId(),
                    Effect.skillUse(OATH_INCARNATE, chr.getLevel(), chr.getSkillLevel(OATH_INCARNATE), 0)), chr);
        }
    }

    /**
     * HEXA Majeure gives each Vargr and Dread Knight Oath Incarnate's aura for its time, each on its own cooldown; the
     * imps never get it.
     */
    private int oathAura(Summon vassal, long now) {
        int slv = chr.getSkillLevel(OATH_INCARNATE);
        SkillInfo si = SkillData.getSkillInfoById(OATH_INCARNATE);
        boolean armed = ALL_VARGR.contains(vassal.getSkillID()) || ALL_DREAD_KNIGHTS.contains(vassal.getSkillID());
        if (slv <= 0 || si == null || !armed || oathReadyAt.containsKey(vassal.getObjectId())) {
            return 0;
        }
        oathReadyAt.put(vassal.getObjectId(), now + (long) si.getValue(SkillStat.cooltime, slv) * SECOND_MS);
        return si.getValue(SkillStat.time, slv) * SECOND_MS;
    }

    /** The imps counted towards Edict: Fel Storm: the stat shows one more than the count. */
    private static int impCount(TemporaryStatManager tsm) {
        Option o = tsm.getOption(DemonMageCommandSummonStorm);
        return o == null ? 0 : Math.max(0, o.nOption - 1);
    }

    private void sendImpCount(TemporaryStatManager tsm, int imps) {
        tsm.putCharacterStatValue(DemonMageCommandSummonStorm, new Option(imps + 1, EDICT_FEL_STORM, 0));
        tsm.sendSetStatPacket();
    }

    /**
     * A Dominus skill under Chains of Command completes one step of the oath: the step is named in the oath's icon
     * and the stat counts up with the time left. The third step completes the oath: the Final Oath's icon for its
     * time and the Edicts off cooldown.
     */
    private void stepChains(TemporaryStatManager tsm, int dominus) {
        Option o = tsm.getOption(DemonMageChainCommand);
        long left = chainsUntil - Util.getCurrentTimeLong();
        if (o == null || o.nOption <= 0 || o.nOption >= CHAIN_STEPS || left <= 0) {
            return;
        }
        Option oath = tsm.getOptByCTSAndSkill(IndieBuffIcon, CHAINS_OF_COMMAND);
        if (oath != null) {
            oath.indieKeyedValues.put(dominus, CHAIN_STEP_ENTRY);
            tsm.resendIndie(IndieBuffIcon);
        }
        int step = o.nOption + 1;
        if (step == CHAIN_STEPS) {
            completeOath(tsm);
        }
        tsm.putCharacterStatValue(DemonMageChainCommand, inMillis(new Option(step, CHAINS_OF_COMMAND, (int) left)));
        tsm.sendSetStatPacket();
    }

    private void completeOath(TemporaryStatManager tsm) {
        SkillInfo finalOath = SkillData.getSkillInfoById(CHAINS_OF_COMMAND_FINAL_OATH);
        int slv = chr.getSkillLevel(CHAINS_OF_COMMAND);
        if (finalOath == null || slv <= 0) {
            return;
        }
        tsm.putCharacterStatValue(IndieBuffIcon,
                new Option(1, CHAINS_OF_COMMAND_FINAL_OATH, finalOath.getValue(SkillStat.time, slv)), true);
        EDICTS.forEach(chr::resetSkillCoolTime);
    }

    /** Each attack of a skill the oath's icon counts (the Dominus skills, Eye of Eternity) takes one off its count. */
    private void countDominusWave(TemporaryStatManager tsm, int attackSkill) {
        Option oath = tsm.getOptByCTSAndSkill(IndieBuffIcon, CHAINS_OF_COMMAND);
        if (oath == null) {
            return;
        }
        Integer left = oath.indieValues2.get(attackSkill);
        if (left == null || left <= 0) {
            return;
        }
        oath.indieValues2.put(attackSkill, left - 1);
        tsm.resendIndie(IndieBuffIcon);
        tsm.sendSetStatPacketSilently();
    }

    void vassalIcon(TemporaryStatManager tsm, int skillId, boolean refresh) {
        Summon vassal = chr.getField().getSummonByChrAndSkillId(chr, skillId);
        if (vassal == null) {
            return;
        }
        Option old = tsm.getOptByCTSAndSkill(IndieBuffIcon, skillId);
        // a refresh replaces the icon in its set packet: GMS sends no reset before it (Lethe level 260.txt 20:34:43.699)
        if (old != null && !refresh) {
            tsm.removeIndieStat(IndieBuffIcon, old);
        }
        tsm.putCharacterStatValue(IndieBuffIcon, inMillis(new Option(1, skillId, vassal.getSummonTerm())), true);
        if (refresh) {
            tsm.sendSetStatPacketSilently();
        } else {
            tsm.sendSetStatPacket();
        }
        covenant();
    }

    static void putChainsDamage(TemporaryStatManager tsm, int damR, int ms) {
        tsm.putCharacterStatValue(IndieDamR, inMillis(new Option(damR, CHAINS_OF_COMMAND, ms)), true);
    }

    private Position offset(int dx, int dy) {
        Position pos = chr.getPosition().deepCopy();
        pos.setX(pos.getX() + dx);
        pos.setY(pos.getY() + dy);
        return pos;
    }

    private void beckon(int summonId, int slv, MoveAbility move, Position spot, boolean onGround) {
        Summon summon = Summon.getSummonByNoCTS(chr, summonId, slv);
        summon.setCurFoothold((short) 0);
        if (onGround) {
            Position above = new Position(spot.getX(), spot.getY() - GROUND_SEARCH_UP);
            var foothold = chr.getField().findFootHoldBelow(above);
            if (foothold != null) {
                spot.setY(foothold.getYFromX(spot.getX()));
                summon.setCurFoothold((short) foothold.getId());
            }
        }
        summon.setPosition(spot);
        summon.setMoveAbility(move);
        summon.setFlyMob(false);
        chr.getField().spawnSummonAndRemoveOld(summon);
    }

    private static Option inMillis(Option o) {
        o.setInMillis(true);
        return o;
    }

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setPosMap(INTRO_MAP);
        cs.setMp(START_MP);
        cs.setMaxMp(START_MP);
    }

    @Override
    public void handleLevelUp() {
        super.handleLevelUp();
        if (JobPathModule.isManaged(chr) || !ServerHooks.isAutomated(chr)) {
            return;
        }
        int level = chr.getLevel();
        for (Advancement a : ADVANCEMENTS) {
            if (chr.getJob() == a.from().getJobId() && level >= a.level()) {
                chr.getScriptManager().questJobAdvance(a.quest(), a.from().getJobId(), a.to().getJobId());
                giveSkippedAdvancementExtras(chr, a.to().getJobId());
            }
        }
    }

    private record Advancement(JobEnum from, JobEnum to, int level, int quest, int quill, int skipQuill, int medal,
                               int emblem) {
    }

    private static final int ADVANCEMENT_MAX_MP = 300;
    /** 1st job: Max MP and MP +150, no heal */
    private static final int FIRST_JOB_MAX_MP = 150;
    private static final Set<JobEnum> MAX_MP_ADVANCEMENTS = Set.of(JobEnum.LETHE_2, JobEnum.LETHE_3);

    private static final List<Advancement> ADVANCEMENTS = List.of(
            new Advancement(JobEnum.LETHE, JobEnum.LETHE_1, 10, 37216, PLAYED_FIRST_QUILL, FIRST_QUILL, 1143585, 0),
            new Advancement(JobEnum.LETHE_1, JobEnum.LETHE_2, 30, 37224, 0, 1726011, 1143586, 0),
            new Advancement(JobEnum.LETHE_2, JobEnum.LETHE_3, 60, 37227, 0, 0, 1143587, 1190578),
            new Advancement(JobEnum.LETHE_3, JobEnum.LETHE_4, 100, 37231, 0, 0, 1143588, 0));

    public static void giveAdvancementExtras(Char chr, int job) {
        giveAdvancementExtras(chr, job, false);
    }

    public static void giveSkippedAdvancementExtras(Char chr, int job) {
        giveAdvancementExtras(chr, job, true);
    }

    /** The job story skip's Max MP of an advancement, given apart from its items as GMS's skip sends them. */
    public static void giveSkippedAdvancementStats(Char chr, int job) {
        giveAdvancementStats(chr, job);
    }

    public static void giveSkippedAdvancementItems(Char chr, int job) {
        advancement(job).ifPresent(a -> giveAdvancementItems(chr, a, true));
    }

    private static Optional<Advancement> advancement(int job) {
        return ADVANCEMENTS.stream().filter(x -> x.to().getJobId() == job).findFirst();
    }

    private static void giveAdvancementExtras(Char chr, int job, boolean skipped) {
        advancement(job).ifPresent(a -> {
            giveAdvancementStats(chr, a);
            chr.growInventories();
            giveAdvancementItems(chr, a, skipped);
        });
    }

    /**
     * GMS v272's order: the skip's 1st job puts the weapon on, then the medal, the quill and the potion; a played 1st
     * job the quill before the medal; the 2nd job the medal before the quill. An item given into a tab comes after an
     * empty inventory update.
     */
    private static void giveAdvancementItems(Char chr, Advancement a, boolean skipped) {
        boolean first = a.from() == JobEnum.LETHE;
        if (skipped && first) {
            giveWorn(chr, FIRST_WEAPON);
        }
        int quill = skipped ? a.skipQuill() : a.quill();
        boolean quillFirst = first && !skipped;
        if (quillFirst && quill != 0) {
            giveWorn(chr, quill);
        }
        var sm = chr.getScriptManager();
        if (!sm.isEquipped(a.medal()) && !sm.hasItem(a.medal())) {
            giveIntoTab(chr, a.medal(), 1);
        }
        if (!quillFirst && quill != 0) {
            giveWorn(chr, quill);
        }
        if (skipped && first && !sm.hasItem(FIRST_JOB_POTION)) {
            giveIntoTab(chr, FIRST_JOB_POTION, FIRST_JOB_POTION_COUNT);
        }
        if (a.emblem() != 0) {
            giveWorn(chr, a.emblem());
        }
    }

    private static void giveIntoTab(Char chr, int itemId, int quantity) {
        chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
        chr.getScriptManager().giveItem(itemId, quantity);
    }

    static void giveAdvancementStats(Char chr, int job) {
        advancement(job).ifPresent(a -> giveAdvancementStats(chr, a));
    }

    private static void giveAdvancementStats(Char chr, Advancement a) {
        if (a.from() == JobEnum.LETHE) {
            chr.addStatAndSendPacket(Stat.mmp, FIRST_JOB_MAX_MP);
            chr.addStatAndSendPacket(Stat.mp, FIRST_JOB_MAX_MP);
        }
        if (MAX_MP_ADVANCEMENTS.contains(a.to())) {
            chr.addStatAndSendPacket(Stat.mmp, ADVANCEMENT_MAX_MP);
        }
        if (a.from() != JobEnum.LETHE) {
            chr.heal(chr.getMaxHP());
            chr.healMP(chr.getMaxMP());
        }
    }

    private static void giveWorn(Char chr, int itemId) {
        var sm = chr.getScriptManager();
        if (!sm.isEquipped(itemId) && !sm.hasItem(itemId)) {
            sm.giveAndEquip(itemId);
        }
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isLethe(id);
    }
}
