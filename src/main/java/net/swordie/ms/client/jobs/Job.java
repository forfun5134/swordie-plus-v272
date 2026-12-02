package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.AstraInfusion;
import net.swordie.ms.client.character.challenger.EmergencyEscape;
import net.swordie.ms.client.character.HyperBlink;
import net.swordie.ms.client.character.skills.SkillCooldownStart;
import net.swordie.ms.client.character.HeroicPassives;
import net.swordie.ms.client.character.damage.DamageCalc;
import net.swordie.ms.client.character.familiar.FamiliarPolicy;
import net.swordie.ms.client.jobs.common.HexaSkillHandler;
import net.swordie.ms.client.jobs.common.SixthJobSkills;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.client.jobs.anima.HoYoung;
import net.swordie.ms.client.jobs.anima.Lara;
import net.swordie.ms.client.jobs.flora.Ark;
import net.swordie.ms.client.jobs.legend.Mercedes;
import net.swordie.ms.client.jobs.nova.AngelicBuster;
import net.swordie.ms.client.jobs.nova.Cadena;
import net.swordie.ms.client.jobs.resistance.Citizen;
import net.swordie.ms.client.jobs.resistance.demon.DemonAvenger;
import net.swordie.ms.client.character.JobPathModule;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.CombatPower;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.runestones.RuneStone;
import net.swordie.ms.client.character.skills.*;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtomCollisionInfo;
import net.swordie.ms.client.character.skills.debuff.DebuffUtil;
import net.swordie.ms.client.character.skills.info.*;
import net.swordie.ms.client.character.skills.shootobject.ShootObjectSkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatBase;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.MatrixRecord;
import net.swordie.ms.client.jobs.adventurer.BeastTamer;
import net.swordie.ms.client.jobs.adventurer.archer.AdventurerMark;
import net.swordie.ms.client.jobs.adventurer.archer.Pathfinder;
import net.swordie.ms.client.jobs.adventurer.magician.Bishop;
import net.swordie.ms.client.jobs.adventurer.magician.Magician;
import net.swordie.ms.client.jobs.flora.Illium;
import net.swordie.ms.client.jobs.legend.Luminous;
import net.swordie.ms.client.jobs.resistance.BattleMage;
import net.swordie.ms.client.jobs.adventurer.warrior.DarkKnight;
import net.swordie.ms.client.jobs.adventurer.warrior.Hero;
import net.swordie.ms.client.jobs.adventurer.warrior.Paladin;
import net.swordie.ms.client.jobs.common.*;
import net.swordie.ms.client.jobs.cygnus.BlazeWizard;
import net.swordie.ms.client.jobs.cygnus.Mihile;
import net.swordie.ms.client.jobs.cygnus.NightWalker;
import net.swordie.ms.client.jobs.cygnus.WindArcher;
import net.swordie.ms.client.jobs.flora.Adele;
import net.swordie.ms.client.jobs.legend.Evan;
import net.swordie.ms.client.jobs.legend.Phantom;
import net.swordie.ms.client.jobs.legend.Shade;
import net.swordie.ms.client.jobs.nova.Kain;
import net.swordie.ms.client.jobs.nova.Kaiser;
import net.swordie.ms.client.jobs.resistance.Xenon;
import net.swordie.ms.client.character.MenuModule;
import net.swordie.ms.client.jobs.sengoku.Kanna;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyMember;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.user.ClientRecordHandler;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.events.Events;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.life.Life;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.life.mob.skill.BurnedInfo;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.RidingSkillData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.VCoreData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.loaders.containerclasses.SkillStringInfo;
import net.swordie.ms.loaders.containerclasses.VCoreInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.instance.instancehelper.quanah.BattlesimInstanceHelper;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.BypassCooldownCheckType.BypassCheck;
import static net.swordie.ms.client.character.skills.BypassCooldownCheckType.BypassCheckAndCooldown;
import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static net.swordie.ms.client.jobs.adventurer.warrior.Paladin.DIVINE_ECHO_MIMIC;
import static net.swordie.ms.client.jobs.cygnus.Mihile.*;


/**
 * Created on 1/2/2018.
 */
public abstract class Job {

    private static final Logger log = LogManager.getLogger();
    protected String resolution = ""; // For Custom Screen Effects
    protected Char chr;

    /** A Phantom's stolen-skill handler: its owner applies the shared hit part once for all of them. */
    private boolean stolenSkillHandler;

    // the angel ring summons (Archangel, Dark Angel, Archangel, White Angel), as novice skill ids
    private static final Set<Integer> ANGEL_SUMMON_NOVICE_SKILLS = Set.of(1085, 1087, 1090, 1179);

    // started on packet threads, stopped from buff-expiry timers
    private final Map<CharacterTemporaryStat, ScheduledFuture> ctsTimers = new ConcurrentHashMap<>();


    private static List<ICommonSkillHandler> getCommonSkillHandlers(Char chr) {
        return Arrays.asList(
                // Common Skills
                new DecentSkillHandler(chr),
                new GuildSkillHandler(chr),
                new ItemSkillHandler(chr),
                new OzSkillHandler(chr),
                new SoulSkillHandler(chr),
                new SpecialNodeSkillHandler(chr),
                new HexaSkillHandler(chr), // Sol Janus
                new AstraInfusionHandler(chr),

                new LinkSkillHandler(chr),

                // Maple Warrior
                new MapleWarriorSkillHandler(chr), // Handle only skills that are in 'SkillConstants.isMapleWarriorSkill'

                // Hero Will
                new HeroWillSkillHandler(chr) // Handle only skills that are in 'SkillConstants.isHeroWillSkill'
        );
    }


    public static final int OVERCOMING_TERROR = 80002537;

    public static final int HYPER_STAT_ARCANE_FORCE = 80000421;


    public static final int REBOOT = 80000186;
    public static final int REBOOT2 = 80000187;

    public static final int MAPLERUNNER_DASH = 80001965;
    public static final int ASTRA_INFUSION = AstraInfusion.SKILL; // Demon's Astra Force Shield


    /* Exclusive Spells */
    public static final int EXCLUSIVE_SPELL_KAISER = 60001005;
    public static final int EXCLUSIVE_SPELL_AB = 60011005;
    public static final int EXCLUSIVE_SPELL_CADENA = 60021005;
    public static final int EXCLUSIVE_SPELL_ILLIUM = 150001005;
    public static final int EXCLUSIVE_SPELL_ARK = 150011005;
    public static final int EXCLUSIVE_SPELL_ADELE = 150021005;
    public static final int EXCLUSIVE_SPELL_HOYOUNG = 160001005;
    public static final int EXCLUSIVE_SPELL_LARA = 160011005;


    /* Active Link Skills */
    public static final int CLOSE_CALL_SHADE_LINK = 80000169;
    public static final int CLOSE_CALL_SHADE_LINK_ORIGINAl = 20050286;
    public static final int SOLUS_ARK_LINK = 80000514;
    public static final int TIDE_OF_BATTLE = 80000268;
    public static final int TERMS_AND_CONDITION_AB_LINK = 80001155;
    public static final int TERMS_AND_CONDITION_AB_LINK_ORIGINAL = 60011219;
    public static final int KNIGHT_WATCH = 80001140;
    public static final int KNIGHT_WATCH_ORIGINAL = 50001214;
    public static final int INVINCIBLE_BELIEF = 80002758;
    private static final int EVAN_MP_RECOVERY = 22000013;
    private static final int KANNA_MP_RECOVERY = 42000008;
    private static final int BATTLE_MAGE_MP_RECOVERY = 32100008;
    public static final int EMPIRICAL_KNOWLEDGE = 80002762;
    /** GMS sends every Empirical Knowledge mark as just gained: elapsed 0 ms. */
    private static final int EMPIRICAL_KNOWLEDGE_MARK_ELAPSED_MS = 0;
    public static final int ADVENTURERS_CURIOSITY = 80002766;
    public static final int THIEFS_CUNNING = 80002770;
    public static final int PIRATE_BLESSING = 80002774;
    public static final int SPIRIT_OF_FREEDOM = 80000329;


    public static final int[] REMOVE_ON_STOP = new int[]{
            MAPLERUNNER_DASH
    };

    public static final int[] REMOVE_ON_WARP = new int[]{
            MAPLERUNNER_DASH,

            // Runes
            RuneStone.LIBERATE_THE_RUNE_OF_PURIFICATION,
            RuneStone.LIBERATE_THE_RUNE_OF_MIGHT,
            RuneStone.LIBERATE_THE_RUNE_OF_MIGHT_2,
            RuneStone.LIBERATE_THE_RUNE_OF_CONTACT,
            RuneStone.LIBERATE_THE_RUNE_OF_IGNITION,
            RuneStone.LIBERATE_THE_RUNE_OF_BLESSING
    };

    public static final int MAPLE_TREE_OF_PEACE = 80002593;


    // Common V Skills
    public static final int ROPE_LIFT = 400001000;
    public static final int DECENT_MYSTIC_DOOR_V = 400001001;
    public static final int DECENT_SHARP_EYES_V = 400001002;
    public static final int DECENT_HYPER_BODY_V = 400001003;
    public static final int DECENT_COMBAT_ORDERS_V = 400001004;
    public static final int DECENT_ADV_BLESSING_V = 400001005;
    public static final int DECENT_SPEED_INFUSION_V = 400001006;
    public static final int DECENT_HOLY_SYMBOL = 400001020;
    public static final int BLINK = 400001007;
    /** Soaring: each race's beginner job * 10000 + 1026 (Zero 100001026); the client knows it by the last four digits (272 0x14126cb90). */
    public static final int SOARING = 1026;
    public static final int BLINK_FLOAT = 400001052;
    public static final int ERDA_NOVA = 400001008;
    public static final int WILL_OF_ERDA = 400001009;
    public static final int ERDA_SHOWER = 400001036;
    private static final Rect ERDA_ORB_MOB_BOX = new Rect(-45, -110, 45, 0);
    public static final int ERDA_FOUNTAIN = 400001064; // Erda Shower with its right-click toggle on
    public static final int SOLAR_CREST = 400001059; // attack, then the Flame Emblem summon
    public static final int SOLAR_CREST_EMBLEM = 400001060;
    public static final int LOTUS_FLOWER = 400001061;
    public static final int AFTERIMAGE_OF_THE_OTHERWORLD = 400001065;
    public static final int HEXA_AFTERIMAGE_OF_THE_OTHERWORLD = 500001106;
    public static final int TRANSCENDENT_LIFE = 400001070;
    public static final int TRANSCENDENT_TIME = 400001071;
    public static final int DECENT_HOLY_FOUNTAIN = 400001097;
    public static final int POWER_OF_DESTINY = 400001092;
    public static final int POWER_OF_DESTINY_MIGHT = 400001093;
    public static final int POWER_OF_DESTINY_PERCEIVE = 400001094;
    public static final int POWER_OF_DESTINY_BOON = 400001095;
    public static final int POWER_OF_DESTINY_JOURNEY = 400001096;

    public static final int TRUE_ARACHNID_REFLECTION_SKILL_USE = 400001039;
    public static final int TRUE_ARACHNID_REFLECTION_SUMMON_1 = 400001040;
    public static final int TRUE_ARACHNID_REFLECTION_SUMMON_2 = 400001041;

    // First Branch V Skills
    public static final int WEAPON_AURA = 400011000;

    /** Weapon Aura's charges ("Weapon Aura Prepared", max w2): the client asks for one every s2 sec and casts need one. */
    /** A clone summon is drawn from the owner's look (the client has nothing to draw it from otherwise), the form a Zero is in. */
    public static void giveCloneLook(Summon summon, Char chr) {
        AvatarData ad = chr.getAvatarData();
        boolean beta = chr.isZeroBeta() && ad.getZeroAvatarLook() != null;
        summon.setAvatarLook(beta ? ad.getZeroAvatarLook() : ad.getAvatarLook());
    }

    public static int weaponAuraStack(Char chr) {
        var tsm = chr.getTemporaryStatManager();
        return tsm.hasStat(Warrior_AuraWeaponStack) ? tsm.getOption(Warrior_AuraWeaponStack).nOption : 0;
    }

    private static int weaponAuraMaxStack(Char chr) {
        return Math.max(1, SkillData.getSkillInfoById(WEAPON_AURA).getValue(SkillStat.w2, chr.getSkillLevel(WEAPON_AURA)));
    }

    /** The client's one-time ask when it starts tracking the skill: full charges unless some are already held. */
    public static void initWeaponAuraStack(Char chr) {
        if (chr.hasSkill(WEAPON_AURA)) {
            if (!chr.getTemporaryStatManager().hasStat(Warrior_AuraWeaponStack)) {
                setWeaponAuraStack(chr, weaponAuraMaxStack(chr));
            }
        }
    }

    /** The client's timed ask (every s2 sec while not full): one more charge. */
    public static void addWeaponAuraStack(Char chr) {
        if (chr.hasSkill(WEAPON_AURA)) {
            setWeaponAuraStack(chr, Math.min(weaponAuraMaxStack(chr), weaponAuraStack(chr) + 1));
        }
    }

    public static void setWeaponAuraStack(Char chr, int stack) {
        var tsm = chr.getTemporaryStatManager();
        stack = Math.max(0, stack);
        if (stack == 0) {
            tsm.removeStat(Warrior_AuraWeaponStack, false);
            tsm.sendResetStatPacket();
        } else {
            Option o = new Option();
            o.nOption = stack;
            o.rOption = WEAPON_AURA;
            tsm.putCharacterStatValue(Warrior_AuraWeaponStack, o);
            tsm.sendSetStatPacket();
        }
    }
    public static final int MANA_OVERLOAD = 400021000;
    public static final int GUIDED_ARROW = 400031000;
    private static final int IGNITION_RUNE_COOLTIME_MS = 2000;
    private static final int MOB_SKILL_ID_MASK = 0xFFFF;
    private static final int GUIDED_ARROW_START_DELAY = 840;
    private static final int GUIDED_ARROW_ARRIVE_RANGE = 300;

    public static final int GUIDED_ARROW_ATOM = 400031001;
    private static final int GUIDED_ARROW_ON = 1;
    public static final int VENOM_BURST_HIDDEN = 400040000;
    public static final int VENOM_BURST = 400041000;
    public static final int VENOM_BURST_ATTACK = 400041030;
    public static final int LOADED_DICE = 400051000;
    public static final int LUCKY_DICE = 400051001;

    // Second Branch V Skills
    public static final int IMPENETRABLE_SKIN = 400011066;
    public static final int TANADIAN_RUIN = 80002632;
    public static final int AEONIAN_RISE = 80002633;
    public static final int ETHEREAL_FORM = 400021060;
    public static final int VICIOUS_SHOT = 400031023;
    public static final int LAST_RESORT = 400041032;
    public static final int OVERDRIVE = 400051033;

    // Race V Skills
    public static final int FREUDS_WISDOM = 400001024;
    public static final int FREUDS_WISDOM_1 = 400001025;
    public static final int FREUDS_WISDOM_2 = 400001026;
    public static final int FREUDS_WISDOM_3 = 400001027;
    public static final int FREUDS_WISDOM_4 = 400001028;
    public static final int FREUDS_WISDOM_5 = 400001029;
    public static final int FREUDS_WISDOM_6 = 400001030;

    // V / HEXA skills handled here
    public static final int HEXA_MIGHT_OF_THE_NOVA = 500001072;
    public static final int HEXA_MIGHT_OF_THE_NOVA_BUFF = 500001073; // the revive, split from the attack
    public static final int TRANSCENDENT = 400001066;
    public static final int TRANSCENDENT_LIGHT = 400001067;
    public static final int HEXA_TRANSCENDENT = 500001080;
    public static final int HEXA_TRANSCENDENT_LIFE = 500001084;
    public static final int HEXA_TRANSCENDENT_TIME = 500001085;
    public static final int RING_OF_SAMSARA = 400001091;
    public static final int HEXA_RING_OF_SAMSARA = 500001141;
    public static final int HEXA_RING_OF_SAMSARA_2 = 500001142;
    public static final int HEXA_TWILIGHT_BLOOM = 500001139;
    public static final int HEXA_TWILIGHT_BLOOM_2 = 500001140;
    public static final int ELEMENTALISM_LINK = 80000004;
    public static final int HEXA_CONVERSION_OVERDRIVE_1 = 500001107;
    public static final int HEXA_CONVERSION_OVERDRIVE_2 = 500001110;
    public static final int HEXA_CONVERSION_OVERDRIVE_3 = 500001113;
    public static final int HEXA_CONVERSION_OVERDRIVE_4 = 500001116;
    public static final int HEXA_LOTUS_FLOWER_1 = 500001119;
    public static final int HEXA_LOTUS_FLOWER_2 = 500001120;
    public static final int HEXA_LOTUS_FLOWER_3 = 500001121;
    public static final int HEXA_LOTUS_FLOWER_4 = 500001122;
    public static final int HEXA_LOTUS_FLOWER_5 = 500001123;
    public static final int HEXA_LOTUS_FLOWER_6 = 500001124;
    public static final int HEXA_FREUDS_WISDOM_1 = 500001045;
    public static final int HEXA_FREUDS_WISDOM_2 = 500001046;
    public static final int HEXA_FREUDS_WISDOM_3 = 500001047;
    public static final int HEXA_FREUDS_WISDOM_4 = 500001048;
    public static final int HEXA_FREUDS_WISDOM_5 = 500001049;
    public static final int HEXA_FREUDS_WISDOM_6 = 500001050;
    public static final int HEXA_FREUDS_WISDOM_7 = 500001051;
    public static final int HEXA_FREUDS_WISDOM_8 = 500001052;
    public static final int HEXA_FREUDS_WISDOM_9 = 500001053;
    public static final int HEXA_FREUDS_WISDOM_10 = 500001054;
    public static final int HEXA_FREUDS_WISDOM_11 = 500001055;
    public static final int HEXA_FREUDS_WISDOM_12 = 500001056;
    public static final int HEXA_FREUDS_WISDOM_13 = 500001057;
    public static final int HEXA_FREUDS_WISDOM_14 = 500001058;
    public static final int HEXA_FREUDS_WISDOM_15 = 500001059;
    public static final int HEXA_FREUDS_WISDOM_16 = 500001060;
    public static final int HEXA_FREUDS_WISDOM_17 = 500001061;
    public static final int HEXA_FREUDS_WISDOM_18 = 500001062;

    public static final int RESISTANCE_INFANTRY_1 = 400001019;
    public static final int RESISTANCE_INFANTRY_2 = 400001022;
    public static final int HEXA_RESISTANCE_INFANTRY_BLASTER = 500001063;
    public static final int HEXA_RESISTANCE_INFANTRY_BATTLE_MAGE = 500001064;
    public static final int HEXA_RESISTANCE_INFANTRY_WILD_HUNTER = 500001065;
    public static final int HEXA_RESISTANCE_INFANTRY_XENON = 500001066;
    public static final int HEXA_RESISTANCE_INFANTRY_MECHANIC = 500001067;

    public static final int SENGOKU_FORCE_ASSEMBLE = 400001031;
    public static final int SENGOKU_FORCE_TAKEDA = 400001035;
    public static final int SENGOKU_FORCE_AYAME = 400001034;
    public static final int SENGOKU_FORCE_HARUAKI = 400001033;
    public static final int SENGOKU_FORCE_UESUGI = 400001032;

    public static final int MIGHT_OF_THE_NOVA = 400001014;
    public static final int MIGHT_OF_THE_NOVA_BUFF = 400001015;

    public static final int CONVERSION_OVERDRIVE = 400001037;
    public static final int CONVERSION_OVERDRIVE_ATTACK = 400001038;


    // V skill Blessings
    public static final int MAPLE_WORLD_GODDESS_BLESSING = 400001042;

    public static final int EMPRESS_CYGNUS_BLESSING = 400001043;

    public static final int TRANSCENDENCE_BLESSING_2 = 400001044;
    public static final int TRANSCENDENCE_BLESSING = 400001045;
    public static final int TRANSCENDENCE_BLESSING_3 = 400001056;

    public static final int GRANDIS_BLESSING = 400001046;
    public static final int GRANDIS_BLESSING_NOVA = 400001047;
    public static final int GRANDIS_BLESSING_FLORA = 400001048;
    public static final int GRANDIS_BLESSING_ANIMA = 400001049;

    public static final int OTHERWORLD_GODDESS_BLESSING = 400001050;
    public static final int BLESSING_OF_RECOVERY = 400001051;
    public static final int AEGIS_BLESSING = 400001053;
    public static final int BLESSING_OF_FORTITUDE = 400001054;
    public static final int OTHERWORLDY_VOID = 400001055;

    public static final int PRINCESS_SAKUNOS_BLESSING = 400001057;


    private static final int[] otherworldBlessings = new int[] {
            BLESSING_OF_RECOVERY,
            AEGIS_BLESSING,
            BLESSING_OF_FORTITUDE,
            OTHERWORLDY_VOID,
    };





    //region Job Logic methods  ----------------------------------------------------------------------------------------
    public Job(Char chr) {
        this.chr = chr;

        var qm = chr.getQuestManager();
        if (chr.getLevel() >= 140 && !qm.hasQuestCompleted(QuestConstants.VOYAGE_PRE_QUEST)) {
            chr.getQuestManager().completeQuest(QuestConstants.VOYAGE_PRE_QUEST); // Voyage
        }
    }



    public abstract boolean isHandlerOfJob(short id);

    public void markStolenSkillHandler() {
        stolenSkillHandler = true;
    }

    // the V blessings: BlessingVSkill is the server's own record, the client reads FifthGoddessBless (r = the blessing)
    protected static void putBlessing(TemporaryStatManager tsm, Option o) {
        putBlessing(tsm, o, false);
    }

    protected static void putBlessing(TemporaryStatManager tsm, Option o, boolean noBuffDurationInc) {
        tsm.putCharacterStatValue(BlessingVSkill, o, noBuffDurationInc);
        tsm.putCharacterStatValue(FifthGoddessBless, o.deepCopy(), noBuffDurationInc);
    }

    /** a 4th job skill this server used to hand out from 1st job on: taken back below 4th job */
    protected void removeSkillBeforeFourthJob(int skillId) {
        if (JobConstants.getJobLevel(chr.getJob()) < 4 && chr.hasSkill(skillId)) {
            chr.removeSkillAndSendPacket(skillId);
        }
    }



    public SkillInfo getInfo(int skillID) {
        return SkillData.getSkillInfoById(skillID);
    }

    /** The stat summed over the skills the character has (each at its own level); 0 for skills it lacks. */
    protected int sumSkillStat(SkillStat stat, int... skillIds) {
        int total = 0;
        for (int skillId : skillIds) {
            total += chr.getSkillStatValue(stat, skillId);
        }
        return total;
    }



    protected Char getChar() {
        return chr;
    }
    //endregion Job Logic methods  -------------------------------------------------------------------------------------



    //region Attack related methods ------------------------------------------------------------------------------------
    /** True when the job registers this skill's extra skills itself, so the data-driven registration is skipped. */
    public boolean registersExtraSkills(int skillId) {
        return false;
    }

    /** True on the caster's own run of a party skill (the handler runs once per member, with that member's stats). */
    protected static boolean isCasterCall(Char chr, TemporaryStatManager tsm) {
        return tsm.getChr() == null || tsm.getChr() == chr;
    }

    /** True when the job's own cast handling picks the party members a mass-spell skill reaches. */
    public boolean handlesOwnPartyTargets(int skillId) {
        return false;
    }

