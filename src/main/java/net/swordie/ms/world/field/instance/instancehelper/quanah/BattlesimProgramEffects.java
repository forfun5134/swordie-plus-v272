package net.swordie.ms.world.field.instance.instancehelper.quanah;

import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.loaders.SkillData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What the Battlesim's Programs do, from Skill.wz 800132 (values by the Program's level) and the descriptions in Etc.wz
 * GL_QuanahDungeon.img code. Only Broken Heart's damage taken is in a GMS log; the rest follows the data.
 */
public final class BattlesimProgramEffects {

    public static final int MODULAR_HEART = 80013241;
    public static final int OVERCLOCK_CORE = 80013242;
    public static final int SYNCHRONIZATION_CHIP = 80013243;
    public static final int QUALITY_ASSURANCE = 80013244;
    public static final int DATA_COMPRESSION = 80013245;
    public static final int BACKSPACE = 80013246;
    public static final int ENERGY_DRINK = 80013247;
    public static final int EMERGENCY_BACKUP = 80013248;
    public static final int INSPECTORS_STAMP = 80013249;
    public static final int NEST_EGG = 80013250;
    public static final int BUFFER_OVERFLOW = 80013251;
    public static final int WILD_POINTER = 80013252;
    public static final int DEPENDENCY_INJECTION = 80013253;
    public static final int MEMORY_LEAK = 80013256;
    public static final int HARD_RESET = 80013257;
    public static final int STRANGLER_FIG = 80013279;
    public static final int ENTROPY = 80013280;
    public static final int ONE_COIN = 80013281;
    public static final int BLACK_BOX = 80013282;
    public static final int OVERHEATED_HEAD = 80013283;
    public static final int CREAKING_LIMB = 80013284;
    public static final int BROKEN_HEART = 80013285;
    public static final int OVERCLOCKED_FUSION = 80013286;
    public static final int EMPTY_BOTTLE = 80013287;
    public static final int DEBUGGY = 80013288;
    public static final int RETURN_PROTOCOL = 80013290;
    public static final int DUMMY_MAPAE = 80013292;
    public static final int CLOGGED_FAN = 80013295;
    public static final int DEADLOCK = 80013296;
    public static final int BATTERY_DRAIN = 80013297;
    public static final int UNDERFLOW = 80013298;
    public static final int OFF_BY_ONE = 80013299;

    /** Dependency Injection's two floors: Skill.wz expR 40 and dropR 10, one way or the other */
    public enum Injection {NONE, EXP, DROP}

    /** One stat a Program gives, shown with the Program as its source. */
    public record Effect(CharacterTemporaryStat stat, int skill, int value) {
    }

    /** What the stats depend on besides the Programs owned. */
    public record RunState(int bytes, int sector, int qualityStacks, int hardResetDeleted, Injection injection) {
    }

    private BattlesimProgramEffects() {
    }

    static int value(int skill, SkillStat stat, int level) {
        SkillInfo si = SkillData.getSkillInfoById(skill);
        if (si == null) {
            return 0;
        }
        return si.getValue(stat, Math.max(1, Math.min(level, si.getMaxLevel())));
    }

