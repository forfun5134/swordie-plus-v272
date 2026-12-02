package net.swordie.ms.client.jobs;

import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.ExtendSP;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.info.ZeroInfo;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.*;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.user.ZeroHandler;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import net.swordie.ms.client.jobs.common.SixthJobSkills;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class Zero extends Job {

    /** Zero's level at creation, and again after a rebirth. */
    public static final int START_LEVEL = 100;
    // Zero's stats at creation: levels 1-99 are never played, their AP is already in STR
    private static final int START_STR = 518;
    private static final int START_OTHER_STAT = 4;
    /** Alpha and Beta each, every level from 101 (no double on levels ending in 3, 6 or 9); none at creation */
    public static final int SP_PER_LEVEL = 3;

    /** resources/data/zero-stats.tsv: both forms' start and per-level base max HP/MP */
    public record HpMp(int startMhp, int startMmp, int mhpPerLevel, int mmpPerLevel) {
        public int mhpAt(int level) {
            return startMhp + mhpPerLevel * Math.max(0, level - START_LEVEL);
        }

        public int mmpAt(int level) {
            return startMmp + mmpPerLevel * Math.max(0, level - START_LEVEL);
        }
    }

    private static final Supplier<HpMp> HP_MP = DataTable.cached("zero-stats", t -> {
        Map<String, Integer> v = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            v.put(r.str("stat"), r.i("value"));
        }
        return new HpMp(v.getOrDefault("start_mhp", 0), v.getOrDefault("start_mmp", 0),
                v.getOrDefault("mhp_per_level", 0), v.getOrDefault("mmp_per_level", 0));
    });

    public static HpMp hpMp() {
        return HP_MP.get();
    }

    private static Map<Stat, Integer> startStats() {
        HpMp h = hpMp();
        Map<Stat, Integer> m = new LinkedHashMap<>();
        m.put(Stat.str, START_STR);
        m.put(Stat.dex, START_OTHER_STAT);
        m.put(Stat.inte, START_OTHER_STAT);
        m.put(Stat.luk, START_OTHER_STAT);
        m.put(Stat.mhp, h.startMhp());
        m.put(Stat.hp, h.startMhp());
        m.put(Stat.mmp, h.startMmp());
        m.put(Stat.mp, h.startMmp());
        return m;
    }

    public static final int DUAL_COMBAT = 100001270;
    public static final int DUAL_COMBAT_2 = 100000282;
    public static final int TEMPLE_RECALL = 100001262;
    public static final int DIVINE_AURA = 100000263;
    /** The DivineForce stat's y on the Zero's own Divine Aura (its x is the Zero's character id). */
    private static final int OWN_AURA = 1;
    public static final int RESOLUTION_TIME = 100000279;
    public static final int BURST_JUMP = 100001265;
    public static final int BURST_STEP = 100001266;
    public static final int BURST_LEAP = 100001269;


    public static final int RHINNES_PROTECTION = 100001268; //Buff

    public static final int TIME_HOLDING = 100001274;
    public static final int TIME_HOLDING_2 = 100001281;
    public static final int TIME_DISTORTION = 100001261;
    public static final int REWIND = 100001272;
    public static final int FOCUSED_TIME = 100001005;
    public static final int DOUBLE_TIME = 100000267;
    public static final int DOUBLE_TIME_ALPHA = 100000276;
    public static final int DOUBLE_TIME_BETA = 100000277;
    public static final int SHADOW_RAIN = 100001283;


    public static final int AIR_RIOT = 101000101; //Special Attack (Stun Debuff)
    public static final int AIR_RIOT_2 = 101000102;
    public static final int THROWING_WEAPON = 101100100; //Special Attack (Throw Sword)
    public static final int ADV_THROWING_WEAPON = 101100101; //Special Attack (Throw Sword)
    public static final int STORM_BREAK = 101120202;
    public static final int STORM_BREAK_INIT = 101120203;
    public static final int ADV_EARTH_BREAK = 101120104;
    public static final int ADV_STORM_BREAK = 101120204;
    public static final int ADV_EARTH_BREAK_SHOCK_INIT = 101120105; //Attack to initialise the Shockwave
    public static final int ADV_STORM_BREAK_SHOCK_INIT = 101120205; //Attack to initialise the Shockwave
    public static final int ADV_EARTH_BREAK_SHOCKWAVE = 101120106; //Tile Skill
    public static final int ADV_STORM_BREAK_SHOCKWAVE = 101120206; //Tile Skill
    public static final int ADV_SPIN_CUTTER = 101100201;
    public static final int ADV_ROLLING_ASSAULT = 101110203;
    public static final int WHEEL_WIND = 101110101;
    public static final int ADV_WHEEL_WIND = 101110102;
    public static final int DIVINE_LEER = 101120207;
    public static final int CRITICAL_BIND = 101120110;
    public static final int IMMUNE_BARRIER = 101120109;
    public static final int ARMOR_SPLIT = 101110103;
    public static final int GRAND_ROLLING_CROSS = 101110200;

    // V
    public static final int CHRONO_BREAK = 400011015; // Slow Debuff
    public static final int HEXA_CHRONO_BREAK = 500061062;
    public static final int CHRONO_BREAK_FREEZE_MTS = 400011024; // Freeze Debuff
    public static final int CHRONO_BREAK_AFTER_HIT = 400011025;

    public static final int TWIN_BLADES_OF_TIME_START = 400011039;
    public static final int TWIN_BLADES_OF_TIME_START_2 = 400011043;
    public static final int TWIN_BLADES_OF_TIME_START_3 = 400011040;
    public static final int TWIN_BLADES_OF_TIME_START_4 = 400011044;
    public static final int TWIN_BLADES_OF_TIME_START_5 = 400011041;
    public static final int TWIN_BLADES_OF_TIME_START_6 = 400011045;
    public static final int TWIN_BLADES_OF_TIME_START_7 = 400011042;
    public static final int TWIN_BLADES_OF_TIME_START_8 = 400011046;

    public static final int SHADOW_FLASH_ALPHA_TILE = 400011098;
    public static final int SHADOW_FLASH_ALPHA_ATTACK = 400011099;
    public static final int SHADOW_FLASH_BETA_TILE = 400011100;
    public static final int SHADOW_FLASH_BETA_ATTACK = 400011101;

    public static final int EGO_WEAPON_ALPHA = 400011134; // CTS 648 (v220.3)
    public static final int EGO_WEAPON_BETA = 400011135;
    public static final int HEXA_SHADOW_RAIN = 101141033; // HEXA Shadow Rain
    public static final int HEXA_THROWING_WEAPON = 101141022;
    public static final int TRANSCENDENTS_WILL = 100001284;
    public static final int TIME_PIECE = 101141012; // 6th job: Traces of Time, SecondAtom dataIndex 52
    public static final int HEXA_SPIN_DRIVER = 101141014; // passive: Traces +v, map limit +x
    public static final int TIME_GENERATOR = 101110205;
    public static final int INFINITE_RESONANCE = 101140034;

    public static final int GIGA_CRASH = 101121100;
    public static final int HEXA_GIGA_CRASH = 101141000;
    public static final int HEXA_GROUNDBREAKER = 101141003;
    public static final int HEXA_GROUNDBREAKER_SHOCK_WAVE = 101141004; // its hit lays the Shock Field
    public static final int HEXA_STORM_BREAK = 101141009;
    public static final int HEXA_STORM_BREAK_FIELD = 101141011; // the client asks for it along the vortex's path
    public static final int WIND_CUTTER = 101121200;
    public static final int HEXA_WIND_CUTTER = 101141006;
    public static final int SPIN_DRIVER_STAGE = 101111100;
    public static final int HEXA_SPIN_DRIVER_STAGE = HEXA_SPIN_DRIVER;
    public static final int ROLLING_CROSS = 101111200;
    public static final int HEXA_ROLLING_CROSS = 101141017;
    public static final int FLASH_CUT = 101101100;
    public static final int HEXA_FLASH_CUT = 101141021;
    public static final int FLASH_ASSAULT = 101101200;
    public static final int HEXA_FLASH_ASSAULT = 101141023;

    private static final Set<Integer> HEXA_STAGE_COOLDOWN_KEYS = Set.of(
            GIGA_CRASH, WIND_CUTTER, SPIN_DRIVER_STAGE, ROLLING_CROSS, FLASH_CUT, FLASH_ASSAULT);

    /** Whether the cooldown key (as getCorrectCooltimeSkillID maps it) is one a HEXA stage skill shares with its base. */
    public static boolean isHexaStageCooldownKey(int cooldownSkillId) {
        return HEXA_STAGE_COOLDOWN_KEYS.contains(cooldownSkillId);
    }

    /** resources/data/zero-resonance-skills.tsv: the direct skills whose hits set off Infinite Resonance */
    private static final Supplier<Set<Integer>> RESONANCE_SKILLS = DataTable.cached("zero-resonance-skills", t -> {
        Set<Integer> ids = new HashSet<>();
        for (DataTable.Row r : t.rows()) {
            ids.add(r.i("skill"));
        }
        return ids;
    });

    // Time Piece: assist hits toward the next Traces of Time, the traces waiting (position, expiry ms)
    private int timePieceHits;
    private long timePieceNextTrace;
    private final List<Object[]> timeTraces = new ArrayList<>();

    private static final int[] addedSkills = new int[]{
            DUAL_COMBAT_2,
            TEMPLE_RECALL,
            DIVINE_AURA,
            RESOLUTION_TIME,
            BURST_STEP,
            BURST_JUMP,
            BURST_LEAP,
    };

    private static final int[] addedSkillsWithoutCurrentLevel = new int[] {
            AIR_RIOT,
            ADV_SPIN_CUTTER,
            GRAND_ROLLING_CROSS,
            ADV_ROLLING_ASSAULT,
            ADV_STORM_BREAK,
            ADV_THROWING_WEAPON,
            ADV_WHEEL_WIND,
            ADV_EARTH_BREAK,
    };

    /**
     * Login repair: the hidden Dual Combat (invisible in Skill.wz, the one Forward Tag's cooltime reads) was handed
     * out beside the visible one with the right-click lock, so the window listed two. Takes it back through the
     * skill-record packet; call once the character is in the field.
     */
    public static void repairDualCombat(Char chr) {
        if (chr.hasSkill(DUAL_COMBAT)) {
            chr.removeSkillAndSendPacket(DUAL_COMBAT);
        }
    }

    private static final int NO_COMMAND_LOCK = -1;
    private static final int BURST_COMMAND_LOCK = 0;
    private static final int FORWARD_TAG_COMMAND_LOCK = 1;

    /** The client's right-click lock slot for a skill, kept in quest-ex 21770 as z<slot> (272 0x14120de00). */
    public static int getCommandLockIndex(int skillId) {
        return switch (skillId) {
            case BURST_STEP, BURST_LEAP -> BURST_COMMAND_LOCK;
            case DUAL_COMBAT_2 -> FORWARD_TAG_COMMAND_LOCK;
            default -> NO_COMMAND_LOCK;
        };
    }

    private int doubleTimePrevSkill = 0;

    public static final int SIDE_ALPHA = 1, SIDE_BETA = 2;

    // no Skill.wz stat for these
    private static final int CHRONO_BREAK_SLOW_SEC = 6; // hardcode-ok
    private static final int EGO_WEAPON_ALPHA_SEC = 1300; // hardcode-ok
    private static final int EGO_WEAPON_BETA_AREA_MS = 60000; // hardcode-ok
    private static final int BLESSING_NEXT_ATTACK_SEC = 2; // hardcode-ok
    private static final int TWIN_BLADES_KEYDOWN_SEC = 15; // hardcode-ok
    public static final int SHADOW_STRIKE = 101000202;
    // the ranges of the 77 WP orbs (the rect there is the monster's body, 200-340 each way)
    private static final int WP_ORB_IMPACT_MIN = 35;
    private static final int WP_ORB_IMPACT_MAX = 49;
    private static final int WP_ORB_SECOND_IMPACT_MIN = 5;
    private static final int WP_ORB_SECOND_IMPACT_MAX = 6;
    private static final int WP_ORB_ANGLE_MIN = 30;
    private static final int WP_ORB_ANGLE_MAX = 69;
    private static final int WP_ORB_HALF_WIDTH = 135;
    private static final int WP_ORB_HEIGHT = 200;

    private record ZeroSkill(int skill, boolean alpha, int stage, boolean tile) {
    }

    private record ZeroSkills(Map<Integer, ZeroSkill> byId, List<Integer> alpha, List<Integer> beta) {
    }

    /** resources/data/zero-skills.tsv: skill, side (alpha/beta), stage (the combo stage's first skill), tile */
    private static final Supplier<ZeroSkills> SKILLS = DataTable.cached("zero-skills", t -> {
        Map<Integer, ZeroSkill> byId = new HashMap<>();
        List<Integer> alpha = new ArrayList<>(), beta = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            ZeroSkill s = new ZeroSkill(r.i("skill"), r.str("side").trim().equals("alpha"), r.i("stage", 0),
                    r.b("tile"));
            byId.put(s.skill(), s);
            if (!s.tile()) {
                (s.alpha() ? alpha : beta).add(s.skill());
            }
        }
        return new ZeroSkills(Map.copyOf(byId), List.copyOf(alpha), List.copyOf(beta));
    });

    /** Alpha's combo skills (tiles left out) */
    public static List<Integer> alphaSkills() {
        return SKILLS.get().alpha();
    }

    /** Beta's combo skills (tiles left out) */
    public static List<Integer> betaSkills() {
        return SKILLS.get().beta();
    }

    public static boolean isAlphaSkill(int skillID) {
        return alphaSkills().contains(skillID);
    }

    public static boolean isBetaSkill(int skillID) {
        return betaSkills().contains(skillID);
    }

    /** SIDE_ALPHA or SIDE_BETA; the skill id itself when it's no combo skill */
    public static int getAlphaOrBetaSkill(int skillID) {
        ZeroSkill s = SKILLS.get().byId().get(skillID);
        return s == null ? skillID : s.alpha() ? SIDE_ALPHA : SIDE_BETA;
    }

    /** the combo stage's first skill, 0 if none */
    private static int getOriginalByStageSkill(int skillID) {
        ZeroSkill s = SKILLS.get().byId().get(skillID);
        return s == null ? 0 : s.stage();
    }

    public Zero(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(addedSkills, false);
            for (int id : addedSkillsWithoutCurrentLevel) {
                if (!chr.hasSkill(id)) {
                    chr.addSkill(SkillData.getSkillDeepCopyById(id));
                }
            }
            if (chr.getZeroInfo() == null) {
                chr.initZeroInfo();
            }
            giveDivineAura(chr);
        }
    }

    /** Divine Aura is always on: its stat comes with the skill, without a time, and stays while the Zero has it. */
    static void giveDivineAura(Char chr) {
        int slv = chr.getSkillLevel(DIVINE_AURA);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (slv <= 0 || tsm.hasStat(DivineForce)) {
            return;
        }
        tsm.putCharacterStatValue(DivineForce, divineAura(chr.getId(), slv));
    }

    static Option divineAura(int charId, int slv) {
        Option o = new Option(slv, DIVINE_AURA, 0);
        o.xOption = charId;
        o.yOption = OWN_AURA;
        return o;
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isZero(id);
    }

    private boolean isBeta() {
        return chr.getZeroInfo().isZeroBetaState();
    }

    @Override
    public void handleLevelUp() {
        short level = chr.getLevel();
        chr.write(UserLocal.zeroLevelUpAlarm(level));
        ZeroHandler.openGrowthWindowOnLevelUp(chr);

        // Link Skill
        chr.giveLinkSkillToAccount();

        HpMp hm = hpMp();
        chr.addStat(Stat.mhp, hm.mhpPerLevel());
        chr.addStat(Stat.mmp, hm.mmpPerLevel());
        ZeroInfo zi = chr.getZeroInfo();
        if (zi != null) {
            zi.setSubMHP(zi.getSubMHP() + hm.mhpPerLevel());
            zi.setSubMMP(zi.getSubMMP() + hm.mmpPerLevel());
        }
        chr.addStat(Stat.ap, 5);
        ExtendSP esp = chr.getAvatarData().getCharacterStat().getExtendSP();
        esp.setSpToJobLevel(1, esp.getSpByJobLevel((byte) 1) + SP_PER_LEVEL); // Alpha
        esp.setSpToJobLevel(2, esp.getSpByJobLevel((byte) 2) + SP_PER_LEVEL); // Beta
        Map<Stat, Object> batch = chr.getLevelUpStats();
        Map<Stat, Object> stats = batch != null ? batch : new HashMap<>();
        stats.put(Stat.mhp, chr.getStat(Stat.mhp));
        stats.put(Stat.mmp, chr.getStat(Stat.mmp));
        stats.put(Stat.ap, (short) chr.getStat(Stat.ap));
        stats.put(Stat.sp, chr.getAvatarData().getCharacterStat().getExtendSP());
        // only the form in use is healed: the idle form keeps its HP until it is tagged in
        chr.heal(chr.getMaxHP(), false, false, 0, stats);
        chr.healMP(chr.getMaxMP(), 0, stats);
        if (batch == null) {
            chr.write(WvsContext.statChanged(chr, stats));
        }

        // a reborn Zero levels through these again: the skills it has keep their levels
        switch (level) {
            case 100:
                addSkillIfMissing(DOUBLE_TIME, 1, 1);
                break;
            case 110:
                addSkillIfMissing(TIME_DISTORTION, 1, 1);
                addSkillIfMissing(ADV_STORM_BREAK, 0, 30);
                addSkillIfMissing(ADV_EARTH_BREAK, 0, 30);
                break;
            case 120:
                addSkillIfMissing(TIME_HOLDING, 1, 1);
                break;
            case 140:
                addSkillIfMissing(REWIND, 1, 1);
                break;
            case 170:
                addSkillIfMissing(SHADOW_RAIN, 1, 1);
                break;
            case 200:
                addSkillIfMissing(FOCUSED_TIME, 1, 1);
                break;
        }
        levelUpMilestones(level);
        chr.updateExpRate();
    }

    private void addSkillIfMissing(int skillId, int currentLevel, int masterLevel) {
        if (chr.getSkill(skillId) == null) {
            chr.addSkill(skillId, currentLevel, masterLevel);
        }
    }

    /**
     * A rebirth's stat reset (reset_stats on): back to Zero's creation stats.
     */
    public static void resetToStartStats(Char chr) {
        startStats().forEach(chr::setStatAndSendPacket);
    }

    /** The form not in use recovers the amounts the form in use just recovered. */
    public static void regenIdleForm(Char chr, int hp, int mp) {
        ZeroInfo zi = chr.getZeroInfo();
        if (zi != null && JobConstants.isZero(chr.getJob())) {
            regenerate(zi, hp, mp);
        }
    }

    /**
     * The idle form's HP and MP grow up to its base max (subMHP / subMMP). Its HP with gear is usually above that and
     * is left as it is, never lowered here; tagging in caps it at the form's real max (Char.swapZeroState).
     */
    public static void regenerate(ZeroInfo zi, int hp, int mp) {
        if (hp > 0 && zi.getSubHP() > 0 && zi.getSubHP() < zi.getSubMHP()) {
            zi.setSubHP((int) Math.min(zi.getSubMHP(), (long) zi.getSubHP() + hp));
        }
        if (mp > 0 && zi.getSubMP() < zi.getSubMMP()) {
            zi.setSubMP((int) Math.min(zi.getSubMMP(), (long) zi.getSubMP() + mp));
        }
    }

    /** The hundreds digit of Zero's form-only passives (isPassiveOfOtherForm). */

    /** Zero's own skill books (10100-10112); the beginner book 10000 is shared by both forms. */
    private static boolean isZeroJobSkill(int skillId) {
        return SkillConstants.getSkillRootFromSkill(skillId) / 100 == JobConstants.JobEnum.ZERO_1.getJobId() / 100;
    }

    /**
     * Whether a passive is the other form's: in Zero's skill books the hundreds digit is the form, 1 for Beta (Heavy
     * Sword Mastery 101000103, Solid Body 101100102) and 2 for Alpha (Long Sword Mastery 101000203, Reinforce Body
     * 101100203, whose text says "Permanently Increases Alpha's HP"). Such a passive counts only in its own form.
     */
    public static boolean isPassiveOfOtherForm(int skillId, boolean beta) {
        if (!isZeroJobSkill(skillId)) {
            return false;
        }
        int form = (skillId / 100) % 10;
        return beta ? form == Limits.FORM_ALPHA_DIGIT : form == Limits.FORM_BETA_DIGIT;
    }

    /** Whether the skill is a passive that counts in only one of the two forms (see isPassiveOfOtherForm). */
    public static boolean isFormPassive(int skillId) {
        return isPassiveOfOtherForm(skillId, true) || isPassiveOfOtherForm(skillId, false);
    }

    /** The most unspent AP a character can hold (the client reads it as a short). */

    /**
     * GMS v272 Zero's Max MP never moves from its start value (JobConstants.isNoMpJob: no AP into it). AP put into
     * either form's Max MP before that was enforced goes back to unspent AP, the way an AP Reset would, and the
     * form's Max MP returns to the base. Only what unspent AP can hold comes back; the rest stays in Max MP.
     *
     * @return the AP given back
     */
    public static int refundMpAbility(CharacterStat cs, ZeroInfo zi, int baseMmp) {
        int given = 0;
        int room = Math.max(0, Limits.MAX_UNSPENT_AP - cs.getAp());
        int back = Math.min(room, (Math.max(0, cs.getMaxMp() - baseMmp)) / GameConstants.HP_MP_PER_AP);
        if (back > 0 || cs.getMaxMp() > baseMmp) {
            cs.setMaxMp(back * GameConstants.HP_MP_PER_AP >= cs.getMaxMp() - baseMmp ? baseMmp
                    : cs.getMaxMp() - back * GameConstants.HP_MP_PER_AP);
            given += back;
            room -= back;
        }
        cs.setMp(Math.min(cs.getMp(), cs.getMaxMp()));
        if (zi != null) {
            back = Math.min(room, (Math.max(0, zi.getSubMMP() - baseMmp)) / GameConstants.HP_MP_PER_AP);
            if (back > 0 || zi.getSubMMP() > baseMmp) {
                zi.setSubMMP(back * GameConstants.HP_MP_PER_AP >= zi.getSubMMP() - baseMmp ? baseMmp
                        : zi.getSubMMP() - back * GameConstants.HP_MP_PER_AP);
                given += back;
            }
            zi.setSubMP(Math.min(zi.getSubMP(), zi.getSubMMP()));
        }
        cs.setAp(cs.getAp() + given);
        return given;
    }

    /** Alpha and Beta share Max HP from AP (GMS: the idle form's max HP matches the active one on every tag). */
    public static void addHpAbility(ZeroInfo zi, int added) {
        if (zi != null) {
            zi.setSubMHP(Math.min(GameConstants.MAX_HP_MP, zi.getSubMHP() + added));
        }
    }

    /**
     * Zeros that put AP into Max HP while it went into one form only: the lower form takes the higher one's max.
     * AP split across both forms is not added up, since a copied max (rebirth) would count twice.
     *
     * @return whether a form changed
     */
    public static boolean evenFormMaxHp(CharacterStat cs, ZeroInfo zi) {
        if (zi == null || cs.getMaxHp() == zi.getSubMHP()) {
            return false;
        }
        if (cs.getMaxHp() < zi.getSubMHP()) {
            cs.setMaxHp(zi.getSubMHP());
        } else {
            zi.setSubMHP(cs.getMaxHp());
        }
        return true;
    }

    /**
     * After a rebirth: the form not in use gets the same max HP/MP when the stats were reset, and is healed either
     * way. The Beta state and Beta look stay as they are.
     */
    public static void onRebirth(Char chr, boolean statsReset) {
        ZeroInfo zi = chr.getZeroInfo();
        if (zi == null) {
            chr.initZeroInfo();
        } else {
            CharacterStat cs = chr.getAvatarData().getCharacterStat();
            if (statsReset) {
                zi.setSubMHP(cs.getMaxHp());
                zi.setSubMMP(cs.getMaxMp());
            }
            zi.setSubHP(zi.getSubMHP());
            zi.setSubMP(zi.getSubMMP());
        }
        chr.updateZeroInfo();
    }

    /**
     * Raises both forms' base max HP/MP to what their level gives, never lowers. True when anything changed.
     */
    public static boolean raiseToLevel(CharacterStat cs, ZeroInfo zi, int level) {
        HpMp h = hpMp();
        int mhp = h.mhpAt(level);
        int mmp = h.mmpAt(level);
        boolean changed = false;
        if (cs.getMaxHp() < mhp) {
            cs.setMaxHp(mhp);
            changed = true;
        }
        if (cs.getMaxMp() < mmp) {
            cs.setMaxMp(mmp);
            changed = true;
        }
        if (zi != null) {
            if (zi.getSubMHP() < mhp) {
                zi.setSubMHP(mhp);
                changed = true;
            }
            if (zi.getSubMMP() < mmp) {
                zi.setSubMMP(mmp);
                changed = true;
            }
        }
        return changed;
    }

    /** On login: Zeros made before the per-level gain existed catch up. */
    public static void onLogin(Char chr) {
        if (!JobConstants.isZero(chr.getJob())) {
            return;
        }
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        boolean raised = raiseToLevel(cs, chr.getZeroInfo(), chr.getLevel());
        raised |= evenFormMaxHp(cs, chr.getZeroInfo());
        int refunded = refundMpAbility(cs, chr.getZeroInfo(), hpMp().mmpAt(chr.getLevel()));
        if (raised || refunded > 0) {
            Map<Stat, Object> stats = new HashMap<>();
            stats.put(Stat.mhp, cs.getMaxHp());
            stats.put(Stat.mmp, cs.getMaxMp());
            stats.put(Stat.mp, cs.getMp());
            stats.put(Stat.ap, (short) cs.getAp());
            chr.write(WvsContext.statChanged(chr, stats));
            if (chr.getZeroInfo() != null) {
                chr.updateZeroInfo();
            }
        }
        if (refunded > 0) {
            chr.chatMessage(String.format("Zero's Max MP can't be raised with AP: %,d AP from Max MP is back as "
                    + "unspent AP.", refunded));
        }
        // HP and MP saved above the form's real max (Beta's HP healed with Alpha's Reinforce Body counted) come down
        chr.capHpMpToMax();
    }

    @Override
    public void setCharCreationStats(Char chr) {
        AvatarLook mainLook = chr.getAvatarData().getAvatarLook();
        chr.getAvatarData().setZeroAvatarLook(mainLook.deepCopy());
        AvatarLook zeroLook = chr.getAvatarData().getZeroAvatarLook();
        mainLook.getHairEquips().remove(Integer.valueOf(ItemConstants.MASSIVE_SHADOW));
        zeroLook.getHairEquips().remove(Integer.valueOf(ItemConstants.SHARP_SHADOW));
        zeroLook.setWeaponId(ItemConstants.MASSIVE_SHADOW);
        zeroLook.setGender(1);
        zeroLook.setSkin(chr.getAvatarData().getAvatarLook().getSkin());
        zeroLook.setFace(21290);
        zeroLook.setHair(37623);
        zeroLook.setZeroBetaLook(true);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setLevel(START_LEVEL);
        startStats().forEach(chr::setStat);

        chr.setJob(JobConstants.JobEnum.ZERO_1.getJobId());
        chr.setJob(JobConstants.JobEnum.ZERO_2.getJobId());
        chr.setJob(JobConstants.JobEnum.ZERO_3.getJobId());
        chr.setJob(JobConstants.JobEnum.ZERO_4.getJobId());

        cs.setGender(2);
        cs.setPosMap(GameConstants.VIDEO_FIELD);

        Item whitePot = ItemData.getItemDeepCopy(ItemConstants.WHITE_POTION);
        whitePot.setQuantity(100);
        chr.addItemToInventory(whitePot);
        Item hyperTp = ItemData.getItemDeepCopy(ItemConstants.HYPER_TELEPORT_ROCK);
        chr.addItemToInventory(hyperTp);

        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.mhp, chr.getStat(Stat.mhp));
        stats.put(Stat.mmp, chr.getStat(Stat.mmp));
        stats.put(Stat.ap, (short) chr.getStat(Stat.ap));
        chr.write(WvsContext.statChanged(chr, stats));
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
        } else {
            // HEXA Falling Star, HEXA Wind Striker and the other skills Zero's nodes only list have no skill record
            slv = HexaModule.listedSkillLevel(chr, attackInfo.skillId);
            if (slv > 0) {
                si = SkillData.getSkillInfoById(attackInfo.skillId);
                skillID = attackInfo.skillId;
            }
        }

        boolean assistHit = attackInfo.zeroTag != 0;
        if (!assistHit && attackInfo.grenadeId == 0 && attackInfo.summonID == 0) {
            doubleTime(chr, attackInfo.skillId);
        }

        if (getAlphaOrBetaSkill(skillID) == SIDE_ALPHA) {
            if (!assistHit && (!SkillChangeConstants.DOUBLE_TIME_COUNTER_REQUIRES_MOB_HITS || hasHitMobs)) { // [Zero] Custom Skill Change
                incrementDoubleTimeAlpha(skillID);
            }

            if (hasHitMobs) {
                applyDivineLeerOnMob(attackInfo, skillID);

                // Ego Weapon
                if (chr.hasSkill(EGO_WEAPON_ALPHA) && !chr.hasSkillOnCooldown(EGO_WEAPON_ALPHA)) {
                    egoWeaponAlpha(tsm);
                }
                timeGenerator();
            }
        }

        if (getAlphaOrBetaSkill(skillID) == SIDE_BETA) {
            if (!assistHit && (!SkillChangeConstants.DOUBLE_TIME_COUNTER_REQUIRES_MOB_HITS || hasHitMobs)) { // [Zero] Custom Skill Change
                incrementDoubleTimeBeta(skillID);
            }

            if (hasHitMobs) {
                applyCriticalBindOnMob(attackInfo);
                applyArmorSplitOnMob(attackInfo);

                // Ego Weapon
                if (chr.hasSkill(EGO_WEAPON_ALPHA) && !chr.hasSkillOnCooldown(EGO_WEAPON_BETA)) {
                    egoWeaponBeta();
                }
            }
        }

        if (hasHitMobs && attackInfo.summonID == 0 && RESONANCE_SKILLS.get().contains(attackInfo.skillId)) {
            infiniteResonance();
        }

        if (hasHitMobs && attackInfo.summonID == 0 && attackInfo.skillId != TIME_PIECE && chr.hasSkill(TIME_PIECE)) {
            timePiece(attackInfo.zeroTag == 1);
        }

        Field field = chr.getField();
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        Option o5 = new Option();
        switch (attackInfo.skillId) {
            case AIR_RIOT:
                castAirRiot(attackInfo, chr, skillID, si, slv);
                break;
            case ADV_EARTH_BREAK_SHOCK_INIT:
                castGroundbreakerShockField(chr, ADV_EARTH_BREAK);
                break;
            case HEXA_GROUNDBREAKER_SHOCK_WAVE:
                castGroundbreakerShockField(chr, HEXA_GROUNDBREAKER);
                break;
            case CHRONO_BREAK:
            case HEXA_CHRONO_BREAK:
                castChronoBreak(attackInfo, tsm, skillID, si, slv);
                break;
            case SHADOW_FLASH_ALPHA_TILE:
            case SHADOW_FLASH_BETA_TILE:
                castShadowFlashAlphaTile(attackInfo, chr, si, slv);
                break;
            case SHADOW_FLASH_ALPHA_ATTACK:
            case SHADOW_FLASH_BETA_ATTACK: {
                int tileSkill = attackInfo.skillId == SHADOW_FLASH_ALPHA_ATTACK ? SHADOW_FLASH_ALPHA_TILE : SHADOW_FLASH_BETA_TILE;
                AffectedArea shadowFlashAA = chr.getField().getAffectedAreas().stream()
                        .filter(sfaa -> sfaa.getSkillID() == tileSkill && sfaa.getOwner() == chr)
                        .findFirst()
                        .orElse(null);
                if (shadowFlashAA != null) {
                    chr.getField().removeLife(shadowFlashAA);
                }
                break;
            }
            case TWIN_BLADES_OF_TIME_START_2:
            case TWIN_BLADES_OF_TIME_START_3:
            case TWIN_BLADES_OF_TIME_START_4:
            case TWIN_BLADES_OF_TIME_START_5:
            case TWIN_BLADES_OF_TIME_START_6:
            case TWIN_BLADES_OF_TIME_START_7: {
                int twinBladesCooltime = si.getValue(cooltime, slv) * 1000;
                if (twinBladesCooltime > 0) {
                    chr.addSkillCoolTime(skillID, twinBladesCooltime);
                }
                chr.write(UserLocal.skillCooltimeSetM(DOUBLE_TIME, 0));
                break;
            }
            case SHADOW_RAIN:
            case HEXA_SHADOW_RAIN:
                castShadowRain(attackInfo, chr, skillID, si, slv);
                break;
            case EGO_WEAPON_BETA: {
                if (attackInfo.affectedAreaObjId > 0) {
                    field.removeLife(attackInfo.affectedAreaObjId);
                }
                break;
            }
        }

        super.handleAttack(c, attackInfo);
    }

    private void castAirRiot(AttackInfo attackInfo, Char chr, int skillID, SkillInfo si, int slv) {
        Option o1 = new Option();
        o1.nOption = 1;
        o1.rOption = skillID;
        o1.tOption = si.getValue(q, slv);
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            if (Util.succeedProp(si.getValue(u, slv))) {
                Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                if (mob == null) {
                    continue;
                }
                MobTemporaryStat mts = mob.getTemporaryStat();
                mts.addStatOptionsAndBroadcast(chr, MobStat.Stun, o1);
            }
        }
    }

    /**
     * Mega Groundbreaker's and HEXA Groundbreaker's Shock Field: an affected area of the skill itself (its data has the
     * tile), laid where the shock wave hits, v seconds long, with the skill's second rect (lt2/rb2). HEXA's comes after
     * its shock wave 101141004: the client sends that attack and nothing else for the field.
     */
    private void castGroundbreakerShockField(Char chr, int skillId) {
        // HEXA Groundbreaker has no skill record: its node only lists it
        int slv = HexaModule.listedSkillLevel(chr, skillId);
        SkillInfo fci = SkillData.getSkillInfoById(skillId);
        if (slv <= 0 || fci == null) {
            return;
        }
        AffectedArea aa = AffectedArea.getPassiveAA(chr, skillId, slv);
        aa.setPosition(chr.getPosition());
        aa.setSkillID(skillId);
        aa.setRect(aa.getPosition().getRectAround(fci.getLastRect())); // lt2/rb2: the field, not the attack
        aa.setDuration((fci.getValue(v, slv) * 1000) * (SkillChangeConstants.PRE_PORT_CUSTOMS ? SkillChangeConstants.ADVANCED_TILES_DURATION_MULTIPLIER : 1)); // v265: the data's v sec
        chr.getField().spawnAffectedArea(aa);
    }

    private void castChronoBreak(AttackInfo attackInfo, TemporaryStatManager tsm, int skillID, SkillInfo si, int slv) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        Option o5 = new Option();
        o4.nOption = si.getValue(y, slv); // Speed
        o4.rOption = skillID;
        o4.tOption = CHRONO_BREAK_SLOW_SEC;

        o5.nOption = 1; // Speed
        o5.rOption = CHRONO_BREAK_FREEZE_MTS;
        o5.tOption = si.getValue(w, slv);

        Map<Integer, Long> mobsHit = new HashMap<>();
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null) {
                continue;
            }
            MobTemporaryStat mts = mob.getTemporaryStat();
            mts.addMobSkillOptionsAndBroadCast(MobStat.Speed, o4);
            mts.addMobSkillOptionsAndBroadCast(MobStat.Freeze, o5);
            mobsHit.put(mai.mobId, ((long) ((si.getValue(q2, slv) * mai.totalDamage) / 100D)));
        }

        o1.nOption = si.getValue(indieBooster, slv);
        o1.rOption = skillID;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieBooster, o1);
        o2.nOption = si.getValue(indiePMdR, slv);
        o2.rOption = skillID;
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndiePMdR, o2);
        o3.nOption = 0; // TODO si.getValue(indieCooltimeReduce, slv);
        o3.rOption = skillID;
        o3.tOption = si.getValue(time, slv);
        o3.oOption = mobsHit;
        tsm.putCharacterStatValue(IndieCooltimeReduce, o3);
        tsm.sendSetStatPacket();
    }

    private void castShadowFlashAlphaTile(AttackInfo attackInfo, Char chr, SkillInfo si, int slv) {
        si = SkillData.getSkillInfoById(SHADOW_FLASH_ALPHA_TILE);
        slv = (byte) chr.getSkillLevel(SHADOW_FLASH_ALPHA_TILE);
        AffectedArea aa = AffectedArea.getPassiveAA(chr, attackInfo.skillId, slv);
        aa.setPosition(chr.getPosition());
        aa.setRect(aa.getPosition().getRectAround(si.getFirstRect()));
        aa.setDuration(si.getValue(cooltime, slv) * 1000);
        chr.getField().spawnAffectedArea(aa);
        chr.addSkillCoolTime(attackInfo.skillId, si.getValue(cooltime, slv) * 1000);
    }

    private void castShadowRain(AttackInfo attackInfo, Char chr, int skillID, SkillInfo si, int slv) {
        Option o1 = new Option();
        o1.nOption = 1;
        o1.rOption = skillID;
        o1.tOption = si.getValue(time, slv);
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
            if (mob == null) {
                continue;
            }
            MobTemporaryStat mts = mob.getTemporaryStat();
            mts.addStatOptionsAndBroadcast(chr, MobStat.Stun, o1);
        }
    }

    /**
     * Time Piece: every z assist hits leave v Traces of Time (at most x on the map, a new set at most every u2 sec,
     * each kept for time ms); a hit by the main Zero sends every waiting trace as a Time Crystal (SecondAtom 52,
     * which flies to the boss first and attacks by itself).
     */
    private void timePiece(boolean assist) {
        SkillInfo si = SkillData.getSkillInfoById(TIME_PIECE);
        int slv = chr.getSkillLevel(TIME_PIECE);
        if (si == null || slv <= 0 || si.getSecondAtomInfos().isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        synchronized (timeTraces) {
            timeTraces.removeIf(t -> (long) t[1] <= now);
            if (assist) {
                if (++timePieceHits < Math.max(1, si.getValue(z, slv)) || now < timePieceNextTrace) {
                    return;
                }
                timePieceHits = 0;
                timePieceNextTrace = now + si.getValue(u2, slv) * 1000L;
                int count = si.getValue(v, slv) + chr.getSkillStatValue(v, HEXA_SPIN_DRIVER);
                int cap = si.getValue(x, slv) + chr.getSkillStatValue(x, HEXA_SPIN_DRIVER);
                int life = si.getValue(time, slv) > 0 ? si.getValue(time, slv) : 20000;
                for (int i = 0; i < count && timeTraces.size() < cap; i++) {
                    timeTraces.add(new Object[]{chr.getPosition().deepCopy(), now + life});
                }
                return;
            }
            if (timeTraces.isEmpty()) {
                return;
            }
            var sai = si.getSecondAtomInfos().get(0);
            List<net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom> atoms = new ArrayList<>();
            for (Object[] t : timeTraces) {
                var sa = net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom.createFromInfo(chr, TIME_PIECE, sai);
                sa.setPosition((net.swordie.ms.util.Position) t[0]);
                atoms.add(sa);
            }
            timeTraces.clear();
            chr.spawnSecondAtoms(atoms);
        }
    }

    /** Time Generator: an Alpha hit has y% to give back z Time Force. */
    private void timeGenerator() {
        SkillInfo si = SkillData.getSkillInfoById(TIME_GENERATOR);
        int slv = chr.getSkillLevel(TIME_GENERATOR);
        if (si != null && slv > 0 && Util.succeedProp(si.getValue(y, slv))) {
            chr.healMP(si.getValue(z, slv), TIME_GENERATOR);
        }
    }

    /** Infinite Resonance: a direct skill hit gives y attack for the skill's time, shown as its buff. */
    private void infiniteResonance() {
        SkillInfo si = SkillData.getSkillInfoById(INFINITE_RESONANCE);
        int slv = chr.getSkillLevel(INFINITE_RESONANCE);
        if (si == null || slv <= 0) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndiePAD, new Option(si.getValue(y, slv), INFINITE_RESONANCE, si.getValue(time, slv)));
        tsm.sendSetStatPacket();
    }

    private void egoWeaponAlpha(TemporaryStatManager tsm) {
        Option o = new Option(1, EGO_WEAPON_ALPHA, EGO_WEAPON_ALPHA_SEC);
        o.xOption = 1;
        o.yOption = 1;
        tsm.putCharacterStatValue(EgoWeaponAlpha, o);
        tsm.sendSetStatPacket();
    }

    private void egoWeaponBeta() {
        chr.write(UserLocal.egoWeapon(EGO_WEAPON_BETA, chr.getPosition()));
    }

    public void zeroTag(int leftFormTimeForce) {
        SkillInfo si = SkillData.getSkillInfoById(DUAL_COMBAT);
        if (si != null) {
            chr.addSkillCoolTime(DUAL_COMBAT, (int) TimeUnit.SECONDS.toMillis(si.getValue(cooltime, 1)));
        }
        chr.swapZeroState(leftFormTimeForce);
        chr.getField().broadcastPacket(UserRemote.zeroTag(chr, chr.isZeroBeta()), chr);
    }

    /**
     * Double Time: once a skill use, every Alpha and Beta combo skill on cooldown but the used one's stage loses x ms.
     * The invisible ids are the follow-up hits of a use (Skill.wz addAttack, lingering tornadoes) and take nothing off.
     */
    static void doubleTime(Char chr, int skillID) {
        int stage = getOriginalByStageSkill(skillID);
        if (stage == 0 || !chr.hasSkill(DOUBLE_TIME)) {
            return;
        }
        SkillInfo used = SkillData.getSkillInfoById(skillID);
        SkillInfo si = SkillData.getSkillInfoOrLog(DOUBLE_TIME, "Double Time");
        if (used == null || used.isInvisible() || si == null) {
            return;
        }
        List<Integer> cooltimeSkills = new ArrayList<>();
        for (List<Integer> side : List.of(alphaSkills(), betaSkills())) {
            side.stream().filter(s -> getOriginalByStageSkill(s) != stage && chr.hasSkillOnCooldown(s))
                    .forEach(cooltimeSkills::add);
        }
        chr.reduceSkillCoolTime(cooltimeSkills, si.getValue(x, 1));
    }

    /** A cast counts for Double Time in its own form only: the other form's cast is the assist of an attack. */
    static void doubleTimeOnCast(Char chr, int skillID) {
        ZeroInfo zi = chr.getZeroInfo();
        if (zi != null && (getAlphaOrBetaSkill(skillID) == SIDE_BETA) == zi.isZeroBetaState()) {
            doubleTime(chr, skillID);
        }
    }

    private void applyDivineLeerOnMob(AttackInfo ai, int skillID) {
        Skill skill = chr.getSkill(DIVINE_LEER);
        if (skill == null) {
            return;
        }
        int slv = skill.getCurrentLevel();
        SkillInfo si = SkillData.getSkillInfoById(DIVINE_LEER);
        for (MobAttackInfo mai : ai.mobAttackInfo) {
            if (Util.succeedProp(si.getValue(prop, slv))) {
                Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                if (mob == null) {
                    continue;
                }
                mob.getTemporaryStat().createAndAddBurnedInfo(chr, skill);
            }
        }
    }

    private void applyCriticalBindOnMob(AttackInfo ai) {
        Skill skill = chr.getSkill(CRITICAL_BIND);
        if (skill == null) {
            return;
        }

        int slv = skill.getCurrentLevel();
        SkillInfo si = SkillData.getSkillInfoById(CRITICAL_BIND);
        var tOpt = si.getValue(time, slv);
        Option o = new Option(1, CRITICAL_BIND, tOpt);
        o.mobStunSkillCooldown = si.getValue(v, slv);
        for (MobAttackInfo mai : ai.mobAttackInfo) {
            if (Util.succeedProp(si.getValue(prop, slv))) {
                Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                if (mob == null) {
                    continue;
                }
                MobTemporaryStat mts = mob.getTemporaryStat();
                mts.addStatOptionsAndBroadcast(chr, MobStat.Freeze, o);
            }
        }
    }

    private void applyArmorSplitOnMob(AttackInfo ai) {
        Skill skill = chr.getSkill(ARMOR_SPLIT);
        if (skill == null) {
            return;
        }
        Option o = new Option();
        int slv = skill.getCurrentLevel();
        SkillInfo si = SkillData.getSkillInfoById(ARMOR_SPLIT);
        int amount = 1;
        o.tOption = si.getValue(time, slv);
        o.rOption = skill.getSkillId();
        for (MobAttackInfo mai : ai.mobAttackInfo) {
            if (Util.succeedProp(si.getValue(prop, slv))) {
                Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                if (mob == null) {
                    continue;
                }
                MobTemporaryStat mts = mob.getTemporaryStat();

                if (mts.hasCurrentMobStat(MobStat.MultiPMDR)) {
                    amount = mts.getCurrentOptionsByMobStat(MobStat.MultiPMDR).cOption;
                    if (amount < si.getValue(x, slv)) {
                        amount++;
                    }
                }
                o.nOption = si.getValue(y, slv) * amount;
                o.cOption = amount;
                mts.addStatOptionsAndBroadcast(chr, MobStat.MultiPMDR, o);
            }
        }
    }

    private void incrementDoubleTimeAlpha(int skillID) {
        if (chr.hasSkill(DOUBLE_TIME)) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            Option o = new Option();
            Option o1 = new Option();
            SkillInfo si = SkillData.getSkillInfoById(DOUBLE_TIME_ALPHA);
            int amount = 1;
            if (tsm.hasStat(TimeFastABuff)) {
                if (doubleTimePrevSkill == skillID) {
                    return;
                }
                amount = tsm.getOption(TimeFastABuff).nOption;
                if (amount < si.getMaxLevel()) {
                    amount++;
                }
            }
            doubleTimePrevSkill = skillID;
            o.nOption = amount;
            o.rOption = DOUBLE_TIME_ALPHA;
            o.tOption = si.getValue(time, amount);
            tsm.putCharacterStatValue(TimeFastABuff, o);
            if (tsm.hasStat(BlessingVSkill) && chr.hasSkill(Job.TRANSCENDENCE_BLESSING)) {
                SkillInfo blessingSI = SkillData.getSkillInfoById(Job.TRANSCENDENCE_BLESSING);
                int slv = chr.getSkillLevel(Job.TRANSCENDENCE_BLESSING);
                o1.nOption = blessingSI.getValue(x, slv);
                o1.rOption = TRANSCENDENCE_BLESSING_3; // Used for NextAttackEnhance
                o1.tOption = BLESSING_NEXT_ATTACK_SEC;
                tsm.putCharacterStatValue(NextAttackEnhance, o1);
            }
            tsm.sendSetStatPacket();
            chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillUse(DOUBLE_TIME_ALPHA, chr.getLevel(), chr.getSkillLevel(DOUBLE_TIME), 0)), chr);
        }
    }

    private void incrementDoubleTimeBeta(int skillID) {
        if (chr.hasSkill(DOUBLE_TIME)) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            Option o = new Option();
            Option o1 = new Option();
            SkillInfo si = SkillData.getSkillInfoById(DOUBLE_TIME_BETA);
            int amount = 1;
            if (tsm.hasStat(TimeFastBBuff)) {
                if (doubleTimePrevSkill == skillID) {
                    return;
                }
                amount = tsm.getOption(TimeFastBBuff).nOption;
                if (amount < si.getMaxLevel()) {
                    amount++;
                }
            }
            doubleTimePrevSkill = skillID;
            o.nOption = amount;
            o.rOption = DOUBLE_TIME_BETA;
            o.tOption = si.getValue(time, amount);
            tsm.putCharacterStatValue(TimeFastBBuff, o);
            if (tsm.hasStat(BlessingVSkill) && chr.hasSkill(Job.TRANSCENDENCE_BLESSING)) {
                SkillInfo blessingSI = SkillData.getSkillInfoById(Job.TRANSCENDENCE_BLESSING);
                int slv = chr.getSkillLevel(Job.TRANSCENDENCE_BLESSING);
                o1.nOption = blessingSI.getValue(x, slv);
                o1.rOption = TRANSCENDENCE_BLESSING_3; // Used for NextAttackEnhance
                o1.tOption = BLESSING_NEXT_ATTACK_SEC;
                tsm.putCharacterStatValue(NextAttackEnhance, o1);
            }
            tsm.sendSetStatPacket();
            chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillUse(DOUBLE_TIME_BETA, chr.getLevel(), chr.getSkillLevel(DOUBLE_TIME), 0)), chr);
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
        Field field = chr.getField();
        switch (skillID) {
            case THROWING_WEAPON:
            case ADV_THROWING_WEAPON:
            case HEXA_THROWING_WEAPON:
                Summon summon = Summon.getSummonBy(chr, skillID, slv);
                summon.setTemplateId(0);
                summon.setMoveAbility(MoveAbility.FixVMove);
                chr.getField().spawnSummonAndRemoveOld(summon);
                doubleTimeOnCast(chr, skillID);
                break;
            case TIME_DISTORTION:
                AffectedArea aa = AffectedArea.getPassiveAA(chr, skillID, slv);
                aa.setPosition(chr.getPosition());
                aa.setRect(aa.getPosition().getRectAround(si.getRects().get(0)));
                aa.setDelay((short) 5);
                chr.getField().spawnAffectedArea(aa);
                break;
            case TIME_HOLDING:
                Effect effect = Effect.skillUse(skillID, chr.getLevel(), slv, 0);
                chr.write(UserPacket.effect(effect));
                field.broadcastPacket(UserRemote.effect(chr.getId(), effect), chr);

                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieNotDamaged, o1, true);
                o2.nOption = 1;
                o2.rOption = skillID;
                o2.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieInfiniteMDF, o2);
                tsm.sendSetStatPacket();

                if (chr.getLevel() >= 200) {
                    o3.nOption = si.getValue(y, slv);
                    o3.rOption = TIME_HOLDING_2;
                    o3.tOption = si.getValue(x, slv);
                    tsm.putCharacterStatValue(IndieDamR, o3);
                }

                for (var skillId : chr.getSkillCoolTimes().keySet()) {
                    if (!SkillConstants.isNoCooltimeResetSkill(skillId)) {
                        chr.resetSkillCoolTime(skillId);
                    }
                }
                break;
            case TRANSCENDENTS_WILL: // Zero's Hero's Will: clears debuffs, immune for 3 sec
                tsm.removeAllDebuffs();
                tsm.putCharacterStatValue(AsrR, new Option(100, skillID, 3));
                break;
            case REWIND:
                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(ReviveOnce, o1, true);
                break;
            case FOCUSED_TIME:
                o1.rOption = skillID;
                o1.nOption = si.getValue(x, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePADR, o1); //Indie
                o2.rOption = skillID;
                o2.nOption = si.getValue(x, slv);
                o2.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieMADR, o2); //Indie
                break;
            case TWIN_BLADES_OF_TIME_START:
                o1.rOption = skillID;
                o1.nOption = 1;
                o1.tOption = TWIN_BLADES_KEYDOWN_SEC;
                tsm.putCharacterStatValue(IndieKeyDownTime, o1, true);
                tsm.putCharacterStatValue(IndieNotDamaged, o1, true);
                break;
            case CHRONO_BREAK:
                o1.nOption = si.getValue(y, slv);
                o1.rOption = skillID;
                o1.tOption = CHRONO_BREAK_SLOW_SEC;

                chr.write(UserLocal.skillCooltimeSetM(-skillID, 0));
                chr.write(UserLocal.skillCooltimeSetM(-skillID, 500));

                int size = inPacket.decodeByte();
                for (int i = 0; i < size; i++) {
                    int mobId = inPacket.decodeInt();

                    Life life = field.getLifeByObjectID(mobId);
                    if (!(life instanceof Mob)) {
                        continue;
                    }
                    Mob mob = (Mob) life;
                    MobTemporaryStat mts = mob.getTemporaryStat();
                    mts.addMobSkillOptionsAndBroadCast(MobStat.Speed, o1);
                }
                break;
            case EGO_WEAPON_BETA:
                si = SkillData.getSkillInfoById(EGO_WEAPON_ALPHA);
                var aaSize = inPacket.decodeInt(); // size
                var delay = Util.getRandom(3, 9);
                for (int i = 0; i < aaSize; i++) {
                    aa = AffectedArea.getPassiveAA(chr, skillID, slv);
                    aa.setPosition(inPacket.decodePositionInt());
                    aa.setRect(aa.getPosition().getRectAround(si.getFirstRect()));
                    aa.setDuration(EGO_WEAPON_BETA_AREA_MS);
                    aa.setDelay((short) delay);
                    delay += Util.getRandom(9, 15);
                    field.spawnAffectedArea(aa);
                }
                Effect eff = Effect.skillUse(skillID, chr.getLevel(), slv, 0);
                chr.write(UserPacket.effect(eff));
                chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), eff), chr);
                break;
        }
        tsm.sendSetStatPacket();
    }

    @Override
    public BypassCooldownCheckType canBypassCooldownCheck(int skillId, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (skillId == EGO_WEAPON_BETA) {
            chr.setSkillCooldown(skillId, (byte) sui.slv, attackInfo, sui, source); // hardcode-ok
            return BypassCooldownCheckType.BypassCheckAndCooldown;
        }
        if (source.isAttackRequest() && isHexaStageCooldownKey(skillId) && !chr.hasSkillOnCooldown(skillId)) {
            // the first hit pays the cooldown; the cast it opens lets the later hits through
            BypassCooldownCheckType firstHit = super.canBypassCooldownCheck(skillId, attackInfo, sui, source);
            SixthJobSkills.onCast(chr, skillId, attackInfo.slv);
            return firstHit;
        }
        return super.canBypassCooldownCheck(skillId, attackInfo, sui, source);
    }

    @Override
    public void handleSkillRemove(Char chr, int skillID, Map<CharacterTemporaryStat, Option> removedOptions) {
        if (skillID == TWIN_BLADES_OF_TIME_START) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            tsm.removeStatsBySkill(skillID);
        }
        super.handleSkillRemove(chr, skillID, removedOptions);
    }

    @Override
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option o) {
        Field field = chr.getField();
        if ((o.rOption == CHRONO_BREAK || o.rOption == HEXA_CHRONO_BREAK) && o.oOption instanceof Map) {
            int hits = 15;
            for (Map.Entry<Integer, Long> entry : ((Map<Integer, Long>) o.oOption).entrySet()) {
                int mobId = entry.getKey();
                long damage = entry.getValue();
                Life life = field.getLifeByObjectID(mobId);
                if ((!(life instanceof Mob))) {
                    continue;
                }

                ((Mob) life).damageBySkill(chr, CHRONO_BREAK_AFTER_HIT, chr.getSkillLevel(CHRONO_BREAK), hits, damage * hits);
            }

        }

        super.handleRemoveCTS(cts, o);
    }


    // Hit related methods ---------------------------------------------------------------------------------------------

    @Override
    public void handleHit(Client c, InPacket inPacket, HitInfo hitInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Skill immuneBarrier = chr.getSkill(IMMUNE_BARRIER);
        if (immuneBarrier == null) {
            super.handleHit(c, inPacket, hitInfo);
            return;
        }
        int slv = immuneBarrier.getCurrentLevel();
        SkillInfo si = SkillData.getSkillInfoById(IMMUNE_BARRIER);
        if (Util.succeedProp(si.getValue(prop, slv))) {
            Option o = new Option(IMMUNE_BARRIER, slv);
            int max = (int) (chr.getStat(Stat.mhp) * (si.getValue(x, slv) / 100D));
            o.nOption = max;
            o.xOption = max;
            chr.getTemporaryStatManager().putCharacterStatValue(ImmuneBarrier, o);
        }
        if (tsm.hasStat(ImmuneBarrier)) {
            Option o = tsm.getOption(ImmuneBarrier);
            int maxSoakDamage = o.nOption;
            int newDamage = Math.max(hitInfo.hpDamage - maxSoakDamage, 0);
            o.nOption = maxSoakDamage - (hitInfo.hpDamage - newDamage); // update soak value
            hitInfo.hpDamage = newDamage;
            o.setInMillis(false);
            o.tOption = si.getValue(time, slv);
            o.tStart = Util.getCurrentTime();
            o.tStartLong = System.currentTimeMillis();
            tsm.putCharacterStatValue(ImmuneBarrier, o);
            tsm.sendSetStatPacket();
        }
        super.handleHit(c, inPacket, hitInfo);
    }

    public void reviveByRewind() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        chr.heal(chr.getMaxHP(), false, true);
        tsm.removeStatsBySkill(REWIND);
        tsm.sendResetStatPacket();
        // invincible for y seconds after the rewind
        SkillInfo rsi = SkillData.getSkillInfoById(REWIND);
        int invincible = rsi == null ? 0 : rsi.getValue(y, 1);
        if (invincible > 0) {
            tsm.putCharacterStatValue(NotDamaged, new Option(1, REWIND, invincible));
            tsm.sendSetStatPacket();
        }
        chr.write(UserPacket.effect(Effect.skillSpecial(REWIND)));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillSpecial(REWIND)));
    }

    /** Every monster Zero defeats gives 1 WP, sent each time (GMS: ZERO_WP after each kill). */
    @Override
    public void handleMobDeath(net.swordie.ms.client.character.skills.info.AttackInfo attackInfo,
                               net.swordie.ms.life.mob.Mob mob) {
        super.handleMobDeath(attackInfo, mob);
        chr.addWpCoin(1);
        createWpOrb(mob);
    }

    /** The orb that flies from the defeated monster to Zero with each WP. */
    private void createWpOrb(Mob mob) {
        ForceAtomEnum fae = ForceAtomEnum.MOB_ORB_1;
        ForceAtomInfo fai = new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), Util.getRandomInclUpperBound(WP_ORB_IMPACT_MIN, WP_ORB_IMPACT_MAX),
                Util.getRandomInclUpperBound(WP_ORB_SECOND_IMPACT_MIN, WP_ORB_SECOND_IMPACT_MAX), Util.getRandomInclUpperBound(WP_ORB_ANGLE_MIN, WP_ORB_ANGLE_MAX),
                0, Util.getCurrentTime(), 0, 0, new Position());
        Position at = mob.getPosition();
        Rect body = new Rect(at.getX() - WP_ORB_HALF_WIDTH, at.getY() - WP_ORB_HEIGHT, at.getX() + WP_ORB_HALF_WIDTH, at.getY());
        chr.createForceAtom(new ForceAtom(true, chr.getId(), mob.getObjectId(), fae, false, 0, 0, fai, body,
                0, 0, new Position(), 0, new Position(), 0));
    }

    @Override
    public void onWarp(Field oldField, Field newField) {
        super.onWarp(oldField, newField);
        chr.updateWpCoin();
    }

    /** Not skill ids: kept out of Zero's own int constants, which the class pin tests read as skill ids. */
    private static final class Limits {
        static final int FORM_BETA_DIGIT = 1;
        static final int FORM_ALPHA_DIGIT = 2;
        static final int MAX_UNSPENT_AP = Short.MAX_VALUE;

        private Limits() {
        }
    }
}
