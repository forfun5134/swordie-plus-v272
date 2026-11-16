package net.swordie.ms.client.jobs.adventurer;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.debuff.DebuffInfo;
import net.swordie.ms.client.character.skills.debuff.DebuffUtil;
import net.swordie.ms.client.character.skills.info.*;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;
import java.util.concurrent.TimeUnit;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Kinesis after the v270 Redux: MP instead of Psychic Points, no psychic grab/lock or psychic areas (the v271 client
 * has no psychic-lock or psychic-area attack writers), Ultimate skills on cooldowns that Breakthrough shortens, and
 * Kinetic Combo as a second atom.
 */
public class Kinesis extends Job {
    private static final Logger log = LogManager.getLogger(Kinesis.class);

    public static final int RETURN_KINESIS = 140001290;
    public static final int PSYCHIC_ATTACK = 140001289;

    public static final int PSYCHIC_FORCE = 142001000;
    public static final int PSYCHIC_FORCE_DOWN = 142001001;
    public static final int ESP_BOOSTER = 142001002;
    public static final int KINETIC_STEP = 142001003;

    public static final int ULTIMATE_PRESSURE = 142100001;
    public static final int PSYCHIC_RISE = 142101000;
    public static final int PSYCHIC_SPRINT = 142101002;

    public static final int KINETIC_COMBO = 142110006;
    public static final int PSYCHIC_FALL = 142111000;
    public static final int ULTIMATE_OPENING = 142111001;
    public static final int ULTIMATE_OPENING_FIELD = 142111002;
    public static final int ULTIMATE_OPENING_TRAIN = 142111003;
    public static final int KINETIC_JAUNT = 142111005;
    public static final int WARP = 142111007;

    public static final int CONCENTRATION = 142120008;
    public static final int PSYCHIC_SMASH = 142121000;
    public static final int ULTIMATE_GAMBIT = 142121001;
    public static final int ULTIMATE_CHECK = 142121002;
    public static final int BREAKTHROUGH = 142121003;
    public static final int PRESIDENTS_ORDERS = 142121004;
    public static final int CLEAR_MIND = 142121005;
    public static final int MENTAL_TEMPEST = 142121041;
    public static final int MENTAL_OVERDRIVE = 142121042;
    public static final int MENTAL_SHOCK = 142121043;

    public static final int HEXA_ULTIMATE_PRESSURE = 142140001;
    public static final int HEXA_KINETIC_COMBO = 142140008;
    public static final int HEXA_PSYCHIC_SMASH = 142141000;
    public static final int HEXA_ULTIMATE_CHECK = 142141002;
    public static final int HEXA_ULTIMATE_OPENING = 142141003;
    public static final int HEXA_ULTIMATE_GAMBIT = 142141007;
    public static final int FROM_ANOTHER_REALM = 142141500;
    public static final int FRACTAL_HORIZON = 142141502;

    // V
    public static final int PSYCHIC_SHOCKWAVE = 400021158;
    public static final int PSYCHIC_NOVA = 400021159;
    public static final int ULTIMATE_CHECKMATE = 400021161;
    public static final int PSYCHIC_CASTLE = 400021163;

    /** Gone since the v270 rework; still the lower bound of a Luminous range in SkillHandler. */
    public static final int MIND_OVER_MATTER = 400021048;

    private static final int DIRECT_SKILL_LIST = 1;
    private static final int ULTIMATE_SKILL_LIST = 2;
    private static final int PRESSURE_TRIGGER_LIST = 2;
    private static final int BREAKTHROUGH_ULTIMATE_LIST = 1;
    /** GMS shows Concentration's MP absorb at level 1 whatever the skill's level. */
    private static final int CONCENTRATION_EFFECT_LEVEL = 1;
    private static final int PERCENT = 100;
    private static final int COMBO_RANGE = 480;
    private static final int COMBO_RAND_ROTATE = 360;
    private static final int PRESSURE_RANGE = 600;
    /** The hits the client sends per micro black hole (3 + 3 attack packets). */
    private static final int PRESSURE_HITS = 6;
    public static final int TRAINING_ROOM_1_FIELD = 331001110;
    public static final int PAWN_CHESS_PIECE = 1353200;
    private static final int CREATION_LEVEL = 10;
    private static final int CREATION_STAT = 4;
    private static final int CREATION_INT = 52;
    private static final int CREATION_HP = 374;
    private static final int CREATION_MP = 113;