    /** The stats of the Programs owned (skill -> level). */
    public static List<Effect> stats(Map<Integer, Integer> owned, RunState state) {
        List<Effect> out = new ArrayList<>();
        int programs = owned.size();
        owned.forEach((skill, level) -> {
            switch (skill) {
                case MODULAR_HEART -> add(out, CharacterTemporaryStat.IndieDamReduceR, skill,
                        value(skill, SkillStat.x, level));
                case OVERCLOCK_CORE -> {
                    add(out, CharacterTemporaryStat.IndiePMdR, skill, value(skill, SkillStat.pdR, level));
                    add(out, CharacterTemporaryStat.IndieHitDamageInclHPR, skill, value(skill, SkillStat.v, level));
                }
                case SYNCHRONIZATION_CHIP -> add(out, CharacterTemporaryStat.IndiePMdR, skill,
                        value(skill, SkillStat.x, level) * Math.min(state.sector(), value(skill, SkillStat.y, level)));
                case QUALITY_ASSURANCE -> add(out, CharacterTemporaryStat.IndiePMdR, skill,
                        value(skill, SkillStat.x, level) * state.qualityStacks());
                case DATA_COMPRESSION, BATTERY_DRAIN -> add(out, CharacterTemporaryStat.IndieEXP, skill,
                        value(skill, SkillStat.expR, level));
                case NEST_EGG -> {
                    int per = value(skill, SkillStat.z, level);
                    int stacks = per <= 0 ? 0 : Math.min(state.bytes() / per, value(skill, SkillStat.y, level));
                    add(out, CharacterTemporaryStat.IndiePMdR, skill, value(skill, SkillStat.x, level) * stacks);
                }
                case DEPENDENCY_INJECTION -> {
                    int high = value(skill, SkillStat.expR, level);
                    int low = value(skill, SkillStat.dropR, level);
                    if (state.injection() == Injection.EXP) {
                        add(out, CharacterTemporaryStat.IndieEXP, skill, high);
                        add(out, CharacterTemporaryStat.IndieDropPer, skill, low);
                    } else if (state.injection() == Injection.DROP) {
                        add(out, CharacterTemporaryStat.IndieDropPer, skill, high);
                        add(out, CharacterTemporaryStat.IndieEXP, skill, low);
                    }
                }
                case MEMORY_LEAK -> add(out, CharacterTemporaryStat.IndiePMdR, skill,
                        value(skill, SkillStat.x, level) * Math.min(programs, value(skill, SkillStat.y, level)));
                case HARD_RESET -> add(out, CharacterTemporaryStat.IndiePMdR, skill,
                        value(skill, SkillStat.x, level) * state.hardResetDeleted());
                case ENTROPY, CLOGGED_FAN -> add(out, CharacterTemporaryStat.IndiePMdR, skill,
                        value(skill, SkillStat.pdR, level));
                case ONE_COIN -> {
                    add(out, CharacterTemporaryStat.IndiePMdR, skill, value(skill, SkillStat.pdR, level));
                    add(out, CharacterTemporaryStat.IndieMHPR, skill, -value(skill, SkillStat.w, level));
                }
                case CREAKING_LIMB -> {
                    add(out, CharacterTemporaryStat.IndiePAD, skill, value(skill, SkillStat.padX, level));
                    add(out, CharacterTemporaryStat.IndieMAD, skill, value(skill, SkillStat.madX, level));
                    add(out, CharacterTemporaryStat.IndieSpeed, skill, value(skill, SkillStat.psdSpeed, level));
                }
                case DEADLOCK -> add(out, CharacterTemporaryStat.IndieSpeed, skill,
                        value(skill, SkillStat.psdSpeed, level));
                case BROKEN_HEART -> add(out, CharacterTemporaryStat.IndieHitDamageInclHPR, skill,
                        value(skill, SkillStat.z, level));
                case OVERCLOCKED_FUSION -> {
                    add(out, CharacterTemporaryStat.IndieDamReduceR, skill, value(skill, SkillStat.x, level));
                    add(out, CharacterTemporaryStat.IndiePMdR, skill, value(skill, SkillStat.z, level));
                }
                default -> {
                }
            }
        });
        return out;
    }

    private static void add(List<Effect> out, CharacterTemporaryStat stat, int skill, int value) {
        if (value != 0) {
            out.add(new Effect(stat, skill, value));
        }
    }

    /** The potions' extra recovery in percent: Broken Heart and Empty Bottle (Skill.wz x). */
    public static int potionBonus(Map<Integer, Integer> owned) {
        int bonus = 0;
        for (int skill : List.of(BROKEN_HEART, EMPTY_BOTTLE)) {
            if (owned.containsKey(skill)) {
                bonus += value(skill, SkillStat.x, owned.get(skill));
            }
        }
        return bonus;
    }

    /** Bytes gained, raised by Inspector's Stamp (Skill.wz x) and lowered by Bug: Underflow (x). */
    public static int bytesGained(int amount, Map<Integer, Integer> owned) {
        int percent = 100;
        if (owned.containsKey(INSPECTORS_STAMP)) {
            percent += value(INSPECTORS_STAMP, SkillStat.x, owned.get(INSPECTORS_STAMP));
        }
        if (owned.containsKey(UNDERFLOW)) {
            percent -= value(UNDERFLOW, SkillStat.x, owned.get(UNDERFLOW));
        }
        return Math.max(0, amount * percent / 100);
    }

    /** How many Programs a console offers: three, one fewer with Bug: Off-By-One (x). */
    public static int offered(int base, Map<Integer, Integer> owned) {
        return owned.containsKey(OFF_BY_ONE) ? Math.max(1, base - value(OFF_BY_ONE, SkillStat.x, 1)) : base;
    }
}
