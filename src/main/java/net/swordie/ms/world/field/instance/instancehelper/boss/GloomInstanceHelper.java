package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.ObstacleAtomCreateType;
import net.swordie.ms.enums.ObstacleAtomEnum;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.mob.skill.MobSkill;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.life.mob.skill.MobSkillModule;
import net.swordie.ms.world.field.obstacleatom.ObstacleAtomInfo;
import net.swordie.ms.connection.packet.field.GloomFieldPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import net.swordie.ms.world.field.fieldskill.FieldSkillInfo;
import net.swordie.ms.world.field.fieldskill.GloomTentacle;
import net.swordie.ms.world.field.fieldskill.GloomTerrorFlame;
import net.swordie.ms.util.Position;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Giant Monster Gloom (maplestorywiki.net, GMS):
 * <ul>
 *     <li>Terror Gauge: each player's gauge rises over time and faster when hit. When it's full that player falls into
 *     Terror (the client blacks out the screen) and illusions appear: Monstrous Illusions (10b / Chaos 30b HP) two at a
 *     time and Terrible Grasps in two waves (30b; invincible in Chaos). In Terror the gauge drains at a set rate (killing
 *     illusions doesn't speed it up); when it's empty the illusions vanish. It doesn't move while the player is dead.</li>
 *     <li>A player who empties their gauge alive glows for a while and lowers the gauges of party members nearby; one
 *     who dies in Terror leaves a grey aura that raises them.</li>
 *     <li>Tentacles and Terror Flame are field skills on GMS's timing (see the constants below).</li>
 * </ul>
 */
public class GloomInstanceHelper extends BossMechanicsHelper {

    private static final int MAX_GAUGE = 1000;
    // GMS gauge steps by Gloom's HP phase (70% and up, 40-70%, below 40%), per second and per hit taken
    private static final int[] PHASE_PERCENT = {70, 40};
    private static final int[] GAUGE_RISE = {5, 5, 6};
    private static final int[][] TERROR_DRAIN = {{50, 45, 35}, {45, 35, 35}};
    private static final int[][] HIT_RISE = {{20, 25, 30}, {25, 30, 30}};
    private static final int TERROR_HIT_RISE = 5;
    // Terror adds: two Monstrous Illusions at a time from fixed spots in the air, Terrible Grasps on the floor in two
    // waves; Chaos Grasps can't be hurt and leave on their own
    private static final int[][] ILLUSION_SPOTS = {{-635, -303}, {635, -303}, {-635, -540}, {635, -540},
            {-635, -780}, {635, -780}, {-424, -643}, {424, -643}};
    private static final int[] GRASP_X = {-620, -465, -310, -155, 0, 155, 310, 465, 620};
    private static final int GRASP_Y = -157;
    private static final int ILLUSIONS_PER_WAVE = 2;
    private static final int[] GRASPS_PER_WAVE = {3, 4};
    private static final long FIRST_ILLUSIONS_MS = 2_200;
    private static final long[] ILLUSION_EVERY_MS = {5_600, 6_200};
    private static final long[] GRASP_WAVE_MS = {3_300, 21_000};
    private static final long CHAOS_GRASP_LIFE_MS = 15_500;
    private static final long TERROR_SPAWN_CHECK_MS = 200;

    private final Map<Integer, Integer> gauges = new ConcurrentHashMap<>();
    private final Map<Integer, TerrorRun> terrors = new ConcurrentHashMap<>();
    private final Map<Integer, Long> graspExpiry = new ConcurrentHashMap<>();
    private final Set<Integer> diedInTerror = ConcurrentHashMap.newKeySet();
    // illusion object id -> the character it haunts
    private final Map<Integer, Integer> illusions = new ConcurrentHashMap<>();
    // character id -> until when its aura lasts (positive: calming glow, negative id key: grey aura)
    private final Map<Integer, Long> calmAura = new ConcurrentHashMap<>();
    private final Map<Integer, Long> greyAura = new ConcurrentHashMap<>();
    private static final long AURA_MS = 10_000;
    private static final int AURA_RANGE = 300;
    private static final int AURA_STEP = 15;
    private static final int MONSTROUS_ILLUSION_MOB = 8644653;
    private static final int TERRIBLE_GRASP_MOB = 8644654;
    private static final int MONSTROUS_ILLUSION_CHAOS_MOB = 8644656;
    private static final int TERRIBLE_GRASP_CHAOS_MOB = 8644657;

    private boolean isChaos() {
        return getInstance() != null && getInstance().getEnterFieldId() == BossConstants.GLOOM_HARD_FIELD;
    }

    @Override
    protected Set<Integer> getBossIds() {
        return Set.of(BossConstants.GLOOM, BossConstants.GLOOM_HARD);
    }

    // GMS (Normal and Chaos): no mob skills; field skill 100020 throws a tentacle at a player every ~10.8 s
    // (Normal lv2, Chaos lv4); every 55.7 s (Chaos 37 s) the two big tentacles (lv1 / lv3, three turns of two
    // patterns) sweep and the mob zone goes off, back on 36 s later; low on HP, Terror Flame (100022) every 6.6 s
    // (Chaos 5 s)
    private static final long SMALL_MS = 10_800, ZONE_BACK_MS = 36_000, SMALL_AFTER_EYE_MS = 11_000;
    private static final long[] BIG_MS = {55_700, 37_000};
    private static final long[] FLAME_MS = {6_600, 5_000};
    // the big tentacles are forced when her HP drops to these percents (Chaos has one more)
    private static final int[] FORCED_BIG_PERCENT = {70, 40, 15};
    private static final int NORMAL_FORCED_BIG = 2;
    private int forcedBig;
    // the eye opens this long after the big tentacles start (GMS: Normal 26.6 s, Chaos about 25.5 s); then the
    // area force (186 lv11, the energy gathers) and the laser beam (252 lv1) go off together
    private static final long[] EYE_OPEN_MS = {26_600, 25_500};
    private static final int EYE_WARNING_SKILL = 186, EYE_WARNING_LEVEL = 11, BEAM_SKILL = 252, BEAM_LEVEL = 1;
    // GMS, the same at every eye opening: the wind lasts 8420 ms, the beam starts 22 (x100 ms) later and lasts 7220
    // ms, and Gloom is forced into action 2
    static final int EYE_WIND_MS = 8420, BEAM_DELAY = 22, BEAM_MS = 7220, EYE_ACTION = 2;
    private static final int TENTACLE_NOTICE_TYPE = 250, TENTACLE_NOTICE_MS = 3000;
    private static final String TENTACLE_NOTICE =
            "Gloom is about to attack with its tentacles! If you can withstand it, the Eye of the Void will be exposed!";
    private static final int EYE_NOTICE_TYPE = 249, EYE_NOTICE_MS = 2000;
    private static final String EYE_NOTICE = "The energy in the area gathers around Gloom.";
    private long eyeOpenAt;
    // falling meteors (Out 838, create type 9): every ~2.1 s a few of them, a status on the one that hits
    private static final long METEOR_MS = 2_100;
    private static final int[] METEORS_MIN = {2, 3}, METEORS_MAX = {5, 6};
    private static final int METEOR_X_MIN = -616, METEOR_X_MAX = 621, METEOR_TOP_Y = -935, METEOR_FLOOR_Y = -157;
    private static final int METEOR_HITBOX = 36, METEOR_HP_PERCENT = 15, METEOR_LENGTH = 778;
    private static final int METEOR_DELAY_MIN = 100, METEOR_DELAY_MAX = 1400, METEOR_SPEED_MIN = 400, METEOR_SPEED_MAX = 700;
    private static final ObstacleAtomEnum[] METEOR_KINDS = {ObstacleAtomEnum.GloomBlind, ObstacleAtomEnum.GloomStun,
            ObstacleAtomEnum.GloomUndead};
    private static final int METEOR_STATUS_LEVEL = 1;
    private final AtomicInteger nextMeteorKey = new AtomicInteger(Util.getRandom(100_000, 400_000_000));
    // meteor key -> its kind's atom type, until it hits
    private final Map<Integer, Integer> meteors = new ConcurrentHashMap<>();
    private static final int FLAME_BELOW_PERCENT = 33; // a guess: GMS began at about a third
    // per big entry: duration, interval, angle, delay, z, object, x
    private static final String[][] BIG_A = {{"a1", "3", "-76", "790"}, {"a2", "4", "81", "-500"}};
    private static final String[][] BIG_B = {{"b1", "5", "75", "-610"}, {"b2", "6", "-81", "600"}};
    private long started, nextSmall, nextBig, zoneBackAt, nextFlame, lastBig;
    private int bigTurn;

    @Override
    protected void startMechanics() {
        every(1000, this::tickGauges);
        every(TERROR_SPAWN_CHECK_MS, this::terrorSpawns);
        every(1000, this::fieldSkillTick);
        every(METEOR_MS, this::dropMeteors);
        long now = System.currentTimeMillis();
        started = now;
        nextSmall = now + 10_500;
        nextBig = now + BIG_MS[isChaos() ? 1 : 0];
        zoneBackAt = now + 1500;
    }

    private void fieldSkillTick() {
        Mob boss = getBoss();
        Field field = getField();
        if (boss == null || field == null) {
            return;
        }
        long now = System.currentTimeMillis();
        int c = isChaos() ? 1 : 0;
        if (zoneBackAt > 0 && now >= zoneBackAt) {
            zoneBackAt = 0;
            boss.changeZoneId(1);
        }
        int forcedCount = c == 1 ? FORCED_BIG_PERCENT.length : NORMAL_FORCED_BIG;
        if (forcedBig < forcedCount && boss.getHp() * 100 <= (long) FORCED_BIG_PERCENT[forcedBig] * boss.getMaxHp()) {
            forcedBig++;
            nextBig = now;
        }
        if (eyeOpenAt > 0 && now >= eyeOpenAt) {
            eyeOpenAt = 0;
            openEye(boss, field);
        }
        if (now >= nextBig) {
            nextBig = now + BIG_MS[c];
            lastBig = now;
            field.broadcastPacket(FieldPacket.fieldSkill(bigTentacles(c == 1 ? 3 : 1, bigTurn++ % 3)));
            field.broadcastPacket(WvsContext.weatherEffectNotice(TENTACLE_NOTICE_TYPE, TENTACLE_NOTICE, TENTACLE_NOTICE_MS));
            boss.changeZoneId(0);
            zoneBackAt = now + ZONE_BACK_MS;
            eyeOpenAt = now + EYE_OPEN_MS[c];
        } else if (now >= nextSmall && eyeOpenAt == 0 && now - lastBig >= EYE_OPEN_MS[c]) {
            nextSmall = now + SMALL_MS;
            List<Char> alive = getLivingChars();
            int x = alive.isEmpty() || alive.get(0).getPosition() == null ? 0
                    : alive.get(Util.getRandom(alive.size() - 1)).getPosition().getX();
            field.broadcastPacket(FieldPacket.fieldSkill(smallTentacle(c == 1 ? 4 : 2, x)));
        }
        if (boss.getHp() * 100 < (long) FLAME_BELOW_PERCENT * boss.getMaxHp() && now >= nextFlame) {
            nextFlame = now + FLAME_MS[c];
            field.broadcastPacket(FieldPacket.fieldSkill(new GloomTerrorFlame(c == 1 ? 2 : 1,
                    c == 1 ? BossConstants.GLOOM_TENTACLE + 1 : BossConstants.GLOOM_TENTACLE)));
        }
    }

    /** The tentacles are gone: the area force and the laser beam, Gloom's eye action, then the warning text. */
    private void openEye(Mob boss, Field field) {
        MobSkillInfo wind = SkillData.getMobSkillInfoByIdAndLevel(EYE_WARNING_SKILL, EYE_WARNING_LEVEL);
        MobSkillInfo beam = SkillData.getMobSkillInfoByIdAndLevel(BEAM_SKILL, BEAM_LEVEL);
        if (wind == null || beam == null) {
            log.error("Gloom eye: no MobSkill data for {} lv{} or {} lv{}", EYE_WARNING_SKILL, EYE_WARNING_LEVEL,
                    BEAM_SKILL, BEAM_LEVEL);
        } else {
            field.spawnAffectedArea(eyeWind(boss, wind, field.getInfo().getFootholds().values()));
            field.spawnAffectedArea(eyeBeam(boss, beam));
        }
        field.broadcastPacket(MobPool.forcedAction(boss.getObjectId(), EYE_ACTION, true));
        field.broadcastPacket(WvsContext.weatherEffectNotice(EYE_NOTICE_TYPE, EYE_NOTICE, EYE_NOTICE_MS));
        // the small tentacles keep coming through the open eye, the first one this long after it (GMS)
        nextSmall = System.currentTimeMillis() + SMALL_AFTER_EYE_MS;
    }

    static AffectedArea eyeWind(Mob boss, MobSkillInfo msi, Collection<Foothold> footholds) {
        AffectedArea aa = AffectedArea.getMobAAWithoutRect(boss, (short) EYE_WARNING_SKILL, (short) EYE_WARNING_LEVEL, msi);
        MobSkillModule.placeAreaForce(aa, boss.isLeft(), msi, boss.getPosition(), MobSkillModule.footholdSpan(footholds));
        aa.setDuration(EYE_WIND_MS);
        return aa;
    }

    static AffectedArea eyeBeam(Mob boss, MobSkillInfo msi) {
        AffectedArea aa = AffectedArea.getMobAA(boss, (short) BEAM_SKILL, (short) BEAM_LEVEL, msi);
        aa.setPosition(boss.getPosition());
        aa.setDelay((short) BEAM_DELAY);
        aa.setDuration(BEAM_MS);
        return aa;
    }

    private void dropMeteors() {
        Field field = getField();
        if (field == null || isBossDead()) {
            return;
        }
        int c = isChaos() ? 1 : 0;
        int count = Util.getRandom(METEORS_MIN[c], METEORS_MAX[c]);
        for (Char chr : field.getChars()) {
            if (terrors.containsKey(chr.getId()) || chr.getHP() <= 0) {
                continue; // no meteors while in Terror
            }
            chr.write(FieldPacket.createObstacle(ObstacleAtomCreateType.GLOOM_METEOR, null, null, newMeteors(count)));
        }
        if (meteors.size() > 500) {
            meteors.clear();
        }
    }

    private Set<ObstacleAtomInfo> newMeteors(int count) {
        var atoms = new HashSet<ObstacleAtomInfo>();
        for (int i = 0; i < count; i++) {
            ObstacleAtomEnum kind = METEOR_KINDS[Util.getRandom(METEOR_KINDS.length - 1)];
            int key = nextMeteorKey.incrementAndGet();
            int x = Util.getRandom(METEOR_X_MIN, METEOR_X_MAX);
            var atom = new ObstacleAtomInfo(kind.getType(), key, new Position(x, METEOR_TOP_Y),
                    new Position(x, METEOR_FLOOR_Y), METEOR_HITBOX, METEOR_HP_PERCENT, 0,
                    Util.getRandom(METEOR_DELAY_MIN, METEOR_DELAY_MAX), 0,
                    Util.getRandom(METEOR_SPEED_MIN, METEOR_SPEED_MAX), 1, METEOR_LENGTH, 0);
            atom.setSendKey(true);
            atom.setNoHitRect(true);
            meteors.put(key, kind.getType());
            atoms.add(atom);
        }
        return atoms;
    }

    /** A meteor reported hitting a player: Blind, Stun or Zombify (the damage is the client's own true damage). */
    public void onMeteorHit(Char chr, int key) {
        Integer type = meteors.remove(key);
        if (type == null || chr.getHP() <= 0) {
            return;
        }
        MobSkillID status = type == ObstacleAtomEnum.GloomBlind.getType() ? MobSkillID.Darkness
                : type == ObstacleAtomEnum.GloomStun.getType() ? MobSkillID.Stun : MobSkillID.Undead;
        MobSkill skill = new MobSkill();
        skill.setSkillID(status.getVal());
        skill.setLevel(METEOR_STATUS_LEVEL);
        MobSkillModule.applyEffect(chr, skill, getBoss());
    }

    private static GloomTentacle smallTentacle(int slv, int x) {
        GloomTentacle t = new GloomTentacle(slv);
        FieldSkillInfo info = new FieldSkillInfo();
        info.setDuration(1500);
        info.setInterval(1);
        info.setAngleMin(35);
        info.setAngleMax(75);
        info.setAttackDelay(1020);
        info.setZ(6);
        info.setObjName("");
        info.setObjName2("");
        info.setRect(new Rect(-120, -2185, 120, 300));
        info.setPosition(new Position(x, -157));
        info.setFlip(Util.randBoolean());
        t.setFieldSkillInfoList(List.of(info));
        return t;
    }

    private static GloomTentacle bigTentacles(int slv, int turn) {
        GloomTentacle t = new GloomTentacle(slv);
        t.setIndex(turn);
        t.setTotalDuration(23160);
        String[][] pattern = turn == 1 ? BIG_B : BIG_A;
        List<FieldSkillInfo> infos = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            boolean longFirst = (i == 0) != (turn == 2);
            FieldSkillInfo info = new FieldSkillInfo();
            info.setDuration(longFirst ? 21900 : 20400);
            info.setInterval(longFirst ? 660 : 2760);
            int angle = Integer.parseInt(pattern[i][2]);
            info.setAngleMin(angle);
            info.setAngleMax(angle);
            info.setAttackDelay(1980);
            info.setZ(Integer.parseInt(pattern[i][1]));
            info.setSet(turn);
            info.setObjName(pattern[i][0]);
            info.setObjName2("");
            info.setRect(new Rect(-100, -2185, 100, 300));
            info.setPosition(new Position(Integer.parseInt(pattern[i][3]), -159));
            info.setFlip(false);
            infos.add(info);
        }
        t.setFieldSkillInfoList(infos);
        return t;
    }

    private void tickGauges() {
        int chaos = isChaos() ? 1 : 0;
        int phase = hpPhase();
        for (Char chr : getField().getChars()) {
            int id = chr.getId();
            int gauge = gauges.getOrDefault(id, 0);
            boolean inTerror = terrors.containsKey(id);
            if (chr.getHP() <= 0) {
                continue; // the gauge doesn't move while dead
            }
            if (inTerror) {
                gauge -= TERROR_DRAIN[chaos][phase];
                if (gauge <= 0) {
                    gauge = 0;
                    endTerror(chr);
                }
            } else {
                gauge += GAUGE_RISE[phase];
                if (gauge >= MAX_GAUGE) {
                    gauge = MAX_GAUGE;
                    startTerror(chr);
                }
            }
            if (!terrors.containsKey(id)) {
                gauge = Math.max(0, Math.min(MAX_GAUGE - 1, gauge + auraEffect(chr)));
            }
            gauges.put(id, gauge);
            chr.write(GloomFieldPacket.gloomGaugeUpdate(terrors.containsKey(id), gauge, MAX_GAUGE));
        }
    }

    private int hpPhase() {
        double percent = getBossHpRatio() * 100;
        if (percent < 0 || percent >= PHASE_PERCENT[0]) {
            return 0;
        }
        return percent >= PHASE_PERCENT[1] ? 1 : 2;
    }

    private void startTerror(Char chr) {
        terrors.putIfAbsent(chr.getId(), new TerrorRun(System.currentTimeMillis()));
    }

    private void terrorSpawns() {
        Field field = getField();
        if (field == null || isBossDead()) {
            return;
        }
        int chaos = isChaos() ? 1 : 0;
        long now = System.currentTimeMillis();
        for (Map.Entry<Integer, TerrorRun> e : terrors.entrySet()) {
            TerrorRun run = e.getValue();
            long elapsed = now - run.start;
            if (elapsed >= FIRST_ILLUSIONS_MS + run.illusionWaves * ILLUSION_EVERY_MS[chaos]) {
                run.illusionWaves++;
                List<int[]> spots = new ArrayList<>(List.of(ILLUSION_SPOTS));
                Collections.shuffle(spots);
                for (int i = 0; i < ILLUSIONS_PER_WAVE; i++) {
                    Mob illusion = spawnAdd(chaos == 1 ? MONSTROUS_ILLUSION_CHAOS_MOB : MONSTROUS_ILLUSION_MOB,
                            new Position(spots.get(i)[0], spots.get(i)[1]), chaos == 1 ? 30_000_000_000L : 10_000_000_000L);
                    if (illusion != null) {
                        illusions.put(illusion.getObjectId(), e.getKey());
                    }
                }
            }
            if (run.graspWaves < GRASP_WAVE_MS.length && elapsed >= GRASP_WAVE_MS[run.graspWaves]) {
                run.graspWaves++;
                List<Integer> xs = new ArrayList<>();
                for (int x : GRASP_X) {
                    xs.add(x);
                }
                Collections.shuffle(xs);
                for (int i = 0; i < GRASPS_PER_WAVE[chaos]; i++) {
                    Mob grasp = spawnAdd(chaos == 1 ? TERRIBLE_GRASP_CHAOS_MOB : TERRIBLE_GRASP_MOB,
                            new Position(xs.get(i), GRASP_Y), chaos == 1 ? Long.MAX_VALUE / 4 : 30_000_000_000L);
                    if (grasp != null) {
                        illusions.put(grasp.getObjectId(), e.getKey());
                        if (chaos == 1) {
                            graspExpiry.put(grasp.getObjectId(), now + CHAOS_GRASP_LIFE_MS);
                        }
                    }
                }
            }
        }
        for (Mob mob : new ArrayList<>(field.getMobs())) {
            Long expiry = graspExpiry.get(mob.getObjectId());
            if (expiry != null && now >= expiry) {
                graspExpiry.remove(mob.getObjectId());
                illusions.remove(mob.getObjectId());
                despawn(mob);
            }
        }
    }

    private static final class TerrorRun {
        private final long start;
        private int illusionWaves, graspWaves;

        private TerrorRun(long start) {
            this.start = start;
        }
    }

    /** How much the auras of nearby party members move this player's gauge this second. */
    private int auraEffect(Char chr) {
        long now = System.currentTimeMillis();
        int delta = 0;
        for (Char other : getField().getChars()) {
            if (other == chr || Math.abs(other.getPosition().getX() - chr.getPosition().getX()) > AURA_RANGE
                    || Math.abs(other.getPosition().getY() - chr.getPosition().getY()) > AURA_RANGE) {
                continue;
            }
            if (calmAura.getOrDefault(other.getId(), 0L) > now) {
                delta -= AURA_STEP;
            }
            if (greyAura.getOrDefault(other.getId(), 0L) > now) {
                delta += AURA_STEP;
            }
        }
        return delta;
    }

    @Override
    public void onChrDeath(Char chr) {
        super.onChrDeath(chr);
        if (terrors.containsKey(chr.getId())) {
            greyAura.put(chr.getId(), System.currentTimeMillis() + AURA_MS);
            diedInTerror.add(chr.getId());
            getField().broadcastPacket(GloomFieldPacket.terrorDeath(chr.getId()));
        }
    }

    private void endTerror(Char chr) {
        boolean died = diedInTerror.remove(chr.getId());
        if (terrors.containsKey(chr.getId()) && !died && chr.getHP() > 0) {
            calmAura.put(chr.getId(), System.currentTimeMillis() + AURA_MS);
            getField().broadcastPacket(GloomFieldPacket.terrorSurvived(chr.getId()));
        }
        terrors.remove(chr.getId());
        for (Mob mob : new ArrayList<>(getField().getMobs())) {
            Integer owner = illusions.get(mob.getObjectId());
            if (owner != null && owner == chr.getId()) {
                illusions.remove(mob.getObjectId());
                graspExpiry.remove(mob.getObjectId());
                despawn(mob);
            }
        }
    }

    @Override
    public void onChrHit(Char chr, int dmgAmount) {
        super.onChrHit(chr, dmgAmount);
        if (dmgAmount <= 0 || chr.getHP() <= 0) {
            return;
        }
        boolean inTerror = terrors.containsKey(chr.getId());
        int rise = inTerror ? TERROR_HIT_RISE : HIT_RISE[isChaos() ? 1 : 0][hpPhase()];
        int gauge = gauges.merge(chr.getId(), rise, (a, b) -> Math.min(MAX_GAUGE, a + b));
        chr.write(GloomFieldPacket.gloomGaugeUpdate(inTerror, gauge, MAX_GAUGE));
    }

    @Override
    protected void onAddDeath(Mob mob) {
        illusions.remove(mob.getObjectId());
        graspExpiry.remove(mob.getObjectId());
    }

    @Override
    protected void onBossDeath(Mob boss) {
        for (Char chr : getField().getChars()) {
            chr.write(GloomFieldPacket.gloomGaugeUpdate(false, 0, MAX_GAUGE));
        }
        terrors.clear();
        graspExpiry.clear();
        diedInTerror.clear();
        gauges.clear();
    }
}
