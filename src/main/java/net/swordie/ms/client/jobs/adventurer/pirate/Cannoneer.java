package net.swordie.ms.client.jobs.adventurer.pirate;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.shootobject.ShootObjectSkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;

import java.util.*;

import static net.swordie.ms.client.character.skills.BypassCooldownCheckType.BypassCheckAndCooldown;
import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

public class Cannoneer extends Pirate {
    private static final int ANCHOR_DISTANCE = 250;
    public static final int BLAST_BACK = 5011002; //Special Attack
    public static final int CALL_MONKEY = 5011007; // the Monkey that follows you, on/off


    public static final int MONKEY_MAGIC = 5301003; //Buff


    public static final int BARREL_ROULETTE_FA = 5310004;
    public static final int LUCK_OF_THE_DIE = 5311005; //Buff
    public static final int MONKEY_FURY = 5311010; // set DoT
    public static final int MONKEY_FURY_BOMB_EXPLOSION = 5310011;
    public static final int BARREL_ROULETTE = 5311004; // v271: Forty Winks, a toggle (slow on hit), no roulette


    public static final int LUCK_OF_THE_DIE_DD = 5320007;
    public static final int MONKEY_MALITIA_PERSIST = 5320044; //Summon
    public static final int MONKEY_MALITIA_ENHANCE = 5320045; // v271: Support Monkey - Extra Strike (no second monkey)
    public static final int NAUTILUS_STRIKE_CANNON = 5321001; //Special Attack / Buff
    public static final int MAPLE_WARRIOR_CANNON = 5321005; //Buff
    public static final int HEROS_WILL_CANNON = 5321006;
    public static final int EPIC_ADVENTURER_CANNON = 5321053;
    public static final int ROLLING_RAINBOW = 5321052;
    public static final int BUCKSHOT = 5321054;
    public static final int MEGA_MONKEY_MAGIC = 5320008;
    public static final int MONKEY_MALITIA = 5321004; //Summon
    public static final int ANCHOR_AWEIGH = 5321003; //Summon
    public static final int HEXA_ANCHOR_AWEIGH = 5341005;


    // V skills
    public static final int SPECIAL_MONKEY_SIDEKICK_3 = 400051053;
    public static final int SPECIAL_MONKEY_SIDEKICK_2 = 400051052;
    public static final int SPECIAL_MONKEY_SIDEKICK = 400051038;
    public static final int BIG_HUGE_GIGANTIC_ROCKET = 400051008;
    public static final int NUCLEAR_OPTION_TILE = 400051026;
    public static final int NUCLEAR_OPTION_EXPLOSION = 400051025;
    public static final int NUCLEAR_OPTION = 400051024;

    public static final int POOLMAKER_BUFF = 400051074;
    public static final int POOLMAKER_ATTACK = 400051075;
    public static final int POOLMAKER_AA = 400051076;
    public static final int POOLMAKER_CHEST_BUFF = 400051077;
    public static final int HEXA_MONKEY_FURY = 5341012; // HEXA Monkey Fury
    public static final int HEXA_NAUTILUS_STRIKE_CANNON = 5341006; // HEXA Nautilus Strike
    public static final int HEXA_ROLLING_RAINBOW_2 = 5341014; // HEXA Rolling Rainbow
    public static final int HEXA_MONKEY_MALITIA_2 = 5341009; // HEXA Monkey Militia


    public int poolmakerCount = 0;


    private static final List<Integer> specialMonkeySideKickIds = new ArrayList<>() {{
        add(SPECIAL_MONKEY_SIDEKICK);
        add(SPECIAL_MONKEY_SIDEKICK_2);
        add(SPECIAL_MONKEY_SIDEKICK_3);
    }};


