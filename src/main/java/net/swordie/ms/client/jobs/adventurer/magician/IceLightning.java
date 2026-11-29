package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.debuff.DebuffInfo;
import net.swordie.ms.client.character.skills.debuff.DebuffUtil;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillChangeConstants;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.AreaStrike;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.swordie.ms.ServerConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

public class IceLightning extends Magician {
    private static final Logger log = LogManager.getLogger();
    public static final int COLD_BEAM = 2201008;
    public static final int FREEZING_CRUSH = 2200011;
    public static final int FROST_CLUTCH = 2220015;
    public static final int MP_EATER_IL = 2200000;
    public static final int MEDITATION_IL = 2201001;


    public static final int ICE_STRIKE = 2211002;
    public static final int TELEPORT_MASTERY_IL = 2211007;


    public static final int CHAIN_LIGHTNING = 2221006;
    public static final int FREEZING_BREATH = 2221011;
    public static final int BLIZZARD = 2221007;
    public static final int BLIZZARD_FA = 2220014;
    public static final int HEXA_BLIZZARD = 2241003;
    public static final int HEXA_BLIZZARD_FA = 2241004;
    public static final int FROZEN_ORB = 2221012;
    public static final int HEXA_FROZEN_ORB = 2241002;
    public static final int INFINITY_IL = 2220004; // v271 passive (v265 2221004)
    public static final int ELQUINES = 2221005;
    public static final int ARCANE_AIM_IL = 2220010;
    public static final int MAPLE_WARRIOR_IL = 2221000;
    public static final int HEROS_WILL_IL = 2221008;
    public static final int ELEMENTAL_ADAPTATION_IL = 2211012;
    public static final int THUNDER_STORM = 2211011;
    public static final int TELEPORT_MASTERY_RANGE_IL = 2221045;
    public static final int EPIC_ADVENTURE_IL = 2221053;
    public static final int ABSOLUTE_ZERO_AURA = 2201009; // v271 2nd job (v265 hyper 2221054)
    public static final int GLACIAL_FURY = 2221054; // v271 hyper buff (stat GlacialFury)
    public static final int LIGHTNING_ORB = 2221052;
    public static final int HEXA_LIGHTNING_ORB = 2241005;


    // V skills
    public static final int BOLT_BARRAGE = 400021030;
    public static final int BOLT_BARRAGE_TILE = 400021040;
    public static final int BOLT_BARRAGE_TILE_2 = 400021031;
    public static final int FROST_ARK = 400021002;
    public static final int SPIRIT_OF_SNOW = 400021067;
    public static final int JUPITER_THUNDER = 400021094;
    public static final int JUPITER_THUNDER_2 = 400021112;
    public static final int HEXA_ELQUINES = 2241009; // HEXA Elquines
    public static final int HEXA_CHAIN_LIGHTNING = 2241000; // HEXA Chain Lightning
    public static final int HEXA_CHAIN_LIGHTNING_TILE = 2241001; // HEXA Chain Lightning
    public static final int FROZEN_LIGHTNING = 2241503;
    public static final int FROZEN_LIGHTNING_BUFF = 2241504;
    public static final int HEXA_THUNDER_STORM = 2241007; // HEXA Thunder Sphere
    public static final int THUNDER_SPHERE_STAY = 2211015; // Thunder Sphere left in place
    public static final int HEXA_THUNDER_SPHERE_STAY = 2241008;
    public static final int CRYO_SHOCK = 2240006;
    // no clear Skill.wz stat for these (Elquines' subTime=8 isn't labelled)
    private static final int ELQUINES_FREEZE = 5; // hardcode-ok
    private static final int BOLT_BARRAGE_TILE_MS = 1000; // hardcode-ok
    private static final int BOLT_BARRAGE_BOSS_HEIGHT = 500; // hardcode-ok



