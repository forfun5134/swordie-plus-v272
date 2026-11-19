package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.jobs.adventurer.archer.Marksman;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.SkillBuffs;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillChangeConstants;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.*;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class Mercedes extends Job {
    public static final int UNFADING_GLORY = 23141500;
    public static final int UNFADING_GLORY_SPIRIT = 23141501;
    public static final int UNFADING_GLORY_MOVE = 23141503;
    //Link Skill = return skill

    public static final int ELVEN_GRACE = 20020112;
    public static final int UPDRAFT = 20020111;
    public static final int ELVEN_HEALING = 20020109;

    public static final int RISING_RUSH_1 = 23101001;
    public static final int RISING_RUSH_2 = 23101007; // Lifting debuff

    public static final int STUNNING_STRIKES = 23111000; //Special Attack
    public static final int UNICORN_SPIKE = 23111002; //Special Attack
    public static final int IGNIS_ROAR = 23110004; //Buff
    public static final int WATER_SHIELD = 23111005; //Buff
    public static final int ELEMENTAL_KNIGHTS_BLUE = 23111008; //Summon
    public static final int ELEMENTAL_KNIGHTS_RED = 23111009; //Summon
    public static final int ELEMENTAL_KNIGHTS_PURPLE = 23111010; //Summon
    public static final int LEAP_TORNADO = 23111001;

    public static final int SPIKES_ROYALE = 23121002;  //Special Attack
    public static final int STAGGERING_STRIKES = 23120013; //Special Attack
    public static final int ANCIENT_WARDING = 23121004; //Buff
    public static final int MAPLE_WARRIOR_MERC = 23121005; //Buff
    public static final int LIGHTNING_EDGE = 23121003; //Debuff mobs
    public static final int HEROS_WILL_MERC = 23121008;
    public static final int ISHTAR_RING = 23121000;
    public static final int ROLLING_MOONSAULT = 23121011;
    public static final int SPIRIT_NIMBLE_FLIGHT_H = 23121014;
    public static final int SPIRIT_NIMBLE_FLIGHT_V = 23121015;

    public static final int HEROIC_MEMORIES_MERC = 23121053;
    public static final int ELVISH_BLESSING = 23121054;
    public static final int WRATH_OF_ENLIL = 23121052;

    //Final Attack
    public static final int FINAL_ATTACK_DBG = 23100006;
    public static final int ADVANCED_FINAL_ATTACK = 23120012;
    public static final int HEXA_FINAL_ATTACK = 23140017;

    public static final int SPIRIT_OF_ELLUEL = 400031007; // ExtraSkillCTS
    public static final int SYLVIDIAS_FLIGHT = 400031017;
    public static final int SYLVIDIAS_FLIGHT_STRIKE = 400031018;
    public static final int BREATH_OF_IRKALLA = 400031011;
    public static final int IRKILLAS_WRATH = 400031024;
    public static final int ROYAL_KNIGHTS = 400031044;
    public static final int ROYAL_KNIGHTS_SA = 400031045;
    public static final int HEXA_ISHTAR_RING = 23141000; // HEXA Ishtar's Ring
    public static final int HEXA_STUNNING_STRIKES = 23141010; // HEXA Stunning Strikes
    public static final int HEXA_UNICORN_SPIKE = 23141011; // HEXA Unicorn Spike
    public static final int HEXA_SPIKES_ROYALE = 23141005; // HEXA Spikes Royale
    public static final int HEXA_ELEMENTAL_KNIGHTS_BLUE = 23141013; // HEXA Elemental Knights
    public static final int INFILTRATE = 20021001;
    public static final int HEXA_ELEMENTAL_KNIGHTS = 23141014;
    public static final int HEXA_ELEMENTAL_KNIGHTS_2 = 23141015;
    public static final int HEXA_ELEMENTAL_KNIGHTS_3 = 23141016;
    public static final int SPIRIT_OF_ELLUEL_2 = 400031009;

    private static final int[] addedSkills = new int[]{
            ELVEN_GRACE,
            UPDRAFT,
            ELVEN_HEALING,
    };

    private static final int[] summonAttacks = new int[]{
            ELEMENTAL_KNIGHTS_BLUE,
            ELEMENTAL_KNIGHTS_RED,
            ELEMENTAL_KNIGHTS_PURPLE,
            HEXA_ELEMENTAL_KNIGHTS, HEXA_ELEMENTAL_KNIGHTS_2, HEXA_ELEMENTAL_KNIGHTS_3, // HEXA Elemental Knights
    };


    private static final int RISING_RUSH_SEC = 4; // hardcode-ok
    // data x=2600 / y=1600 may be these (unlabelled)
    private static final int ROYAL_KNIGHTS_CAST_INVINCIBLE_SEC = 3; // hardcode-ok
    private static final int ROYAL_KNIGHTS_END_INVINCIBLE_SEC = 2; // hardcode-ok
    public static final int MAGIC_ARROWS = 1352000;
    public static final int AFTER_THE_BATTLE_FIELD = 910150000;

    /** The explicit int GMS sends with the stack stat of the Elemental Ghost's cast (-10001 one ms later). */
    private static final int SPIRIT_OF_ELLUEL_STACK_X = -10000;
    private static final int KEY_DOWN_MOVING_X = 1;
    private static final int WRATH_GUARD_EXTRA_MS = 1000;
    private static final int OPENING_STRIKE_DELAY_INDEX = 3;
    private static final int SCATTERED_STRIKE_DELAYS = 2;

    private int lastAttackSkill = 0;
    private ScheduledFuture elvenHealingTimer;
    private Map<Integer, Long> swCustomSpiritOfElluelMap = new HashMap<>();

    public Mercedes(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(addedSkills, false);
            startElvenHealing();
        }
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isMercedes(id);
    }

    /** GMS makes a new Mercedes at Lv. 1 in After the Battle, where the story's first question comes. */
    @Override
    public boolean setTutorialCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        chr.getAvatarData().getAvatarLook().setDrawElfEar(true);
        chr.getAvatarData().getAvatarLook().setEarStyle(EarStyle.Elf);
        Item item = ItemData.getItemDeepCopy(MAGIC_ARROWS);
        item.setBagIndex(BodyPart.Shield.getVal());
        chr.getEquippedInventory().addItem(item);
        chr.getAvatarData().getCharacterStat().setPosMap(AFTER_THE_BATTLE_FIELD);
        return true;
    }

    @Override
    public void raiseToClassStart(Char chr) {
        levelTo(chr, CLASS_START_LEVEL);
        firstJob(chr, JobConstants.JobEnum.MERCEDES_1.getJobId()); // no script here gives it later
    }

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        chr.getAvatarData().getAvatarLook().setDrawElfEar(true);
        Item item = ItemData.getItemDeepCopy(MAGIC_ARROWS); // Secondary
        item.setBagIndex(BodyPart.Shield.getVal());
        chr.getEquippedInventory().addItem(item);
        chr.getAvatarData().getCharacterStat().setPosMap(AFTER_THE_BATTLE_FIELD);

        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setLevel(10);
        cs.setDex(70);
        cs.setMaxHp(300);
        cs.setMaxMp(200);
        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.mhp, chr.getStat(Stat.mhp));
        stats.put(Stat.mmp, chr.getStat(Stat.mmp));
        chr.write(WvsContext.statChanged(chr, stats));

        chr.getAvatarData().getAvatarLook().setEarStyle(EarStyle.Elf);
    }


    /** GMS casts Elemental Knights as a buff stat with no end time and no summon. */
    private void startEleKnights(int skillId) {
        var tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(ElementalKnight, new Option(1, skillId, 0));
        tsm.sendSetStatPacket();
    }


    // Attack related methods ------------------------------------------------------------------------------------------

    public static boolean isSylvidiaStrike(int skillId) {
        return skillId == SYLVIDIAS_FLIGHT || skillId == SYLVIDIAS_FLIGHT_STRIKE;
    }

    @Override
    public int alterCooldownSkill(int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (skillId == SYLVIDIAS_FLIGHT_STRIKE || (isElementalKnightsToggle(skillId) && source == SkillUseSource.SkillUseRequest)) {
            return 0;
        }
        return super.alterCooldownSkill(skillId, slv, attackInfo, sui, source);
    }

    private static boolean isElementalKnightsToggle(int skillId) {
        return skillId == ELEMENTAL_KNIGHTS_BLUE || skillId == HEXA_ELEMENTAL_KNIGHTS_BLUE;
    }

    @Override
    public boolean registersExtraSkills(int skillId) {
        return isSylvidiaStrike(skillId);
    }

    static ExtraSkillInfo nextSylvidiaStrike(int skillId, SkillUseInfo sui, SkillInfo flight, SkillInfo strike, boolean left) {
        if (sui == null || sui.nextStrikePosition == null || flight == null || strike == null) {
            return null;
        }
        List<Integer> openingDelays = flight.getExtraSkillDelays(SYLVIDIAS_FLIGHT_STRIKE);
        List<Integer> scatteredDelays = strike.getExtraSkillDelays(SYLVIDIAS_FLIGHT_STRIKE);
        if (openingDelays.size() <= OPENING_STRIKE_DELAY_INDEX || scatteredDelays.size() < SCATTERED_STRIKE_DELAYS) {
            return null;
        }
        int delay = 0;
        if (skillId == SYLVIDIAS_FLIGHT) {
            delay = openingDelays.get(OPENING_STRIKE_DELAY_INDEX);
        } else if (sui.nextStrikeScattered) {
            delay = Util.getRandomFromCollection(scatteredDelays.subList(0, SCATTERED_STRIKE_DELAYS));
        }
        return new ExtraSkillInfo(SYLVIDIAS_FLIGHT_STRIKE, sui.nextStrikePosition, left, delay, 1).inWave(sui.strikeWave);
    }

    private void chainSylvidiaStrike(AttackInfo attackInfo) {
        if (chr.getSkillLevel(SYLVIDIAS_FLIGHT) <= 0) {
            return;
        }
        ExtraSkillInfo next = nextSylvidiaStrike(attackInfo.skillId, attackInfo.sui,
                SkillData.getSkillInfoById(SYLVIDIAS_FLIGHT), SkillData.getSkillInfoById(SYLVIDIAS_FLIGHT_STRIKE), chr.isLeft());
        if (next != null) {
            chr.write(FieldPacket.registerExtraSkill(attackInfo.skillId, next));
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
            slv = (byte) skill.getCurrentLevel();
            skillID = skill.getSkillId();
        }
        incrementIgnisRoarStackCount(tsm, attackInfo);
        if (!chr.hasSkillOnCooldown(BREATH_OF_IRKALLA) && tsm.getOptByCTSAndSkill(IndieSummon, SPIRIT_OF_ELLUEL) != null) {
            chr.write(UserLocal.userBonusAttackRequest(BREATH_OF_IRKALLA));
            chr.addSkillCoolTime(BREATH_OF_IRKALLA, breathIntervalMs());
        }

        if (hasHitMobs && canProcRoyalKnights() && attackInfo.skillId != ROYAL_KNIGHTS_SA) {
            procRoyalKnights(attackInfo);
        }

        // [Mercedes] Custom Skill Change
        swAddedDamageToSpiritOfElluel(attackInfo);


        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (attackInfo.skillId) {
            case ISHTAR_RING:
            case HEXA_ISHTAR_RING:
                holdMove(tsm, attackInfo.skillId);
                if (hasHitMobs && tsm.hasStat(AddAttackCount) && chr.hasSkill(IGNIS_ROAR)) {
                    int extensionMS = si.getValue(y, slv);
                    o1.nOption = tsm.getOption(AddAttackCount).nOption;
                    o1.rOption = tsm.getOption(AddAttackCount).rOption;
                    o1.tOption = (int) tsm.getRemainingTime(AddAttackCount, o1.rOption) + extensionMS;
                    o1.setInMillis(true);
                    tsm.putCharacterStatValue(AddAttackCount, o1, true);
                    tsm.sendSetStatPacket();
                }
                break;
            case RISING_RUSH_2:
                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = RISING_RUSH_SEC;
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                    if (mob == null || mob.isBoss()) {
                        continue;
                    }
                    MobTemporaryStat mts = mob.getTemporaryStat();
                    mts.addStatOptionsAndBroadcast(chr, MobStat.Lifting, o1);
                }
                break;
            case UNICORN_SPIKE:
            case HEXA_UNICORN_SPIKE:
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skill.getSkillId();
                o1.tOption = si.getValue(time, slv);
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    if (Util.succeedProp(si.getValue(prop, slv))) {
                        Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                        if (mob == null) {
                            continue;
                        }
                        MobTemporaryStat mts = mob.getTemporaryStat();
                        mts.addStatOptionsAndBroadcast(chr, MobStat.AddDamParty, o1);
                    }
                }
                break;
            case SPIKES_ROYALE:
            case HEXA_SPIKES_ROYALE:
                o1.nOption = si.getValue(x, slv); // x is already negative: -(slv+10) == -#y
                o1.rOption = skill.getSkillId();
                o1.tOption = si.getValue(time, slv);
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                    if (mob == null) {
                        continue;
                    }
                    MobTemporaryStat mts = mob.getTemporaryStat();
                    mts.addStatOptions(MobStat.IndiePdr, o1.deepCopy());
                    mts.addStatOptionsAndBroadcast(chr, MobStat.IndieMdr, o1);
                }
                break;
            case ELEMENTAL_KNIGHTS_BLUE:
            case HEXA_ELEMENTAL_KNIGHTS_BLUE:
                o1.nOption = 1;
                o1.rOption = skill.getSkillId();
                o1.tOption = si.getValue(subTime, slv);
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    if (Util.succeedProp(si.getValue(prop, slv))) {
                        Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                        if (mob == null || mob.isBoss()) {
                            continue;
                        }
                        MobTemporaryStat mts = mob.getTemporaryStat();
                        mts.addStatOptionsAndBroadcast(chr, MobStat.Freeze, o1);
                    }
                }
                break;
            case ELEMENTAL_KNIGHTS_RED:
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                    if (mob == null) {
                        continue;
                    }
                    MobTemporaryStat mts = mob.getTemporaryStat();
                    mts.createAndAddBurnedInfo(chr, attackInfo.skillId, chr.getSkillLevel(ELEMENTAL_KNIGHTS_BLUE));
                }
                break;
            case SYLVIDIAS_FLIGHT:
            case SYLVIDIAS_FLIGHT_STRIKE:
                chainSylvidiaStrike(attackInfo);
                break;
        }
        super.handleAttack(c, attackInfo);
    }

    /** The Elemental Ghost's breath comes every u seconds of its data. */
    private int breathIntervalMs() {
        SkillInfo ghost = SkillData.getSkillInfoById(SPIRIT_OF_ELLUEL);
        int slv = chr.getSkillLevel(SPIRIT_OF_ELLUEL);
        return ghost == null || slv <= 0 ? 0 : (int) TimeUnit.SECONDS.toMillis(ghost.getValue(u, slv));
    }

    private void swAddedDamageToSpiritOfElluel(AttackInfo attackInfo) {
        if (!SkillChangeConstants.SPIRIT_OF_ELLUEL_FINISHER) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();

        if (attackInfo.bySummonedID == 0 || !tsm.hasStatBySkillId(SPIRIT_OF_ELLUEL)) {
            return;
        }

        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            var mobId = mai.mobId;
            Mob mob = mai.mob;
            if (mob == null) {
                continue;
            }

            long totalDmg = mai.totalDamage;
            if (this.swCustomSpiritOfElluelMap.containsKey(mobId)) {
                if (!mai.mobDies) {
                    long curDmg = this.swCustomSpiritOfElluelMap.get(mobId);
                    this.swCustomSpiritOfElluelMap.put(mobId, totalDmg + curDmg);
                } else {
                    this.swCustomSpiritOfElluelMap.remove(mobId);
                }
            } else {
                if (!mai.mobDies) {
                    this.swCustomSpiritOfElluelMap.put(mobId, totalDmg);
                }
            }
        }
    }

    private void swSpiritOfElluelFinisher() {
        if (!SkillChangeConstants.SPIRIT_OF_ELLUEL_FINISHER) {
            return;
        }
        Field field = chr.getField();
        var slv = chr.getSkillLevel(SPIRIT_OF_ELLUEL);
        var hits = SkillChangeConstants.SPIRIT_OF_ELLUEL_HITS;
        for (Map.Entry<Integer, Long> entry : this.swCustomSpiritOfElluelMap.entrySet()) {
            int mobId = entry.getKey();
            long dmg = entry.getValue();

            if (dmg <= 0) {
                continue;
            }

            Life l = field.getLifeByObjectID(mobId);
            if (!(l instanceof Mob)) {
                continue;
            }
            Mob mob = (Mob) l;

            mob.damageBySkill(chr, Marksman.PERFECT_SHOT_HIT, slv, hits, Math.min(GameConstants.DAMAGE_CAP * hits, dmg));
        }
        clearCustomSpiritOfElluelMap();
    }

    public void clearCustomSpiritOfElluelMap() {
        this.swCustomSpiritOfElluelMap.clear();
    }

    @Override
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option o) {
        if (cts.equals(IndieSummon) && (o.rOption >= SPIRIT_OF_ELLUEL && o.rOption <= SPIRIT_OF_ELLUEL_2)) {
            swSpiritOfElluelFinisher();
        }
        if (cts.equals(RoyalKnights)) {
            var tsm = chr.getTemporaryStatManager();
            tsm.putCharacterStatValue(IndieNotDamaged, new Option(1, ROYAL_KNIGHTS, ROYAL_KNIGHTS_END_INVINCIBLE_SEC), true);
            tsm.sendSetStatPacket();
        }
        super.handleRemoveCTS(cts, o);
    }

    private void incrementIgnisRoarStackCount(TemporaryStatManager tsm, AttackInfo attackInfo) {
        if (Util.makeSet(summonAttacks).contains(attackInfo.skillId)
                || ((getFinalAtkSkill() != null) && attackInfo.skillId == getFinalAtkSkill().getSkillId())
                || attackInfo.skillId == lastAttackSkill) {
            return;
        }
        Option o = new Option();
        Skill skill = chr.getSkill(IGNIS_ROAR);
        if (skill == null) {
            return;
        }
        boolean specialLink = (lastAttackSkill == RISING_RUSH_1 && attackInfo.skillId == RISING_RUSH_2)
                || (lastAttackSkill == ROLLING_MOONSAULT && attackInfo.skillId == LEAP_TORNADO)
                || (lastAttackSkill == SPIKES_ROYALE && attackInfo.skillId == LEAP_TORNADO);

        SkillInfo ignisRoarInfo = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = skill.getCurrentLevel();
        SkillInfo si = SkillData.getSkillInfoById(lastAttackSkill);
        lastAttackSkill = attackInfo.skillId;
        if (!specialLink && (si == null || si.getAddAttackSkills().stream().noneMatch(aas -> aas == attackInfo.skillId))) {
            return;
        }

        if (attackInfo.skillId != SPIKES_ROYALE) {
            chr.reduceSkillCoolTime(SPIKES_ROYALE, 1000);
        }
        if (attackInfo.skillId != UNICORN_SPIKE) {
            chr.reduceSkillCoolTime(UNICORN_SPIKE, 1000);
        }
        if (attackInfo.skillId != WRATH_OF_ENLIL) {
            chr.reduceSkillCoolTime(WRATH_OF_ENLIL, 1000);
        }
        chr.reduceSkillCoolTime(BREATH_OF_IRKALLA, 1000);

        // [Mercedes] Custom Skill Change
        chr.reduceSkillCoolTime(IRKILLAS_WRATH, 1000);

        int amount = 1;
        if (tsm.hasStat(AddAttackCount)) {
            amount = tsm.getOption(AddAttackCount).nOption;
            if (amount < ignisRoarInfo.getValue(y, slv)) {
                amount++;
            }
        }
        if (tsm.hasStatBySkillId(SYLVIDIAS_FLIGHT)) {
            amount = ignisRoarInfo.getValue(y, slv);
        }
        boolean newStack = !tsm.hasStat(AddAttackCount) || tsm.getOption(AddAttackCount).nOption != amount;
        o.nOption = amount;
        o.rOption = IGNIS_ROAR;
        o.tOption = ignisRoarInfo.getValue(subTime, slv);
        tsm.putCharacterStatValue(AddAttackCount, o);
        if (newStack) {
            tsm.putCharacterStatValue(IndieBooster, new Option(ignisRoarInfo.getValue(u, slv), IGNIS_ROAR, o.tOption));
        }
        tsm.sendSetStatPacket();
    }

    @Override
    public int getFinalAttackSkill() {
        int fa = rollFinalAttack(getFinalAtkSkill(), 0);
        return fa != 0 ? fa : super.getFinalAttackSkill();
    }

    private Skill getFinalAtkSkill() {
        Skill skill = null;
        if (chr.hasSkill(FINAL_ATTACK_DBG)) {
            skill = chr.getSkill(FINAL_ATTACK_DBG);
        }
        if (chr.hasSkill(ADVANCED_FINAL_ATTACK)) {
            skill = chr.getSkill(ADVANCED_FINAL_ATTACK);
        }
        if (chr.hasSkill(HEXA_FINAL_ATTACK)) {
            skill = chr.getSkill(HEXA_FINAL_ATTACK);
        }
        return skill;
    }


    /** The spirit comes back at the spot the client names, with the time it had left, and its icon follows. */
    private void moveUnfadingGlorySpirit(SkillUseInfo skillUseInfo) {
        Field field = chr.getField();
        Summon old = field == null ? null : field.getSummonByChrAndSkillId(chr, UNFADING_GLORY_SPIRIT);
        if (old == null || skillUseInfo == null || skillUseInfo.castPosition == null) {
            return;
        }
        int left = (int) (old.getSpawnTime() + old.getSummonTerm() - Util.getCurrentTimeLong());
        if (left <= 0) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option oldIcon = tsm.getOptByCTSAndSkill(IndieBuffIcon, UNFADING_GLORY_SPIRIT);
        if (oldIcon != null) {
            tsm.removeIndieStat(IndieBuffIcon, oldIcon);
        }
        old.setReplaced(true);
        field.removeLife(old.getObjectId(), false);
        Summon spirit = Summon.getSummonByNoCTS(chr, UNFADING_GLORY_SPIRIT, old.getSlv());
        spirit.setSummonTermMs(left);
        spirit.setFlyMob(false);
        spirit.setMoveAbility(MoveAbility.Stop);
        spirit.setAssistType(AssistType.Attack);
        spirit.setPosition(skillUseInfo.castPosition.deepCopy());
        field.spawnSummon(spirit, EnterType.Replaced);
        Option icon = new Option(1, UNFADING_GLORY_SPIRIT, left);
        icon.setInMillis(true);
        tsm.putCharacterStatValue(IndieBuffIcon, icon, true);
        tsm.sendSetStatPacket();
    }

    // Skill related methods -------------------------------------------------------------------------------------------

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
            case UNFADING_GLORY_SPIRIT: // Origin follow-up summon, when the client uses its id
                if (chr.getSkillLevel(UNFADING_GLORY) > 0) {
                    Summon originSummon = Summon.getSummonBy(chr, UNFADING_GLORY_SPIRIT, chr.getSkillLevel(UNFADING_GLORY));
                    originSummon.setFlyMob(false);
                    originSummon.setMoveAbility(net.swordie.ms.enums.MoveAbility.Stop);
                    originSummon.setAssistType(net.swordie.ms.enums.AssistType.Attack);
                    if (skillUseInfo != null && skillUseInfo.castPosition != null) {
                        originSummon.setPosition(skillUseInfo.castPosition.deepCopy());
                    }
                    chr.getField().spawnSummonAndRemoveOld(originSummon);
                }
                break;
            case UNFADING_GLORY_MOVE:
                moveUnfadingGlorySpirit(skillUseInfo);
                break;
            case IGNIS_ROAR:
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IgnisRore, o1);
                o2.nOption = si.getValue(indiePad, slv);
                o2.rOption = skillId;
                o2.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePAD, o2);
                break;
            case WATER_SHIELD:
                // v265: a barrier that blocks all attacks for time sec; its resistances are passive now
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieNotDamaged, o1, true);
                break;
            case ANCIENT_WARDING:
                o1.nOption = si.getValue(emhp, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(EMHP, o1);
                tsm.putCharacterStatValue(DamR, new Option(0, skillId, si.getValue(time, slv)));
                o2.nOption = si.getValue(indiePadR, slv);
                o2.rOption = skillId;
                o2.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePADR, o2);
                break;
            case HEROIC_MEMORIES_MERC:
                o1.rOption = skillId;
                o1.nOption = si.getValue(indieDamR, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
            case ELVISH_BLESSING:
                o1.nOption = si.getValue(indiePad, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePAD, o1);
                break; // v271: Attack Power only (no stance x in the data)
            case ELEMENTAL_KNIGHTS_BLUE:
            case HEXA_ELEMENTAL_KNIGHTS_BLUE:
                startEleKnights(skillId);
                break;

            case SPIRIT_OF_ELLUEL:
                var tOpt = 0;
                for (int i = skillId; i < skillId + 3; i++) {
                    summon = Summon.getSummonByNoCTS(chr, i, slv);
                    tOpt = summon.getSummonTerm() / 1000;
                    summon.setFlyMob(false);
                    summon.setAvatarLook(chr.getAvatarData().getAvatarLook());
                    summon.setMoveAbility(MoveAbility.WalkClone);
                    summon.setAssistType(AssistType.None);
                    summon.setActionDelay((i - (skillId - 1)) * 400);
                    summon.setMovementDelay((i - (skillId - 1)) * 30);
                    field.spawnSummonAndRemoveOld(summon);
                    o1.summons.add(summon);
                    if (i == skillId) {
                        o1.nOption = 1;
                        o1.rOption = skillId;
                        o1.tOption = tOpt;
                        tsm.putCharacterStatValue(IndieSummon, o1);
                        o2.nOption = 1;
                        o2.rOption = skillId;
                        o2.tOption = tOpt;
                        o2.xOption = SPIRIT_OF_ELLUEL_STACK_X;
                        tsm.putCharacterStatValue(TempSecondaryStat, o2);
                        SkillBuffs.giveSummonBuffIcon(chr, skillId, slv);
                    }
                }
                break;
            case ROYAL_KNIGHTS:
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(RoyalKnights, o1);
                o2.nOption = 1;
                o2.rOption = skillId;
                o2.tOption = ROYAL_KNIGHTS_CAST_INVINCIBLE_SEC;
                tsm.putCharacterStatValue(IndieNotDamaged, o2, true);
                break;
        }
        tsm.sendSetStatPacket();
    }

    private boolean canProcRoyalKnights() {
        return chr.hasSkill(ROYAL_KNIGHTS) && chr.getTemporaryStatManager().hasStat(RoyalKnights) && !chr.hasSkillOnCooldown(ROYAL_KNIGHTS_SA);
    }

    private void procRoyalKnights(AttackInfo attackInfo) {
        Skill skill = chr.getSkill(ROYAL_KNIGHTS);
        if (skill == null) {
            return;
        }
        var si = SkillData.getSkillInfoById(ROYAL_KNIGHTS_SA);
        var slv = skill.getCurrentLevel();
        List<SecondAtom> saList = new ArrayList<>();
        var bulletCount = si.getValue(SkillStat.bulletCount, slv);
        var sai = si.getSecondAtomInfos().get(0);
        for (var i = 0; i < bulletCount; i++) {
            var sa = SecondAtom.createFromInfo(chr, si.getSkillId(), sai);
            Mob mob = (Mob) chr.getField().getLifeByObjectID(Util.getRandomFromCollection(attackInfo.mobAttackInfo).mobId);
            if (mob == null) {
                continue;
            }
            sa.setTargetId(mob.getObjectId());

            saList.add(sa);
        }

        if (saList.size() > 0) {
            chr.spawnSecondAtoms(saList);
            chr.addSkillCoolTime(ROYAL_KNIGHTS_SA, si.getValue(cooltimeMS, slv));
        }
    }

    private static boolean isHeldMoveSkill(int skillId) {
        return skillId == ISHTAR_RING || skillId == HEXA_ISHTAR_RING || skillId == IRKILLAS_WRATH;
    }

    @Override
    public void handleKeyDownSkill(Char chr, int skillId, InPacket inPacket) {
        super.handleKeyDownSkill(chr, skillId, inPacket);
        if (skillId != IRKILLAS_WRATH) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        wrathGuard(tsm, skillId);
        holdMove(tsm, skillId);
    }

    private void holdMove(TemporaryStatManager tsm, int skillId) {
        if (tsm.getOptByCTSAndSkill(KeyDownMoving, skillId) != null) {
            return;
        }
        Option held = new Option(1, skillId, 0);
        held.xOption = KEY_DOWN_MOVING_X;
        tsm.putCharacterStatValue(KeyDownMoving, held);
        tsm.sendSetStatPacket();
    }

    /** The beam shields the caster for its hold time: damage taken down by s5 and no magic damage, with the hold's icon. */
    private void wrathGuard(TemporaryStatManager tsm, int skillId) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        int slv = chr.getSkillLevel(skillId);
        if (si == null || slv <= 0) {
            return;
        }
        int holdMs = si.getValue(updatableTime, slv);
        for (Map.Entry<CharacterTemporaryStat, Option> guard : Map.of(
                IndieBuffIcon, millis(1, skillId, holdMs),
                IndieDamReduceR, millis(si.getValue(s5, slv), skillId, holdMs + WRATH_GUARD_EXTRA_MS),
                IndieAntiMagicShell, millis(1, skillId, holdMs + WRATH_GUARD_EXTRA_MS)).entrySet()) {
            tsm.putCharacterStatValue(guard.getKey(), guard.getValue(), true);
        }
        tsm.sendSetStatPacket();
    }

    private static Option millis(int n, int skillId, int ms) {
        Option o = new Option(n, skillId, ms);
        o.setInMillis(true);
        return o;
    }

    @Override
    public void handleCancelKeyDownSkill(Char chr, int skillId) {
        super.handleCancelKeyDownSkill(chr, skillId);
        releaseHeldMove(chr, skillId);
    }

    @Override
    public void handleSkillPrepareStop(Char chr, int skillId, SkillUseInfo sui) {
        super.handleSkillPrepareStop(chr, skillId, sui);
        releaseHeldMove(chr, skillId);
    }

    private void releaseHeldMove(Char chr, int skillId) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!isHeldMoveSkill(skillId) || !tsm.hasStatBySkillId(skillId)) {
            return;
        }
        tsm.removeStatsBySkill(skillId);
        tsm.sendResetStatPacket();
    }

    private void startElvenHealing() {
        if (!chr.hasSkill(ELVEN_HEALING)) {
            return;
        }

        int interval = 4;
        EventManager.stopTimer(elvenHealingTimer);
        if (interval > 0) {
            elvenHealingTimer = EventManager.addFixedRateEvent(this::healByElvenHealing, interval, interval, TimeUnit.SECONDS);
        }
    }

    private void healByElvenHealing() {
        if (chr != null && chr.getField() != null && chr.hasSkill(ELVEN_HEALING)) {
            Skill skill = chr.getSkill(ELVEN_HEALING);
            SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
            int slv = skill.getCurrentLevel();
            int healHP = (int) ((double) (chr.getMaxHP() * si.getValue(x, slv)) / 100F);
            int healMP = (int) ((double) (chr.getMaxMP() * si.getValue(x, slv)) / 100F);

            chr.heal(healHP, true, false);
            chr.healMP(healMP);
        } else if (elvenHealingTimer != null) {
            elvenHealingTimer.cancel(true);
        }
    }


    // Hit related methods ---------------------------------------------------------------------------------------------


    @Override
    public void stopTimers() {
        clearCustomSpiritOfElluelMap();
        if (elvenHealingTimer != null) {
            elvenHealingTimer.cancel(true);
        }
        super.stopTimers();
    }

    @Override
    public void updateTimerSkill() {
        EventManager.stopTimer(elvenHealingTimer);
        startElvenHealing();
        super.updateTimerSkill();
    }

    @Override
    public void onWarp(Field oldField, Field newField) {
        super.onWarp(oldField, newField);
        clearCustomSpiritOfElluelMap();
    }
}