    private long breakthroughEnd;
    private boolean comboLogged;
    /** Warp's Condensed Psychokinesis charges (data: v max, one back every s ms); the client stat KinesisTeleport. */
    private int warpCharges = -1;
    private java.util.concurrent.ScheduledFuture warpRecharge;

    public Kinesis(Char chr) {
        super(chr);
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isKinesis(id);
    }

    private static List<Integer> skillList(int skillId, int number) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        return si == null ? Collections.emptyList() : si.getSkillList(number);
    }

    private int getWarpMax() {
        int slv = chr.getSkillLevel(WARP);
        SkillInfo si = SkillData.getSkillInfoById(WARP);
        return slv <= 0 || si == null ? 0 : Math.max(1, si.getValue(v, slv));
    }

    private void loadWarpCharges(TemporaryStatManager tsm, int max) {
        if (warpCharges < 0) {
            warpCharges = tsm.hasStat(KinesisTeleport) ? tsm.getOption(KinesisTeleport).nOption : max;
        }
    }

    private void putWarpCharges(TemporaryStatManager tsm) {
        tsm.putCharacterStatValue(KinesisTeleport, new Option(warpCharges, WARP, 0));
    }

    private void scheduleWarpRecharge() {
        if (warpRecharge != null && !warpRecharge.isDone()) {
            return;
        }
        int slv = chr.getSkillLevel(WARP);
        SkillInfo si = SkillData.getSkillInfoById(WARP);
        if (slv <= 0 || si == null) {
            return;
        }
        long ms = Math.max(1000, si.getValue(s, slv));
        warpRecharge = net.swordie.ms.handlers.executors.EventManager.addEvent(() -> {
            warpRecharge = null;
            int max = getWarpMax();
            if (chr.getClient() == null || max <= 0) {
                return;
            }
            warpCharges = Math.min(max, warpCharges + 1);
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            putWarpCharges(tsm);
            tsm.sendSetStatPacket();
            if (warpCharges < max) {
                scheduleWarpRecharge();
            }
        }, ms);
    }

    @Override
    public void onWarp(net.swordie.ms.world.field.Field oldField, net.swordie.ms.world.field.Field newField) {
        super.onWarp(oldField, newField);
        int max = getWarpMax();
        if (newField == null || max <= 0 || !isHandlerOfJob(chr.getJob())) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        loadWarpCharges(tsm, max);
        if (warpCharges > 0 && !tsm.hasStat(KinesisTeleport)) {
            putWarpCharges(tsm);
            tsm.sendSetStatPacket();
        }
        if (warpCharges < max) {
            scheduleWarpRecharge();
        }
    }

    @Override
    public void fillStacksOnWaitingRoomEntry() {
        super.fillStacksOnWaitingRoomEntry();
        int max = getWarpMax();
        if (max <= 0) {
            return;
        }
        if (warpRecharge != null) {
            warpRecharge.cancel(false);
            warpRecharge = null;
        }
        warpCharges = max;
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        putWarpCharges(tsm);
        tsm.sendSetStatPacket();
    }

    @Override
    public void stopTimers() {
        if (warpRecharge != null) {
            warpRecharge.cancel(false);
            warpRecharge = null;
        }
        super.stopTimers();
    }

    private boolean inBreakthrough() {
        return breakthroughEnd > System.currentTimeMillis();
    }

    // Attack related methods ------------------------------------------------------------------------------------------

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        Char chr = c.getChr();
        int skillID = attackInfo.skillId;
        boolean hasHitMobs = attackInfo.mobAttackInfo.size() > 0;
        if (hasHitMobs) {
            pressure(skillID);
            concentration(attackInfo);
            kineticCombo(attackInfo);
        }
        Option o1 = new Option();
        Option o2 = new Option();
        switch (skillID) {
            case PSYCHIC_SMASH:
            case HEXA_PSYCHIC_SMASH: {
                SkillInfo si = SkillData.getSkillInfoById(skillID);
                int slv = Math.max(1, attackInfo.slv);
                if (si == null || !hasHitMobs) {
                    break;
                }
                // Defense -x%, Speed -y% for time sec
                o1.nOption = -si.getValue(x, slv);
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);
                o2.nOption = -si.getValue(y, slv);
                o2.rOption = skillID;
                o2.tOption = si.getValue(time, slv);
                DebuffUtil.applyDebuffOnMobs(chr, Map.of(MobStat.PDR, o1, MobStat.MDR, o1, MobStat.Speed, o2),
                        attackInfo.getMobIds());
                break;
            }
            case MENTAL_SHOCK: {
                SkillInfo si = SkillData.getSkillInfoById(skillID);
                if (si == null || !hasHitMobs) {
                    break;
                }
                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, Math.max(1, attackInfo.slv));
                DebuffUtil.applyDebuffOnMobs(chr, MobStat.Stun, o1, attackInfo.getMobIds(), new DebuffInfo(true));
                break;
            }
        }
        super.handleAttack(c, attackInfo);
    }

    /**
     * Concentration: an attack that lands has prop% to absorb x% of Max MP (y% when it hits a boss), shown with the
     * skill's effect.
     */
    private void concentration(AttackInfo attackInfo) {
        int slv = chr.getSkillLevel(CONCENTRATION);
        SkillInfo si = SkillData.getSkillInfoById(CONCENTRATION);
        if (slv <= 0 || si == null || chr.getField() == null || !Util.succeedProp(si.getValue(prop, slv))) {
            return;
        }
        boolean bossHit = attackInfo.mobAttackInfo.stream().anyMatch(mai -> mai.mob != null && mai.mob.isBoss());
        int rate = si.getValue(bossHit ? y : x, slv);
        chr.healMP((int) ((long) chr.getMaxMP() * rate / PERCENT));
        Effect effect = Effect.skillUse(CONCENTRATION, chr.getLevel(), CONCENTRATION_EFFECT_LEVEL, 0);
        chr.write(UserPacket.effect(effect));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), effect), chr);
    }

    /**
     * Kinetic Combo: a direct attack of its skillList creates x energy bombs at prop% (its skillList2, the Ultimates:
     * y%), boss with the highest HP first, only while a monster the attack hit is still standing. The v271 data gives
     * the skill a SecondAtom node instead of the v265 force atom.
     */
    private void kineticCombo(AttackInfo attackInfo) {
        int skillId = attackInfo.skillId;
        boolean ultimate = skillList(KINETIC_COMBO, ULTIMATE_SKILL_LIST).contains(skillId);
        if (!ultimate && !skillList(KINETIC_COMBO, DIRECT_SKILL_LIST).contains(skillId)) {
            return;
        }
        Set<Integer> dying = new HashSet<>();
        boolean hitSurvivor = false;
        for (var mai : attackInfo.mobAttackInfo) {
            if (mai.mobDies) {
                dying.add(mai.mobId);
            } else if (mai.mob != null && mai.mob.getHp() > 0) {
                hitSurvivor = true;
            }
        }
        if (!hitSurvivor) {
            return;
        }
        int comboId = chr.getSkillLevel(HEXA_KINETIC_COMBO) > 0 ? HEXA_KINETIC_COMBO : KINETIC_COMBO;
        int slv = chr.getSkillLevel(comboId);
        SkillInfo si = SkillData.getSkillInfoById(comboId);
        if (slv <= 0 || si == null || chr.getField() == null) {
            return;
        }
        if (si.getSecondAtomInfos().isEmpty()) {
            if (!comboLogged) {
                comboLogged = true;
                log.debug("[Kinesis] Kinetic Combo " + comboId + " has no SecondAtom data");
            }
            return;
        }
        int chance = ultimate ? si.getValue(y, slv) : si.getValue(prop, slv);
        if (!Util.succeedProp(chance)) {
            return;
        }
        Rect rect = chr.getRectAround(new Rect(-COMBO_RANGE, -COMBO_RANGE, COMBO_RANGE, COMBO_RANGE));
        List<Mob> mobs = new ArrayList<>(chr.getField().getMobsInRect(rect));
        mobs.removeIf(m -> dying.contains(m.getObjectId()) || m.getHp() <= 0);
        if (mobs.isEmpty()) {
            return;
        }
        mobs.sort(Comparator.comparing((Mob m) -> !m.isBoss()).thenComparing(m -> -m.getHp()));
        SecondAtomInfo sai = si.getSecondAtomInfos().get(0);
        int count = Math.max(1, si.getValue(x, slv));
        int maxCreateDelay = si.getValue(z, slv);
        Rect spawnBox = si.getFirstRect();
        Position center = chr.getPosition();
        Mob target = mobs.get(0);
        List<SecondAtom> atoms = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int createDelay = Util.getRandom(0, maxCreateDelay);
            int rotate = Util.getRandom(-COMBO_RAND_ROTATE / 2, COMBO_RAND_ROTATE / 2);
            Position pos = spawnBox == null ? center : new Position(
                    center.getX() + Util.getRandom(spawnBox.getLeft(), spawnBox.getRight()),
                    center.getY() + Util.getRandom(spawnBox.getTop(), spawnBox.getBottom()));
            atoms.add(new SecondAtom(chr.getNewSecondAtomKey(), sai.getDataIndex(), i, chr.getId(), target.getObjectId(),
                    comboId, createDelay, createDelay + sai.getEnableDelay(), rotate, sai.getExpire(), rotate,
                    sai.getAttackableCount(), pos, sai.getCustomList()).withoutGroup());
        }
        chr.spawnSecondAtoms(atoms);
        chr.write(UserPacket.effect(Effect.skillUse(comboId, chr.getLevel(), slv, 0)));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillUse(comboId, chr.getLevel(), slv, 0)), chr);
    }

    /**
     * Ultimate: Pressure (HEXA 142140001 over 142100001): an attack of its skillList2 that lands has prop% to open a
     * micro black hole at the boss with the highest Max HP in range (else the mob with the most), cooldown cooltime
     * sec (unleashCooltime in Breakthrough). Like Sea Serpent, the server registers it as the client's extra skill;
     * its hits come back as the Pressure attack.
     */
    private void pressure(int skillId) {
        if (!skillList(ULTIMATE_PRESSURE, PRESSURE_TRIGGER_LIST).contains(skillId) || chr.getField() == null) {
            return;
        }
        int pressureId = chr.getSkillLevel(HEXA_ULTIMATE_PRESSURE) > 0 ? HEXA_ULTIMATE_PRESSURE : ULTIMATE_PRESSURE;
        int slv = chr.getSkillLevel(pressureId);
        SkillInfo si = SkillData.getSkillInfoById(pressureId);
        if (slv <= 0 || si == null || chr.hasSkillOnCooldown(pressureId)
                || !Util.succeedProp(si.getValue(prop, slv))) {
            return;
        }
        Rect rect = chr.getRectAround(new Rect(-PRESSURE_RANGE, -PRESSURE_RANGE, PRESSURE_RANGE, PRESSURE_RANGE));
        Mob target = chr.getField().getMobsInRect(rect).stream()
                .max(Comparator.comparing(Mob::isBoss).thenComparing(Mob::getMaxHp)).orElse(null);
        if (target == null) {
            return;
        }
        int unleash = inBreakthrough() ? si.getValue(unleashCooltime, slv) : 0;
        int cd = unleash > 0 ? unleash : Math.max(1, si.getValue(cooltime, slv));
        chr.write(FieldPacket.registerExtraSkill(pressureId,
                new ExtraSkillInfo(pressureId, target.getPosition(), chr.isLeft(), 0, PRESSURE_HITS)));
        chr.addSkillCoolTime(pressureId, cd * 1000);
    }

    // Skill related methods -------------------------------------------------------------------------------------------

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null) {
            return;
        }
        Option o1 = new Option();
        switch (skillId) {
            case ESP_BOOSTER:
                o1.nOption = si.getValue(indieBooster, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieBooster, o1);
                break;
            case KINETIC_JAUNT:
                // ends on the key-down cancel; w (30) as a safety limit [U: meaning of u/v/w]
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = Math.max(1, si.getValue(w, slv));
                tsm.putCharacterStatValue(NewFlying, o1);
                break;
            case MENTAL_OVERDRIVE:
                o1.nOption = si.getValue(indieDamR, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
            case MENTAL_TEMPEST: {
                // invincible for ndTime ms (data: 10 s)
                int ms = si.getValue(ndTime, slv);
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = ms > 0 ? ms : 10000;
                o1.setInMillis(true);
                tsm.putCharacterStatValue(IndieNotDamaged, o1, true); // GMS: the indie stat
                break;
            }
            case PSYCHIC_CASTLE:
                tsm.putCharacterStatValue(KinesisPsychicBoard, new Option(1, skillId, si.getValue(time, slv)));
                break;
            case WARP:
                loadWarpCharges(tsm, Math.max(1, si.getValue(v, slv)));
                warpCharges = Math.max(0, warpCharges - 1);
                if (warpCharges == 0) {
                    tsm.removeStat(KinesisTeleport, false);
                } else {
                    putWarpCharges(tsm);
                }
                scheduleWarpRecharge();
                break;
            case BREAKTHROUGH:
                // Ultimates come off cooldown now and use their unleash cooldown while it lasts; the client applies
                // the Ultimate final damage itself. No named v271 stat: the icon rides on IndieBuffIcon.
                breakthroughEnd = System.currentTimeMillis() + si.getValue(time, slv) * 1000L;
                tsm.putCharacterStatValue(IndieBuffIcon, new Option(1, skillId, si.getValue(time, slv)));
                for (int id : si.getSkillList(BREAKTHROUGH_ULTIMATE_LIST)) {
                    if (unleashCooltimeSec(id, chr.getSkillLevel(id)) > 0) {
                        chr.resetSkillCoolTime(id);
                    }
                }
                break;
        }
        tsm.sendSetStatPacket();
    }

    /** Pressure's hits come after the cooldown was paid when the black hole opened. */
    @Override
    public BypassCooldownCheckType canBypassCooldownCheck(int skillId, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (source.isAttackRequest() && (skillId == ULTIMATE_PRESSURE || skillId == HEXA_ULTIMATE_PRESSURE)) {
            return BypassCooldownCheckType.BypassCheckAndCooldown;
        }
        return super.canBypassCooldownCheck(skillId, attackInfo, sui, source);
    }

    @Override
    public int alterCooldownSkill(int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        int unleash = inBreakthrough() ? unleashCooltimeSec(skillId, slv) : 0;
        if (unleash > 0) {
            return (int) TimeUnit.SECONDS.toMillis(unleash);
        }
        return super.alterCooldownSkill(skillId, slv, attackInfo, sui, source);
    }

    /** Skill.wz unleashCooltime: the cooldown an Ultimate takes while Breakthrough lasts (0: not an Ultimate). */
    private static int unleashCooltimeSec(int skillId, int slv) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        return si == null ? 0 : si.getValue(unleashCooltime, Math.max(1, slv));
    }

    @Override
    public void handleCancelKeyDownSkill(Char chr, int skillID) {
        if (skillID == KINETIC_JAUNT) {
            var tsm = chr.getTemporaryStatManager();
            tsm.removeStatsBySkill(KINETIC_JAUNT);
            tsm.removeStat(IndieKeyDownTime);
            tsm.removeStat(KeyDownAreaMoving);
            return; // the cooldown starts at the cast
        }
        super.handleCancelKeyDownSkill(chr, skillID);
    }

    // Hit related methods ---------------------------------------------------------------------------------------------

    @Override
    public void handleHit(Client c, InPacket inPacket, HitInfo hitInfo) {
        super.handleHit(c, inPacket, hitInfo);
    }

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setLevel(CREATION_LEVEL);
        cs.setStr(CREATION_STAT);
        cs.setDex(CREATION_STAT);
        cs.setInt(CREATION_INT);
        cs.setLuk(CREATION_STAT);
        cs.setMaxHp(CREATION_HP);
        cs.setHp(CREATION_HP);
        cs.setMaxMp(CREATION_MP);
        cs.setMp(CREATION_MP);
        cs.setPosMap(TRAINING_ROOM_1_FIELD); // the tutorial: Kinesis's Hideout, Training Room 1 (it asks Classic or Express)
    }

    /**
     * A character made outside the tutorial (the bots, the test command) is already at its 1st job: the job, its
     * skills and SP, and the Pawn Chess Piece the tutorial gives when Jay switches the psy-limiter to Tier 1.
     */
    public static void startAtFirstJob(Char chr) {
        int job = JobConstants.JobEnum.KINESIS_1.getJobId();
        chr.getAvatarData().getCharacterStat().setJob(job);
        chr.getAvatarData().getAvatarLook().setJob(job);
        for (Skill skill : SkillData.getSkillsByJob((short) job)) {
            chr.addSkill(skill, true);
        }
        chr.setSpToCurrentJob(JobConstants.getJobAdvancementSpByTier(job, 1));
        Item piece = ItemData.getItemDeepCopy(PAWN_CHESS_PIECE);
        if (piece != null) {
            piece.setBagIndex(BodyPart.Shield.getVal());
            chr.getEquippedInventory().addItem(piece);
        }
    }
}