    public IceLightning(Char chr) {
        super(chr);
    }


    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isIceLightning(id);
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
        //Freezing Crush / Frozen Clutch
        applyFreezingCrushOnMob(attackInfo, attackInfo.skillId);

        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        if (attackInfo.skillId == HEXA_CHAIN_LIGHTNING && hasHitMobs) {
            hexaChainLightningTiles(attackInfo);
        } else if (attackInfo.skillId == FROZEN_LIGHTNING && !tsm.hasStat(SixthFrozenLightning)) {
            o1.nOption = 1;
            o1.rOption = FROZEN_LIGHTNING_BUFF;
            o1.tOption = SkillData.getSkillInfoById(FROZEN_LIGHTNING_BUFF).getValue(time, 1);
            tsm.putCharacterStatValue(SixthFrozenLightning, o1);
            tsm.sendSetStatPacket();
            o1 = new Option();
        }
        switch (attackInfo.skillId) {
            case ELQUINES:
            case HEXA_ELQUINES:
                o1.nOption = ELQUINES_FREEZE;
                o1.rOption = skillID;
                o1.tOption = si.getValue(subTime, slv);
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);

                    if (mob == null || mob.isBoss()) {
                        continue;
                    }
                    MobTemporaryStat mts = mob.getTemporaryStat();
                    mts.addStatOptionsAndBroadcast(chr, MobStat.Freeze, o1);
                }
                break;
            case TELEPORT_MASTERY_IL:
            case CHAIN_LIGHTNING:
            case HEXA_CHAIN_LIGHTNING:
            case Bishop.SHINING_RAY:
                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);

                DebuffUtil.applyDebuffOnMobs(chr, MobStat.Stun, o1, attackInfo.getMobIds(), new DebuffInfo(true,
                        si.getValue(attackInfo.skillId == TELEPORT_MASTERY_IL ? subProp : prop, slv)));
                break;
            case FREEZING_BREATH:
                Rect rect = chr.getPosition().getRectAround(si.getFirstRect());
                if (!chr.isLeft()) {
                    rect = rect.horizontalFlipAround(chr.getPosition().getX());
                }
                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);

                o2.nOption = si.getValue(x, slv); // already negative (= -v, Weapon DEF)
                o2.rOption = skillID;
                o2.tOption = si.getValue(time, slv);

                o3.nOption = si.getValue(y, slv); // already negative (= -w, Magic DEF)
                o3.rOption = skillID;
                o3.tOption = si.getValue(time, slv);
                for (Life life : chr.getField().getLifesInRect(rect)) {
                    if (life instanceof Mob && ((Mob) life).getHp() > 0) {
                        Mob mob = (Mob) life;
                        MobTemporaryStat mts = mob.getTemporaryStat();
                        mts.addStatOptionsAndBroadcast(chr, MobStat.Freeze, o1);
                        mts.addStatOptionsAndBroadcast(chr, MobStat.PDR, o2);
                        mts.addStatOptionsAndBroadcast(chr, MobStat.MDR, o3);
                    }
                }
                if (tsm.getOptByCTSAndSkill(NotDamaged, skillID) == null) {
                    o1.nOption = 1;
                    o1.rOption = skillID;
                    tsm.putCharacterStatValue(NotDamaged, o1);
                    tsm.sendSetStatPacket();
                }
                break;
            case SPIRIT_OF_SNOW:
                // the stacks (3 against a single target) come from the generic call at the top of handleAttack
                break;
            case THUNDER_STORM:
            case HEXA_THUNDER_STORM:
                // [IceLightning] Custom Skill Change
                if (attackInfo.mobCount == 1 && chr.hasSkill(BOLT_BARRAGE) && SkillChangeConstants.BOLT_BARRAGE_PROC_BY_THUNDERSTORM) {
                    Field field = chr.getField();
                    for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                        Mob mob = mai.mob;
                        if (mob == null) {
                            continue;
                        }

                        int boltSlv = chr.getSkillLevel(BOLT_BARRAGE);
                        AffectedArea aa = AffectedArea.getPassiveAA(chr, BOLT_BARRAGE_TILE, boltSlv);
                        aa.setPosition(mob.getPosition().add(new Position(Util.getRandom(-100, 100), 0)));
                        aa.setRect(aa.getRectAround(SkillData.getSkillInfoById(BOLT_BARRAGE_TILE).getFirstRect()));
                        aa.setStrikes(boltStrikes(boltSlv, List.of(aa.getPosition()), boltStepMs(boltSlv)));
                        aa.setDuration(BOLT_BARRAGE_TILE_MS);
                        aa.setDelay((short) 7);
                        field.spawnAffectedArea(aa);
                    }
                }
                break;
        }
        super.handleAttack(c, attackInfo);
    }

    // HEXA Chain Lightning: a hit may leave electric tiles under the struck monsters (7 s apart)
    private void hexaChainLightningTiles(AttackInfo attackInfo) {
        SkillInfo si = SkillData.getSkillInfoById(HEXA_CHAIN_LIGHTNING_TILE);
        int slv = chr.getSkillLevel(HEXA_CHAIN_LIGHTNING);
        if (si == null || chr.hasSkillOnCooldown(HEXA_CHAIN_LIGHTNING_TILE) || !Util.succeedProp(si.getValue(prop, slv))) {
            return;
        }
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null || mob.getHp() <= 0) {
                continue;
            }
            AffectedArea aa = AffectedArea.getPassiveAA(chr, HEXA_CHAIN_LIGHTNING_TILE, slv);
            aa.setPosition(mob.getPosition());
            aa.setRect(aa.getRectAround(si.getFirstRect()));
            aa.setDelay((short) 3);
            chr.getField().spawnAffectedArea(aa);
        }
        chr.addSkillCoolTime(HEXA_CHAIN_LIGHTNING_TILE, 7000);
    }

    private static final int FREEZING_CRUSH_MAX_STACKS = 5; // hardcode-ok: Freezing Crush's String.wz text, s -15 / v -75 at 5
    private static final int FREEZING_CRUSH_SLOW_PER_STACK = -15; // hardcode-ok: Skill.wz s of every ice skill

    /** Ice skills (Skill.wz elemAttr "i") and Absolute Zero Aura, whose node has no elemAttr, add stacks. */
    static boolean addsFreezingStacks(String elemAttr, int skillID) {
        return skillID == ABSOLUTE_ZERO_AURA || (elemAttr != null && elemAttr.contains("i")) || ELEM_ATTR2_ICE.contains(skillID);
    }

    /** Skills with elemAttr2 "i": the dat cache keeps only elemAttr, so they come from resources/data/skill-elemattr2-ice.tsv. */
    private static final Set<Integer> ELEM_ATTR2_ICE = loadElemAttr2Ice();

    private static Set<Integer> loadElemAttr2Ice() {
        Set<Integer> ids = new HashSet<>();
        try {
            for (String line : Files.readAllLines(Path.of(ServerConstants.RESOURCES_DIR, "data", "skill-elemattr2-ice.tsv"),
                    StandardCharsets.UTF_8)) {
                if (!line.isBlank() && !line.startsWith("#")) {
                    ids.add(Integer.parseInt(line.split("	")[0].trim()));
                }
            }
        } catch (IOException | RuntimeException e) {
            LogManager.getLogger(IceLightning.class).error("Could not read skill-elemattr2-ice.tsv", e);
        }
        return ids;
    }

    /** The stack count after a hit: ice adds (up to max), lightning takes one off and leaves an unfrozen enemy alone. */
    static int freezingStacksAfterHit(int stacks, boolean ice, int iceStacks, int max) {
        if (ice) {
            return Math.min(max, stacks + iceStacks);
        }
        return Math.max(0, stacks - 1);
    }

    /** 5, or Glacial Fury's x (8) while it is on: GlacialFury's n is the max Freeze stacks. */
    static int maxFreezingStacks(TemporaryStatManager tsm) {
        if (tsm != null && tsm.hasStat(GlacialFury)) {
            return Math.max(FREEZING_CRUSH_MAX_STACKS, tsm.getOption(GlacialFury).nOption);
        }
        return FREEZING_CRUSH_MAX_STACKS;
    }

    private static void removeFreezingStacks(MobTemporaryStat mts) {
        if (mts.hasCurrentMobStat(MobStat.ArcMage2Stack)) {
            mts.removeMobStat(MobStat.ArcMage2Stack);
        }
        mts.removeMobStat(MobStat.Speed);
    }

    void applyFreezingCrushOnMob(AttackInfo attackInfo, int skillID) {
        if (!chr.hasSkill(FREEZING_CRUSH)) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(skillID);
        int slv = chr.getSkillLevel(skillID);
        if (si != null && (addsFreezingStacks(si.getElemAttr(), skillID) || si.getElemAttr().contains("l"))) {
            boolean isIceSkill = addsFreezingStacks(si.getElemAttr(), skillID);
            // the freeze time sits in subTime when the skill's time is its own duration (Elquines, Frozen Orb, Frost Ark, Spirit of Snow)
            int subSec = si.getValue(subTime, slv);
            int freezeTime = subSec > 0 ? subSec : si.getValue(time, slv);
            // Spirit of Snow adds its z (3) stacks only against a single target
            int iceStacks = skillID == SPIRIT_OF_SNOW && attackInfo.mobAttackInfo.size() == 1
                    ? Math.max(1, si.getValue(z, slv)) : 1;
            int maxStacks = maxFreezingStacks(chr.getTemporaryStatManager());
            List<Integer> cryoShockTargets = new ArrayList<>();
            for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                if (mob == null) {
                    continue;
                }
                MobTemporaryStat mts = mob.getTemporaryStat();

                int counter = 0;
                if (mts.hasCurrentMobStat(MobStat.Speed)) {
                    counter = mts.getCurrentOptionsByMobStat(MobStat.Speed).mOption;
                    if (counter >= maxStacks && !isIceSkill && chr.hasSkill(CRYO_SHOCK)) {
                        // Cryo Shock: a lightning hit on a fully frozen enemy shatters the stacks
                        removeFreezingStacks(mts);
                        cryoShockTargets.add(mob.getObjectId());
                        continue;
                    }
                }
                if (counter == 0 && !isIceSkill) {
                    continue; // lightning on an unfrozen enemy does nothing
                }
                int next = freezingStacksAfterHit(counter, isIceSkill, iceStacks, maxStacks);
                if (next == 0) {
                    removeFreezingStacks(mts);
                    continue;
                }
                // the 272 client draws Skill.wz 2200011/mob/<n-1> and tints the mob by ArcMage2Stack's n (0x143ffe400, 0x144005d50)
                Option stack = new Option();
                stack.rOption = FREEZING_CRUSH;
                stack.tOption = freezeTime;
                stack.nOption = next;
                mts.addStatOptions(MobStat.ArcMage2Stack, stack);
                Option o1 = new Option();
                o1.rOption = COLD_BEAM;
                o1.tOption = freezeTime;
                o1.nOption = FREEZING_CRUSH_SLOW_PER_STACK * next;
                o1.mOption = next;
                mts.addStatOptionsAndBroadcast(chr, MobStat.Speed, o1);
            }
            if (!cryoShockTargets.isEmpty() && skillID != CRYO_SHOCK) {
                chr.write(UserLocal.userBonusAttackRequest(CRYO_SHOCK, cryoShockTargets));
            }
        }
    }

    @Override
    public int getFinalAttackSkill() {
        if (chr.hasSkill(HEXA_BLIZZARD)) {
            SkillInfo hsi = SkillData.getSkillInfoById(HEXA_BLIZZARD_FA);
            return hsi != null && Util.succeedProp(hsi.getValue(prop, chr.getSkillLevel(HEXA_BLIZZARD))) ? HEXA_BLIZZARD_FA : 0;
        }
        SkillInfo si = SkillData.getSkillInfoById(BLIZZARD_FA);
        if (chr.getSkill(BLIZZARD) != null && chr.hasSkillOnCooldown(BLIZZARD)) {
            int slv = chr.getSkill(BLIZZARD).getCurrentLevel();

            // [IceLightning] Custom Skill Change
            if (SkillChangeConstants.BYPASS_PROC_ON_BLIZZARD_FA || Util.succeedProp(si.getValue(prop, slv))) {
                return BLIZZARD_FA;
            }
        }
        return super.getFinalAttackSkill();
    }

    // Skill related methods -------------------------------------------------------------------------------------------

    /** 272 0x1459956e0, after the skill use request's option: the caster's position and facing, then the bolt spots (0x145996030). */
    public record BoltBarrageCast(Position casterPosition, boolean left, List<Position> bolts) {

        /** @return null when the bolt count is below 1 or above maxBolts */
        public static BoltBarrageCast decode(InPacket inPacket, int maxBolts) {
            Position casterPosition = inPacket.decodePosition();
            boolean left = inPacket.decodeByte() != 0;
            int count = inPacket.decodeInt();
            if (count < 1 || count > maxBolts) {
                return null;
            }
            List<Position> bolts = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                bolts.add(inPacket.decodePositionInt());
            }
            return new BoltBarrageCast(casterPosition, left, bolts);
        }
    }

    /** The cast's bolts, at most Skill.wz w of Bolt Barrage (v272 40002.img 400021030: w 8, 'Conjure #w lightning bolts'). */
    public static AffectedArea castBoltBarrage(Char chr, int slv, InPacket inPacket) {
        SkillInfo si = SkillData.getSkillInfoById(BOLT_BARRAGE);
        int maxBolts = si == null ? 0 : si.getValue(w, slv);
        BoltBarrageCast cast = BoltBarrageCast.decode(inPacket, maxBolts);
        if (cast == null) {
            log.warn("{} cast Bolt Barrage with a bolt count outside 1..{}", chr.getName(), maxBolts);
            return null;
        }
        return spawnBoltBarrage(chr, slv, cast);
    }

    /**
     * A bolt's hit lands only through a live Bolt Barrage area of the attacker that holds that bolt's skill, once per
     * strike of the area.
     */
    public static boolean takesBoltHit(Char chr, AttackInfo attackInfo) {
        Field field = chr.getField();
        AffectedArea aa = field == null ? null : field.getLifeByObjectID(AffectedArea.class, attackInfo.affectedAreaObjId);
        if (aa == null || aa.getCharID() != chr.getId() || aa.getSkillID() != BOLT_BARRAGE_TILE
                || aa.getStrikes().stream().noneMatch(strike -> strike.skillId() == attackInfo.skillId)) {
            return false;
        }
        return aa.takeStrikeHit();
    }

    @Override
    public void keepLandingHits(AttackInfo attackInfo) {
        super.keepLandingHits(attackInfo);
        keepBoltHits(chr, attackInfo);
    }

    static void keepBoltHits(Char chr, AttackInfo attackInfo) {
        if (attackInfo.skillId != BOLT_BARRAGE_TILE && attackInfo.skillId != BOLT_BARRAGE_TILE_2) {
            return;
        }
        if (!takesBoltHit(chr, attackInfo)) {
            log.warn("{} sent a Bolt Barrage hit ({}) without a strike left in area {}", chr.getName(),
                    attackInfo.skillId, attackInfo.affectedAreaObjId);
            attackInfo.mobAttackInfo = new ArrayList<>();
        }
    }

    /**
     * One area holding every bolt: the client strikes each bolt's rect in turn (0x14185a3f0) while the area lasts, so
     * the area lasts until one step after the last bolt.
     */
    public static AffectedArea spawnBoltBarrage(Char chr, int slv, BoltBarrageCast cast) {
        Field field = chr.getField();
        List<Position> bolts = cast.bolts();
        if (bolts.isEmpty()) {
            return null;
        }
        Position bossPos = SkillChangeConstants.BOLT_BARRAGE_STICK_TO_BOSS ? boltBarrageBoss(field, cast) : null;
        List<Position> spots = new ArrayList<>(bolts.size());
        for (Position position : bolts) {
            if (bossPos != null && ((!cast.left() && position.getX() > bossPos.getX()) || (cast.left() && bossPos.getX() > position.getX()))) {
                position = new Position(bossPos.getX(), position.getY());
            }
            spots.add(position);
        }
        AffectedArea aa = AffectedArea.getPassiveAA(chr, BOLT_BARRAGE_TILE, slv, cast.casterPosition());
        int step = boltStepMs(slv);
        List<AreaStrike> strikes = boltStrikes(slv, spots, step);
        aa.setStrikes(strikes);
        aa.setRect(strikeBounds(strikes));
        aa.setDuration(step * (strikes.size() + 1));
        field.spawnAffectedArea(aa);
        return aa;
    }

    private static int boltStepMs(int slv) {
        SkillInfo tile = SkillData.getSkillInfoById(BOLT_BARRAGE_TILE);
        return tile == null ? 0 : tile.getValue(subTime, slv);
    }

    private static List<AreaStrike> boltStrikes(int slv, List<Position> spots, int step) {
        SkillInfo tile = SkillData.getSkillInfoById(BOLT_BARRAGE_TILE);
        Rect wzRect = tile == null ? null : tile.getFirstRect();
        List<AreaStrike> strikes = new ArrayList<>(spots.size());
        for (Position spot : spots) {
            Rect rect = wzRect == null ? new Rect(spot.getX(), spot.getY(), spot.getX(), spot.getY()) : spot.getRectAround(wzRect);
            strikes.add(new AreaStrike(strikes.size() + 1, BOLT_BARRAGE_TILE, slv, spot, rect, step, step));
        }
        return strikes;
    }

    private static Rect strikeBounds(List<AreaStrike> strikes) {
        Rect first = strikes.get(0).rect();
        int left = first.getLeft(), top = first.getTop(), right = first.getRight(), bottom = first.getBottom();
        for (AreaStrike strike : strikes) {
            Rect rect = strike.rect();
            left = Math.min(left, rect.getLeft());
            top = Math.min(top, rect.getTop());
            right = Math.max(right, rect.getRight());
            bottom = Math.max(bottom, rect.getBottom());
        }
        return new Rect(left, top, right, bottom);
    }

    private static Position boltBarrageBoss(Field field, BoltBarrageCast cast) {
        Position chrPos = cast.casterPosition();
        Position lastPos = cast.bolts().get(cast.bolts().size() - 1);
        Rect rect = cast.left()
                ? new Rect(new Position(lastPos.getX(), lastPos.getY() - BOLT_BARRAGE_BOSS_HEIGHT), chrPos)
                : new Rect(new Position(chrPos.getX(), chrPos.getY() - BOLT_BARRAGE_BOSS_HEIGHT), lastPos);
        Mob boss = field.getMobs().stream().filter(m -> m.isBoss() && rect.hasPositionInside(m.getPosition()))
                .max(Comparator.comparingLong(Mob::getHp)).orElse(null);
        return boss == null ? null : boss.getPosition();
    }

    /** The client draws the ark and sends its shock blasts (USER_AREA_DOT_ATTACK) only on an affected area of Frost Ark (272 0x14189bdd0, 0x145b46700). */
    public static AffectedArea spawnFrostArk(Char chr, int slv) {
        AffectedArea aa = AffectedArea.getPassiveAA(chr, FROST_ARK, slv);
        SkillInfo si = SkillData.getSkillInfoById(FROST_ARK);
        if (si != null) {
            aa.setDuration((int) TimeUnit.SECONDS.toMillis(si.getValue(time, slv)));
        }
        chr.getField().spawnAffectedAreaAndRemoveOld(aa);
        return aa;
    }

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        Skill skill = chr.getSkill(skillId);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Field field = chr.getField();
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        switch (skillId) {
            case GLACIAL_FURY:
                if (si != null) {
                    // max Freeze stacks x, Ice Magic ATT y per stack while it lasts (the client stat GlacialFury)
                    tsm.putCharacterStatValue(GlacialFury, new Option(si.getValue(x, slv), skillId,
                            si.getValue(time, slv)));
                }
                break;
            case ELEMENTAL_ADAPTATION_IL:
                o1.nOption = 1;
                o1.rOption = skillId;
                tsm.putCharacterStatValue(AntiMagicShell, o1);
                break;
            case THUNDER_STORM:
            case HEXA_THUNDER_STORM:
            case THUNDER_SPHERE_STAY:
            case HEXA_THUNDER_SPHERE_STAY: {
                // the moving sphere and the one left in place replace each other
                boolean hexa = skillId == HEXA_THUNDER_STORM || skillId == HEXA_THUNDER_SPHERE_STAY;
                boolean stay = skillId == THUNDER_SPHERE_STAY || skillId == HEXA_THUNDER_SPHERE_STAY;
                int other = hexa ? (stay ? HEXA_THUNDER_STORM : HEXA_THUNDER_SPHERE_STAY) : (stay ? THUNDER_STORM : THUNDER_SPHERE_STAY);
                tsm.removeStatsBySkill(other);
                field.removeSummon(other, chr.getId());
                Summon sphere = Summon.getSummonBy(chr, skillId, slv);
                if (stay) {
                    sphere.setMoveAbility(MoveAbility.Stop);
                }
                field.spawnSummonAndRemoveOld(sphere);
                break;
            }
            case ABSOLUTE_ZERO_AURA:
                if (tsm.hasStat(IceAura) && tsm.getOption(IceAura).xOption == chr.getId()) {
                    tsm.removeStatsBySkill(skillId);
                } else {
                    o1.nOption = slv;
                    o1.rOption = skillId;
                    o1.xOption = chr.getId();
                    o1.bOption = 0; // isPartyMember
                    tsm.putCharacterStatValue(IceAura, o1);

                    if (si.getValue(SkillStat.x, slv) > 0) {
                        o2.nOption = si.getValue(SkillStat.x, slv);
                        o2.rOption = skillId;
                        tsm.putCharacterStatValue(IndieStance, o2);
                    }
                    o4.nOption = si.getValue(z, slv);
                    o4.rOption = skillId;
                    tsm.putCharacterStatValue(IndieAsrR, o4);
                    // v271: elemental resistance is w (v265 used z for both)
                    Option o5 = new Option();
                    o5.nOption = si.getValue(SkillStat.w, slv) > 0 ? si.getValue(SkillStat.w, slv) : o4.nOption;
                    o5.rOption = skillId;
                    tsm.putCharacterStatValue(IndieTerR, o5);
                }
                break;
            case FROST_ARK:
                spawnFrostArk(chr, slv);
                break;
            case SPIRIT_OF_SNOW:
                Summon summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setMoveAbility(MoveAbility.Stop);
                field.spawnSummonAndRemoveOld(summon);
                break;
            case BOLT_BARRAGE:
                castBoltBarrage(chr, slv, inPacket);
                break;
        }
        tsm.sendSetStatPacket();
    }

    public void handleRemoveJupiterThunder(int shocksRemaining) {
        var finalCdR = shocksRemaining * (chr.getSkillStatValueD(t, JUPITER_THUNDER) * 1000);
        chr.reduceSkillCoolTime(JUPITER_THUNDER, (int) finalCdR);
    }

    public void doIceAura() {
        if (chr.hasSkillOnCooldown(-ABSOLUTE_ZERO_AURA) || !chr.getTemporaryStatManager().hasStat(IceAura)) {
            return;
        }

        var si = SkillData.getSkillInfoById(ABSOLUTE_ZERO_AURA);
        var slv = chr.getSkillLevel(ABSOLUTE_ZERO_AURA);
        Rect rect = chr.getRectAround(si.getFirstRect());
        for (Mob mob : chr.getField().getMobsInRect(rect).stream().limit(15).collect(Collectors.toList())) {
            applyIceAuraOnMob(mob, si, slv);
        }
        chr.addSkillCoolTime(-ABSOLUTE_ZERO_AURA, 3000);
    }

    public void applyIceAuraOnMob(Mob mob, SkillInfo si, int slv) {
        Option o = new Option();
        var mts = mob.getTemporaryStat();

        if (!mob.isBoss()) {
            o.nOption = 1;
            o.rOption = IceLightning.ICE_STRIKE; // for Blue effect
            o.tOption = si.getValue(time, slv);
            mts.addStatOptionsAndBroadcast(chr, MobStat.Freeze, o);
        }
    }

    // Hit related methods ---------------------------------------------------------------------------------------------
}