    /** True when the job sends its final attack requests itself; the attack handler then sends none. */
    public boolean sendsFinalAttackRequest() {
        return false;
    }

    /** Runs once the attack's damage, kills and drops have gone out; the procs GMS sends after them go here. */
    public void afterAttackDamage(Client c, AttackInfo attackInfo) {
    }

    public void handleAttack(Client c, AttackInfo attackInfo) {
        Char chr = c.getChr();
        if(chr == null || !chr.isOnline() || chr.getUser() == null) {
            log.error(String.format("[CharId: %d] Tried handling attack for char while being offline.", chr.getId()));
            c.write(WvsContext.returnToTitle());
            c.close();
            return;
        }
        if (chr.isSkillInfoMode()) {
            SkillStringInfo ssi = StringData.getSkillStringById(attackInfo.skillId);
            if (ssi != null) {
                chr.chatMessage(ChatType.Mob, "Name: " + ssi.getName());
                chr.chatMessage(ChatType.Mob, "Desc: " + ssi.getDesc());
                chr.chatMessage(ChatType.Mob, "h: " + ssi.getH());
            }
        }
        Field field = chr.getField();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Skill skill = SkillData.getSkillDeepCopyById(attackInfo.skillId);
        int skillID = 0;
        SkillInfo si = null;
        boolean hasHitMobs = attackInfo.mobAttackInfo.size() > 0;
        int slv = 0;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skill.getSkillId());
            slv = (byte) chr.getSkillLevel(skill.getSkillId());
            skillID = skill.getSkillId();
        }
        elementalism(attackInfo);

        giveFamiliarsKillExp(chr, attackInfo);

        if (tsm.hasStat(GuidedArrow) && !SkillConstants.isForceAtomSkill(attackInfo.skillId) && hasHitMobs) {
            guideGuidedArrowForceAtom(attackInfo);
        }

        if (stackingLinkLevel(chr, EMPIRICAL_KNOWLEDGE) > 0) {
            empiricalKnowledge(attackInfo);
        }

        venomBurstPassiveDoT(attackInfo);

        if (hasHitMobs) {
            recoverOnHit(chr, attackInfo);
            useRunesOnHit(chr, tsm, attackInfo);
            applyPierreCap(tsm, attackInfo);
            Events.onAttack(chr, attackInfo);
            materialiseIncarnationOnHit(chr, tsm, field, attackInfo);
        }

        getCommonSkillHandlers(chr).forEach(handler -> handler.handleAttack(c, attackInfo));

        // Special Node Activation
        chr.getSpecialNode().onAttack(chr, attackInfo);

        useCommonAttackSkill(chr, tsm, field, attackInfo, skillID, slv, si);
    }

    private void giveFamiliarsKillExp(Char chr, AttackInfo attackInfo) {
        // Familiar Exp Obtain
        if (!FamiliarPolicy.officialLike(chr)
                && chr.getFamiliarCodexManager() != null && chr.getFamiliarCodexManager().isFamiliarsSummoned()) {
            for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                if (mai.mobDies) {
                    for (Familiar f : chr.getField().getFamiliarsByChrId(chr.getId())) {
                        if (f.isMaxLv()) {
                            continue;
                        }
                        f.incLvExp(GameConstants.EXP_PER_KILL);
                        if (f.canLevelUp()) {
                            f.doLevelUp(chr);
                        }
                    }
                }
            }
        }
    }

    private void recoverOnHit(Char chr, AttackInfo attackInfo) {
        var totaldmg = attackInfo.totalDamageDealt;
        vampiricTouch(totaldmg);
        mpRecoveryProc(attackInfo);

        // Recover HP  as % of total dmg done
        if (chr.getTotalStat(BaseStat.hpDrain) > 0) {
            int healedR = Math.min(chr.getTotalStat(BaseStat.hpDrain), 100);
            int healed = (int) ((healedR / 100D) * totaldmg);
            chr.heal(Math.min(chr.getMaxHP(), Math.max(0, healed)));
        }
        // Recover MP  as % of total dmg done
        if (chr.getTotalStat(BaseStat.mpDrain) > 0) {
            int healedR = Math.min(chr.getTotalStat(BaseStat.mpDrain), 100);
            int healed = (int) ((healedR / 100D) * totaldmg);
            chr.healMP(Math.min(chr.getMaxMP(), Math.max(0, healed)));
        }


        // 70% chance to recover X% of MaxHP
        if (chr.getTotalStat(BaseStat.onHitHpRecoveryR) > 0 && !chr.hasSkillOnCooldown(SkillChangeConstants.LEGION_CHANCE_HEAL_HP_SKILLID) && Util.succeedProp(SkillChangeConstants.CHANCE_TO_HEAL_HP)) {
            chr.addSkillCoolTime(SkillChangeConstants.LEGION_CHANCE_HEAL_HP_SKILLID, SkillChangeConstants.HEAL_COOLTIME); // Legion  |  70% chance HP heal
            chr.heal(chr.getHPPerc(Math.min(100, chr.getTotalStat(BaseStat.onHitHpRecoveryR))));
        }
        // 70% chance to recover X% of MaxMP
        if (chr.getTotalStat(BaseStat.onHitMpRecoveryR) > 0 && !chr.hasSkillOnCooldown(SkillChangeConstants.LEGION_CHANCE_HEAL_MP_SKILLID) && Util.succeedProp(SkillChangeConstants.CHANCE_TO_HEAL_MP)) {
            chr.addSkillCoolTime(SkillChangeConstants.LEGION_CHANCE_HEAL_MP_SKILLID, SkillChangeConstants.HEAL_COOLTIME); // Legion  |  70% chance MP heal
            chr.healMP(chr.getMPPerc(Math.min(100, chr.getTotalStat(BaseStat.onHitMpRecoveryR))));
        }
    }

    private void useRunesOnHit(Char chr, TemporaryStatManager tsm, AttackInfo attackInfo) {
        // Purification Rune
        if (tsm.hasStatBySkillId(RuneStone.LIBERATE_THE_RUNE_OF_PURIFICATION)) {
            doPurificationRune(attackInfo);
        }

        if (tsm.hasStatBySkillId(RuneStone.LIBERATE_THE_RUNE_OF_IGNITION) && !chr.hasSkillOnCooldown(RuneStone.LIBERATE_THE_RUNE_OF_IGNITION)) {
            chr.write(FieldPacket.registerExtraSkill(chr, RuneStone.LIBERATE_THE_RUNE_OF_IGNITION, Collections.singletonList(RuneStone.LIBERATE_THE_RUNE_OF_IGNITION)));
            chr.addSkillCoolTime(RuneStone.LIBERATE_THE_RUNE_OF_IGNITION, IGNITION_RUNE_COOLTIME_MS);
        }
    }

    private void applyPierreCap(TemporaryStatManager tsm, AttackInfo attackInfo) {
        //Pierre Hat functionality
        if (tsm.hasStat(CapDebuff)) {
            int msID = tsm.getOption(CapDebuff).rOption & MOB_SKILL_ID_MASK;
            boolean isRed = msID == MobSkillID.CapDebuffRed.getVal();
            for (MobAttackInfo mobAttackInfo : attackInfo.mobAttackInfo) {
                if (mobAttackInfo.mob == null) {
                    continue;
                }
                int multiplier = 1;

                if (mobAttackInfo.mob.getTemplateId() == BossConstants.PIERRE_CHAOS_RED || mobAttackInfo.mob.getTemplateId() == BossConstants.PIERRE_NORMAL_RED) {
                    multiplier = isRed ? -1 : 2;
                } else if (mobAttackInfo.mob.getTemplateId() == BossConstants.PIERRE_CHAOS_BLUE || mobAttackInfo.mob.getTemplateId() == BossConstants.PIERRE_NORMAL_BLUE) {
                    multiplier = isRed ? 2 : -1;
                }
                for(int i = 0; i < mobAttackInfo.damages.length; i++) {
                    mobAttackInfo.damages[i] *= multiplier;
                }
                mobAttackInfo.totalDamage *= multiplier;
            }
        }
    }

    /**
     * Erda Shower sends an erda orb from each monster it hits to the caster, after the cooldown. GMS's rect is the
     * monster's frame box (Mob.wz stand/0 lt/rb) at its position, mirrored when it faces right (the
     * move action's low bit is 1 facing left); a box of a small monster's size stands in for mobs with no frame box.
     */
    void sendErdaShowerAtoms(Char chr, AttackInfo attackInfo) {
        int createTime = Util.getCurrentTime();
        for (var mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null || mob.getPosition() == null) {
                continue;
            }
            ForceAtomInfo orb = ForceAtomInfo.scattered(chr.getNewForceAtomKey(), ForceAtomEnum.ERDA_SHOWER, createTime, 0,
                    new Position());
            chr.createForceAtom(new ForceAtom(true, chr.getId(), mob.getObjectId(), ForceAtomEnum.ERDA_SHOWER, false,
                    chr.getId(), ERDA_SHOWER, orb, mob.getPosition().getRectAround(erdaOrbBox(mob)), 0, 0, null, 0,
                    null, 0));
        }
    }

    private static Rect erdaOrbBox(Mob mob) {
        MobInfo info = mob.getMobInfo();
        Rect box = info == null ? null : info.getFrameBox();
        if (box == null) {
            return ERDA_ORB_MOB_BOX;
        }
        boolean left = (mob.getMoveAction() & 1) != 0;
        return left ? box : new Rect(-box.getRight(), box.getTop(), -box.getLeft(), box.getBottom());
    }

    /** An Erda Shower orb reached the caster: x seconds off the cooldown, which GMS answers with the time left. */
    public void onErdaShowerOrbCollected() {
        long left = chr.getRemainingCoolTime(ERDA_SHOWER);
        SkillInfo si = SkillData.getSkillInfoById(ERDA_SHOWER);
        if (left <= 0 || si == null) {
            return;
        }
        int cut = si.getValue(x, Math.max(1, chr.getSkillLevel(ERDA_SHOWER))) * 1000;
        chr.addSkillCoolTime(ERDA_SHOWER, (int) Math.max(0, left - cut));
    }

    /** True Arachnid Reflection's spider: 400001041 (its attack info has magicAttack) for the magic jobs, else 400001040. */
    static int trueArachnidReflectionSummon(int job) {
        return CombatPower.isMagicJob(job) ? TRUE_ARACHNID_REFLECTION_SUMMON_2 : TRUE_ARACHNID_REFLECTION_SUMMON_1;
    }

    private void materialiseIncarnationOnHit(Char chr, TemporaryStatManager tsm, Field field, AttackInfo attackInfo) {
        // Kain - Incarnation
        if (tsm.hasStat(IncarnationAura)) { // has Incarnation Aura
            var opt = tsm.getOption(IncarnationAura);
            var ownerId = opt.xOption;
            if (ownerId != chr.getId()) { // is Not the owner of the Aura
                var owner = field.getCharByID(ownerId);
                if (owner != null && JobConstants.isKain(owner.getJob()) && owner.hasSkill(Kain.DEATH_BLESSING)) { // owner must not be null, be a Kainm and have Death Blessing skill
                    ((Kain) owner.getJobHandler()).materialiseDeathBlessingViaIncarnation(attackInfo);
                }
            }
        }
    }

    private void useCommonAttackSkill(Char chr, TemporaryStatManager tsm, Field field, AttackInfo attackInfo, int skillID, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        switch (skillID) {
            case ERDA_SHOWER:
                sendErdaShowerAtoms(chr, attackInfo);
                break;
            case SOLAR_CREST:
                // Mitra's Fire leaves the Flame Emblem where it struck
                if (!attackInfo.mobAttackInfo.isEmpty()) {
                    Summon emblem = Summon.getSummonBy(chr, SOLAR_CREST_EMBLEM, Math.max(1, slv));
                    emblem.setMoveAbility(MoveAbility.Walk);
                    Mob first = attackInfo.mobAttackInfo.get(0).mob;
                    if (first != null) {
                        emblem.setPosition(first.getPosition().deepCopy());
                        var fh = chr.getField().findFootHoldBelow(emblem.getPosition());
                        emblem.setCurFoothold(fh != null ? (short) fh.getId() : 0);
                    }
                    chr.getField().spawnSummonAndRemoveOld(emblem);
                    SkillBuffs.giveSummonBuffIcon(chr, SOLAR_CREST_EMBLEM, Math.max(1, slv));
                }
                break;
            case ERDA_NOVA:
                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);

                DebuffUtil.applyDebuffOnMobs(chr, MobStat.Stun, o1, attackInfo.getMobIds());
                break;
            case MIGHT_OF_THE_NOVA:
            case HEXA_MIGHT_OF_THE_NOVA: // the attack grants the revive once (HEXA_MIGHT_OF_THE_NOVA_BUFF)
                if (tsm.hasStatBySkillId(Bishop.HEAVENS_DOOR)) {
                    return;
                }
                // HEXA splits the revive buff (no time value) from the attack; fall back to the base time
                int novaBuff = skillID == HEXA_MIGHT_OF_THE_NOVA ? HEXA_MIGHT_OF_THE_NOVA_BUFF : MIGHT_OF_THE_NOVA_BUFF;
                si = SkillData.getSkillInfoById(novaBuff);
                int novaTime = si != null ? si.getValue(time, slv) : 0;
                if (novaTime <= 0) {
                    SkillInfo baseBuff = SkillData.getSkillInfoById(MIGHT_OF_THE_NOVA_BUFF);
                    novaTime = baseBuff != null ? baseBuff.getValue(time, slv) : 0;
                }
                o1.nOption = 1;
                o1.rOption = novaBuff;
                o1.tOption = novaTime;
                tsm.putCharacterStatValue(ReviveOnce, o1, true);
                tsm.sendSetStatPacket();
                break;
            case CONVERSION_OVERDRIVE_ATTACK:
                si = SkillData.getSkillInfoById(CONVERSION_OVERDRIVE);
                slv = (byte) chr.getSkillLevel(CONVERSION_OVERDRIVE);
                chr.addSkillCoolTime(CONVERSION_OVERDRIVE_ATTACK, si.getValue(x, slv) * 1000);
                break;
            case TRUE_ARACHNID_REFLECTION_SKILL_USE:
                int arachnidId = trueArachnidReflectionSummon(chr.getJob());
                Summon arachnid = Summon.getSummonBy(chr, arachnidId, slv);
                arachnid.setAssistType(AssistType.ExplosionAttack);
                arachnid.setMoveAbility(MoveAbility.Stop);
                arachnid.setTemplateId(0);
                field.spawnSummonAndRemoveOld(arachnid);
                SkillBuffs.giveSummonBuffIcon(chr, arachnidId, slv);
                ArachnidAttackMode.start(arachnid, SkillData.getSkillInfoById(skillID).getValue(SkillStat.q, slv));
                break;
        }
    }




    private void doPurificationRune(AttackInfo attackInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        var skillId = RuneStone.LIBERATE_THE_RUNE_OF_PURIFICATION;
        Field field = chr.getField();
        Summon purificationSummon = field.getSummonByChrAndSkillId(chr, skillId);
        if (purificationSummon == null || tsm.getOption(RuneOfPurification).nOption == 2) {
            return;
        }
        var inc = Util.getRandom(6, 9);
        ForceAtomEnum fae = ForceAtomEnum.RUNE_OF_PURIFICATION_1;
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null) {
                continue;
            }

            mob.getField().broadcastPacket(MobPool.specialSelectedEffectBySkill(mob, skillId, chr.getId()));
            ForceAtomInfo fai = new ForceAtomInfo(chr.getNewForceAtomKey(), inc, 35, 5,
                    0, 0, Util.getCurrentTime(), 0, 0,
                    new Position());
            chr.createForceAtom(new ForceAtom(true, chr.getId(), mob.getObjectId(), fae,
                    false, mob.getObjectId(), skillId, fai, mob.getRectAround(new Rect(-200, -200, 200, 200)), 0, 0,
                    purificationSummon.getPosition(), 0, purificationSummon.getPosition(), 0));
        }

        Option o = new Option();
        var gauge = tsm.getOption(RuneOfPurification).xOption;
        var newGauge = Math.min(1000, gauge + (5 * attackInfo.mobCount));
        o.nOption = newGauge >= 1000 ? 2 : 1; // 2 means attack | 1 means gather energy
        o.rOption = skillId;
        o.tOption = (int) tsm.getRemainingTime(RuneOfPurification, skillId);
        o.xOption = newGauge;
        o.setInMillis(true);
        tsm.putCharacterStatValue(RuneOfPurification, o, true);
        tsm.sendSetStatPacket();
    }



    private void empiricalKnowledge(AttackInfo attackInfo) {
        Mob selectedMob = getMobForEmpiricalKnowledge(attackInfo);
        if (selectedMob == null) {
            return;
        }

        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();

        SkillInfo si = SkillData.getSkillInfoById(EMPIRICAL_KNOWLEDGE);
        int slv = stackingLinkLevel(chr, EMPIRICAL_KNOWLEDGE);

        if (!Util.succeedProp(si.getValue(prop, slv)) || slv <= 0) {
            return;
        }

        int stack = 1;
        int maxStack = si.getValue(x, slv);

        if (tsm.hasStat(EmpiricalKnowledge) && tsm.getOption(EmpiricalKnowledge).xOption == selectedMob.getObjectId()) {
            stack = tsm.getOption(EmpiricalKnowledge).nOption;
            if (stack < maxStack) {
                stack++;
            }
        }

        o.nOption = stack;
        o.rOption = si.getSkillId();
        o.tOption = si.getValue(time, slv);
        o.xOption = selectedMob.getObjectId();

        tsm.putCharacterStatValue(EmpiricalKnowledge, o, true);
        tsm.sendSetStatPacket();
        chr.write(empiricalKnowledgeMark(selectedMob.getObjectId(), stack, si.getValue(time, slv)));
    }

    /** The client keeps the stacks it adds to its damage on this mark, not on the stat (SET_MOB_ADVENTURER_MARK). */
    public static OutPacket empiricalKnowledgeMark(int mobObjectId, int stack, int durationSec) {
        return UserLocal.setStackedMobAdvMark(EMPIRICAL_KNOWLEDGE,
                List.of(new AdventurerMark.Stacked(mobObjectId, stack, EMPIRICAL_KNOWLEDGE_MARK_ELAPSED_MS)),
                (int) TimeUnit.SECONDS.toMillis(durationSec));
    }



    private Mob getMobForEmpiricalKnowledge(AttackInfo attackInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Field field = chr.getField();
        int curMobObjId = tsm.hasStat(EmpiricalKnowledge) ? tsm.getOption(EmpiricalKnowledge).xOption : -1;

        boolean hitsPrevMob = attackInfo.mobAttackInfo.stream().anyMatch(mai -> mai.mobId == curMobObjId);

        if (hitsPrevMob) {
            Mob mob = (Mob) field.getLifeByObjectID(curMobObjId);
            return mob;
        } else {
            List<Mob> mobList = new ArrayList<>();
            boolean hasBossMob = false;
            for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                Mob mob = mai.mob;
                if (mob == null) {
                    continue;
                }
                mobList.add(mob);
                if (mob.isBoss()) {
                    hasBossMob = true;
                }
            }
            return hasBossMob ? mobList.stream().filter(Mob::isBoss).findAny().orElse(null) : mobList.stream().findAny().orElse(null);
        }
    }



    private void doVenomBurst() {
        if (!chr.hasSkill(VENOM_BURST)) {
            return;
        }

        var maxMobsHit = 10;
        SkillInfo si = SkillData.getSkillInfoById(VENOM_BURST);
        Rect rect = chr.getPosition().getRectAround(si.getFirstRect());
        Field field = chr.getField();
        List<Integer> hitMobs = new ArrayList<>();
        List<Mob> mobs = field.getMobsInRect(rect);
        Set<Integer> skillDots = new HashSet<>();
        for (Mob mob : mobs) {
            if (hitMobs.size() >= maxMobsHit) {
                break;
            }
            MobTemporaryStat mts = mob.getTemporaryStat();
            if (mts.hasBurnFromOwner(chr.getId())) {
                long dmg = 0;
                Set<BurnedInfo> removedBis = mts.getBurnsFromOwner(chr.getId());
                removedBis.forEach(bi -> skillDots.add(bi.getSkillId()));
                for (var bi : removedBis) {
                    dmg += bi.getRemainingDamage();
                }
                mts.removeBurnedInfosByChr(chr);
                if (dmg > 0) {
                    mob.damageBySkill(chr, VENOM_BURST, chr.getSkillLevel(VENOM_BURST), 1, dmg);
                }

                if (mob.isAlive()) {
                    hitMobs.add(mob.getObjectId());
                }
            }
        }
        for (Mob mob : mobs.stream().limit(maxMobsHit).collect(Collectors.toList())) {
            if (hitMobs.contains(mob.getObjectId())) {
                continue;
            }
            MobTemporaryStat mts = mob.getTemporaryStat();
            if (!mts.hasBurnFromOwner(chr.getId())) {
                for (int skillId : skillDots) {
                    mts.createAndAddBurnedInfo(chr, skillId, chr.getSkillLevel(skillId));
                }
            }
        }
        if (hitMobs.size() > 0 && hitMobs.size() <= maxMobsHit) {
            chr.write(UserLocal.userBonusAttackRequest(VENOM_BURST_ATTACK, hitMobs));
        }
    }



    private void venomBurstPassiveDoT(AttackInfo attackInfo) {
        if (!chr.hasSkill(VENOM_BURST)) {
            return;
        }

        var slv = chr.getSkillLevel(VENOM_BURST);
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null) {
                continue;
            }
            MobTemporaryStat mts = mob.getTemporaryStat();
            mts.createAndAddBurnedInfo(chr, VENOM_BURST_HIDDEN, slv);
        }
    }



    private void guideGuidedArrowForceAtom(AttackInfo attackInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Field field = chr.getField();
        int faKey = tsm.getOption(GuidedArrow).xOption;
        Rect rect = chr.getRectAround(new Rect(-350, -150, 100, 50));
        if (!chr.isLeft()) {
            rect = rect.horizontalFlipAround(chr.getPosition().getX());
        }
        Mob mob = attackInfo.mobAttackInfo.stream().map(mai -> mai.mob).filter(Objects::nonNull).findFirst().orElse(null);
        if (mob == null) {
            if (field.getMobsInRect(rect).size() <= 0) {
                return;
            }
            mob = Util.getRandomFromCollection(field.getMobsInRect(rect));
        }
        chr.getField().broadcastPacket(FieldPacket.guideForceAtom(chr.getId(), faKey, mob.getObjectId()));
    }



    public void bonusConversionOverdriveAttack() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!JobConstants.isFlora(chr.getJob()) || !tsm.hasStat(ConversionOverdrive) || chr.hasSkillOnCooldown(CONVERSION_OVERDRIVE_ATTACK)) {
            return;
        }
        // the buff carries the id it was cast with (the base 5th skill or a HEXA variant); keep working off that id
        Option cur = tsm.getOption(ConversionOverdrive);
        int castId = cur != null && cur.rOption != 0 ? cur.rOption : CONVERSION_OVERDRIVE;
        if (!chr.hasSkill(castId)) {
            return;
        }

        chr.write(UserLocal.userBonusAttackRequest(CONVERSION_OVERDRIVE_ATTACK));
        chr.addSkillCoolTime(CONVERSION_OVERDRIVE_ATTACK, 4000);


        // Update Damage
        var remainingTime = tsm.getRemainingTime(ConversionOverdrive, castId);
        tsm.removeStatsBySkill(castId);
        Option o1 = new Option();
        Option o2 = new Option();

        o1.nOption = 1;
        o1.rOption = castId;
        o1.tOption = (int) remainingTime;
        o1.setInMillis(true);
        tsm.putCharacterStatValue(ConversionOverdrive, o1);

        var max = chr.getSkillStatValue(y, castId);
        var dmgInc = (int) ((chr.getMP() / ((double) chr.getMaxMP())) * max);
        o2.nOption = dmgInc;
        o2.rOption = castId;
        o2.tOption = (int) remainingTime;
        o2.setInMillis(true);
        tsm.putCharacterStatValue(IndieDamR, o2);

        tsm.sendSetStatPacket();
    }

    private int elementalismCount;

    /**
     * Elementalism (Kanna 40020002 / link 80000004): after x attack-skill uses, the next one gives indieDamR for the
     * skill's time. Uses made while the buff is up count too, so on GMS it renews every x + 1 uses.
     */
    void elementalism(AttackInfo attackInfo) {
        if (attackInfo.skillId == 0 || attackInfo.summon != null || attackInfo.attackHeader == net.swordie.ms.handlers.header.OutHeader.SUMMONED_ATTACK) {
            return;
        }
        int id = Kanna.ELEMENTALISM;
        int lv = chr.getSkillLevel(id);
        if (lv <= 0) {
            id = ELEMENTALISM_LINK;
            lv = chr.getSkillLevel(id);
        }
        SkillInfo esi = lv > 0 ? SkillData.getSkillInfoById(id) : null;
        if (esi == null || esi.getValue(indieDamR, lv) <= 0) {
            return;
        }
        if (elementalismCount < esi.getValue(x, lv)) {
            elementalismCount++;
            return;
        }
        elementalismCount = 0;
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndieDamR, new Option(esi.getValue(indieDamR, lv), id, esi.getValue(time, lv)), true);
        tsm.sendSetStatPacket();
    }



    public int getFinalAttackSkill() {
        return 0;
    }

    /** The final attack the client is asked for after this attack (one request per attack). */
    public int getFinalAttackSkill(AttackInfo attackInfo) {
        return getFinalAttackSkill();
    }

    /** Drops the hits of an attack its skill can't land, before they are applied. */
    public void keepLandingHits(AttackInfo attackInfo) {
    }

    /** the face picked for Loaded Dice (a quest record; 1 until the player picks one) */
    protected int loadedDiceFace() {
        int qr = GameConstants.LOADED_DICE_SELECTION;
        if (chr.getQuestManager().getQuestById(qr) == null) {
            chr.getScriptManager().createQuestWithQRValue(qr, "1");
        }
        String face = chr.getScriptManager().getQRValue(qr);
        if (face == null || !face.trim().matches("[0-9]{1,9}")) {
            log.warn("[Job] bad Loaded Dice record '" + face + "' for " + chr.getId() + ", using 1");
            return 1;
        }
        return Integer.parseInt(face.trim());
    }

    /** a Double Down roll with Loaded Dice: the two rolled faces and the picked one, shown to the caster */
    protected void showLoadedDiceRoll(int first, int second, int picked) {
        int slv = chr.getSkillLevel(LOADED_DICE);
        chr.write(UserPacket.effect(Effect.skillAffectedSelect(LOADED_DICE, slv, -1, 1, false)));
        chr.write(UserPacket.effect(Effect.skillAffectedSelect(LOADED_DICE, slv, picked, -1, false)));
        chr.write(UserPacket.effect(Effect.skillAffectedSelect(LOADED_DICE, slv, first, 0, true)));
        chr.write(UserPacket.effect(Effect.skillAffectedSelect(LOADED_DICE, slv, second, -1, true)));
        chr.write(UserPacket.effect(Effect.skillAffectedSelect(LOADED_DICE, slv, -1, 2, false)));
    }

    /** a Double Down roll's two dice, shown to the caster and the map */
    protected static final int NO_THIRD_DIE = 0;

    /** Double Down halves its cooldown when a rolled die shows 1; the third die exists only with Loaded Dice. */
    protected static boolean doubleDownHalvesCooldown(int first, int second, int third) {
        return first == 1 || second == 1 || third == 1;
    }

    protected static boolean doubleDownAllOnes(int first, int second, int third) {
        return first == 1 && second == 1 && (third == NO_THIRD_DIE || third == 1);
    }

    /** Double Down's roll: one die, or two (first * 10 + second) when the prop chance gave the second one. */
    protected static int doubleDownValue(int first, int second) {
        return second == 0 ? first : first * 10 + second;
    }

    protected void showDoubleDownRoll(int skillId, int slv, int first, int second) {
        int value = doubleDownValue(first, second);
        chr.write(UserPacket.effect(Effect.skillAffectedSelect(skillId, slv, value, false)));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillAffectedSelect(skillId, slv, value, false)));
    }

    /**
     * The class's always-known skills at their master level. relearnZero: a skill the character has at level 0
     * counts as missing too.
     */
    protected void giveAddedSkills(int[] ids, boolean relearnZero) {
        chr.setStartSkillIds(ids);
        for (int id : ids) {
            if (chr.hasSkill(id) && (!relearnZero || chr.getSkill(id).getCurrentLevel() > 0)) {
                continue;
            }
            net.swordie.ms.client.character.skills.Skill skill = SkillData.getSkillDeepCopyById(id);
            if (skill == null) {
                log.warn("[Job] no data for added skill " + id + " (" + getClass().getSimpleName() + "), skipped");
                continue;
            }
            skill.setCurrentLevel(skill.getMasterLevel());
            chr.addSkill(skill);
        }
    }

    /** faSkill's id when its prop (plus bonusProp) rolls; 0 when there is none or it misses */
    protected int rollFinalAttack(net.swordie.ms.client.character.skills.Skill faSkill, int bonusProp) {
        if (faSkill == null) {
            return 0;
        }
        SkillInfo si = SkillData.getSkillInfoOrLog(faSkill.getSkillId(), "final attack");
        if (si == null || !Util.succeedProp(si.getValue(prop, faSkill.getCurrentLevel()) + bonusProp)) {
            return 0;
        }
        return faSkill.getSkillId();
    }
    //endregion Attack related methods ---------------------------------------------------------------------------------



    //region Skill related methods -------------------------------------------------------------------------------------

    /**
     * GMS ends Dark Sight when the player attacks from it (a TEMPORARY_STAT_RESET right after the attack). Only the
     * given Dark Sight skills count, not stats other skills hide the player with. Summon and area hits don't break it,
     * nor an attack the client sent before it got the buff (GMS ignores one that arrives just after the cast).
     */
    protected boolean breakDarkSightOnAttack(AttackInfo attackInfo, int... darkSightSkills) {
        if (attackInfo == null || SkillConstants.isSummon(attackInfo.skillId)
                || SkillConstants.isAffectedArea(attackInfo.skillId)) {
            return false;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        for (int skillId : darkSightSkills) {
            Option o = tsm.getOptByCTSAndSkill(CharacterTemporaryStat.DarkSight, skillId);
            if (o != null && System.currentTimeMillis() - o.tStartLong >= DARK_SIGHT_ATTACK_GRACE_MS) {
                tsm.removeStat(CharacterTemporaryStat.DarkSight);
                return true;
            }
        }
        return false;
    }

    private static final int DARK_SIGHT_ATTACK_GRACE_MS = 300;

    /** Puts an indie stat only when the skill's value is non-zero, keyed on the cast skill for its time. */
    private static void putIndieIfSet(TemporaryStatManager tsm, CharacterTemporaryStat cts, int value, int skillId, int dur) {
        if (value != 0) {
            tsm.putCharacterStatValue(cts, new Option(value, skillId, dur));
        }
    }

    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        Option o5 = new Option();
        Option o6 = new Option();
        Option o7 = new Option();

        if (chr.isSkillInfoMode()) {
            SkillStringInfo ssi = StringData.getSkillStringById(skillId);
            if (ssi != null) {
                chr.chatMessage(ChatType.Mob, "Name: " + ssi.getName());
                chr.chatMessage(ChatType.Mob, "Desc: " + ssi.getDesc());
                chr.chatMessage(ChatType.Mob, "h: " + ssi.getH());
            }
        }

        Skill skill = SkillData.getSkillDeepCopyById(skillId);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Summon summon;
        Field field = chr.getField();


        /**
         *
         * Common Skills handled in separate classes as to not bloat the Job.java class with all non-class skills
         *
         */
        getCommonSkillHandlers(chr).forEach(handler -> handler.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo));
        if (isCasterCall(chr, tsm)) {
            Events.onSkillUse(chr, skillId, slv);
        }

        // race buffs (Epic Adventure and the like) also go to party members of the race
        if (isCasterCall(chr, tsm)) {
            SkillBuffs.giveRaceBuffToParty(chr, skillId, slv);
        }


        // Exclusive Spell
        if (SkillConstants.isExclusiveSpellSkill(skillId)) {
            giveExclusiveSpell(skillId);
        }

        int vehicleId = chr.hasSkill(skillId) && !SkillConstants.isJobHandledVehicleSkill(skillId)
                ? RidingSkillData.getVehicleId(skillId, () -> chr.getAvatarData().getCharacterStat().getGender(),
                        si == null ? 0 : si.getVehicleId()) : 0;
        if (vehicleId > 0) {
            doRideVehicle(tsm, skillId, vehicleId);
        } else if (SkillConstants.isHomeTeleportSkill(skillId)) {
            doHomeTeleport(chr, slv, o1, si);
        } else {
            int noviceSkill = SkillConstants.getNoviceSkillFromRace(skillId);
            if (noviceSkill == SOARING) {
                castSoaring(tsm, skillId, field != null && field.getInfo() != null && field.getInfo().isFly());
            }
            if (ANGEL_SUMMON_NOVICE_SKILLS.contains(noviceSkill)) {
                summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setMoveAction((byte) 4);
                summon.setAssistType(AssistType.Heal);
                field.spawnSummonAndRemoveOld(summon);
            }
            // TOOD: make sure user owns skill
            switch (skillId) {
                case BattleMage.TELEPORT_BOOST:
                    castTeleportBoost(chr, tsm, skillId, slv, si, skill);
                    break;
                case TRANSCENDENT: // the Light, Life and Time Blessings
                    castTranscendent(chr, tsm, skillId, slv, si, field);
                    break;
                case HEXA_TRANSCENDENT: // the HEXA data splits Light/Life/Time across three skills
                    castHexaTranscendent(chr, tsm, skillId, slv, si, field);
                    break;
                case ERDA_FOUNTAIN:
                    castErdaFountain(chr, tsm, skillId, slv, si, field, skill);
                    break;
                case MAPLE_TREE_OF_PEACE:
                    summon = Summon.getSummonBy(chr, skillId, slv);
                    summon.setMoveAbility(MoveAbility.Stop);
                    field.spawnSummonAndRemoveOld(summon);
                    break;
                case VENOM_BURST:
                    doVenomBurst();
                    break;
                case MAPLERUNNER_DASH:
                    castMaplerunnerDash(chr, tsm, skillId, slv, si);
                    break;
                case DECENT_SHARP_EYES_V:
                    castDecentSharpEyesV(chr, tsm, skillId, slv, si);
                    break;
                case DECENT_HYPER_BODY_V:
                    castDecentHyperBodyV(chr, tsm, skillId, slv, si);
                    break;
                case DECENT_COMBAT_ORDERS_V:
                    o1.nOption = 1;
                    o1.rOption = skillId;
                    o1.tOption = si.getValue(time, slv);
                    tsm.putCharacterStatValue(CombatOrders, o1);
                    break;
                case DECENT_ADV_BLESSING_V:
                    castDecentAdvBlessingV(chr, tsm, skillId, slv, si);
                    break;
                case DECENT_SPEED_INFUSION_V:
                    castDecentSpeedInfusionV(chr, tsm, skillId, slv, si);
                    break;
                case DECENT_HOLY_SYMBOL:
                    castDecentHolySymbol(chr, tsm, skillId, slv, si);
                    break;
                case LUCKY_DICE:
                    if (!castLuckyDice(chr, tsm, skillId, slv, si)) {
                        return;
                    }
                    break;
                case MANA_OVERLOAD:
                    castManaOverload(chr, tsm, skillId, slv, si);
                    break;
                case GUIDED_ARROW:
                    castGuidedArrow(chr, tsm, skillId, slv, si);
                    break;
                case ETHEREAL_FORM:
                    castEtherealForm(chr, tsm, skillId, slv, si);
                    break;
                case BLINK_FLOAT:
                    castBlinkFloat(chr, tsm, skillId, slv, si);
                    break;
                case WILL_OF_ERDA:
                    tsm.removeAllDebuffs();
                    break;
                case TANADIAN_RUIN:
                    toggleTanadianRuin(tsm, skillId);
                    break;
                case AEONIAN_RISE:
                    castAeonianRise(chr, tsm, skillId, slv, si);
                    break;
                case IMPENETRABLE_SKIN:
                    castImpenetrableSkin(chr, tsm, skillId, slv, si);
                    break;
                case WEAPON_AURA:
                    castWeaponAura(chr, tsm, skillId, slv, si);
                    break;
                case LAST_RESORT:
                    castLastResort(chr, tsm, skillId, slv, si);
                    break;
                case VICIOUS_SHOT:
                    o1.nOption = si.getValue(x, slv);
                    o1.rOption = skillId;
                    o1.tOption = si.getValue(time, slv);
                    tsm.putCharacterStatValue(ViciousShot, o1);
                    break;
                case OVERDRIVE:
                    castOverdrive(chr, tsm, skillId, slv, si);
                    break;
                case RESISTANCE_INFANTRY_1:
                case RESISTANCE_INFANTRY_2:
                case HEXA_RESISTANCE_INFANTRY_BLASTER: // the same squad from the HEXA data
                case HEXA_RESISTANCE_INFANTRY_BATTLE_MAGE:
                case HEXA_RESISTANCE_INFANTRY_WILD_HUNTER:
                case HEXA_RESISTANCE_INFANTRY_XENON:
                case HEXA_RESISTANCE_INFANTRY_MECHANIC:
                case LOTUS_FLOWER:
                case HEXA_LOTUS_FLOWER_1: // same flower summon from the HEXA data
                case HEXA_LOTUS_FLOWER_3:
                case HEXA_LOTUS_FLOWER_5:
                    summon = Summon.getSummonBy(chr, skillId, slv);
                    summon.setMoveAbility(MoveAbility.Stop);
                    field.spawnSummonAndRemoveOld(summon);
                    break;
                case POWER_OF_DESTINY:
                    castPowerOfDestiny(chr, tsm, slv);
                    break;
                case RING_OF_SAMSARA: // the pick comes as the number key's own skill (400001093..096)
                    log.info("[PowerOfDestiny] Ring of Samsara cast lv " + slv + ", rest " + inPacket);
                    break;
                case HEXA_RING_OF_SAMSARA: // one buff with all of Power of Destiny's stats
                case HEXA_RING_OF_SAMSARA_2:
                    castHexaRingOfSamsara(chr, tsm, skillId, slv, si);
                    break;
                case HyperBlink.MYSTICAL_POWER_OF_THE_HAT:
                    castMysticalPowerOfTheHat(chr, tsm, skillId, slv, si);
                    break;
                case POWER_OF_DESTINY_MIGHT:
                case POWER_OF_DESTINY_PERCEIVE:
                case POWER_OF_DESTINY_BOON:
                case POWER_OF_DESTINY_JOURNEY:
                    castPowerOfDestinyMight(chr, tsm, skillId, slv, si, skill);
                    break;
                case AFTERIMAGE_OF_THE_OTHERWORLD:
                case HEXA_AFTERIMAGE_OF_THE_OTHERWORLD:
                    castAfterimageOfTheOtherworld(chr, tsm, skillId, slv, si, field);
                    break;
                case DECENT_HOLY_FOUNTAIN:
                    castDecentHolyFountain(chr, tsm, skillId, slv, si, field);
                    break;
                case FREUDS_WISDOM_6:
                    o1.nOption = 1;
                    o1.rOption = skillId;
                    o1.tOption = si.getValue(time, slv);
                    tsm.putCharacterStatValue(NotDamaged, o1);
                case FREUDS_WISDOM_5:
                    o2.rOption = skillId;
                    o2.nOption = si.getValue(indieBDR, slv);
                    o2.tOption = si.getValue(time, slv);
                    tsm.putCharacterStatValue(IndieBDR, o2);
                case FREUDS_WISDOM_4:
                    o3.rOption = skillId;
                    o3.nOption = si.getValue(indiePad, slv);
                    o3.tOption = si.getValue(time, slv);
                    tsm.putCharacterStatValue(IndiePAD, o3);
                    tsm.putCharacterStatValue(IndieMAD, o3);
                case FREUDS_WISDOM_3:
                    o4.rOption = skillId;
                    o4.nOption = si.getValue(indieAllStat, slv);
                    o4.tOption = si.getValue(time, slv);
                    tsm.putCharacterStatValue(IndieAllStat, o4);
                case FREUDS_WISDOM_2:
                    o5.rOption = skillId;
                    o5.nOption = si.getValue(indieAsrR, slv); // v271: status resistance from tier 2 (no stance)
                    o5.tOption = si.getValue(time, slv);
                    tsm.putCharacterStatValue(IndieAsrR, o5);
                case FREUDS_WISDOM_1:
                    castFreudsWisdom1(chr, tsm, skillId, slv, si);
                    break;
                case HEXA_FREUDS_WISDOM_1: // one combined buff (main) plus a separate boss-damage part
                case HEXA_FREUDS_WISDOM_2:
                case HEXA_FREUDS_WISDOM_3:
                case HEXA_FREUDS_WISDOM_4:
                case HEXA_FREUDS_WISDOM_5:
                case HEXA_FREUDS_WISDOM_6:
                case HEXA_FREUDS_WISDOM_7:
                case HEXA_FREUDS_WISDOM_8:
                case HEXA_FREUDS_WISDOM_9:
                case HEXA_FREUDS_WISDOM_10:
                case HEXA_FREUDS_WISDOM_11:
                case HEXA_FREUDS_WISDOM_12:
                case HEXA_FREUDS_WISDOM_13:
                case HEXA_FREUDS_WISDOM_14:
                case HEXA_FREUDS_WISDOM_15:
                case HEXA_FREUDS_WISDOM_16:
                case HEXA_FREUDS_WISDOM_17:
                case HEXA_FREUDS_WISDOM_18:
                    castHexaFreudsWisdom1(chr, tsm, skillId, slv, si);
                    break;
                case SENGOKU_FORCE_ASSEMBLE: // v271 Twilight Bloom
                case HEXA_TWILIGHT_BLOOM:
                case HEXA_TWILIGHT_BLOOM_2:
                    castSengokuForceAssemble(chr, tsm, skillId, slv, si);
                    break;
                case CONVERSION_OVERDRIVE:
                case HEXA_CONVERSION_OVERDRIVE_1: // same buff from the HEXA data (time, y)
                case HEXA_CONVERSION_OVERDRIVE_2:
                case HEXA_CONVERSION_OVERDRIVE_3:
                case HEXA_CONVERSION_OVERDRIVE_4:
                    castConversionOverdrive(chr, tsm, skillId, slv, si, skill);
                    break;
                case MAPLE_WORLD_GODDESS_BLESSING:
                    if (!castMapleWorldGoddessBlessing(chr, tsm, skillId, slv, si)) {
                        return;
                    }
                    break;
                case EMPRESS_CYGNUS_BLESSING: // TODO  Abnormal Status ignore 1 time
                case TRANSCENDENCE_BLESSING_2:
                    castEmpressCygnusBlessing(chr, tsm, skillId, slv, si);
                    break;
                case TRANSCENDENCE_BLESSING:
                    castTranscendenceBlessing(chr, tsm, skillId, slv, si);
                    break;
                case GRANDIS_BLESSING:
                    castGrandisBlessing(chr, tsm, skillId, slv, si, inPacket, skillUseInfo);
                    break;
                case GRANDIS_BLESSING_NOVA:
                    castGrandisBlessingNova(chr, tsm, skillId, slv, si);
                    break;
                case GRANDIS_BLESSING_FLORA:
                    castGrandisBlessingFlora(chr, tsm, skillId, slv, si);
                    break;
                case GRANDIS_BLESSING_ANIMA:
                    castGrandisBlessingAnima(chr, tsm, skillId, slv, si);
                    break;
                case OTHERWORLD_GODDESS_BLESSING:
                    castOtherworldGoddessBlessing(chr, tsm, skillId, slv, si);
                    break;
                case PRINCESS_SAKUNOS_BLESSING:
                    castPrincessSakunosBlessing(chr, tsm, skillId, slv, si);
                    break;
                case CLOSE_CALL_SHADE_LINK:
                case CLOSE_CALL_SHADE_LINK_ORIGINAl:
                    o1.nOption = 1;
                    o1.rOption = skillId;
                    tsm.putCharacterStatValue(PreReviveOnce, o1);
                    break;
                case TERMS_AND_CONDITION_AB_LINK:
                case TERMS_AND_CONDITION_AB_LINK_ORIGINAL:
                    o1.nOption = si.getValue(indieDamR, slv);
                    o1.rOption = skillId;
                    o1.tOption = si.getValue(time, slv);
                    tsm.putCharacterStatValue(IndieDamR, o1);
                    break;
                case KNIGHT_WATCH:
                    castKnightWatch(chr, tsm, skillId, slv, si, skill);
                    break;
                case Mercedes.INFILTRATE:
                case Phantom.INFILTRATE:
                case Luminous.INFILTRATE:
                case Citizen.INFLITRATE:
                case DemonAvenger.INFILTRATE:
                case Xenon.INFILTRATE:
                case Kaiser.INFILTRATE:
                case AngelicBuster.INFILTRATE:
                case Cadena.INFILTRATE:
                case Illium.INFILTRATE:
                case Ark.INFILTRATE:
                case HoYoung.INFILTRATE:
                case Lara.INFILTRATE:
                    castInfiltrate(chr, tsm, skillId, slv, si);
                    break;
            }

            tsm.sendSetStatPacket();
        }
    }

    private void castTranscendent(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, Field field) {
        Summon summon;
        // Light: the client checks TranscendentLight with r TRANSCENDENT_LIGHT
        tsm.putCharacterStatValue(TranscendentLight, new Option(1, TRANSCENDENT_LIGHT, si.getValue(targetPlus, slv)), true);
        // Life: Final Damage +dot% and dotInterval debuffs blocked (the client reads the indie
        // anti-magic shell of 400001070 for the count)
        int lifeTime = si.getValue(dotTime, slv);
        tsm.putCharacterStatValue(IndiePMdR, new Option(si.getValue(dot, slv), TRANSCENDENT_LIFE, lifeTime), true);
        tsm.putCharacterStatValue(IndieAntiMagicShell, new Option(si.getValue(dotInterval, slv),
                TRANSCENDENT_LIFE, lifeTime), true);
        tsm.sendSetStatPacket();
        // Time: the afterimage summon follows you; the afterimage attacks (400001072+) come from the client
        summon = Summon.getSummonBy(chr, TRANSCENDENT_TIME, slv);
        giveCloneLook(summon, chr);
        field.spawnSummonAndRemoveOld(summon);
    }

    private void castHexaTranscendent(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, Field field) {
        Summon summon;
        // medium confidence: mirrors the base Blessings but reads the HEXA companion skills; verify vs GMS
        tsm.putCharacterStatValue(TranscendentLight, new Option(1, TRANSCENDENT_LIGHT, si.getValue(targetPlus, slv)), true);
        SkillInfo life = SkillData.getSkillInfoById(HEXA_TRANSCENDENT_LIFE);
        if (life != null) {
            int lifeTime = life.getValue(time, slv);
            tsm.putCharacterStatValue(IndiePMdR, new Option(life.getValue(x, slv), TRANSCENDENT_LIFE, lifeTime), true);
            tsm.putCharacterStatValue(IndieAntiMagicShell, new Option(life.getValue(y, slv), TRANSCENDENT_LIFE, lifeTime), true);
        }
        tsm.sendSetStatPacket();
        // Time: the afterimage summon; its attacks come from the client
        summon = Summon.getSummonBy(chr, HEXA_TRANSCENDENT_TIME, slv);
        giveCloneLook(summon, chr);
        field.spawnSummonAndRemoveOld(summon);
    }

    private void castDecentAdvBlessingV(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        o1.nOption = si.getValue(z, slv);
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(DEF, o1);
        o3.nOption = si.getValue(x, slv);
        o3.rOption = skillId;
        o3.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndiePAD, o3);
        tsm.putCharacterStatValue(IndieMAD, o3);
        o4.nOption = si.getValue(indieMhp, slv);
        o4.rOption = skillId;
        o4.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieMHP, o4);
        tsm.putCharacterStatValue(IndieMMP, o4);
    }

    private void castGuidedArrow(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        // v271: a toggle (psd); the arrow's count and time are on 400031001
        if (tsm.hasStatBySkillId(GUIDED_ARROW)) {
            Option on = tsm.getOptByCTSAndSkill(GuidedArrow, GUIDED_ARROW);
            tsm.removeStatsBySkill(GUIDED_ARROW);
            if (on != null) {
                chr.removeForceAtomByKey(on.xOption);
            }
            return;
        }
        SkillInfo atomInfo = si.getValue(z, slv) > 0 ? si : SkillData.getSkillInfoById(GUIDED_ARROW_ATOM);
        if (atomInfo == null) {
            atomInfo = si;
        }
        int faKey = chr.getNewForceAtomKey();
        o1.nOption = GUIDED_ARROW_ON;
        o1.rOption = skillId;
        o1.xOption = faKey;
        tsm.putCharacterStatValue(GuidedArrow, o1);
        tsm.sendSetStatPacket();

        ForceAtomEnum fae = ForceAtomEnum.GUIDED_ARROW;
        ForceAtomInfo forceAtomInfo = new ForceAtomInfo(faKey, fae.getInc(), 41, 3,
                90, GUIDED_ARROW_START_DELAY, Util.getCurrentTime(), 0, 0,
                new Position());
        ForceAtom fa = new ForceAtom(false, 0, chr.getId(), fae,
                true, 0, skillId, forceAtomInfo, si.getFirstRect(), 0, GUIDED_ARROW_ARRIVE_RANGE,
                new Position(), skillId, new Position(), 0);
        fa.setMaxRecreationCount(atomInfo.getValue(z, slv));
        chr.createForceAtom(fa);
    }

    private void castImpenetrableSkin(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        o1.nOption = 1;
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        o1.xOption = 0;
        tsm.putCharacterStatValue(ImpenetrableSkin, o1);
        o2.rOption = skillId;
        o2.nOption = si.getValue(indieAsrR, slv);
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieAsrR, o2);
        o3.rOption = skillId;
        o3.nOption = 1;
        o3.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieNoKnockBack, o3);
    }

    private void castWeaponAura(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        o1.nOption = si.getValue(z, slv);
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(WeaponAura, o1);
        o2.nOption = si.getValue(indieIgnoreMobpdpR, slv);
        o2.rOption = skillId;
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieIgnoreMobpdpR, o2);
        o3.nOption = si.getValue(indiePMdR, slv);
        o3.rOption = skillId;
        o3.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndiePMdR, o3);
        setWeaponAuraStack(chr, weaponAuraStack(chr) - 1);
    }

    private void castLastResort(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        // v271 data: final damage only (y, then q); the second stage keeps u% of the remaining time
        int nOption = tsm.hasStat(LastResort) ? tsm.getOption(LastResort).nOption : 0;
        long remainingTime = tsm.getRemainingTime(LastResort, LAST_RESORT);
        tsm.removeStatsBySkill(LAST_RESORT);
        if (nOption > 1) {
            return; // used again in the second stage: it ends
        }
        boolean second = nOption == 1;
        int keepR = si.getValue(u, slv) > 0 ? si.getValue(u, slv) : 50;
        int dur = second ? (int) (remainingTime * keepR / 100) : si.getValue(time, slv) * 1000;
        int evaR = si.getValue(second ? w : x, slv);
        int hitR = si.getValue(second ? s : z, slv);
        int fdR = si.getValue(second ? q : y, slv);
        o1.nOption = second ? 2 : 1;
        o1.rOption = skillId;
        o1.tOption = dur;
        o1.setInMillis(true);
        tsm.putCharacterStatValue(LastResort, o1);
        if (evaR > 0) {
            o2.nOption = evaR;
            o2.rOption = skillId;
            o2.tOption = dur;
            o2.setInMillis(true);
            tsm.putCharacterStatValue(IndieNegativeEVAR, o2);
        }
        if (hitR > 0) {
            o3.nOption = hitR;
            o3.rOption = skillId;
            o3.tOption = dur;
            o3.setInMillis(true);
            tsm.putCharacterStatValue(IndieHitDamageInclHPR, o3);
        }
        o4.nOption = fdR;
        o4.rOption = skillId;
        o4.tOption = dur;
        o4.setInMillis(true);
        tsm.putCharacterStatValue(IndiePMdR, o4);
    }

    private void castHexaRingOfSamsara(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        int dur = si.getValue(time, slv);
        putIndieIfSet(tsm, IndieDamR, si.getValue(indieDamR, slv), skillId, dur);
        putIndieIfSet(tsm, IndieIgnoreMobpdpR, si.getValue(indieIgnoreMobpdpR, slv), skillId, dur);
        putIndieIfSet(tsm, IndiePAD, si.getValue(indiePad, slv), skillId, dur);
        putIndieIfSet(tsm, IndieMAD, si.getValue(indieMad, slv), skillId, dur);
        putIndieIfSet(tsm, IndieSTR, si.getValue(indieSTR, slv), skillId, dur);
        putIndieIfSet(tsm, IndieDEX, si.getValue(indieDEX, slv), skillId, dur);
        putIndieIfSet(tsm, IndieINT, si.getValue(indieINT, slv), skillId, dur);
        putIndieIfSet(tsm, IndieLUK, si.getValue(indieLUK, slv), skillId, dur);
    }

    /**
     * A number key after Ring of Samsara: the effect is picked, kept in quest-ex 66948 for Power of Destiny to cast. The
     * pick can change once a day (00:00 UTC, the skill's description). Inferred, not yet confirmed on GMS.
     */
    private void castPowerOfDestinyMight(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, Skill skill) {
        log.info("[PowerOfDestiny] char " + chr.getId() + " picks " + skillId);
        String record = powerOfDestinyPickRecord(chr, skillId, LocalDate.now(ZoneOffset.UTC));
        if (record != null) {
            ClientRecordHandler.setQuestEx(chr, QuestConstants.POWER_OF_DESTINY_PICK, record);
        }
    }

    /** @return the record value for a pick made today, or null when today's pick is already made or the id is no effect */
    static String powerOfDestinyPickRecord(Char chr, int pick, LocalDate today) {
        if (pick < POWER_OF_DESTINY_MIGHT || pick > POWER_OF_DESTINY_JOURNEY) {
            return null;
        }
        String day = today.format(DateTimeFormatter.BASIC_ISO_DATE);
        QuestManager qm = chr.getQuestManager();
        Quest held = qm == null ? null : qm.getQuestById(QuestConstants.POWER_OF_DESTINY_PICK);
        if (held != null && day.equals(held.getProperty("date")) && powerOfDestinyPick(chr) != 0) {
            return null;
        }
        return "date=" + day + ";" + QuestConstants.POWER_OF_DESTINY_PICK_KEY + "=" + pick;
    }

    /** Power of Destiny casts the Ring of Samsara pick kept in its quest-ex record, at Power of Destiny's level. */
    private void castPowerOfDestiny(Char chr, TemporaryStatManager tsm, int slv) {
        int pick = powerOfDestinyPick(chr);
        SkillInfo pickInfo = pick == 0 ? null : SkillData.getSkillInfoById(pick);
        if (pickInfo == null) {
            log.debug("[PowerOfDestiny] char " + chr.getId() + " cast with no Ring of Samsara pick (record "
                    + QuestConstants.POWER_OF_DESTINY_PICK + ")");
            return;
        }
        putPowerOfDestinyPick(tsm, pick, slv, pickInfo);
    }

    /** The picked effect's id from the record, or 0 when there is none or it is no Power of Destiny effect. */
    static int powerOfDestinyPick(Char chr) {
        QuestManager qm = chr.getQuestManager();
        Quest record = qm == null ? null : qm.getQuestById(QuestConstants.POWER_OF_DESTINY_PICK);
        String id = record == null ? null : record.getProperty(QuestConstants.POWER_OF_DESTINY_PICK_KEY);
        if (id == null || !id.matches("\\d{1,9}")) {
            return 0;
        }
        int pick = Integer.parseInt(id);
        return pick >= POWER_OF_DESTINY_MIGHT && pick <= POWER_OF_DESTINY_JOURNEY ? pick : 0;
    }

    static void putPowerOfDestinyPick(TemporaryStatManager tsm, int pick, int level, SkillInfo si) {
        int dur = si.getValue(time, level);
        switch (pick) {
            case POWER_OF_DESTINY_MIGHT -> putIndieIfSet(tsm, IndieDamR, si.getValue(indieDamR, level), pick, dur);
            case POWER_OF_DESTINY_PERCEIVE -> putIndieIfSet(tsm, IndieIgnoreMobpdpR, si.getValue(indieIgnoreMobpdpR, level), pick, dur);
            case POWER_OF_DESTINY_BOON -> {
                putIndieIfSet(tsm, IndiePAD, si.getValue(indiePad, level), pick, dur);
                putIndieIfSet(tsm, IndieMAD, si.getValue(indieMad, level), pick, dur);
                putIndieIfSet(tsm, IndieSTR, si.getValue(indieSTR, level), pick, dur);
                putIndieIfSet(tsm, IndieDEX, si.getValue(indieDEX, level), pick, dur);
                putIndieIfSet(tsm, IndieINT, si.getValue(indieINT, level), pick, dur);
                putIndieIfSet(tsm, IndieLUK, si.getValue(indieLUK, level), pick, dur);
            }
            case POWER_OF_DESTINY_JOURNEY -> putIndieIfSet(tsm, IndieNBDR, si.getValue(indieNBDR, level), pick, dur);
            default -> {
            }
        }
    }

    private void castAfterimageOfTheOtherworld(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, Field field) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        Summon summon;
        // the portal, and while it stands: AP-invested stats +indieStatRBasic%, crit damage +indieCD%
        // (HEXA also Attack Power +indiePad, Magic ATT +indieMad)
        if (skillId == HEXA_AFTERIMAGE_OF_THE_OTHERWORLD) {
            o3.nOption = si.getValue(indiePad, slv);
            o3.rOption = skillId;
            o3.tOption = si.getValue(time, slv);
            tsm.putCharacterStatValue(IndiePAD, o3);
            o4.nOption = si.getValue(indieMad, slv);
            o4.rOption = skillId;
            o4.tOption = si.getValue(time, slv);
            tsm.putCharacterStatValue(IndieMAD, o4);
        }
        summon = Summon.getSummonBy(chr, skillId, slv);
        summon.setMoveAbility(MoveAbility.Stop);
        field.spawnSummonAndRemoveOld(summon);
        o1.nOption = si.getValue(indieStatRBasic, slv);
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieAllStatR, o1);
        o2.nOption = si.getValue(indieCD, slv);
        o2.rOption = skillId;
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieCrDmg, o2);
    }

    private void castDecentHolyFountain(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, Field field) {
        Option o1 = new Option();
        AffectedArea fountain = AffectedArea.getPassiveAA(chr, skillId, slv);
        if (si.getFirstRect() != null) {
            fountain.setRect(fountain.getPosition().getRectAround(si.getFirstRect()));
        }
        fountain.setDuration(si.getValue(time, slv) * 1000);
        fountain.setHealsLeft(si.getValue(y, slv)); // GMS: one heal per press, y presses, then the area turns into Vestige of Divinity
        field.spawnAffectedArea(fountain);
        o1.nOption = 1;
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieBuffIcon, o1, true);
    }

    private void castFreudsWisdom1(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o6 = new Option();
        for (var skillIdd : chr.getSkillCoolTimes().keySet()) {
            if (SkillData.getSkillInfoById(skillIdd) != null && !SkillData.getSkillInfoById(skillIdd).isNotCooltimeReset()) {
                chr.reduceSkillCoolTime(skillIdd, (int) (chr.getRemainingCoolTime(skillIdd) * 0.1F));
            }
        }
        o6.nOption = tsm.hasStat(FreudBlessing) ? tsm.getOption(FreudBlessing).nOption + 1 : 1;
        o6.rOption = skillId;
        o6.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(FreudBlessing, o6);

        SkillInfo base = SkillData.getSkillInfoById(FREUDS_WISDOM);
        if (base == null) {
            return;
        }
        int baseSlv = chr.getSkillLevel(FREUDS_WISDOM);
        SkillStat cooldown = skillId == FREUDS_WISDOM_6 ? y : cooltime;
        chr.addSkillCoolTime(FREUDS_WISDOM, base.getValue(cooldown, baseSlv) * 1000);
    }

    /**
     * Freud's Wisdom goes on its long cooldown (y) when the blessing ends or the character dies short of the last
     * stack; a cooldown longer than the cast's own means the long one already runs (last stack, or a death before).
     */
    private void startFreudsWisdomLongCooldown(Option blessing) {
        if (blessing == null || blessing.rOption < FREUDS_WISDOM_1 || blessing.rOption > FREUDS_WISDOM_6) {
            return;
        }
        SkillInfo base = SkillData.getSkillInfoById(FREUDS_WISDOM);
        if (base == null) {
            return;
        }
        int slv = chr.getSkillLevel(FREUDS_WISDOM);
        if (chr.getRemainingCoolTime(FREUDS_WISDOM) > base.getValue(cooltime, slv) * 1000L) {
            return;
        }
        chr.addSkillCoolTime(FREUDS_WISDOM, base.getValue(y, slv) * 1000);
    }

    private void castHexaFreudsWisdom1(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        // medium confidence: HEXA redesigns the tiers into one buff; applies whatever stats the id carries.
        // Verify stats/durations vs GMS.
        int dur = si.getValue(time, slv);
        putIndieIfSet(tsm, IndiePAD, si.getValue(indiePad, slv), skillId, dur);
        putIndieIfSet(tsm, IndieMAD, si.getValue(indieMad, slv), skillId, dur);
        putIndieIfSet(tsm, IndieBDR, si.getValue(indieBDR, slv), skillId, dur);
        putIndieIfSet(tsm, IndieAsrR, si.getValue(asrR, slv), skillId, dur);
        putIndieIfSet(tsm, IndieAllStat, si.getValue(strX, slv), skillId, dur);
        if (si.getValue(indiePad, slv) != 0) { // the main buff carries Freud's Blessing and the cooldown cut
            for (var skillIdd : chr.getSkillCoolTimes().keySet()) {
                SkillInfo csi = SkillData.getSkillInfoById(skillIdd);
                if (csi != null && !csi.isNotCooltimeReset()) {
                    chr.reduceSkillCoolTime(skillIdd, (int) (chr.getRemainingCoolTime(skillIdd) * 0.1F));
                }
            }
            int stack = tsm.hasStat(FreudBlessing) ? tsm.getOption(FreudBlessing).nOption + 1 : 1;
            tsm.putCharacterStatValue(FreudBlessing, new Option(stack, skillId, dur));
        }
    }

    private void castSengokuForceAssemble(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        // GMS: one buff with these four stats, no summons (IndiePAD, IndieMAD, IndieCD,
        // IndieDamReduceR on the cast)
        int dur = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndiePAD, new Option(si.getValue(indiePad, slv), skillId, dur));
        tsm.putCharacterStatValue(IndieMAD, new Option(si.getValue(indieMad, slv), skillId, dur));
        tsm.putCharacterStatValue(IndieCrDmg, new Option(si.getValue(indieCD, slv), skillId, dur));
        tsm.putCharacterStatValue(IndieDamReduceR,
                new Option(si.getValue(indieDamReduceR, slv), skillId, dur));
    }

    private void castConversionOverdrive(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, Skill skill) {
        Option o1 = new Option();
        Option o2 = new Option();
        o1.nOption = 1;
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(ConversionOverdrive, o1);

        var max = si.getValue(y, slv);
        var dmgInc = (int) ((chr.getMP() / ((double) chr.getMaxMP())) * max);
        o2.nOption = dmgInc;
        o2.rOption = skillId;
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieDamR, o2);
        return;

    // V skill Blessings
    }

    private void castEmpressCygnusBlessing(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        o1.nOption = si.getValue(q, slv);
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieDamR, o1);
        o2.nOption = 1;
        o2.rOption = skillId;
        o2.tOption = si.getValue(time, slv);
        putBlessing(tsm, o2);
        if (skillId == TRANSCENDENCE_BLESSING_2) {
            o3.nOption = si.getValue(z, slv);
            o3.rOption = skillId;
            o3.tOption = si.getValue(time, slv);
            tsm.putCharacterStatValue(IndieDamReduceR, o3);
        }
    }

    private void castTranscendenceBlessing(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        o1.nOption = si.getValue(x, slv);
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        o2.nOption = si.getValue(indiePad, slv);
        o2.rOption = skillId;
        o2.tOption = si.getValue(time, slv);
        o3.nOption = 1;
        o3.rOption = skillId;
        o3.tOption = si.getValue(time, slv);
        putBlessing(tsm, o3);
        tsm.putCharacterStatValue(IndiePAD, o2);
        tsm.putCharacterStatValue(IndiePMdR, new Option(si.getValue(indiePMdR, slv), skillId, si.getValue(time, slv)));

        for (var skillIdd : chr.getSkillCoolTimes().keySet()) {
            if (!SkillConstants.isNoCooltimeResetSkill(skillIdd)) {
                chr.resetSkillCoolTime(skillIdd);
            }
        }
    }

    private void castGrandisBlessingNova(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        si = SkillData.getSkillInfoById(GRANDIS_BLESSING);

        var kaiserAddedDamR = 0;
        if (JobConstants.isKaiser(chr.getJob())) {
            var curGauge = ((Kaiser) chr.getJobHandler()).getCurGauge();
            var curStage = ((Kaiser) chr.getJobHandler()).getCurStageByGauge(curGauge);
            var multiplier = si.getValue(q, slv);

            kaiserAddedDamR = curStage * multiplier;
        }

        o1.nOption = si.getValue(v, slv) + kaiserAddedDamR;
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieDamR, o1);
        o2.nOption = si.getValue(u, slv);
        o2.rOption = skillId;
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieStance, o2);
        o3.nOption = 1;
        o3.rOption = skillId;
        o3.tOption = si.getValue(time, slv);
        o3.xOption = si.getValue(y, slv); // Remaining Bypass Count
        o3.yOption = SkillData.getSkillInfoById(GRANDIS_BLESSING_NOVA).getValue(prop, slv); // Bypass Chance (only for server-side)
        putBlessing(tsm, o3);

        // Cooldown Bypass handled in Char.java::setSkillCooldown(int, int)
    }

    private void castGrandisBlessingFlora(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        si = SkillData.getSkillInfoById(GRANDIS_BLESSING);
        var job = chr.getJob();

        var eqpBaseStat = JobConstants.isIllium(job) ? EquipBaseStat.iPAD : EquipBaseStat.iMAD ;
        var wepBaseStat = JobConstants.isIllium(job) ? EquipBaseStat.iMAD : EquipBaseStat.iPAD;
        var att = 0;
        var cap = 0;
        if (chr.getEquippedInventory().getItemBySlot(BodyPart.Weapon.getVal()) != null) {
            var weaponBase = ((Equip) chr.getEquippedInventory().getItemBySlot(BodyPart.Weapon.getVal())).getTotalStat(wepBaseStat);
            cap = (int) (weaponBase * 1.5D);
        }

        for (Item item : chr.getEquippedInventory().getItems()) {
            if (!(item instanceof Equip) || ItemConstants.isWeapon(item.getItemId())) {
                continue;
            }
            Equip equip = (Equip) item;
            att += equip.getTotalStat(eqpBaseStat);
        }
        att = (int) (si.getValue(w, slv) * ((double) att / 100)); // 90% of
        att = Math.max(0, Math.min(att, cap));

        o1.nOption = si.getValue(s, slv) + att;
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndiePAD, o1);
        tsm.putCharacterStatValue(IndieMAD, o1);
        o2.nOption = 1;
        o2.rOption = skillId;
        o2.tOption = si.getValue(time, slv);
        putBlessing(tsm, o2);
    }

    private void castGrandisBlessingAnima(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o3 = new Option();
        // v271 has its own data (indieDamR); GMS sends IndieDamR and the blessing stat, no IndieStance
        var atGaugeBoost = SkillData.getSkillInfoById(GRANDIS_BLESSING).getValue(v2, slv);

        o1.nOption = si.getValue(indieDamR, slv);
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieDamR, o1);
        o3.nOption = si.getValue(x, slv);
        o3.rOption = skillId;
        o3.tOption = si.getValue(time, slv);
        o3.xOption = atGaugeBoost; // used server-side
        putBlessing(tsm, o3);
    }

    private void castPrincessSakunosBlessing(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        o1.nOption = si.getValue(indiePMdR, slv); // v271 data has no q
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndiePMdR, o1);
        // GMS: IndieEventForSkill with the caster's id
        tsm.putCharacterStatValue(IndieEventForSkill, new Option(chr.getId(), skillId, si.getValue(time, slv)));
        o2.nOption = 1;
        o2.rOption = skillId;
        o2.tOption = si.getValue(time, slv);
        putBlessing(tsm, o2);
        return;

    // Link Skills
    }

    private void castInfiltrate(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        if (si == null) {
            return;
        }
        o1.nOption = 1;
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(Sneak, o1);
        if (si.getValue(speed, slv) > 0) {
            o2.nOption = si.getValue(speed, slv);
            o2.rOption = skillId;
            o2.tOption = si.getValue(time, slv);
            tsm.putCharacterStatValue(Speed, o2);
        }
    }

    private void castTeleportBoost(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, Skill skill) {
        // on/off: longer teleport (x/y from the skill)
        if (tsm.hasStat(TeleportMasteryRange)) {
            tsm.removeStat(TeleportMasteryRange);
            tsm.sendResetStatPacket();
        } else {
            tsm.putCharacterStatValue(TeleportMasteryRange, new Option(1, skillId, 0));
            tsm.sendSetStatPacket();
        }
    }

    private void castErdaFountain(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, Field field, Skill skill) {
        Summon summon;
        // the level is Erda Shower's (getOriginalSkillForSlv); the cooldown is set by the skill handler
        int lv = slv > 0 ? slv : chr.getSkillLevel(skillId);
        if (lv <= 0) {
            return;
        }
        summon = Summon.getSummonBy(chr, skillId, lv);
        summon.setMoveAbility(MoveAbility.Stop);
        field.spawnSummonAndRemoveOld(summon);
    }

    private void castMaplerunnerDash(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        o1.rOption = o2.rOption = skillId;
        o1.tOption = o2.tOption = si.getValue(time, slv);
        o1.nOption = si.getValue(indieForceJump, slv);
        tsm.putCharacterStatValue(IndieForceJump, o1);
        o2.nOption = si.getValue(indieForceSpeed, slv);
        tsm.putCharacterStatValue(IndieForceSpeed, o2);
    }

    private void castDecentSharpEyesV(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        // Short nOption is split in  2 bytes,  first one = CritDmg  second one = Crit%
        int cr = si.getValue(x, slv);
        int crDmg = si.getValue(y, slv);
        o1.nOption = (cr << 8) + crDmg;
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        o1.xOption = cr;
        o1.yOption = crDmg;
        tsm.putCharacterStatValue(SharpEyes, o1);
    }

    private void castDecentHyperBodyV(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o2 = new Option();
        Option o3 = new Option();
        // GMS sends Hyper Body's own MaxHP / MaxMP stats here, not the indie ones
        o2.nOption = si.getValue(x, slv);
        o2.rOption = skillId;
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(MaxHP, o2);
        o3.nOption = si.getValue(y, slv);
        o3.rOption = skillId;
        o3.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(MaxMP, o3);
    }

    private void castDecentSpeedInfusionV(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        PartyBooster pb = (PartyBooster) tsm.getTSBByTSIndex(TSIndex.PartyBooster);
        pb.setNOption(-1);
        pb.setROption(skillId);
        pb.setDynamicTermSet(true);
        pb.setHasPartyBooster(tsm.hasStat(PartyBooster));
        pb.setExpireTerm((int) (si.getValue(time, slv) * (chr.getTotalStat(BaseStat.buffTimeR) / 100D)));
        tsm.putCharacterStatValue(PartyBooster, pb.getOption());
    }

    private void castDecentHolySymbol(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        o1.slv = slv;
        o1.nOption = si.getValue(x, slv);
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        o1.sOption = si.getValue(v, slv); // DropR
        tsm.putCharacterStatValue(HolySymbol, o1);
    }

    /** The client works out the z% final damage from ManaOverload itself: GMS sends n 1 at every level and no IndiePMdR. */
    private void castManaOverload(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        if (tsm.hasStat(ManaOverload)) {
            tsm.removeStatsBySkill(MANA_OVERLOAD);
        } else {
            Option o1 = new Option();
            o1.nOption = 1;
            o1.rOption = skillId;
            tsm.putCharacterStatValue(ManaOverload, o1);
        }
    }

    private void castEtherealForm(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        o1.nOption = 1;
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        o1.xOption = si.getValue(s, slv); // RGB
        o1.yOption = si.getValue(y, slv);
        tsm.putCharacterStatValue(EtherealForm, o1);
        Option o2 = new Option();
        o2.nOption = 1;
        o2.rOption = skillId;
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieNotDamaged, o2);
    }

    /**
     * Soaring flies while the Flying stat is on, and the next cast lands. The 272 client turns its flight on with that
     * stat (0x14557a7d0) and draws the race's Soaring wings from it (0x1457bc430). It only takes off on a map whose
     * Map.wz info has fly 1 (149 maps in 272). The cast is not known on GMS, so n 1 with no time is inferred.
     */
    static void castSoaring(TemporaryStatManager tsm, int skillId, boolean flyMap) {
        Option cur = tsm.getOptByCTSAndSkill(Flying, skillId);
        if (cur != null) {
            tsm.removeStatsBySkill(skillId);
            return;
        }
        if (flyMap) {
            tsm.putCharacterStatValue(Flying, new Option(1, skillId, 0));
        }
    }

    /** Soaring's flight ends with the map: called by a field change, before the new map loads. */
    public static void endSoaring(TemporaryStatManager tsm) {
        Option cur = tsm.getOption(Flying);
        if (cur != null && cur.rOption > 0 && SkillConstants.getNoviceSkillFromRace(cur.rOption) == SOARING) {
            tsm.removeStatsBySkill(cur.rOption);
        }
    }

    private void castBlinkFloat(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        int floatMs = si.getValue(time, slv);
        Option flying = new Option(1, skillId, floatMs);
        flying.setInMillis(true);
        tsm.putCharacterStatValue(NewFlying, flying);
        Option floating = new Option(1, skillId, floatMs);
        floating.setInMillis(true);
        tsm.putCharacterStatValue(IndieFloating, floating);
    }

    static void toggleTanadianRuin(TemporaryStatManager tsm, int skillId) {
        if (tsm.hasStatBySkillId(skillId)) {
            tsm.removeStatsBySkill(skillId);
        } else {
            tsm.putCharacterStatValue(TanadianRuin, new Option(1, skillId, 0), true);
        }
    }

    private void castAeonianRise(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        o1.nOption = 1;
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(AeonianRise, o1);
        o2.nOption = 1;
        o2.rOption = skillId;
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieNotDamaged, o2);
    }

    private void castOverdrive(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        o1.nOption = si.getValue(x, slv);
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(Overdrive, o1);
    }

    private void castMysticalPowerOfTheHat(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        if (HyperBlink.inHat(chr) && chr.hasSkill(skillId) && si != null) {
            int level = chr.getSkillLevel(skillId);
            tsm.putCharacterStatValue(IndieNBDR,
                    new Option(si.getValue(SkillStat.indieNBDR, level), skillId, si.getValue(time, level)));
        }
    }

    private void castGrandisBlessing(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, InPacket inPacket, SkillUseInfo skillUseInfo) {
        // the client casts the common id: the blessing is the race's
        int race = JobConstants.isNova(chr.getJob()) ? GRANDIS_BLESSING_NOVA
                : JobConstants.isFlora(chr.getJob()) ? GRANDIS_BLESSING_FLORA
                : JobConstants.isAnima(chr.getJob()) ? GRANDIS_BLESSING_ANIMA : 0;
        if (race != 0) {
            handleSkill(chr, tsm, race, slv, inPacket, skillUseInfo);
        }
    }

    private void castOtherworldGoddessBlessing(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        o1.nOption = si.getValue(indiePMdR, slv);
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndiePMdR, o1);
        o2.nOption = 1;
        o2.rOption = skillId;
        o2.tOption = si.getValue(time, slv);
        putBlessing(tsm, o2);
    }

    private void castKnightWatch(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, Skill skill) {
        Option o1 = new Option();
        var duration = si.getValue(time, slv);
        o1.nOption = si.getValue(indieStance, slv);
        o1.rOption = skillId;

        // [Link Skill] Custom Skill Change
        o1.tOption = SkillChangeConstants.GET_KNIGHTS_WATCH_CUSTOM_DURATION_MULTIPLIER(slv) * duration;
        tsm.putCharacterStatValue(IndieStance, o1);
        return;
    // Infiltrate, the beginner hiding skill (Resistance 30001001 and the other classes' copies): as GMS,
    // Sneak plus speed for time = 10 s per level
    }

    /** @return false when the skill stops before its buff (no stat packet) */
    private boolean castLuckyDice(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        int diceThrow1 = loadedDiceFace();

        chr.write(UserPacket.effect(Effect.skillAffectedSelect(skillId, slv, diceThrow1, false)));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillAffectedSelect(skillId, slv, diceThrow1, false)));

        if (diceThrow1 < 2) {
            chr.reduceSkillCoolTime(skillId, (1000 * si.getValue(cooltime, slv)) / 2);
            return false;
        }

        o1.nOption = diceThrow1;
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);

        o1.dOption = tsm.throwDice(diceThrow1);
        tsm.putCharacterStatValue(Dice, o1);
        return true;
    }

    /** @return false when the skill stops before its buff (no stat packet) */
    private boolean castMapleWorldGoddessBlessing(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        // v265 Maple Warrior is a passive: the blessing needs it learned and scales its stat bonus
        var mwSkill = SkillConstants.getMapleWarriorSkillByJob(chr.getJob());
        var mwSi = mwSkill == 0 ? null : SkillData.getSkillInfoById(mwSkill);
        if (mwSkill != 0 && !chr.hasSkill(mwSkill)) {
            chr.chatMessage("You must have Maple Warrior in order to use this.");
            return false;
        }
        var curStat = mwSi == null ? 0 : mwSi.getValue(basicStatUp, chr.getSkillLevel(mwSkill));

        o1.nOption = si.getValue(indieDamR, slv);
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieDamR, o1);
        o2.nOption = (int) (curStat * (si.getValue(x, slv) / 100D));
        o2.rOption = skillId;
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieAllStatR, o2);
        return true;
    }

    public List<Integer> getJobNonAddBaseStat(BaseStat baseStat) {
        return null;
    }

    public Long getJobBaseStat(BaseStat baseStat) {
        return 0L;
    }

    private void doHomeTeleport(Char chr, int slv, Option o1, SkillInfo si) {
        o1.nOption = si.getValue(x, slv);
        if (chr.getInstance() != null) {
            // going home leaves the instance (a quest's own copy of a map, a dungeon), like a return scroll
            chr.getInstance().removeChar(chr, o1.nOption, 0, true, true);
            return;
        }
        Field toField = chr.getOrCreateFieldByCurrentInstanceType(o1.nOption);
        chr.warp(toField);
    }

    static void doRideVehicle(TemporaryStatManager tsm, int skillId, int vehicleId) {
        TemporaryStatBase tsb = tsm.getTSBByTSIndex(TSIndex.RideVehicle);
        boolean sameMount = tsm.hasStat(RideVehicle) && tsb.getROption() == skillId;
        if (tsm.hasStat(RideVehicle)) {
            tsm.removeStat(RideVehicle, false);
        }
        if (tsm.hasStat(RideVehicleExpire)) {
            tsm.removeStat(RideVehicleExpire, false);
        }
        if (sameMount) {
            return;
        }
        tsb.setNOption(vehicleId);
        tsb.setROption(skillId);
        tsm.putCharacterStatValue(RideVehicle, tsb.getOption());
        tsm.sendSetStatPacket();
    }


    private static final int HOLD_GUARD_LINGER_MS = 1000;
    /** MP Absorb Chance of each passive, as its description writes it (Dragon Soul 15%, Ordinary Conversion and Eternal Bonds 20%). */
    private static final Map<Integer, Integer> MP_RECOVERY_PROC_CHANCE = Map.of(
            EVAN_MP_RECOVERY, 15,
            BATTLE_MAGE_MP_RECOVERY, 20,
            KANNA_MP_RECOVERY, 20);
    private static final int MP_RECOVERY_PROC_PERCENT = 5;
    private static final int MP_RECOVERY_PROC_PERCENT_BOSS = 3;

    /**
     * Mage classes recover MP now and then while they hit: 5% of Max MP, 3% when a boss is among the hit, shown with the
     * effect of their passive (also when the MP is already full).
     */
    private void mpRecoveryProc(AttackInfo attackInfo) {
        int skillId = mpRecoveryProcSkill(chr.getJob());
        if (skillId == 0 || !Util.succeedProp(MP_RECOVERY_PROC_CHANCE.get(skillId))) {
            return;
        }
        boolean boss = attackInfo.mobAttackInfo.stream().anyMatch(mai -> mai.mob != null && mai.mob.isBoss());
        chr.healMP(chr.getMPPerc(boss ? MP_RECOVERY_PROC_PERCENT_BOSS : MP_RECOVERY_PROC_PERCENT));
        Effect effect = Effect.skillUse(skillId, chr.getLevel(), 1, 0);
        chr.write(UserPacket.effect(effect));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), effect), chr);
    }

    private static int mpRecoveryProcSkill(int job) {
        if (JobConstants.isEvan(job)) {
            return EVAN_MP_RECOVERY;
        }
        if (JobConstants.isKanna(job)) {
            return KANNA_MP_RECOVERY;
        }
        if (JobConstants.isBattleMage(job) || JobConstants.isLynn(job)) {
            return BATTLE_MAGE_MP_RECOVERY;
        }
        return 0;
    }

    private void vampiricTouch(long dmgDone) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(VampiricTouch) || chr.hasSkillOnCooldown(SkillConstants.VAMPIRIC_TOUCH_COOLDOWN)) {
            return;
        }

        int val = tsm.getOption(VampiricTouch).nOption;
        long healed = (long) (val * (dmgDone / 100D));
        long capHeal = chr.getHPPerc(25);

        long heal = healed > capHeal ? capHeal : healed;
        chr.heal((int) heal);
        chr.addSkillCoolTime(SkillConstants.VAMPIRIC_TOUCH_COOLDOWN, 5000);
    }



    public void handleKeyDownSkill(Char chr, int skillID, InPacket inPacket) {
        //EventManager.stopTimer(mpPerSecConsumptionTimer);
        if (SkillConstants.isCooltimeOnStartSkill(skillID)
                && !SkillCooldownStart.skips(skillID, SkillCooldownStart.Trigger.prepare)) {
            chr.setSkillCooldown(skillID, chr.getSkillLevel(skillID)); // hardcode-ok
        }
    }

    protected void putHoldGuard(int skillId) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        int slv = chr.getSkillLevel(skillId);
        if (si == null || slv <= 0) {
            return;
        }
        int holdMs = si.getValue(updatableTime, slv);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndieBuffIcon, holdGuardOption(1, skillId, holdMs), true);
        tsm.putCharacterStatValue(IndieDamReduceR,
                holdGuardOption(si.getValue(s5, slv), skillId, holdMs + HOLD_GUARD_LINGER_MS), true);
        tsm.putCharacterStatValue(IndieAntiMagicShell, holdGuardOption(1, skillId, holdMs + HOLD_GUARD_LINGER_MS), true);
        tsm.sendSetStatPacket();
    }

    private static Option holdGuardOption(int n, int skillId, int ms) {
        Option o = new Option(n, skillId, ms);
        o.setInMillis(true);
        return o;
    }



    public void handleCancelKeyDownSkill(Char chr, int skillID) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();

        // an attack of the hold may have started the cooldown already (Final Cut); GMS sends it once
        if (!SkillConstants.isCooltimeOnStartSkill(skillID) && !chr.hasSkillOnCooldown(skillID)
                && !SkillCooldownStart.skips(skillID, SkillCooldownStart.Trigger.release)) {
            chr.setSkillCooldown(skillID, chr.getSkillLevel(skillID)); // hardcode-ok
        }

        tsm.removeStat(IndieKeyDownTime);
        tsm.removeStat(KeyDownAreaMoving);
    }

    /** Stats the release of a held skill sets under the skill's own id, kept by the release's clean-up. */
    public CharacterTemporaryStat[] statsSetOnRelease(int skillId) {
        return new CharacterTemporaryStat[0];
    }


    public void handleSkillPrepareStart(Char chr, int skillId, SkillUseInfo sui) {

    }



    public void handleSkillPrepareStop(Char chr, int skillId, SkillUseInfo sui) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        var removedOptions = tsm.removeStatsBySkill(skillId);
        handleSkillRemove(chr, skillId, removedOptions);
    }



    /** False refuses an attack request with this skill before it costs or hits anything. */
    public boolean acceptsAttack(int skillId) {
        return true;
    }

    /** True refuses a skill use request with this skill before it costs or gives anything. */
    public boolean refusesSkillUse(int skillId) {
        return false;
    }

    /** Ammo a shoot-object skill uses up; false refuses the shot. Most classes use none. */
    public boolean useShootObjAmmo(Char chr, ShootObjectSkillInfo sosi) {
        return true;
    }

    public void handleShootObj(Char chr, ShootObjectSkillInfo sosi) {
        var skillId = sosi.getSkillId();
        var slv = sosi.getSlv();
        chr.setSkillCooldown(skillId, slv); // hardcode-ok
    }

    public int alterHeal(int oldHP, int amount, int sourceId) {
        return -1;
    }

    public int alterHealMP(int oldMP, int amount, int sourceId) {
        return -1;
    }

    /**
     * Alters the current MP consumption value.
     *
     * @param mpCon current MP Consumption value.
     * @param skillId skillId used that should be consuming MP
     * @param slv skill level of the skillId used.
     * @return the altered MP Consumption ( -1 if should not be altered)
     */
    public int alterMpCon(int mpCon, int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();

        /*
        * Common
        * */
        // If Skill was procced by Unreliable Memory. Do not consume MP.
        if (attackInfo.byUnreliableMemory || sui.byUnreliableMemory) {
            return 0;
        }


        /*
        * Buff
        * */
        if (!JobConstants.isNoManaJob(chr.getJob())) {
            // Inside NoManaJob if statement, because DemonSlayers or Zeroes should not benefit from this buff.

            // 3rd Stage of Kanna's  Spirits Domain  will apply no MP Consumption within the AA.
            if (tsm.getOptByCTSAndSkill(IndieBooster, Kanna.SPIRITS_DOMAIN) != null) {
                return 0;
            }


        }


        /*
        * Skill
        * */


        /*
        * Attack
        * */
        // If Attack Header is part of NoCoolTimeHeaders. Do not consume MP.
        if ((source.isAttackRequest() && attackInfo.isNoCoolTimeHeaders())) {
            return 0;
        }

        // If Zero's Counterpart used a Attack/Skill. Do not consume MP.
        if (source.isAttackRequest() && attackInfo.zeroTag == 1) {
            return 0;
        }

        // If Attack request was performed by a Summon. Do not consume MP.
        if (source.isAttackRequest() && attackInfo.summonID > 0) {
            return 0;
        }

        // If Attack request is by dragon, should only consume MP upon cast, not every attack packet
        if (source.isAttackRequest() && attackInfo.dragon && attackInfo.dragonAttackStart != 1) {
            return 0;
        }

        // If Attack request's SkillID is part a 'body attack'. Do not consume MP.
        if (source.isAttackRequest() && SkillConstants.isBodyAttack(skillId)) {
            return 0;
        }

        // If Attack request's SkillID is a ForceAtom Skill. Do not consume MP.
        if (source.isAttackRequest() && SkillConstants.isForceAtomSkill(skillId)) {
            return 0;
        }

        // If Attack request's SkillID is a SecondAtom. Do not consume MP.
        if (source.isAttackRequest() && SkillConstants.isSecondAtom(skillId)) {
            return 0;
        }

        // If Attack request's SkillID is a Grenade Skill. Do not consume MP.
        if (source.isAttackRequest() && SkillConstants.isGrenadeSkill(skillId)) {
            return 0;
        }

        // If Attack request's SkillID is a ShootObj Skill. Do not consume MP.
        if (source.isAttackRequest() && SkillConstants.isShootObj(skillId)) {
            return 0;
        }

        // If Attack request's SkillID is a Summon Skill. Do not consume MP.
        if (source.isAttackRequest() && SkillConstants.isSummon(skillId)) {
            return 0;
        }

        // If Attack request's SkillID is a KeyDown Skill. Do not consume MP.
/*        if (source.isAttackRequest() && SkillConstants.isKeyDownSkill(skillId)) {
            return 0;
        }*/

        // If Attack request's SkillID is a multiAttackSkill. Do not consume MP.
        if (source.isAttackRequest() && SkillConstants.isMultiAttackSkill(skillId)) {
            return 0;
        }

        // If Attack request's SkillID is part of 'ignore cooldown attacks'. Do not consume MP.
        if (source.isAttackRequest() && SkillConstants.isIgnoreCooldownAttack(skillId)) {
            return 0;
        }

        // Do NOT alter MP Consumption
        return -1;
    }


    /**
     * Alters the cooldown time of skills based on specified conditions.
     *
     * @param skillId       skillID in question
     * @param slv           skill level of the skill
     * @param attackInfo    AttackInfo that came with the Attack Request
     * @param sui           SkillUseInfo that came with the Skill Request
     * @param source        Source of alterCooldownskill call
     * @return              returns the new cooldown (in ms). if not altered, return -1
     */
    public int alterCooldownSkill(int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (sui != null && sui.skillID == ERDA_FOUNTAIN) {
            // shares Erda Shower's cooldown key but keeps its own (longer) cooltime
            SkillInfo fsi = SkillData.getSkillInfoById(ERDA_FOUNTAIN);
            if (fsi != null) {
                return fsi.getValue(SkillStat.cooltime, slv) * 1000;
            }
        }
        return -1; // -1  means  do not alter
    }


    /** Whether GMS sends this cast's cooldown after the skill's own packets (its stat set) instead of before them. */
    public boolean setsCooltimeAfterSkill(int skillId) {
        return false;
    }

    /** A 1st to 4th job skill of this class (not a beginner, 5th or 6th job one). */
    protected boolean isClassJobSkill(int skillId) {
        int root = SkillConstants.getSkillRootFromSkill(skillId);
        return JobConstants.JobEnum.getJobById(root) != null && !JobConstants.isBeginnerJob(root) && isHandlerOfJob((short) root);
    }

    /**
     * Returns whether or not to bypass the cooldown check, based on specified conditions
     *
     * @param skillId       skillID in question
     * @param attackInfo    AttackInfo that came with the Attack Request
     * @param sui           SkillUseInfo that came with the Skill Request
     * @param source        Source of the canBypassCooldownCheck
     * @return              returns 'BypassCooldownCheckType'.
     */
    public BypassCooldownCheckType canBypassCooldownCheck(int skillId, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {

        /*
        * Common
        * */
        // If Character has Skill CD Bypass on. Do not check or set the cooldown.
        if (chr.hasSkillCDBypass()) {
            return BypassCheckAndCooldown;
        }

        // If Skill was procced by Unreliable Memory. Do not check or set the cooldown.
        if (attackInfo.byUnreliableMemory || sui.byUnreliableMemory) {
            return BypassCheckAndCooldown;
        }


        /*
        * Skill
        * */
        // If Skill request's SkillID has a function whilst the skill is on cooldown. Do not check or set the cooldown.
        if (source.isSkillRequest() && SkillConstants.isUseWhileCooldownSkill(skillId)) {
            return BypassCheckAndCooldown;
        }

        // If Skill request's SkillID is part of 'put cooldown but bypass check'. Do not check cooldown, do put on cooldown.
        if (source.isSkillRequest() && SkillConstants.isPutCooldownButBypassCheckSkill(skillId)) {
            return BypassCheck;
        }

        // Ring of Restraint pressed again while its zone is up: the zone moves, the first press's cooldown runs on
        if (source.isSkillRequest() && OzSkillHandler.isRestraintRecast(chr, skillId)) {
            return BypassCheckAndCooldown;
        }

        // 6th job Ascent skills in a boss run: every use the run gives is free of the cooldown
        if (source.isSkillRequest() && SixthJobSkills.useWithoutCooldown(chr, skillId)) {
            return BypassCheckAndCooldown;
        }
        // Sol Janus: Dawn: the client casts it by itself when hit, and may name a Dawn id still cooling down (it picks
        // from the spirits out, 0x145622407). While a spirit slot is free the cast goes ahead; the spirit's own id
        // gets the cooldown (HexaSkillHandler.spawnDawn)
        if (source.isSkillRequest() && HexaSkillHandler.isDawnCastWithFreeSlot(chr, skillId)) {
            return BypassCheckAndCooldown;
        }
        // hits of a cast that already paid the cooldown (Origin/Ascent, HEXA Cleave)
        if (source.isAttackRequest() && SixthJobSkills.isCastHit(chr, skillId)) {
            return BypassCheckAndCooldown;
        }


        /*
        * Attack
        * */
        // If Attack Header is part of NoCoolTimeHeaders. Do not check or set the cooldown.
        if ((source.isAttackRequest() && attackInfo.isNoCoolTimeHeaders())) {
            return BypassCheckAndCooldown;
        }

        // If Zero's Counterpart used a Attack/Skill. Do not check or set the cooldown.
        if (source.isAttackRequest() && attackInfo.zeroTag == 1) {
            return BypassCheckAndCooldown;
        }

        // If Attack request was performed by a Summon. Do not check or set the cooldown.
        if (source.isAttackRequest() && attackInfo.summonID > 0) {
            return BypassCheckAndCooldown;
        }

        // If Attack request is by dragon, should only bypass the cooldown for the consecutive attacks. Not the begin attack
        if (source.isAttackRequest()
                && attackInfo.skillId != Evan.DARK_FOG
                && SkillConstants.getHexaBoostBaseSkill(attackInfo.skillId) != Evan.ELEMENTAL_BARRAGE
                && attackInfo.dragon
                && attackInfo.dragonAttackStart == 0) {
            return BypassCheckAndCooldown;
        }

        // If Attack request's SkillID is part a 'body attack'. Do not check or set the cooldown.
        if (source.isAttackRequest() && SkillConstants.isBodyAttack(skillId)) {
            return BypassCheckAndCooldown;
        }

        // If Attack request's SkillID is a ForceAtom Skill. Do not check or set the cooldown.
        if (source.isAttackRequest() && SkillConstants.isForceAtomSkill(skillId)) {
            return BypassCheckAndCooldown;
        }

        // If Attack request's SkillID is a SecondAtom. Do not check or set the cooldown.
        if (source.isAttackRequest() && SkillConstants.isSecondAtom(skillId)) {
            return BypassCheckAndCooldown;
        }

        // If Attack request's SkillID is a Grenade Skill. Do not check or set the cooldown.
        if (source.isAttackRequest() && SkillConstants.isGrenadeSkill(skillId)) {
            return BypassCheckAndCooldown;
        }

        // If Attack request's SkillID is a ShootObj Skill. Do not check or set the cooldown.
        if (source.isAttackRequest() && SkillConstants.isShootObj(skillId)) {
            return BypassCheckAndCooldown;
        }

        // If Attack request's SkillID is a Summon Skill. Do not check or set the cooldown.
        if (source.isAttackRequest() && SkillConstants.isSummon(skillId)) {
            return BypassCheckAndCooldown;
        }

        // If Attack request's SkillID is a KeyDown Skill. Do not check or set the cooldown.
        if (source.isAttackRequest() && SkillConstants.isKeyDownSkill(skillId)) {
            return BypassCheckAndCooldown;
        }

        // If Attack request's SkillID is a multiAttackSkill. Do not check or set the cooldown.
        if (source.isAttackRequest() && SkillConstants.isMultiAttackSkill(skillId)) {
            return BypassCheckAndCooldown;
        }

        // If Attack request's SkillID is part of 'ignore cooldown attacks'. Do not check or set the cooldown.
        if (source.isAttackRequest() && SkillConstants.isIgnoreCooldownAttack(skillId)) {
            return BypassCheckAndCooldown;
        }


        /*
         * Specific Skill Handling
         * */
        // Hero - Sword Illusion
        // Only apply cooldown for SWORD_ILLUSION_2 and if the multiAttackInfoSequenceCounter is 1. Bypass if multiAttackInfoSequenceCounter is any other number.
        if (attackInfo.skillId == Hero.SWORD_ILLUSION_2 && attackInfo.sui.multiAttackInfoSequenceCounter != 1) {
            return BypassCheckAndCooldown;
        }
        // HEXA Rising Rage hits in several attack packets; only the first one pays the cooldown
        if (attackInfo.skillId == Hero.HEXA_RISING_RAGE && attackInfo.sui.multiAttackInfoSequenceCounter > 1) {
            return BypassCheckAndCooldown;
        }

        // Pathfinder - Ancient Astra (Burst)
        // Only apply cooldown for the first ShootObj creation. All others should bypass the check.
        if (source.equals(SkillUseSource.ShootObjCreateRequest) && sui.skillID == Pathfinder.ANCIENT_ASTRA_BURST_HOLD) {
            return BypassCheck;
        }


        /*
         * Check Cooldown
         * */
        // Do NOT bypass the cooldown check.
        return BypassCooldownCheckType.Check;
    }


    public void handleKeyDownSkillCost(int skillId) {
    }



    public void handleUserSkillInfo(SkillUseInfo sui) {

    }



    /**
     * Called when a player is right-clicking a buff, requesting for it to be disabled.
     *  @param chr     The client
     * @param skillID
     * @param removedOptions
     */
    public void handleSkillRemove(Char chr, int skillID, Map<CharacterTemporaryStat, Option> removedOptions) {

    }



    public void updateTimerSkill() {

    }
    //endregion Skill related methods ----------------------------------------------------------------------------------



    private void giveExclusiveSpell(int skillId) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        Option o = new Option(si.getValue(x, 1), skillId, si.getValue(time, 1));
        Option o1 = new Option(si.getValue(x, 1), skillId, si.getValue(time, 1));
        Rect rect = chr.getRectAround(new Rect(new Position(-400, -300), new Position(400, 300)));
        List<Char> chrList = new ArrayList<>() {{add(chr);}};
        if (chr.getParty() != null) {
            chrList = chr.getParty().getPartyMembersInField(chr);
        }
        for (Char pChr : chrList) {
            if (!rect.hasPositionInside(pChr.getPosition())) {
                continue;
            }
            TemporaryStatManager pTsm = pChr.getTemporaryStatManager();
            pTsm.putCharacterStatValue(IndiePADR, o);
            pTsm.putCharacterStatValue(IndieMADR, o1);
            pTsm.sendSetStatPacket();
        }
    }



    public void deductBypassCountNovaBlessing() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();

        if (tsm.getOptByCTSAndSkill(BlessingVSkill, GRANDIS_BLESSING_NOVA) == null) {
            return;
        }

        var curCount = tsm.getOptByCTSAndSkill(BlessingVSkill, GRANDIS_BLESSING_NOVA).xOption;
        var chance = tsm.getOptByCTSAndSkill(BlessingVSkill, GRANDIS_BLESSING_NOVA).yOption;
        var newCount = curCount - 1;

        o.nOption = 1;
        o.rOption = GRANDIS_BLESSING_NOVA;
        o.tOption = (int) tsm.getRemainingTime(BlessingVSkill, GRANDIS_BLESSING_NOVA);
        o.xOption = newCount;
        o.yOption = chance;
        o.setInMillis(true);
        putBlessing(tsm, o, true);
        tsm.sendSetStatPacket();
    }



    public void updateBlessingVSkill(int skillId) {
        if (!chr.hasSkill(skillId)) {
            // Add Offense
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        int slv = chr.getSkillLevel(skillId);

        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o1 = new Option();
        Option o2 = new Option();

        switch (skillId) {
            case EMPRESS_CYGNUS_BLESSING:
            case TRANSCENDENCE_BLESSING_2:
                //Periodic DamR
                if (tsm.hasStat(BlessingVSkill)) {
                    chr.heal(chr.getHPPerc(si.getValue(y, slv)));
                    var nOpt = tsm.getOptByCTSAndSkill(BlessingVSkill, skillId).nOption;
                    var damR = tsm.getOptByCTSAndSkill(IndieDamR, skillId).nOption;

                    var inc = si.getValue(damage, slv);
                    var cap = si.getValue(w, slv);
                    var duration = (int) tsm.getRemainingTime(BlessingVSkill, skillId);

                    // v271 has no growth (no damage / w keys): keep the value
                    o1.nOption = cap > 0 ? Math.max(0, Math.min(damR + inc, cap)) : damR;
                    o1.rOption = skillId;
                    o1.tOption = duration;
                    o1.setInMillis(true);
                    tsm.putCharacterStatValue(IndieDamR, o1, true);
                    o2.nOption = nOpt + 1;
                    o2.rOption = skillId;
                    o2.tOption = duration;
                    o2.setInMillis(true);
                    putBlessing(tsm, o2, true);
                }
                break;
            case PRINCESS_SAKUNOS_BLESSING:
                // Periodic FD
                if (tsm.hasStat(BlessingVSkill)) {
                    var nOpt = tsm.getOptByCTSAndSkill(BlessingVSkill, skillId).nOption;
                    var pmdR = tsm.getOptByCTSAndSkill(IndiePMdR, skillId).nOption;

                    var inc = si.getValue(damage, slv);
                    var cap = si.getValue(w2, slv);
                    var duration = (int) tsm.getRemainingTime(BlessingVSkill, skillId);

                    o1.nOption = cap > 0 ? Math.max(0, Math.min(pmdR + inc, cap)) : pmdR;
                    o1.rOption = skillId;
                    o1.tOption = duration;
                    o1.setInMillis(true);
                    tsm.putCharacterStatValue(IndiePMdR, o1, true);
                    o2.nOption = nOpt + 1;
                    o2.rOption = skillId;
                    o2.tOption = duration;
                    o2.setInMillis(true);
                    putBlessing(tsm, o2, true);
                }
                break;
            case OTHERWORLD_GODDESS_BLESSING:
                if (tsm.hasStat(BlessingVSkill)) {

                    // Remove previous buffs
                    Arrays.stream(otherworldBlessings).forEach(tsm::removeStatsBySkill);

                    var randomSkillId = Util.getRandomFromCollection(Util.makeSet(otherworldBlessings));
                    var duration = 5;
                    switch (randomSkillId) {
                        case BLESSING_OF_RECOVERY: // TODO Heals through status effects that prevent heal recovery
                            var recoverRate = si.getValue(x, slv); // v271 data: x
                            if (JobConstants.isDemonSlayer(chr.getJob())) {
                                // TODO DemonFury
                            } else {
                                chr.heal(chr.getHPPerc(recoverRate));
                            }
                            break;
                        case AEGIS_BLESSING:
                            o1.nOption = si.getValue(x, slv); // v271 data: x
                            o1.rOption = randomSkillId;
                            o1.tOption = duration;
                            tsm.putCharacterStatValue(DamAbsorbShield, o1, true);
                            break;
                        case BLESSING_OF_FORTITUDE:
                            // TODO Ignore Abnormal Status Once
                            o1.nOption = 100;
                            o1.rOption = randomSkillId;
                            o1.tOption = duration;
                            tsm.putCharacterStatValue(IndieAsrR, o1, true);
                            break;
                        case OTHERWORLDY_VOID:
                            chr.write(UserLocal.userBonusAttackRequest(randomSkillId));
                            break;
                    }
                    Effect effect = Effect.skillUse(randomSkillId, chr.getLevel(), slv, -1);
                    chr.write(UserPacket.effect(effect));
                    chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), effect));
                }
                break;
            default:
                log.debug("Unhandled Blessing V skill = " + skillId);
                break;
        }
        tsm.sendSetStatPacket();
    }



    private void reviveByCloseCall() {
        SkillInfo si = SkillData.getSkillInfoById(CLOSE_CALL_SHADE_LINK_ORIGINAl);
        int slv = chr.getSkillLevel(CLOSE_CALL_SHADE_LINK);
        if (Util.succeedProp(si.getValue(prop, slv))) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            chr.heal(chr.getMaxHP(), false, false);
            tsm.removeStatsBySkill(CLOSE_CALL_SHADE_LINK);
            tsm.removeStatsBySkill(CLOSE_CALL_SHADE_LINK_ORIGINAl);
            tsm.sendResetStatPacket();
            chr.chatMessage("You have been revived by Close Call.");
            chr.write(UserPacket.effect(Effect.skillUse(CLOSE_CALL_SHADE_LINK, chr.getLevel(), (byte) 1, 0)));
            chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillUse(CLOSE_CALL_SHADE_LINK, chr.getLevel(), (byte) 1, 0)));
        }
    }



    private boolean reviveByLotusFlower() {
        Field field = chr.getField();
        Summon lotus = field == null ? null : field.getSummonByChrAndSkillId(chr, LOTUS_FLOWER);
        SkillInfo si = SkillData.getSkillInfoById(LOTUS_FLOWER);
        if (lotus == null || si == null) {
            return false;
        }
        int slv = Math.max(1, chr.getSkillLevel(LOTUS_FLOWER));
        int range = Math.max(300, si.getValue(u, slv) * 2);
        if (Math.abs(lotus.getPosition().getX() - chr.getPosition().getX()) > range
                || Math.abs(lotus.getPosition().getY() - chr.getPosition().getY()) > range) {
            return false;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        chr.heal(chr.getMaxHP(), false, true);
        int invincibleMs = (int) (si.getValueD(t, slv) * 1000);
        Option o = new Option(1, LOTUS_FLOWER, Math.max(1000, invincibleMs));
        o.setInMillis(true);
        tsm.putCharacterStatValue(IndieNotDamaged, o, true);
        tsm.sendSetStatPacket();
        field.removeSummon(lotus);
        // after a revive the cooldown becomes w seconds
        chr.resetSkillCoolTime(LOTUS_FLOWER);
        chr.addSkillCoolTime(LOTUS_FLOWER, si.getValue(w, slv) * 1000);
        Effect eff = Effect.skillUse(LOTUS_FLOWER, chr.getLevel(), slv, 0);
        chr.write(UserPacket.effect(eff));
        field.broadcastPacket(UserRemote.effect(chr.getId(), eff), chr);
        return true;
    }

    public static void reviveByMightOfNova(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        chr.heal(chr.getMaxHP(), false, true);
        tsm.removeStatsBySkill(MIGHT_OF_THE_NOVA_BUFF);
        tsm.removeStatsBySkill(MIGHT_OF_THE_NOVA);
        tsm.sendResetStatPacket();
        chr.chatMessage("You have been revived by Might of Nova");
    }



    /** The death, right before its summons leave the field. */
    public void handleDeath() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm.hasStat(FreudBlessing)) {
            startFreudsWisdomLongCooldown(tsm.getOption(FreudBlessing));
        }
    }

    public void handleRevive() {
        // Resistance Link Skill
        var invi = 0;
        for (var link : SkillConstants.getOriginAndLinkByStackingLink(SPIRIT_OF_FREEDOM)) {
            if (chr.hasSkill(link)) {
                // seconds: u on the links, x on the Resistance's own skills (v271 data)
                int u = chr.getSkillStatValue(SkillStat.u, link);
                invi += u > 0 ? u : chr.getSkillStatValue(SkillStat.x, link);
            }
        }
        if (chr.hasSkill(SPIRIT_OF_FREEDOM)) {
            invi = Math.max(invi, chr.getSkillStatValue(SkillStat.x, SPIRIT_OF_FREEDOM));
        }
        // at most what the stacked skill gives at its max level
        SkillInfo stack = SkillData.getSkillInfoById(SPIRIT_OF_FREEDOM);
        int maxInvi = stack == null ? 0 : stack.getValue(SkillStat.x, stack.getMaxLevel());
        if (maxInvi > 0) {
            invi = Math.min(maxInvi, invi);
        }

        if (invi > 0) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            Option o = new Option();
            o.nOption = 1;
            o.rOption = SPIRIT_OF_FREEDOM;
            o.tOption = invi;
            tsm.putCharacterStatValue(IndieNotDamaged, o, true);
            tsm.sendSetStatPacket();
        }
    }



    private void setOverdriveCooldown() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o1 = new Option();
        SkillInfo si = SkillData.getSkillInfoById(OVERDRIVE);
        int slv = chr.getSkillLevel(OVERDRIVE);
        o1.nOption = -si.getValue(y, slv);
        o1.rOption = OVERDRIVE;
        o1.tOption = (int) chr.getRemainingCoolTime(OVERDRIVE);
        o1.setInMillis(true);
        tsm.putCharacterStatValue(Overdrive, o1);
        tsm.sendSetStatPacket();
    }



    /** Arcane Force the Hyper Stat "Arcane Power" gives at a level. */
    public static int getHyperArcaneForce(int slv) {
        return slv <= 10 ? slv * 5 : 50 + (slv - 10) * 10;
    }

    public void giveHyperAfBuff() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (chr.hasSkill(HYPER_STAT_ARCANE_FORCE)) {
            Option o = new Option();
            int slv = chr.getSkillLevel(HYPER_STAT_ARCANE_FORCE);
            o.nOption = getHyperArcaneForce(slv);
            tsm.putCharacterStatValue(IndieArcaneForce, o);
            tsm.sendSetStatPacket();
        }
    }



    private void summonSengokuForces() {
        if (!chr.hasSkill(SENGOKU_FORCE_ASSEMBLE) || !JobConstants.isSengoku(chr.getJob())) {
            return;
        }
        List<Integer> summonList = new ArrayList<Integer>() {{
            add(SENGOKU_FORCE_UESUGI);
            add(SENGOKU_FORCE_AYAME);
            add(SENGOKU_FORCE_HARUAKI);
            add(SENGOKU_FORCE_TAKEDA);
        }};

        Skill skill = chr.getSkill(SENGOKU_FORCE_ASSEMBLE);
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = skill.getCurrentLevel();
        Field field = chr.getField();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();

        for (int i = 0; i < 2; i++) {
            Option o = new Option();
            o.tOption = si.getValue(time, slv);
            int summonId = Util.getRandomFromCollection(summonList);
            summonList.remove((Object) summonId);
            Summon summon = Summon.getSummonBy(chr, summonId, slv);
            summon.setMoveAbility(MoveAbility.FixVMove);
            summon.setAssistType(AssistType.TeleportToMobs);
            field.spawnSummonAndRemoveOld(summon);
            o.rOption = summonId;

            switch (summonId) {
                case SENGOKU_FORCE_UESUGI: // Ied
                    o.nOption = si.getValue(indieIgnoreMobpdpR, slv);
                    tsm.putCharacterStatValue(IndieIgnoreMobpdpR, o);
                    break;
                case SENGOKU_FORCE_AYAME: // crDmg
                    o.nOption = si.getValue(indieCD, slv);
                    tsm.putCharacterStatValue(IndieCrDmg, o);
                    break;
                case SENGOKU_FORCE_HARUAKI: // dmg reduce
                    o.nOption = si.getValue(indieDamReduceR, slv);
                    tsm.putCharacterStatValue(IndieDamReduceR, o);
                    break;
                case SENGOKU_FORCE_TAKEDA: // flat att/matt
                    o.nOption = si.getValue(indiePad, slv);
                    tsm.putCharacterStatValue(IndieMAD, o);
                    tsm.putCharacterStatValue(IndiePAD, o);
                    break;
            }
        }
        tsm.sendSetStatPacket();
    }
    //endregion Buff related methods -----------------------------------------------------------------------------------



    //region Atom related methods --------------------------------------------------------------------------------------
    /**
     * Handles ForceAtom Collision, recreates the force atom automatically if the curRecreationCount is below maxRecreationCount
     * @param fa
     * @param faci
     */
    public void handleForceAtomCollision(ForceAtom fa, ForceAtomCollisionInfo faci) {
        var faKey = faci.forceAtomKey;
        var mobObjId = faci.mobObjId;
        var position = faci.position;

        if (fa == null) {
            return;
        }
        if (fa.getCurRecreationCount(faKey) < fa.getMaxRecreationCount(faKey) && Util.succeedProp(fa.getRecreationChance(faKey))) {
            ForceAtom recreateFA = fa.recreate(faKey, chr, mobObjId, position);
            if (recreateFA != null) {
                chr.recreateforceAtom(faKey, recreateFA);
            }
        } else {
            chr.removeForceAtomByKey(faKey);
            if (fa.getForceAtomEnum().isRemoveByPacketAtom()) {
                chr.getField().broadcastPacket(FieldPacket.removeForceAtom(RemoveForceAtomType.ByKeyAndChar, chr.getId(), faKey));
            }
        }
    }



    public void handleGuidedForceAtomCollision(int faKey, int skillId, Position position) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        ForceAtom forceAtom = chr.getForceAtomByKey(faKey);
        if (forceAtom == null) {
            return;
        }

        switch (skillId) {
            case GUIDED_ARROW:
                if (forceAtom.getCurRecreationCount(faKey) < forceAtom.getMaxRecreationCount(faKey)) {
                    forceAtom.incrementCurRecreationCount(faKey);
                } else {
                    tsm.removeStatsBySkill(skillId);
                    chr.removeForceAtomByKey(faKey);
                }
                break;
        }
    }



    public boolean handleSecondAtomRemoveRequest(int objectId) {
        // Only used for extra shit that needs to happen upon Removing SecondAtom.
        // DOES NOT DO THE REMOVAL LOGIC.
        return true;
    }

    public void handleSecondAtomCollisionRequest(Map<Integer, Integer> attackMap) {

    }
    //endregion Atom related methods -----------------------------------------------------------------------------------



    //region CTS related methods ---------------------------------------------------------------------------------------
    /**
     * Handles when specific CTSs are removed.
     *
     * @param cts The Character Temporary Stat
     * @param option
     */
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option option) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option removeOpt = tsm.getOption(cts);


        /**
         *
         * Common Skills handled in separate classes as to not bloat the Job.java class with all non-class skills
         *
         */
        getCommonSkillHandlers(chr).forEach(handler -> handler.handleRemoveCTS(cts, option));



        var o = new Option();

        switch (cts) {
            // Job related
            case FreudBlessing:
                startFreudsWisdomLongCooldown(option);
                break;
            case Overdrive:
                if (option.nOption > 0) {
                    EventManager.addEvent(this::setOverdriveCooldown, 50, TimeUnit.MILLISECONDS);
                }
                break;
            case GuidedArrow:
                chr.removeForceAtomByKey(tsm.getOption(GuidedArrow).xOption);
                break;
            case IndieInvincibleBelief:
            case DotHealHPPerSecond:
            case DawnShieldExHP: // ItemSkillHandler's drain
                var sf = ctsTimers.remove(cts);
                if (sf != null) {
                    EventManager.stopTimer(sf);
                }
                break;
            case DivineEcho:
                if (option.rOption == Paladin.DIVINE_ECHO_MIMIC) {
                    for (var mimicSkillId : new int[] {
                            Paladin.ELEMENTAL_FORCE,
                            Paladin.SACROSANCTITY,
                            Paladin.HP_RECOVERY}) {
                        tsm.removeStatsBySkill(mimicSkillId);
                    }
                }
                break;

            // Boss related
            case PapulatusTimeLock:
                var papulatusLife = chr.getField().getLifeByTemplateIds(BossConstants.PAPULATUS_EASY_P1, BossConstants.PAPULATUS_EASY_P2,
                        BossConstants.PAPULATUS_NORMAL_P1, BossConstants.PAPULATUS_NORMAL_P2,
                        BossConstants.PAPULATUS_CHAOS_P1, BossConstants.PAPULATUS_CHAOS_P2
                );

                if (papulatusLife instanceof Mob) {
                    var pap = (Mob) papulatusLife;
                    var mts = pap.getTemporaryStat();
                    var timeOption = mts.getCurrentOptionsByMobStat(MobStat.AddEffect);
                    if (mts.hasCurrentMobStat(MobStat.AddEffect) && timeOption != null) {
                        var timeDiff = (int) timeOption.getRemainingTime() / 1000;
                        if (timeDiff > 0) {
                            o.nOption = 1;
                            o.rOption = MobSkillID.PapulatusSkill.getVal();
                            o.slv = 2;
                            o.tOption = timeDiff;
                            o.xOption = timeDiff;
                            tsm.putCharacterStatValueFromMobSkill(PapulatusTimeLock, o);
                        }
                    }
                }
                break;
        }

        tsm.sendSetStatPacket();
    }



    public void handlePutCTS(CharacterTemporaryStat cts, Option o) {

        if (cts.equals(IndieInvincibleBelief) || cts.equals(DotHealHPPerSecond)) {
            int time = cts.isIndie() ? o.tOption : o.tOption;
            int executes = time / 1000;
            ScheduledFuture sf = EventManager.addFixedRateEvent(() -> dotHealHPPerSecond(cts, o), 0, 1000, executes);
            addCTSTimer(cts, sf);
        }
    }



    /** Runs a timer while a stat lasts: it stops when the stat is removed (see handleRemoveCTS) or another replaces it. */
    public void startCTSTimer(CharacterTemporaryStat cts, ScheduledFuture sf) {
        addCTSTimer(cts, sf);
    }

    private void addCTSTimer(CharacterTemporaryStat cts, ScheduledFuture sf) {
        var oldSF = ctsTimers.put(cts, sf);
        if (oldSF != null) {
            EventManager.stopTimer(oldSF);
        }
    }



    private void dotHealHPPerSecond(CharacterTemporaryStat cts, Option o) {
        chr.heal(chr.getHPPerc(cts.isIndie() ? o.nOption : o.nOption));
    }
    //endregion CTS related methods ------------------------------------------------------------------------------------



    //region Mob related methods ---------------------------------------------------------------------------------------
    /**
     * Handled when a mob dies
     *
     * @param attackInfo
     * @param mob The Mob that has died.
     */
    public void handleMobDeath(AttackInfo attackInfo, Mob mob) {

    }



    /**
     * Handled when chr applies a MobStat onto a mob
     *
     * @param mob
     *      Mob that the MobStat is applied to
     * @param mobStat
     *      The MobStat that is applied to the mob
     * @param option
     *      The MobStat's Option Info
     */
    public void handleApplyMobStat(Mob mob, MobStat mobStat, Option option) {
        procThiefsCunning();
    }

    /** Thief's Cunning link: debuffing an enemy gives indieDamR for its time, then waits its cooltime. */
    public void procThiefsCunning() {
        if (chr.hasSkillOnCooldown(THIEFS_CUNNING)) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(THIEFS_CUNNING);
        int slv = stackingLinkLevel(chr, THIEFS_CUNNING);
        if (si == null || slv <= 0) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        o.nOption = si.getValue(indieDamR, slv);
        o.rOption = si.getSkillId();
        o.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieDamR, o, true);
        tsm.sendSetStatPacket();
        chr.addSkillCoolTime(THIEFS_CUNNING, si.getValue(cooltime, slv) * 1000);
    }

    /** A stacking link's level: a borrower holds the stack skill at the total, the lending class its origin (LinkSkillsModule). */
    public static int stackingLinkLevel(Char chr, int stack) {
        return chr.getSkillLevel(stack)
                + SkillConstants.getOriginAndLinkByStackingLink(stack).stream().mapToInt(chr::getSkillLevel).sum();
    }



    /**
     * Handled when a MobStat is removed
     *
     * @param mobStat
     */
    public void handleRemoveMobStat(MobStat mobStat, Mob mob, Option option) {
        var tsm = chr.getTemporaryStatManager();

        var o = new Option();

        switch (mobStat) {
            case AddEffect:
                var papulatusTimeClockOption = tsm.getOption(PapulatusTimeLock);
                if (option.slv == 2 && tsm.hasStat(PapulatusTimeLock)) {
                    // Papulatus effect
                    var timeDiff = (int) papulatusTimeClockOption.getRemainingTime() / 1000;
                    if (timeDiff > 0) {
                        o.nOption = 1;
                        o.rOption = MobSkillID.PapulatusSkill.getVal();
                        o.slv = option.slv;
                        o.tOption = timeDiff;
                        o.xOption = timeDiff;
                        tsm.putCharacterStatValueFromMobSkill(PapulatusTimeLock, o);
                    }
                }
                break;
        }

        tsm.sendSetStatPacket();
    }



    /**
     * Handled when a mob is hit
     *
     * @param chr
     * @param mob
     * @param damage
     */
    public void handleMobDamaged(Char chr, Mob mob, long damage) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        MobTemporaryStat mts = mob.getTemporaryStat();
    }
    //endregion Mob related methods ------------------------------------------------------------------------------------



    //region Char related methods --------------------------------------------------------------------------------------
    /** The client reports the area its guard watches (USER_GUARD_AREA_REQUEST); only jobs with a guard skill use it. */
    public void handleGuardAreaRequest() {
    }

    /** The client asks for a dodge skill's buff after DODGE_SKILL_READY. */
    public void handleDodgeSkillRequest(int skillId) {
    }

    /** A hit the client reported while the character takes no damage (god mode, an invincibility buff); jobs whose skill reacts to being hit override it. */
    protected void handleHitWhileInvincible() {
    }

    /**
     * Handles the initial part of a hit, the initial packet processing.
     *
     * @param inPacket The packet to be processed
     */
    public void handleHit(InPacket inPacket) {
        if (chr.isDead()) {
            return;
        }
        if (chr.isInvincible()) {
            handleHitWhileInvincible();
            return;
        }

        HitInfo hitInfo = new HitInfo();
        inPacket.decodeInt(); // Unknown
        hitInfo.damagedTime = inPacket.decodeInt();
        hitInfo.attackIdx = inPacket.decodeByte(); // -1 attack idx = body (touch) attack; <= -2: not a mob
        inPacket.decodeByte(); // always 0
        hitInfo.elemAttr = inPacket.decodeByte();
        hitInfo.hpDamage = inPacket.decodeInt();
        inPacket.decodeByte(); // Hardcoded 0
        inPacket.decodeByte(); // Unknown
        int mobObjId = inPacket.decodeInt(); // 0 unless a mob hit
        boolean knockBack;
        // v265 block (0x141073610): 10 ints, 3 bytes, int; then a tail per cause (only the mob one is read)
        if (hitInfo.attackIdx > AttackIndex.Counter.getVal() && inPacket.getUnreadAmount() >= 47 + 24) {
            inPacket.decodeArr(47);
            hitInfo.templateID = inPacket.decodeInt();
            hitInfo.mobIdForMissCheck = inPacket.decodeInt();
            hitInfo.mobID = mobObjId != 0 ? mobObjId : hitInfo.mobIdForMissCheck;
            hitInfo.isLeft = inPacket.decodeByte() != 0;
            hitInfo.blockSkillId = inPacket.decodeInt();
            hitInfo.reducedDamage = inPacket.decodeInt();
            hitInfo.reflect = inPacket.decodeByte();
            hitInfo.guard = inPacket.decodeByte();
            if (hitInfo.guard == 2) {
                knockBack = true;
            }
            if (hitInfo.guard == 2 || hitInfo.reducedDamage > 0) {
                hitInfo.powerGuard = inPacket.decodeByte() != 0; // && nReflect > 0
                hitInfo.reflectMobID = inPacket.decodeInt();
                hitInfo.hitAction = inPacket.decodeByte();
                hitInfo.hitPos = inPacket.decodePosition();
                hitInfo.userHitPos = inPacket.decodePosition();
                if (hitInfo.powerGuard) {
                    hitInfo.reflectDamage = inPacket.decodeInt();
                }
            }
            hitInfo.stance = inPacket.decodeByte();
            hitInfo.stanceSkillID = inPacket.decodeInt();
            if (inPacket.getUnreadAmount() >= 9) {
                inPacket.decodeInt();
                hitInfo.fixedDamage = inPacket.decodeByte() != 0;
                inPacket.decodeInt();
            }
        } else if (hitInfo.attackIdx == AttackIndex.ObstacleAtom.getVal() && inPacket.getUnreadAmount() >= 56) {
            // an obstacle-atom hit (Magnus meteors etc.): a fixed 56-byte tail after the head (client writes no
            // mob block). Read through it so nothing downstream misreads; none of it is used here.
            inPacket.decodeArr(56);
        } else if ((hitInfo.attackIdx == AttackIndex.MobAttackObject.getVal()
                || hitInfo.attackIdx == AttackIndex.MobFieldObject.getVal()) && inPacket.getUnreadAmount() >= 47 + 4) {
            // mob-owned hit objects, after the block: -12 (v271 0x1453bcd78) attack id, 11 ints, 8 position, 4,
            // 3 x 4, 3 ints (v265: attack id, 10 ints, 8, 4, 4); -13 (0x1453bea43) 9 ints, 8 position, 4
            inPacket.decodeArr(47);
            hitInfo.mobID = mobObjId;
            if (hitInfo.attackIdx == AttackIndex.MobAttackObject.getVal()) {
                hitInfo.mobAttackId = inPacket.decodeInt();
                if (inPacket.getUnreadAmount() >= 80) {
                    inPacket.decodeArr(11 * 4 + 8 + 4 + 3 * 4 + 3 * 4);
                }
            } else if (inPacket.getUnreadAmount() >= 48) {
                inPacket.decodeArr(9 * 4 + 8 + 4);
            }
            if (chr.getField().getLifeByObjectID(mobObjId) instanceof Mob mob) {
                hitInfo.templateID = mob.getTemplateId();
            }
        }

        hitInfo.setMobAttackSkill(chr.getField());
        hitInfo.clientHpDamage = hitInfo.hpDamage;
        if (hitInfo.templateID != 0) {
            net.swordie.ms.events.Events.onChrHitByMob(chr, hitInfo.templateID,
                    hitInfo.mobAttackId >= 0 ? hitInfo.mobAttackId : hitInfo.attackIdx, hitInfo.hpDamage);
        }
        handleHit(chr.getClient(), inPacket, hitInfo);
        handleHit(chr.getClient(), hitInfo);
    }

    /**
     * Temporary diagnostic: the client shows "Click OK to revive" when the damage it reported was lethal, but the
     * server can keep the character alive (a reduction, a save, invincibility). Logged so the cause can be seen.
     */
    private void logDeathDesync(String why, int clientDamage, int hpBefore) {
        log.debug(String.format("[DeathDesync] %s map %d job %d hp %d client damage %d: %s", chr.getName(),
                chr.getFieldID(), chr.getJob(), hpBefore, clientDamage, why));
    }

    /** The killing hit as the client reported it and as the server took it, with the map's force requirements. */
    private void logDeathHit(HitInfo hitInfo, int hpAtHit) {
        var info = chr.getField().getInfo();
        log.debug(String.format("[Death] %s map %d hp %d/%d client damage %d server damage %d mob %d attack %d "
                        + "arc %d/%d star %d/%d aut %d/%d", chr.getName(), chr.getFieldID(), hpAtHit, chr.getMaxHP(),
                hitInfo.clientHpDamage, hitInfo.hpDamage, hitInfo.templateID, hitInfo.attackIdx,
                chr.getTotalStat(BaseStat.arc), info.getBarrierArc(), chr.getTotalChuc(), info.getBarrier(),
                chr.getTotalStat(BaseStat.authForce), info.getBarrierAut()));
    }

    /**
     * The final part of the hit process. Assumes the correct info (wrt buffs for example) is
     * already in <code>hitInfo</code>.
     *
     * @param c       The client
     * @param hitInfo The completed hitInfo
     */
    public void handleHit(Client c, HitInfo hitInfo) {
        Char chr = c.getChr();
        if (chr.isDead()) {
            return; // the dead take no hit, so a revive skill can't give HP back under the revive window
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        hitInfo.hpDamage = Math.max(0, hitInfo.hpDamage); // to prevent -1 (dodges) healing the player.
        int hpAtHit = chr.getStat(Stat.hp);
        int serverDamageBeforeRevive = hitInfo.hpDamage;


        /**
         *
         * Common Skills handled in separate classes as to not bloat the Job.java class with all non-class skills
         *
         */
        getCommonSkillHandlers(chr).forEach(handler -> handler.handleHit(c, hitInfo));
        if (hitInfo.hpDamage > 0) {
            chr.getSpecialNode().onHit(chr);
        }

        // Revive Skills
        if (chr.getStat(Stat.hp) <= hitInfo.hpDamage) {
            int hpBefore = chr.getStat(Stat.hp);
            boolean protectedBefore = tsm.hasStat(IndieNotDamaged) || tsm.hasStat(NotDamaged);
            doReviveSkill(chr, tsm);
            // a revive skill that fired (healed, or made the character untouchable) absorbs the killing hit
            if (chr.getStat(Stat.hp) > hpBefore
                    || (!protectedBefore && (tsm.hasStat(IndieNotDamaged) || tsm.hasStat(NotDamaged)))) {
                hitInfo.hpDamage = 0;
            }
        }


        int curHP = chr.getStat(Stat.hp);
        int newHP = curHP - hitInfo.hpDamage;

        handleChangeHP(curHP, newHP);

        boolean killed = chr.takeHitDamage(hitInfo.hpDamage);
        curHP = chr.getStat(Stat.hp);
        if (hitInfo.clientHpDamage >= hpAtHit && curHP > 0) {
            logDeathDesync(hitInfo.hpDamage == 0 && serverDamageBeforeRevive > 0 ? "a revive absorbed it"
                    : serverDamageBeforeRevive < hitInfo.clientHpDamage
                    ? "reduced to " + serverDamageBeforeRevive + " by the server" : "alive anyway", hitInfo.clientHpDamage,
                    hpAtHit);
        }

        int curMP = chr.getStat(Stat.mp);
        int newMP = curMP - hitInfo.mpDamage;

        handleChangeMP(curMP, newMP);

        if (newMP < 0) {
            // should not happen
            curMP = 0;
        } else {
            curMP = newMP;
        }

        if (hitInfo.mobID == 0) {
            hitInfo.type = -3;
        }

        if (curMP != chr.getStat(Stat.mp)) {
            chr.setStatAndSendPacket(Stat.mp, curMP);
        }
        chr.getField().broadcastPacket(UserRemote.hit(chr, hitInfo), chr);

        if (chr.getCopy() != null) {
            chr.write(UserRemote.hit(chr.getCopy(), hitInfo));
        }

        if (chr.getParty() != null) {
            chr.getParty().broadcast(UserRemote.receiveHP(chr), chr);
        }

        if (killed) {
            logDeathHit(hitInfo, hpAtHit);
            chr.die();

        } else if (hitInfo.mobAttackSkill != null) {
            Life life = chr.getField().getLifeByObjectID(hitInfo.mobID);
            if (life instanceof Mob) {
                ((Mob) life).applyHitDiseaseToPlayer(chr, hitInfo.mobAttackSkill);
            }
        }
    }

    private void doReviveSkill(Char chr, TemporaryStatManager tsm) {
        // Dark Knight - Final Pact (falls through to the other revives while it's on cooldown)
        if (JobConstants.isDarkKnight(chr.getJob()) && chr.getJobHandler() instanceof DarkKnight dk
                && dk.reviveByFinalPact()) {
            return;
        }

        // Lynn - [Focus] Forest Protection: a fatal hit inside her zone is negated
        if (net.swordie.ms.client.jobs.jianghu.Lynn.negateFatalDamage(chr)) {
            return;
        }

        if (HexaSkillHandler.negateFatalDamage(chr)) {
            return;
        }

        // Global Revives ---------------------------------------

        // Global - Door (Bishop)
        if (tsm.hasStatBySkillId(Bishop.HEAVENS_DOOR)) {
            Bishop.reviveByHeavensDoor(chr);
        } else if (tsm.hasStatBySkillId(MIGHT_OF_THE_NOVA_BUFF)) {
            Job.reviveByMightOfNova(chr);
        }

        // Global - Shade Link Skill (Shade)
        else if (tsm.getOptByCTSAndSkill(PreReviveOnce, CLOSE_CALL_SHADE_LINK) != null || tsm.getOptByCTSAndSkill(PreReviveOnce, CLOSE_CALL_SHADE_LINK_ORIGINAl) != null) {
            reviveByCloseCall();
        }

        // Global - Lotus Flower (5th job): dying near your lotus revives you in it
        else if (reviveByLotusFlower()) {
            return;
        }


        // Class Revives ----------------------------------------

        // Night Walker - Darkness Ascending
        else if (tsm.getOptByCTSAndSkill(ReviveOnce, NightWalker.DARKNESS_ASCENDING) != null) {
            ((NightWalker) chr.getJobHandler()).reviveByDarknessAscending();
        }

        // Blaze Wizard - Phoenix Run
        else if (tsm.getOptByCTSAndSkill(FlareTrick, BlazeWizard.PHOENIX_RUN) != null) {
            ((BlazeWizard) chr.getJobHandler()).reviveByPhoenixRun();
        }

        // Shade - Summon Other Spirit
        else if (tsm.getOptByCTSAndSkill(ReviveOnce, Shade.SUMMON_OTHER_SPIRIT) != null) {
            ((Shade) chr.getJobHandler()).reviveBySummonOtherSpirit();
        }

        // Beast Tamer - Bear Reborn
        else if (JobConstants.isBeastTamer(chr.getJob())
                && (tsm.hasStat(CritterCrossing) || ((BeastTamer) chr.getJobHandler()).isBearMode())
                && chr.hasSkill(BeastTamer.BEAR_REBORN)
                && !chr.hasSkillOnCooldown(BeastTamer.BEAR_REBORN)
        ) {
            ((BeastTamer) chr.getJobHandler()).reviveByBearReborn();
        }

        // Zero - Rewind
        else if (tsm.getOptByCTSAndSkill(ReviveOnce, Zero.REWIND) != null) {
            ((Zero) chr.getJobHandler()).reviveByRewind();
        }

        // Phantom - Final Feint
        else if (tsm.getOptByCTSAndSkill(ReviveOnce, Phantom.FINAL_FEINT) != null) {
            ((Phantom) chr.getJobHandler()).reviveByFinalFeint();
        }

        else if (!BattlesimInstanceHelper.saveFromDeath(chr)) {
            EmergencyEscape.saveFromDeath(chr);
        }
    }


    /**
     * Handles the 'middle' part of hit processing, namely the job-specific stuff like Magic Guard,
     * and puts this info in <code>hitInfo</code>.
     *
     * @param c        The client
     * @param inPacket packet to be processed
     * @param hitInfo  The hit info that should be altered if necessary
     */
    public void handleHit(Client c, InPacket inPacket, HitInfo hitInfo) {
        if (stolenSkillHandler) {
            return;
        }
        Char chr = c.getChr();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Field field = chr.getField();
        applyEtherealForm(chr, tsm, hitInfo);
        nullifyByGaleBarrier(chr, tsm, hitInfo);
        takeOffDamageReduce(chr, tsm, hitInfo);
        countHypogramSupportDodge(chr, tsm, hitInfo);
        hitShieldOfLight(chr, tsm, hitInfo);
        useHolyMagicShell(chr, tsm, hitInfo);
        shareWithSoulLink(chr, tsm, hitInfo);
        applyMagicGuard(chr, tsm, hitInfo);
        absorbByProtectiveShields(chr, tsm, hitInfo);
        shieldByTrueNobility(chr, tsm, hitInfo);
        countHypogramFieldDodge(chr, tsm, hitInfo, field);
    }

    // Mages - Ethereal Form
    private void applyEtherealForm(Char chr, TemporaryStatManager tsm, HitInfo hitInfo) {
        if (chr.hasSkill(ETHEREAL_FORM) && tsm.hasStat(EtherealForm)) {
            int mpDmg = tsm.getOption(EtherealForm).nOption;
            int hpDmg = tsm.getOption(EtherealForm).yOption;
            int remainingMP = chr.getMP() - mpDmg;
            if (chr.getMP() > 0) {
                hitInfo.mpDamage = remainingMP < 0 ? chr.getMP() : mpDmg;
                hitInfo.hpDamage = remainingMP < 0 ? (Math.max(hpDmg - chr.getMP(), 0)) : 0;
            } else {
                hitInfo.hpDamage = hpDmg;
            }
        }
    }

    // Wind Archer - Gale Barrier. A client's reported hit has the barrier taken off already (the client applies
    // it), and WindArcher.handleHit keeps the barrier's count: only server-made hits are nullified here
    private void nullifyByGaleBarrier(Char chr, TemporaryStatManager tsm, HitInfo hitInfo) {
        if (chr.hasSkill(WindArcher.GALE_BARRIER) && tsm.hasStat(GaleBarrier) && hitInfo.hpDamage > 0
                && hitInfo.clientHpDamage < 0) {
            double hpDmgR = (((double) hitInfo.hpDamage) / chr.getMaxHP()) * 100;
            ((WindArcher) chr.getJobHandler()).diminishGaleBarrier((int) hpDmgR);
            hitInfo.hpDamage = 0;
        }
    }

    // A client's reported hit still holds the passives' Damage Taken -x%: GMS takes it off on the server (never from
    // fixed damage), so a hit the client reports as lethal can leave HP
    private void takeOffDamageReduce(Char chr, TemporaryStatManager tsm, HitInfo hitInfo) {
        if (hitInfo.hpDamage > 0 && hitInfo.fixDamR == 0 && !hitInfo.fixedDamage) {
            long reduceR = hitInfo.clientHpDamage < 0 ? chr.getTotalStat(BaseStat.dmgReduce)
                    : chr.getBaseStats().getOrDefault(BaseStat.dmgReduce, 0L);
            hitInfo.hpDamage = DamageCalc.damageTakenAfterReduce(hitInfo.hpDamage, reduceR);
        }
    }

    // Dodged an attack while affected by Xenon Hypogram Support Field.
    // If Ally dodges an attack, Support field owner gains 1 Power Unit (Xenon Core Unit)
    private void countHypogramSupportDodge(Char chr, TemporaryStatManager tsm, HitInfo hitInfo) {
        if (hitInfo.hpDamage <= 0 && tsm.hasStatBySkillId(Xenon.HYPOGRAM_FIELD_SUPPORT)) {
            var opt = tsm.getOptByCTSAndSkill(IndieMHPR, Xenon.HYPOGRAM_FIELD_SUPPORT);
            if (opt != null && opt.chr != chr && chr.isInAPartyWith(opt.chr) && chr.getField() == opt.chr.getField()) { // Only when allies evade
                ((Xenon) opt.chr.getJobHandler()).incrementSupply();
            }
        }
    }

    // Mihile - Shield of Light
    private void hitShieldOfLight(Char chr, TemporaryStatManager tsm, HitInfo hitInfo) {
        if (tsm.hasStat(RhoAias)) {
            // Hack Checks for Party members being in the shield rect.
            Char mihileChr = chr.getField().getCharByID(tsm.getOption(RhoAias).xOption);
            if (mihileChr != null) {
                ((Mihile) mihileChr.getJobHandler()).hitShieldOfLight();
            }
        }
    }

    // Bishop - Holy Magic Shell
    private void useHolyMagicShell(Char chr, TemporaryStatManager tsm, HitInfo hitInfo) {
        if (tsm.hasStat(HolyMagicShell)) {
            if (tsm.getOption(HolyMagicShell).xOption > 0) {
                Option o = new Option();
                o.nOption = tsm.getOption(HolyMagicShell).nOption;
                o.rOption = tsm.getOption(HolyMagicShell).rOption;
                o.tOption = (int) tsm.getRemainingTime(HolyMagicShell, o.rOption);
                o.xOption = tsm.getOption(HolyMagicShell).xOption - 1;
                o.setInMillis(true);
                tsm.putCharacterStatValue(HolyMagicShell, o);
                tsm.sendSetStatPacket();
            } else {
                tsm.removeStatsBySkill(Bishop.HOLY_MAGIC_SHELL);
            }
        }
    }

    // Mihile - Soul Link
    private void shareWithSoulLink(Char chr, TemporaryStatManager tsm, HitInfo hitInfo) {
        if (tsm.hasStat(MichaelSoulLink) && chr.getId() != tsm.getOption(MichaelSoulLink).cOption) {
            Party party = chr.getParty();

            PartyMember mihileInParty = party == null ? null
                    : party.getPartyMemberByID(tsm.getOption(MichaelSoulLink).cOption);
            if (mihileInParty != null && mihileInParty.getChr() != null
                    && mihileInParty.getChr().getSkill(SOUL_LINK) != null) {
                Char mihileChr = mihileInParty.getChr();
                Skill skill = mihileChr.getSkill(SOUL_LINK);
                SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
                int slv = skill.getCurrentLevel();

                int hpDmg = hitInfo.hpDamage;
                int share = si.getValue(q, slv);
                int mihileDmgTaken;
                if (hitInfo.clientHpDamage >= 0) {
                    // the client already took the Mihile's share off its number: he takes that share of the whole hit
                    mihileDmgTaken = share >= 100 ? 0
                            : (int) (hitInfo.clientHpDamage * ((double) share / (100 - share)));
                } else {
                    mihileDmgTaken = (int) (hpDmg * ((double) share / 100));
                    hitInfo.hpDamage = hitInfo.hpDamage - mihileDmgTaken;
                }
                mihileChr.damage(mihileDmgTaken);
            } else {
                tsm.removeStatsBySkill(SOUL_LINK);
                tsm.removeStatsBySkill(ROYAL_GUARD);
                tsm.sendResetStatPacket();
            }
        }
    }

    // Magic Guard (v271: a passive, on while MP > 0)
    private void applyMagicGuard(Char chr, TemporaryStatManager tsm, HitInfo hitInfo) {
        int magicGuard = chr.getTotalStat(BaseStat.magicGuard);
        if (magicGuard <= 0) {
            for (int mgId : new int[]{Magician.MAGIC_GUARD_PASSIVE, Evan.MAGIC_GUARD_PASSIVE}) {
                if (chr.hasSkill(mgId)) {
                    magicGuard = chr.getSkillStatValue(x, mgId);
                    break;
                }
            }
        }
        if (magicGuard > 0 && hitInfo.fixDamR == 0 && chr.getStat(Stat.mp) > 0) {
            int dmgPerc = magicGuard;
            int dmg = hitInfo.hpDamage;
            int mpDmg = (int) (dmg * (dmgPerc / 100D));
            mpDmg = chr.getStat(Stat.mp) - mpDmg < 0 ? chr.getStat(Stat.mp) : mpDmg;
            hitInfo.hpDamage = dmg - mpDmg;
            hitInfo.mpDamage = mpDmg;
        }
    }

    // Protective Shields
    private void absorbByProtectiveShields(Char chr, TemporaryStatManager tsm, HitInfo hitInfo) {
        if (chr.getTotalStat(BaseStat.protectiveShield) > 0) {
            var newHpDamage = hitInfo.hpDamage;
            var ctsList = tsm.getProtectiveShields();
            for (var cts : ctsList) {
                var removedSkills = new ArrayList<Integer>();
                var opts = tsm.getOptions(cts);
                // The client takes ProtectiveShield and BlitzShield off its reported number itself (not the indie one)
                var takenByClient = hitInfo.clientHpDamage >= 0 && cts != IndieProtectiveShield;
                for (var opt : opts) {
                    if (takenByClient) {
                        // Damage getting through means the client used the shield up; a hit it absorbed whole leaves
                        // no amount to count, so the shield stays until its time runs out
                        if (hitInfo.clientHpDamage > 1) {
                            removedSkills.add(opt.rOption);
                        }
                        continue;
                    }

                    // Update hitInfo.hpDamage
                    newHpDamage = Math.max(0, newHpDamage - opt.nOption);

                    // Update Shield
                    opt.nOption = Math.max(0, opt.nOption - hitInfo.hpDamage);
                    if (opt.nOption <= 0) {
                        removedSkills.add(opt.rOption);
                    } else {
                        tsm.updateBuff(cts, opt);
                    }
                }
                removedSkills.forEach(tsm::removeStatsBySkill);
            }

            hitInfo.hpDamage = newHpDamage;
        }
    }

    // True Nobility
    private void shieldByTrueNobility(Char chr, TemporaryStatManager tsm, HitInfo hitInfo) {
        if (hitInfo.hpDamage > 0 && tsm.hasStat(LW_Nobility)) {
            var nobilityOwner = chr.getField().getCharByID(tsm.getOption(LW_Nobility).xOption);
            if (nobilityOwner != null) {
                var shieldMulti = tsm.getOption(LW_Nobility).yOption;
                var shieldAmount = (int) ((hitInfo.hpDamage * shieldMulti) / 100D);
                nobilityOwner.write(UserLocal.trueNobilityShield(shieldAmount));
            }
        }
    }

    // Miss or Evade
    private void countHypogramFieldDodge(Char chr, TemporaryStatManager tsm, HitInfo hitInfo, Field field) {
        if (hitInfo.hpDamage <= 0) {

            // Hypogram Field  Support or Fusion
            if (chr.getParty() != null) {
                for (AffectedArea aa : field.getAffectedAreas().stream().filter(aa -> aa.getSkillID() == Xenon.HYPOGRAM_FIELD_SUPPORT || aa.getSkillID() == Xenon.HYPOGRAM_FIELD_FUSION).collect(Collectors.toList())) {
                    boolean isInsideAA = aa.getRect().hasPositionInside(chr.getPosition());
                    if (!isInsideAA) {
                        continue;
                    }
                    Option supportOption = tsm.getOptByCTSAndSkill(IndieMHPR, Xenon.HYPOGRAM_FIELD_SUPPORT);
                    if (supportOption != null) {
                        Char xenonChr = chr.getParty().getPartyMemberByID(supportOption.wOption).getChr();
                        if (xenonChr != null && xenonChr.getField() == chr.getField() && xenonChr != chr) {
                            ((Xenon) xenonChr.getJobHandler()).incrementSupply(1);
                        }
                    }
                    Option fusionOption = tsm.getOptByCTSAndSkill(IndieDamR, Xenon.HYPOGRAM_FIELD_FUSION);
                    if (fusionOption != null) {
                        Char xenonChr = chr.getParty().getPartyMemberByID(fusionOption.wOption).getChr();
                        if (xenonChr != null && xenonChr.getField() == chr.getField() && xenonChr != chr) {
                            ((Xenon) xenonChr.getJobHandler()).incrementSupply(1);
                        }
                    }
                }
            }
        }
    }




    private void addMaxHpMp(Stat stat, int amount, Map<Stat, Object> batch) {
        if (batch == null) {
            chr.addStatAndSendPacket(stat, amount);
            return;
        }
        chr.addStat(stat, amount);
        batch.put(stat, chr.getStat(stat));
    }

    public void handleLevelUp() {
        var cs = chr.getAvatarData().getCharacterStat();

        short level = chr.getLevel();
        // an EXP level-up collects every level's stats for the one STAT_CHANGED GMS sends after the last level
        Map<Stat, Object> batch = chr.getLevelUpStats();
        Map<Stat, Object> stats = batch != null ? batch : new HashMap<>();
        if (level > 10) {
            chr.addStat(Stat.ap, 5);
            stats.put(Stat.ap, (short) chr.getStat(Stat.ap));
        } else {
            if (level >= 6) {
                chr.addStat(Stat.str, 4);
                chr.addStat(Stat.dex, 1);
                stats.put(Stat.dex, (short) chr.getStat(Stat.dex));
            } else {
                chr.addStat(Stat.str, 5);
            }
            stats.put(Stat.str, (short) chr.getStat(Stat.str));
        }
        int sp = SkillConstants.getBaseSpByLevel(level);
        if ((level % 10) % 3 == 0 && level > 100) {
            sp *= 2; // double sp on levels ending in 3/6/9
        }
        chr.addSpToJobByCurrentLevel(sp);
        chr.trimUnusableSp(); // no SP for skills already maxed (e.g. a rebirth into a class played before)

        // GMS v272 leaves SP out of the level-up stats up to Lv. 10
        if (sp > 0 || level > 10) {
            if (JobConstants.isExtendSpJob(chr.getJob())) {
                stats.put(Stat.sp, cs.getExtendSP());
            } else {
                stats.put(Stat.sp, cs.getSp());
            }
        }

        // Link Skill
        chr.giveLinkSkillToAccount();

        int[] hpMpToAdd = GameConstants.getHpMpPerLevel(chr.getJob());
        int hp = hpMpToAdd[0];
        int mp = hpMpToAdd[1];
        addMaxHpMp(Stat.mhp, hp, batch);
        if (!JobConstants.isNoManaJob(chr.getJob())) {
            addMaxHpMp(Stat.mmp, mp, batch);
        }

        if (batch == null) {
            chr.write(WvsContext.statChanged(chr, stats));
        }

        levelUpMilestones(level);

        chr.heal(chr.getMaxHP(), false, false, 0, batch);
        chr.healMP(chr.getMaxMP(), 0, batch);
        chr.updateExpRate();
    }

    /** The level-up work every class shares: the world's passives, the level guides and skills, the job path. */
    protected void levelUpMilestones(short level) {
        HeroicPassives.syncAndSend(chr);

        switch (level) {
            case 10: {
                String message = "#b[Guide] 1st Job Advancement#k\r\n\r\n";
                message += "You've reached level 10, and are ready for your #b[1st Job Advancement]#k!\r\n\r\n";
                message += "Complete the #r[Job Advancement]#k quest and unlock your 1st job advancement!\r\n";
                if (!JobPathModule.isManaged(chr)) chr.write(UserLocal.addPopupSay(MenuModule.SPEAKER, 6000, message, "FarmSE.img/boxResult"));
                break;
            }
            case 20: {
                String message;
                if (chr.getJob() == JobConstants.JobEnum.THIEF.getJobId() && chr.getSubJob() == 1 && !JobPathModule.isManaged(chr)) {
                    message = "#b[Guide] 1.5th Job Advancement#k\r\n\r\n";
                    message += "You've reached level 20 and are ready for your #b[1.5th Job Advancement]#k!\r\n\r\n";
                    message += "Complete the #r[Job Advancement]#k quest to unlock your 1.5th job advancement!\r\n";
                    chr.write(UserLocal.addPopupSay(MenuModule.SPEAKER, 6000, message, "FarmSE.img/boxResult"));
                }
                message = "#b[Guide] Upgrade#k\r\n\r\n";
                message += "You've reached level 20, and can now use #b[Scroll Enhancement]#k!\r\n\r\n";
                message += "Accept the quest #bDo You Know About Scroll Enhancements?#k from the Quest Notifier!\r\n";
                chr.write(UserLocal.addPopupSay(MenuModule.SPEAKER, 6000, message, "FarmSE.img/boxResult"));
                break;
            }
            case 30: {
                String message = "#b[Guide] 2nd Job Advancement#k\r\n\r\n";
                message += "You've reached level 30, and are ready for your #b[2nd Job Advancement]#k!\r\n\r\n";
                message += "Complete the #r[Job Advancement]#k quest to unlock your 2nd job advancement!\r\n";
                if (!JobPathModule.isManaged(chr)) chr.write(UserLocal.addPopupSay(MenuModule.SPEAKER, 6000, message, "FarmSE.img/boxResult"));

                message = "#b[Guide] Ability#k\r\n\r\n";
                message += "You've reached level 30 and can now unlock #b[Abilities]#k!\r\n\r\n";
                message += "Accept the quest #bFirst Ability - The Eye Opener#k from the Quest Notifier!\r\n";
                chr.write(UserLocal.addPopupSay(MenuModule.SPEAKER, 6000, message, "FarmSE.img/boxResult"));
                
                break;
            }
            case 31: {
                String message = "#b[Guide] Traits#k\r\n\r\n";
                message += "From level 30 and can now unlock #b[Traits]#k!\r\n\r\n";
                message += "Open your #bProfession UI (Default Hotkey: B)#k and check your #b[Traits]#k!\r\n";
                chr.write(UserLocal.addPopupSay(MenuModule.SPEAKER, 6000, message, "FarmSE.img/boxResult"));
                break;
            }

            // Commerci
            case 140:
                chr.getQuestManager().completeQuest(QuestConstants.VOYAGE_PRE_QUEST);
                break;

            // Exclusive Spell
            case 200:
                var exclusiveSpell = SkillConstants.getExclusiveSpellSkillByJob(chr.getJob());
                if (exclusiveSpell > 0) {
                    chr.addSkill(exclusiveSpell, 1, 1);
                }
                break;
        }
        // Job paths (@job, rebirth): advance automatically at the job advancement levels
        JobPathModule.onLevelUp(chr);
    }



    /**
     * Job advancement at levels 10, 30, 60 and 100 for classes whose advancement quests aren't scripted here (the
     * v265 classes): their next job id from the given list, unless a job path chosen with @job advances them.
     */
    protected void advanceByLevel(int... jobs) {
        if (JobPathModule.isManaged(chr)) {
            return;
        }
        int[] levels = {10, 30, 60, 100};
        for (int i = 0; i < jobs.length && i < levels.length; i++) {
            if (chr.getLevel() >= levels[i] && chr.getJob() < jobs[i]) {
                chr.advanceJob(jobs[i]);
                chr.addStatAndSendPacket(Stat.ap, 5);
            }
        }
    }

    /** Completes the given quests (a skipped tutorial or job advancement line) that aren't completed yet. */
    protected void completeQuestsIfNeeded(int... questIds) {
        var qm = chr.getQuestManager();
        for (int questId : questIds) {
            if (!qm.hasQuestCompleted(questId)) {
                qm.completeQuest(questId);
            }
        }
    }

    /** completeQuestsIfNeeded for first..last */
    protected void completeQuestRangeIfNeeded(int first, int last) {
        for (int questId = first; questId <= last; questId++) {
            completeQuestsIfNeeded(questId);
        }
    }

    /** Level 10 with the 1st job, as the v265 classes start after their tutorial. */
    protected void setFirstJobCreationStats(Char chr, int firstJob, int str, int dex, int inte, int luk) {
        var cs = chr.getAvatarData().getCharacterStat();
        chr.setJob(firstJob);
        chr.addSpToJobByCurrentJob(5);
        cs.setLevel(10);
        cs.setStr(str);
        cs.setDex(dex);
        cs.setInt(inte);
        cs.setLuk(luk);
        cs.setAp(4 + cs.getLevel() * 5);
        cs.setHp(500);
        cs.setMaxHp(500);
        cs.setMp(300);
        cs.setMaxMp(300);
    }

    /**
     * A player's new character of a class whose story starts in a tutorial GMS makes it in: Lv. 1 with the beginner job
     * in the tutorial's first map (bots keep {@link #setCharCreationStats}).
     *
     * @return false when the class has no such start here (then {@link #setCharCreationStats} makes it)
     */
    public boolean setTutorialCreationStats(Char chr) {
        return false;
    }

    /**
     * Called once the tutorial's first question is answered without a story skip (PLAY, or a plain tutorial skip):
     * a class made at Lv. 1 in its tutorial whose tutorial here starts later gets the start it had before (Lv. 10,
     * its 1st job where it had one), so a PLAY character never stays a beginner.
     */
    public void raiseToClassStart(Char chr) {
    }

    /** A new Lv. 1 character's HP and MP, as GMS creates every class. */
    protected static final int NEW_CHARACTER_HP = 50, NEW_CHARACTER_MP = 5;

    /** The level a class made at Lv. 1 in its tutorial gets on PLAY, the start it had before */
    protected static final int CLASS_START_LEVEL = 10;

    /** Levels a character up to the given level, as a script's level-ups. */
    protected static void levelTo(Char chr, int level) {
        if (chr.getLevel() < level) {
            chr.getScriptManager().addLevel(level - chr.getLevel());
        }
    }

    /** The 1st job, unless the character already has it or a later one. */
    protected static void firstJob(Char chr, int job) {
        if (JobConstants.isBeginnerJob(chr.getJob())) {
            chr.getScriptManager().jobAdvance((short) job);
        }
    }

    public void setCharCreationStats(Char chr) {
        CharacterStat characterStat = chr.getAvatarData().getCharacterStat();
        characterStat.setLevel(1);
        characterStat.setStr(12);
        characterStat.setDex(5);
        characterStat.setInt(4);
        characterStat.setLuk(4);
        characterStat.setHp(NEW_CHARACTER_HP);
        characterStat.setMaxHp(NEW_CHARACTER_HP);
        characterStat.setMp(NEW_CHARACTER_MP);
        characterStat.setMaxMp(NEW_CHARACTER_MP);

        characterStat.setPosMap(FieldConstants.HENESYS_FIELD_ID);
    }

    public void GiveVSkills(Char chr) {
        // a job with no V skill list (or no V cores in the data) gets none
        var vSkills = JobConstants.GetVSkillsToGiveUponReachingV((int) chr.getJob());
        var jobCores = VCoreData.getJobSkills().get((int) chr.getJob());
        if (vSkills == null && JobConstants.isBeforeFourthJob(chr.getJob())) {
            // the 5th job reached before the 4th: LevelUnlockModule gives them once the 4th job comes
            log.debug(String.format("No V skills for job %d (char %d) before its 4th job", chr.getJob(), chr.getId()));
            return;
        }
        if (vSkills == null || jobCores == null) {
            log.warn(String.format(
                    "No V skills to give job %d on reaching V (char %d): %s", chr.getJob(), chr.getId(),
                    vSkills == null ? "no list for the job" : "no V cores for the job"));
            return;
        }
        for(int VSkill : vSkills) {
            VCoreInfo vci = jobCores.stream().filter(skill -> skill.getSkillID() == VSkill).findFirst().orElse(null);
            if (vci != null) {
                MatrixRecord mr = new MatrixRecord(chr);
                mr.setIconID(vci.getIconID());
                mr.setMaxLevel(vci.getMaxLevel());
                mr.setSkillID1(vci.getSkillID());
                mr.setSlv(1);

                chr.addMatrixRecord(mr);
                if (net.swordie.ms.ServerSettings.getBoolean("test.v271Matrix", true)) {
                    net.swordie.ms.client.character.skills.vmatrix.V271Matrix.openSkill(chr, vci.getSkillID()); // v271: the core's level is the skill's
                }
                chr.write(WvsContext.matrixUpdate(chr, false, 0, 0));
            } else {
                chr.chatMessage("the following skillid is an invalid id to give as V skill" + VSkill);
            }
        }
    }



    public void onWarp(Field oldField, Field newField) {

        if (resolution.length() > 0) { // Custom Screen Effect is on. Thus apply it again after warping.
            chr.activateCustomEffect(resolution, 0);
        }

        // BeastTamer - Cat Buffs
        if (!JobConstants.isBeastTamer(chr.getJob())) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            for (int skillId : BeastTamer.catBuffs) {
                if (tsm.hasStatBySkillId(skillId)) {
                    tsm.removeStatsBySkill(skillId);
                }
            }
        }

        // Paladin - Divine Echo
        if (chr.getTemporaryStatManager().hasStatBySkillId(Paladin.DIVINE_ECHO_MIMIC)) {
            var opt = chr.getTemporaryStatManager().getOption(DivineEcho);
            var palaChrId = opt.xOption;
            var palaChr = oldField.getCharByID(palaChrId);
            if (palaChr != null) {
                var palaOpt = palaChr.getTemporaryStatManager().getOption(DivineEcho);
                palaOpt.nOption = palaChrId;  // mark divine echo as inactive
            }
            chr.getTemporaryStatManager().removeStatsBySkill(DIVINE_ECHO_MIMIC);
        }

        // Adele - Nobility
        var tsm = chr.getTemporaryStatManager();
        if (tsm.hasStat(LW_Nobility) && tsm.getOption(LW_Nobility).chr != chr) {
            tsm.removeStatsBySkill(Adele.NOBILITY);
        }
    }


    /**
     * Called when player leaves the party.
     */
    public void onLeaveParty() {

        // If user has Divine Echo (Mimic) remove it.
        if (chr.getTemporaryStatManager().hasStatBySkillId(Paladin.DIVINE_ECHO_MIMIC)) {
            var opt = chr.getTemporaryStatManager().getOption(DivineEcho);
            var palaChrId = opt.xOption;
            var palaChr = chr.getField().getCharByID(palaChrId);
            if (palaChr != null) {
                var palaOpt = palaChr.getTemporaryStatManager().getOption(DivineEcho);
                palaOpt.nOption = palaChrId; // mark divine echo as inactive
            }
            chr.getTemporaryStatManager().removeStatsBySkill(DIVINE_ECHO_MIMIC);
        }

        // Adele - Nobility
        var tsm = chr.getTemporaryStatManager();
        if (tsm.hasStat(LW_Nobility) && tsm.getOption(LW_Nobility).chr != chr) {
            tsm.removeStatsBySkill(Adele.NOBILITY);
        }
    }



    /**
     * Gets called when Character receives a debuff from a Mob Skill
     *
     * @param chr The Character
     */
    public void handleMobDebuffSkill(Char chr) {

    }



    public void handleChangeHP(int curHP, int newHP) {

        /**
         *
         * Common Skills handled in separate classes as to not bloat the Job.java class with all non-class skills
         *
         */
        getCommonSkillHandlers(chr).forEach(handler -> handler.handleChangeHP(curHP, newHP));



        // Invincible Belief  |  Warrior Explorer Link Skill
        if (!chr.hasSkillOnCooldown(INVINCIBLE_BELIEF)) {
            int slv = stackingLinkLevel(chr, INVINCIBLE_BELIEF);
            if (slv > 0) {
                SkillInfo si = SkillData.getSkillInfoById(INVINCIBLE_BELIEF);
                int hpThreshold = chr.getHPPerc(si.getValue(x, slv));
                int healAmount = si.getValue(y, slv);
                if (newHP <= hpThreshold) {
                    TemporaryStatManager tsm = chr.getTemporaryStatManager();
                    Option o = new Option();
                    o.nOption = healAmount;
                    o.rOption = INVINCIBLE_BELIEF;
                    o.tOption = si.getValue(time, slv);
                    tsm.putCharacterStatValue(IndieInvincibleBelief, o, true);
                    tsm.sendSetStatPacket();
                    chr.addSkillCoolTime(INVINCIBLE_BELIEF, si.getValue(cooltime, slv) * 1000);
                }
            }
        }
    }


    public void handleChangeMP(int curMP, int newMP) {
        /**
         *
         * Common Skills handled in separate classes as to not bloat the Job.java class with all non-class skills
         *
         */
        getCommonSkillHandlers(chr).forEach(handler -> handler.handleChangeMP(curMP, newMP));
    }



    public void stopTimers() {
    }

    /** A boss waiting room was entered: skills that store uses over time are filled to their maximum. */
    public void fillStacksOnWaitingRoomEntry() {
        if (chr.hasSkill(WEAPON_AURA)) {
            setWeaponAuraStack(chr, weaponAuraMaxStack(chr));
        }
    }

    /** The Char's job id changed within this handler's class and its skill records were rewritten. */
    public void onJobChanged() {
    }


    public void activateCustomEffect(String res, int fadeDuration) {

    }

    public void deactivateCustomEffect() {

    }


    //endregion Char related methods -----------------------------------------------------------------------------------
}