    public Cannoneer(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
        }
    }


    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isCannonShooter(id);
    }

    private void giveBarrelRouletteBuff(int roulette) {   //TODO
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        Skill skill = chr.getSkill(BARREL_ROULETTE);
        int slv = skill.getCurrentLevel();
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        chr.write(UserPacket.effect(Effect.skillAffectedSelect(BARREL_ROULETTE, slv, roulette, false)));
        switch (roulette) {
            case 1: // Extra Attack (Final Attack)
                //Handled, See Final Attack Handler
                break;
            case 2: // Max CritDmg
                o.nOption = si.getValue(s, slv);
                o.rOption = skill.getSkillId();
                o.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(EnrageCrDamMin, o);
                break;
            case 3: // Slow Debuff
                //Handled, See Attack Handler
                break;
            case 4: // DoT
                //Handled, See Attack Handler
                break;
        }
    }

    public static final int MONKEY_MORTAR = 5311013;
    public static final int MONKEY_MORTAR_AUTO = 5311015;
    public static final int HEXA_MONKEY_MORTAR = 5341002;

    /** One more Monkey Mortar ready, up to y (5). */
    public void increaseMonkeyMortar() {
        if (!chr.hasSkill(MONKEY_MORTAR)) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int max = monkeyMortarMax();
        int count = tsm.hasStat(CannonShooter_MiniCannonBall) ? tsm.getOption(CannonShooter_MiniCannonBall).nOption : 0;
        if (count >= max) {
            return;
        }
        setMonkeyMortar(count + 1);
    }

    private void setMonkeyMortar(int count) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(CannonShooter_MiniCannonBall,
                new Option(count, chr.hasSkill(HEXA_MONKEY_MORTAR) ? HEXA_MONKEY_MORTAR : MONKEY_MORTAR, 0));
        tsm.sendSetStatPacket();
        chr.write(net.swordie.ms.connection.packet.WvsContext.stackSkillRequestResult(-1, 1));
    }

    public static final int HEXA_ROLLING_RAINBOW_SUMMON = 5341007;

    /** HEXA Rolling Rainbow's communication network: +1 every y sec, up to v. */
    public void increaseRollingRainbow() {
        if (!chr.hasSkill(HEXA_ROLLING_RAINBOW_2)) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int max = rollingRainbowMax();
        int count = tsm.hasStat(CannonShooter_RollingCannon) ? tsm.getOption(CannonShooter_RollingCannon).nOption : 0;
        if (count >= max) {
            return;
        }
        setRollingRainbow(count + 1);
    }

    private void setRollingRainbow(int count) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(CannonShooter_RollingCannon, new Option(count, HEXA_ROLLING_RAINBOW_2, 0));
        tsm.sendSetStatPacket();
        chr.write(net.swordie.ms.connection.packet.WvsContext.stackSkillRequestResult(HEXA_ROLLING_RAINBOW_2, 1));
    }

    private int monkeyMortarMax() {
        return Math.max(1, chr.getSkillStatValue(y, MONKEY_MORTAR));
    }

    private int rollingRainbowMax() {
        return Math.max(1, chr.getSkillStatValue(v, HEXA_ROLLING_RAINBOW_2));
    }

    private void useRollingRainbowCharge() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(CannonShooter_RollingCannon)) {
            return;
        }
        Option o = tsm.getOption(CannonShooter_RollingCannon);
        tsm.putCharacterStatValue(CannonShooter_RollingCannon, new Option(Math.max(0, o.nOption - 1), HEXA_ROLLING_RAINBOW_2, 0));
    }

    private void useMonkeyMortar() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(CannonShooter_MiniCannonBall)) {
            return;
        }
        Option o = tsm.getOption(CannonShooter_MiniCannonBall);
        tsm.putCharacterStatValue(CannonShooter_MiniCannonBall, new Option(Math.max(0, o.nOption - 1), o.rOption, 0));
        tsm.sendSetStatPacket();
    }

    public void increaseCannonOfMassDestruction() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int count = 1;
        if (tsm.hasStat(StackOverTimeSkill)) {
            count = tsm.getOption(StackOverTimeSkill).nOption;
            if (count < chr.getSkillStatValue(y, BIG_HUGE_GIGANTIC_ROCKET)) {
                count++;
            }
        }
        updateCannonOfMassDestruction(count);
    }

    private void updateCannonOfMassDestruction(int count) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        o.nOption = count;
        o.rOption = 0;
        tsm.putCharacterStatValue(StackOverTimeSkill, o);
        tsm.sendSetStatPacket();
    }

    @Override
    public void fillStacksOnWaitingRoomEntry() {
        super.fillStacksOnWaitingRoomEntry();
        if (chr.hasSkill(BIG_HUGE_GIGANTIC_ROCKET)) {
            updateCannonOfMassDestruction(chr.getSkillStatValue(y, BIG_HUGE_GIGANTIC_ROCKET));
        }
        if (chr.hasSkill(MONKEY_MORTAR)) {
            setMonkeyMortar(monkeyMortarMax());
        }
        if (chr.hasSkill(HEXA_ROLLING_RAINBOW_2)) {
            setRollingRainbow(rollingRainbowMax());
        }
    }


    private boolean fortyWinks;

    private void applyBarrelRouletteDebuffOnMob(AttackInfo attackInfo) {
        if (chr.hasSkill(BARREL_ROULETTE)) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            Skill skill = chr.getSkill(BARREL_ROULETTE);
            int slv = skill.getCurrentLevel();
            SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
            Option o = new Option();
            o.nOption = si.getValue(u, slv);
            o.rOption = skill.getSkillId();
            o.tOption = si.getValue(v, slv);
            if (fortyWinks) {
                o.tOption = Math.max(1, si.getValue(v, slv));
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                    if (mob != null && Util.succeedProp(si.getValue(w, slv))) {
                        mob.getTemporaryStat().addStatOptionsAndBroadcast(chr, MobStat.Speed, o);
                    }
                }
            } else if (tsm.hasStat(Roulette)) {
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                    if (mob == null) {
                        continue;
                    }
                    MobTemporaryStat mts = mob.getTemporaryStat();
                    if (tsm.hasStat(Roulette) && tsm.getOption(Roulette).nOption == 4) {  //DoT Debuff
                        mts.createAndAddBurnedInfo(chr, skill);
                    } else if (tsm.hasStat(Roulette) && tsm.getOption(Roulette).nOption == 3) {  //Slow Debuff
                        int slowProc = si.getValue(w, slv);
                        if (Util.succeedProp(slowProc)) {
                            mts.addStatOptionsAndBroadcast(chr, MobStat.Speed, o);
                        }
                    }
                }
            }
        }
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
            slv = skill.getCurrentLevel();
            skillID = skill.getSkillId();
        }

        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();

        // Barrel Roulette
        applyBarrelRouletteDebuffOnMob(attackInfo);
        if (attackInfo.skillId == POOLMAKER_ATTACK) {
            if (poolmakerCount > 0) {
                if (!chr.hasSkillOnCooldown(POOLMAKER_AA)) {
                    Rect rect = chr.getRectAround(new Rect(-700, -250, 700, 0)); // Rect for spawning Chests
                    Rect rectCheck = chr.getRectAround(new Rect(-300, -150, 300, 25)); // Rect for checking Mobs in area
                    var mobsInArea = chr.getField().getMobsInRect(rectCheck);
                    var anyMobs = mobsInArea.size() > 0;
                    var twoChestsInMap = chr.getField().getAffectedAreas().stream().filter(aa -> aa.getSkillID() == POOLMAKER_AA && aa.getOwner().equals(chr)).count() >= 2;
                    if (!anyMobs && !twoChestsInMap) {
                        Foothold fh = chr.getField().findFootHoldBelow(rect.getRandomPositionInside());
                        if (fh != null) {
                            Position finalPos = fh.getRandomPosition();
                            dropPoolmakerChest(finalPos);
                            chr.addSkillCoolTime(POOLMAKER_AA, 4000); // 4 sec cooldown on dropping a chest
                        }
                    }
                }
                setPoolmakerCount(attackInfo, poolmakerCount);
            } else {
                removePoolmaker(attackInfo);
            }
        }

        switch (attackInfo.skillId) {
            case MONKEY_MORTAR:
            case MONKEY_MORTAR_AUTO:
            case HEXA_MONKEY_MORTAR:
                useMonkeyMortar();
                break;
            case BLAST_BACK:
                o1.nOption = si.getValue(z, slv);
                o1.rOption = skill.getSkillId();
                o1.tOption = si.getValue(time, slv);
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    if (Util.succeedProp(si.getValue(prop, slv))) {
                        Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                        if (mob == null) {
                            continue;
                        }
                        MobTemporaryStat mts = mob.getTemporaryStat();
                        mts.addStatOptionsAndBroadcast(chr, MobStat.Speed, o1);
                    }
                }
                break;
            case MONKEY_FURY:
            case HEXA_MONKEY_FURY:
                o1.nOption = si.getValue(z, slv);
                o1.rOption = skillID;
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    if (Util.succeedProp(si.getValue(prop, slv))) {
                        Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                        if (mob == null) {
                            continue;
                        }
                        MobTemporaryStat mts = mob.getTemporaryStat();
                        mts.addStatOptionsAndBroadcast(chr, MobStat.AddDamSkill, o1);
                        mts.createAndAddBurnedInfo(chr, skill);
                    }
                }

                if (attackInfo.mobAttackInfo.isEmpty()) {
                    // Hack to give cd on use
                    chr.setSkillCooldown(skillID, slv); // hardcode-ok
                }
                break;
            case NAUTILUS_STRIKE_CANNON:
            case HEXA_NAUTILUS_STRIKE_CANNON:
                chr.reduceSkillCoolTime(LUCK_OF_THE_DIE, (int) (chr.getRemainingCoolTime(LUCK_OF_THE_DIE) * 0.5F));
                chr.reduceSkillCoolTime(LUCK_OF_THE_DIE_DD, (int) (chr.getRemainingCoolTime(LUCK_OF_THE_DIE_DD) * 0.5F));
                chr.reduceSkillCoolTime(BARREL_ROULETTE, (int) (chr.getRemainingCoolTime(BARREL_ROULETTE) * 0.5F));
                break;
        }
        super.handleAttack(c, attackInfo);
    }

    @Override
    public BypassCooldownCheckType canBypassCooldownCheck(int skillId, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        switch (skillId) {
            case MONKEY_FURY_BOMB_EXPLOSION:
            case BIG_HUGE_GIGANTIC_ROCKET:
                return BypassCheckAndCooldown;
        }

        return super.canBypassCooldownCheck(skillId, attackInfo, sui, source);
    }

    @Override
    public int getFinalAttackSkill() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        SkillInfo si = SkillData.getSkillInfoById(BARREL_ROULETTE);
        if (tsm.hasStat(Roulette) && tsm.getOption(Roulette).nOption == 1 && Util.succeedProp(si.getValue(z, chr.getSkill(BARREL_ROULETTE).getCurrentLevel()))) {
            return BARREL_ROULETTE_FA;
        }
        return super.getFinalAttackSkill();
    }

    public void handleShootObj(Char chr, ShootObjectSkillInfo sosi) {
        var skillId = sosi.getSkillId();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        switch (skillId) {
            case BIG_HUGE_GIGANTIC_ROCKET:
                updateCannonOfMassDestruction(tsm.hasStat(StackOverTimeSkill) ? (tsm.getOption(StackOverTimeSkill).nOption - 1) : 0);
                break;
        }
        super.handleShootObj(chr, sosi);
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
        Option o5 = new Option();
        Option o6 = new Option();
        Option o7 = new Option();
        switch (skillId) {
            case CALL_MONKEY: {
                castCallMonkey(chr, tsm, skillId, slv);
                break;
            }
            case MONKEY_MAGIC:
            case MEGA_MONKEY_MAGIC: {
                castMonkeyMagic(chr, tsm, skillId, slv, si);
                break;
            }
            case BARREL_ROULETTE: {
                castBarrelRoulette(chr, tsm, skillId, slv);
                break;
            }
            case BUCKSHOT: {
                o1.nOption = slv;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(BuckShot, o1);
                tsm.putCharacterStatValue(IndieBooster, new Option(-1, BUCKSHOT, o1.tOption));
                break;
            }
            case ROLLING_RAINBOW: //Stationary, Attacks
            case HEXA_ROLLING_RAINBOW_2:
            case HEXA_ROLLING_RAINBOW_SUMMON:
                castRollingRainbow(chr, tsm, skillId, slv, field);
                break;
            case MONKEY_MALITIA: //Stationary, Attacks
            case HEXA_MONKEY_MALITIA_2:
                castMonkeyMalitia(chr, tsm, skillId, slv, si, field, inPacket);
                break;
            case ANCHOR_AWEIGH: //Stationary, Pulls mobs
            case HEXA_ANCHOR_AWEIGH:
                castAnchorAweigh(chr, tsm, skillId, slv, field);
                break;
            case SPECIAL_MONKEY_SIDEKICK: {
                castSpecialMonkeySidekick(chr, tsm, skillId, slv, field);
                break;
            }
            case NUCLEAR_OPTION: {
                castNuclearOption(chr, tsm, skillId, slv, si);
                break;
            }
            case NUCLEAR_OPTION_EXPLOSION:
                castNuclearOptionExplosion(chr, tsm, skillId, slv, field, inPacket);
                break;
            case POOLMAKER_BUFF: {
                int strikesRemaining = si.getValue(y, slv);
                setPoolmakerCount(new AttackInfo(), strikesRemaining);
                break;
            }
        }
        tsm.sendSetStatPacket();
    }

    private void castRollingRainbow(Char chr, TemporaryStatManager tsm, int skillId, int slv, Field field) {
        Summon summon;
        if (skillId != ROLLING_RAINBOW) {
            useRollingRainbowCharge();
        }
        summon = Summon.getSummonBy(chr, skillId, skillId == HEXA_ROLLING_RAINBOW_SUMMON
                ? chr.getSkillLevel(HEXA_ROLLING_RAINBOW_2) : slv);
        summon.setFlyMob(false);
        summon.setMoveAction((byte) 0);
        summon.setMoveAbility(MoveAbility.Stop);
        summon.setFlip(!chr.isLeft());
        field.spawnSummonAndRemoveOld(summon);
    }

    private void castMonkeyMalitia(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, Field field, InPacket inPacket) {
        Summon summon;
        // v271 Support Monkey: one artillerist (the twin 5320011 is gone)
        Position position = chr.getPosition();
        boolean isLeft = chr.isLeft();
        if (inPacket.getUnreadAmount() >= 5) {
            position = inPacket.decodePosition();
            isLeft = inPacket.decodeByte() != 0;
        }
        summon = Summon.getSummonByNoCTS(chr, skillId, slv);
        summon.setFlyMob(false);
        summon.setMoveAbility(MoveAbility.Stop);
        summon.setFlip(!isLeft);
        summon.setPosition(position);
        summon.setSummonTerm(si.getValue(time, slv) + chr.getSkillStatValue(time, MONKEY_MALITIA_PERSIST));
        field.spawnSummonAndRemoveOld(summon);
    }

    private void castAnchorAweigh(Char chr, TemporaryStatManager tsm, int skillId, int slv, Field field) {
        Summon summon;
        Position position;
        boolean isLeft;
        summon = Summon.getSummonBy(chr, skillId, slv);
        summon.setFlyMob(false);
        summon.setMoveAbility(MoveAbility.Stop);
        position = new Position(chr.isLeft() ? chr.getPosition().getX() - ANCHOR_DISTANCE : chr.getPosition().getX() + ANCHOR_DISTANCE, chr.getPosition().getY());
        summon.setCurFoothold((short) chr.getField().findFootHoldIdBelow(position));
        summon.setPosition(position);
        field.spawnSummonAndRemoveOld(summon);
    }

    private void castNuclearOptionExplosion(Char chr, TemporaryStatManager tsm, int skillId, int slv, Field field, InPacket inPacket) {
        Position position;
        tsm.removeStatsBySkill(NUCLEAR_OPTION);
        position = inPacket.decodePositionInt();

        AffectedArea aa = AffectedArea.getPassiveAA(chr, skillId, slv);
        aa.setPosition(position);
        aa.setRect(aa.getPosition().getRectAround(SkillData.getSkillInfoById(NUCLEAR_OPTION_EXPLOSION).getFirstRect()));
        field.spawnAffectedArea(aa);

        aa = AffectedArea.getPassiveAA(chr, NUCLEAR_OPTION_TILE, slv);
        aa.setPosition(position);
        aa.setRect(aa.getPosition().getRectAround(SkillData.getSkillInfoById(NUCLEAR_OPTION_EXPLOSION).getFirstRect()));
        field.spawnAffectedArea(aa);
    }

    private void castCallMonkey(Char chr, TemporaryStatManager tsm, int skillId, int slv) {
        Summon monkey = chr.getField().getSummonByChrAndSkillId(chr, CALL_MONKEY);
        if (monkey != null) {
            chr.getField().removeSummon(monkey);
            tsm.removeStatsBySkill(CALL_MONKEY);
            tsm.sendResetStatPacket();
        } else {
            monkey = Summon.getSummonBy(chr, CALL_MONKEY, slv);
            monkey.setMoveAbility(MoveAbility.SmartFollow);
            monkey.setAssistType(AssistType.None);
            monkey.setFlyMob(false);
            chr.getField().spawnSummonAndRemoveOld(monkey);
        }
    }

    private void castMonkeyMagic(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        Option o5 = new Option();
        Option o6 = new Option();
        Option o7 = new Option();
        o1.rOption = skillId;
        o1.nOption = si.getValue(indieAcc, slv);
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieACC, o1);
        o2.rOption = skillId;
        o2.nOption = si.getValue(indieAllStat, slv);
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieAllStat, o2);
        o3.rOption = skillId;
        o3.nOption = si.getValue(indieEva, slv);
        o3.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieEVA, o3);
        o4.rOption = skillId;
        o4.nOption = si.getValue(indieJump, slv);
        o4.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieJump, o4);
        o5.rOption = skillId;
        o5.nOption = si.getValue(indieMhp, slv);
        o5.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieMHP, o5);
        o6.rOption = skillId;
        o6.nOption = si.getValue(indieMmp, slv);
        o6.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieMMP, o6);
        o7.rOption = skillId;
        o7.nOption = si.getValue(indieSpeed, slv);
        o7.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieSpeed, o7);
    }

    private void castBarrelRoulette(Char chr, TemporaryStatManager tsm, int skillId, int slv) {
        // GMS shows the toggle as Roulette n 1 with no end time
        fortyWinks = !fortyWinks;
        if (fortyWinks) {
            tsm.putCharacterStatValue(Roulette, new Option(1, skillId, 0));
        } else {
            tsm.removeStatsBySkill(skillId);
            tsm.sendResetStatPacket();
        }
    }

    private void castSpecialMonkeySidekick(Char chr, TemporaryStatManager tsm, int skillId, int slv, Field field) {
        Summon summon;
        for (int summonSkillId : specialMonkeySideKickIds) {
            summon = Summon.getSummonBy(chr, summonSkillId, slv);
            summon.setFlyMob(false);
            summon.setMoveAction((byte) 0);
            summon.setMoveAbility(MoveAbility.SmartFollow);
            summon.setAssistType(AssistType.SequenceAttack);
            summon.setLinkedSummonSkillIds(specialMonkeySideKickIds);
            field.spawnSummonAndRemoveOld(summon);
        }
    }

    private void castNuclearOption(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        if (si.getValue(time, slv) <= 0) {
            return; // v271: a plain attack, no floating phase
        }
        o1.nOption = 1;
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv); // 5000 (ms)
        o1.setInMillis(true);
        tsm.putCharacterStatValue(IndieFloating, o1); // IndieFloating is moved/removed
    }

    private void setPoolmakerCount(AttackInfo ai, int count) {
        // AttackInfo being set for Remote Broadcasting
        ai.poolmakerEnabled = true;
        ai.poolmakerCount = count;
        chr.write(UserLocal.poolmaker(true, POOLMAKER_BUFF, count, 60_000)); // does attack
        poolmakerCount = count - 1;
    }

    private void removePoolmaker(AttackInfo ai) {
        // AttackInfo being set for Remote Broadcasting
        ai.poolmakerEnabled = false;
        ai.poolmakerCount = 0;
        poolmakerCount = 0;
        chr.write(UserLocal.poolmaker(false, 0, 0, 0));
    }

    private void dropPoolmakerChest(Position position) {
        SkillInfo si = SkillData.getSkillInfoById(POOLMAKER_AA);
        AffectedArea aa = AffectedArea.getPassiveAA(chr, POOLMAKER_AA, chr.getSkillLevel(POOLMAKER_BUFF));
        aa.setPosition(position);
        aa.setRect(position.getRectAround(si.getFirstRect()));

        chr.getField().spawnAffectedArea(aa);
    }

    public static void openPoolmakerChest(Char chr, AffectedArea aa) {
        Char owner = aa.getOwner();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();

        SkillInfo si = SkillData.getSkillInfoById(POOLMAKER_CHEST_BUFF);
        var slv = owner.getSkillLevel(POOLMAKER_BUFF);

        o.nOption = si.getValue(indieDamR, slv);
        o.rOption = si.getSkillId();
        o.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieDamR, o);
        tsm.sendSetStatPacket();

        aa.getField().removeLife(aa);
    }

    @Override
    public void handleSkillRemove(Char chr, int skillID, Map<CharacterTemporaryStat, Option> removedOptions) {
        if (skillID == POOLMAKER_BUFF) {
            removePoolmaker(new AttackInfo());
        }
        super.handleSkillRemove(chr, skillID, removedOptions);
    }

    @Override
    public void onWarp(Field oldField, Field newField) {
        removePoolmaker(new AttackInfo());
        super.onWarp(oldField, newField);
    }

    // Hit related methods ---------------------------------------------------------------------------------------------

}
