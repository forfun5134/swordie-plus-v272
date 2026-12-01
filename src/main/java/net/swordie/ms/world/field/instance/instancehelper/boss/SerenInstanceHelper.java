package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.field.SerenFieldPacket;
import net.swordie.ms.connection.packet.field.SerenSunClock;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.enums.ObstacleAtomCreateType;
import net.swordie.ms.life.mob.MobSkillMove;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.skill.MobSkill;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.life.mob.skill.MobSkillModule;
import net.swordie.ms.life.mob.skill.MobSkillStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.fieldskill.SerenMegaAttack;
import net.swordie.ms.world.field.obstacleatom.ObstacleAtomInfo;
import net.swordie.ms.world.field.obstacleatom.ObstacleDiagonalInfo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static net.swordie.ms.constants.BossConstants.*;

/**
 * Chosen Seren (maplestorywiki.net, GMS), Normal, Hard and Extreme, level 260, 30 minutes, death count 8. Each mode
 * has its own maps and monsters ({@link BossConstants#SEREN_FIELD_BASE}).
 * <ul>
 *     <li>Phase 1 (Palace Main Hall): Chosen Seren. Each player's sun gauge fills as they are hit; a full gauge
 *     locks them in the sun for 5 seconds and empties. When she falls, the party is taken to the Barrier Between Worlds.</li>
 *     <li>Phase 2: the sun's cycle. Seren turns through Midday, Dusk, Twilight (the short window to burst her) and Dawn
 *     (Avatars of Nerota and Nerota's Power; her white shield heals her when Midday returns). Curse gauges that fill
 *     shorten Midnight; when it's gone the fight is lost.
 *     Her HP carries over between her forms.</li>
 *     <li>After phase 2, the party goes to the treasure room (Chosen Seren's Treasure Chest).</li>
 * </ul>
 */
public class SerenInstanceHelper extends BossMechanicsHelper {

    private static final int[] FORMS = {SEREN_MIDDAY, SEREN_DUSK, SEREN_TWILIGHT, SEREN_DAWN};
    private static final String[] FORM_NOTICES = {
            "Midday arrives, marked by the sun's brilliance.",
            "The fiery twilight of Dusk arrives, reducing your regeneration and inflicting periodic damage.",
            "The sun descends into darkness, and twilight begins.",
            "The sun slowly rises to meet the dawn, bringing with it the light of hope."};
    private static final String[] TIME_FLOWS_NOTICE = {
            "Time flows on, and the sun moves to its next position in the sky.",
            "Time flows on, and the sun moves to it's next position in the sky.",
            "Time flows on, and the sun moves to it's next position in the sky."};
    private static final String INTENSITY_GROWS_NOTICE =
            "The sun's intensity grows, reducing the duration of periods of darkness.";
    private static final String INTENSITY_WANES_NOTICE = "The sun's intensity wanes, extending the periods of darkness.";
    private static final int SUN_CYCLE_MS = 400_000;
    private static final int DEGREES = 360;
    private static final int[] SUN_ARCS = {108, 108, 36, 108};
    private static final int MIDNIGHT = 2;
    private static final int DAWN = 3;
    private static final int CURSE_ARC_SHIFT = 5;
    private static final int CLEAN_SEGMENT_ARC_SHIFT = 7;
    private static final int NO_START_SHIFT = 0;
    private static final int NO_OBSTACLE_KEY = 0;

    private volatile int mode = -1;
    private volatile int fieldId = -1;
    private static final int[] SUN_GAUGE_MAX = {1200, 1000, 1000};
    private static final int SUN_GAUGE_TICK_MARGIN = 50;
    private static final int SUN_GAUGE_P1_TICK = -4;
    private static final int[] SUN_GAUGE_FORM_TICK = {2, 1, -75, 1};
    private static final Map<Integer, int[]> SUN_GAUGE_PER_ATTACK = Map.of(
            SEREN_P1, new int[]{100, 50, 80},
            SEREN_P1 + 1, new int[]{150},
            SEREN_MIDDAY, new int[]{200, 100, 300},
            SEREN_MIDDAY + 1, new int[]{200, 100},
            SEREN_DUSK, new int[]{0, 0, 10},
            SEREN_DAWN, new int[]{0, 25});
    // inferred: no GMS value known, as her dash
    private static final int SUN_GAUGE_P1_STRIKE = 100;
    private static final String SEREN_DEATH_SCREEN = "UI/UIWindow7.img/SerenDeath";
    private static final String SEREN_DEATH_SOUND = "Sound/Field.img/SerenDeath/effect";
    // a full gauge locks the player in the sun: mob skill 182 level 3 (its affected animation), set before the screen
    private static final int SUN_LOCK_LEVEL = 3;
    private static final CharacterTemporaryStat[] SUN_LOCK_COMPANIONS = {
            CharacterTemporaryStat.IgnorePriestDispel, CharacterTemporaryStat.LimitRecovery};
    private final Map<Integer, Integer> sunGauge = new ConcurrentHashMap<>();

    private int form = 0;
    private final int[] arcs = SUN_ARCS.clone();
    private int segmentStartAngle;
    private long segmentStartTime;
    private int sentAngle;
    private volatile boolean dialPaused;

    // Ray of Light (field skill 100024) at the end of each segment; level per mode Normal, Hard, Extreme
    private static final int[] RAY_LEVEL = {2, 1, 3};
    private static final int[] RAY_DELAY = {3720, 3060, 3060};
    private static final int[] RAY_WHITE_OUT = {3360, 2700, 2700};
    private static final int RAYS = 7;
    private static final int SEREN_RAY_REF = 2; // the phase 2 body the forms share HP with
    private static final Position BODY_POS = new Position(0, 305);
    private int rayKey;
    private long rayEndsAt;
    private final Map<Integer, Long> rayHitAt = new ConcurrentHashMap<>();

    private volatile Mob barFace;

    private int mode() {
        if (mode < 0) {
            int m = getInstance() == null ? -1 : getSerenMode(getInstance().getEnterFieldId());
            mode = Math.max(m, 0);
        }
        return mode;
    }

    private int mob(int offset) {
        return serenMob(mode(), offset);
    }

    /** The phase 2 forms' Mob.wz HpLinkMob (+2): never spawned, but the boss bar carries its id and colors. */
    private Mob barFace() {
        Mob face = barFace;
        if (face == null || face.getTemplateId() != mob(SEREN_RAY_REF)) {
            face = new Mob(mob(SEREN_RAY_REF));
            barFace = face;
        }
        return face;
    }

    @Override
    protected Field getField() {
        if (getInstance() == null) {
            return null;
        }
        if (fieldId < 0) {
            fieldId = serenP1Field(mode());
        }
        return getInstance().getField(fieldId);
    }

    @Override
    protected Set<Integer> getBossIds() {
        return Set.of(mob(SEREN_MIDDAY), mob(SEREN_DUSK), mob(SEREN_TWILIGHT), mob(SEREN_DAWN));
    }

    @Override
    protected void startMechanics() {
        every(1000, this::tick);
        every(SUN_CYCLE_MS / DEGREES, this::dialTick);
        later(PHASE1_START_FALLBACK_MS, () -> startPhase1(getField()));
    }

    // inferred: phase 1 starts by itself if no client reports a move by then
    private static final long PHASE1_START_FALLBACK_MS = 6_000;
    private static final Position SEREN_P1_POS = new Position(200, 275);
    private final AtomicBoolean phase1Started = new AtomicBoolean();

    /** Phase 1's Seren and her mechanics start once the first player has loaded the map (their first move). */
    @Override
    public void onCharMove(Char chr) {
        if (phase1Started.get()) {
            return;
        }
        Field field = chr.getField();
        if (field != null && field.getId() == serenP1Field(mode())) {
            startPhase1(field);
        }
    }

    private void startPhase1(Field field) {
        if (field == null || field.getId() != serenP1Field(mode()) || fieldId != serenP1Field(mode())
                || isBossDead() || !phase1Started.compareAndSet(false, true)) {
            return;
        }
        if (countAlive(mob(SEREN_P1)) == 0) {
            field.spawnMob(mob(SEREN_P1), SEREN_P1_POS.getX(), SEREN_P1_POS.getY(), false, SEREN_HP[mode()][0]);
        }
        groundExplosion = spawnAdd(mob(SEREN_P1 + 1), GROUND_EXPLOSION_POS, GROUND_EXPLOSION_HP);
        every(GROUND_EXPLOSION_MS, this::groundExplosion);
        every(THRUST_CHECK_MS, this::thrustWhenNear);
        every(METEOR_WAVE_MS, this::meteors);
        for (Char c : field.getChars()) {
            c.write(SerenFieldPacket.sunGauge(0, gaugeMax()));
        }
    }

    // Ground Explosion: the onlyFsm attack 0 of the mob after phase 1's Seren (notDamaged, 10 preset floor areas),
    // spawned with her and started about every 5.7 s; the client draws the warning and the pillars
    private static final int GROUND_EXPLOSION_MS = 5_700;
    private static final int GROUND_EXPLOSION_ATTACK = 0;
    private static final Position GROUND_EXPLOSION_POS = new Position(0, 275);
    private static final long GROUND_EXPLOSION_HP = 100_000_000L;
    private static final String GROUND_EXPLOSION_SOUND = "Mob/8880601/Attack1";
    private volatile Mob groundExplosion;

    private void groundExplosion() {
        Field field = getField();
        if (field == null || fieldId != serenP1Field(mode()) || countAlive(mob(SEREN_P1)) == 0
                || field.getChars().isEmpty()) {
            return;
        }
        Mob caster = groundExplosion;
        if (caster == null || caster.isDead() || caster.getField() != field) {
            groundExplosion = spawnAdd(mob(SEREN_P1 + 1), GROUND_EXPLOSION_POS, GROUND_EXPLOSION_HP);
            return;
        }
        field.broadcastPacket(MobPool.forceAttack(caster.getObjectId(), GROUND_EXPLOSION_ATTACK));
        // Sound.wz Mob.img/8880601/Attack1, played with the pillars' first frame
        field.broadcastPacket(FieldPacket.fieldEffect(FieldEffect.playSound(GROUND_EXPLOSION_SOUND, 100)));
    }

    // Mob.wz attack2: the thrust, ordered whenever a player is in its range and she isn't busy
    private static final int THRUST_ATTACK = 1;
    private static final long THRUST_CHECK_MS = 300;
    /** A character's body above its feet, for the range check. */
    private static final int BODY_HEIGHT = 70;
    private volatile long nextThrustAt;

    private void thrustWhenNear() {
        Field field = getField();
        long now = System.currentTimeMillis();
        if (field == null || fieldId != serenP1Field(mode()) || now < nextThrustAt) {
            return;
        }
        Mob seren = null;
        for (Mob m : new ArrayList<>(field.getMobs())) {
            if (m.getTemplateId() == mob(SEREN_P1) && !m.isDead()) {
                seren = m;
                break;
            }
        }
        if (seren == null || seren.isBlockEverything() || seren.isBlockAttack() || seren.isInAttack()
                || seren.isHeldForSkill() || seren.getPreparedSkill() != null || seren.getForcedSkill() != null) {
            return;
        }
        var thrust = seren.getAttackById(THRUST_ATTACK);
        Char controller = field.getLifeToControllers().get(seren);
        if (thrust == null || thrust.getRange() == null || controller == null) {
            return;
        }
        if (swordAura(seren, controller, now)) {
            return;
        }
        if (orderAtNearest(seren, controller, now, RUSH_ATTACK, RUSH_GAP_MS, lastRushAt)) {
            lastRushAt = now;
            return;
        }
        var r = thrust.getRange();
        for (Char c : field.getChars()) {
            if (c.isDead()) {
                continue;
            }
            int dx = c.getPosition().getX() - seren.getX(), feet = c.getPosition().getY() - seren.getY();
            // Mob.wz ranges face left; to her right the range is mirrored
            boolean inX = dx <= 0 ? dx >= r.getLeft() && dx <= r.getRight() : dx >= -r.getRight() && dx <= -r.getLeft();
            boolean inY = feet - BODY_HEIGHT <= r.getBottom() && feet >= r.getTop();
            if (inX && inY) {
                int anim = MobSkillMove.attackLength(seren.getTemplateId(), THRUST_ATTACK);
                nextThrustAt = now + anim;
                seren.extendSkillHold(anim);
                controller.write(MobPool.setAfterAttack(seren.getObjectId(), (short) THRUST_ATTACK,
                        seren.getMoveAction(), 1, dx <= 0));
                return;
            }
        }
    }

    // Mob.wz attack3: the Sword Aura wave toward the nearest player, at most once per its cooltime
    private static final int SWORD_AURA_ATTACK = 2;
    private static final long SWORD_AURA_GAP_MS = 9_500; // Mob.wz info/attack/2/cooltime
    private volatile long lastSwordAuraAt;

    // Mob.wz attack1: her dash at the nearest player whenever its cooltime is up, before the thrust
    private static final int RUSH_ATTACK = 0;
    private static final long RUSH_GAP_MS = 9_000; // Mob.wz info/attack/0/cooltime
    private volatile long lastRushAt;

    /** Sword Aura at any range: sent whenever its cooltime is up, before the thrust. */
    private boolean swordAura(Mob seren, Char controller, long now) {
        if (!orderAtNearest(seren, controller, now, SWORD_AURA_ATTACK, SWORD_AURA_GAP_MS, lastSwordAuraAt)) {
            return false;
        }
        lastSwordAuraAt = now;
        return true;
    }

    /** Orders this attack toward the nearest living player once `gap` has passed since `last`; holds her until it played. */
    private boolean orderAtNearest(Mob seren, Char controller, long now, int attack, long gap, long last) {
        Field field = seren.getField();
        if (now - last < gap || seren.getAttackById(attack) == null || field == null) {
            return false;
        }
        Char nearest = null;
        int nearestDx = 0;
        for (Char c : field.getChars()) {
            if (c.isDead()) {
                continue;
            }
            int dx = c.getPosition().getX() - seren.getX();
            if (nearest == null || Math.abs(dx) < Math.abs(nearestDx)) {
                nearest = c;
                nearestDx = dx;
            }
        }
        if (nearest == null) {
            return false;
        }
        int anim = MobSkillMove.attackLength(seren.getTemplateId(), attack);
        nextThrustAt = now + anim;
        seren.extendSkillHold(anim);
        controller.write(MobPool.setAfterAttack(seren.getObjectId(), (short) attack,
                seren.getMoveAction(), 1, nearestDx <= 0));
        return true;
    }

    // sun meteors (Effect.wz BasicEff.img ObtacleAtom/84) fall straight down across the map, 15% and blind; the
    // length stays a bit under the distance (v272 client 0x1441f6127 ends an atom once that length is reached)
    private static final int SEREN_METEOR_TYPE = 84;
    private static final int METEOR_WAVE_MS = 3_000;
    private static final int METEORS_PER_WAVE_MIN = 4, METEORS_PER_WAVE_MAX = 4;
    private static final int METEOR_GAP_MIN_MS = 300, METEOR_GAP_MAX_MS = 700;
    private static final int METEOR_PERCENT = 15;
    private static final int METEOR_HITBOX = 45;
    // the atom's speed value (not px/s)
    private static final int METEOR_SPEED_MIN = 120, METEOR_SPEED_MAX = 140;
    private static final int METEOR_SKY_ABOVE_FLOOR = 700;
    private static final int METEOR_CREATE_EFFECT = 300; // BasicEff.img ObtacleAtomCreate (6 or 300)
    private static final int METEOR_LENGTH_SLACK = 10;

    private void meteors() {
        Field field = getField();
        if (field == null || fieldId != serenP1Field(mode()) || countAlive(mob(SEREN_P1)) == 0
                || field.getChars().isEmpty()) {
            return;
        }
        var fi = field.getInfo();
        int left = fi.getVrLeft() + 50, right = fi.getVrRight() - 50;
        int floorY = GROUND_EXPLOSION_POS.getY();
        int skyY = floorY - METEOR_SKY_ABOVE_FLOOR;
        int speed = Util.getRandom(METEOR_SPEED_MIN, METEOR_SPEED_MAX);
        int delay = 0;
        Set<ObstacleAtomInfo> atoms = new HashSet<>();
        int count = Util.getRandom(METEORS_PER_WAVE_MIN, METEORS_PER_WAVE_MAX);
        for (int i = 0; i < count; i++) {
            int endX = Util.getRandom(left, right);
            var fh = field.findFootHoldBelow(new Position(endX, skyY));
            int endY = fh == null || fh.getX1() == fh.getX2() ? floorY : fh.getYFromX(endX);
            Position end = new Position(endX, endY);
            Position start = new Position(endX, skyY);
            int distance = (int) Math.hypot(end.getX() - start.getX(), end.getY() - start.getY());
            int length = Math.max(1, distance - Math.max(METEOR_LENGTH_SLACK, distance / 50));
            var atom = new ObstacleAtomInfo(SEREN_METEOR_TYPE, 0, start, end,
                    METEOR_HITBOX, METEOR_PERCENT, 0, delay, 0, speed, 1, length, 0);
            atom.setNoHitRect(true);
            atom.setObstacleDiagonalInfo(new ObstacleDiagonalInfo(METEOR_CREATE_EFFECT, start.getX(), start.getY(), 0, 0));
            atoms.add(atom);
            delay += Util.getRandom(METEOR_GAP_MIN_MS, METEOR_GAP_MAX_MS);
        }
        field.broadcastPacket(FieldPacket.createObstacle(ObstacleAtomCreateType.DIAGONAL, null, null, atoms));
    }

    /** A sun meteor hit this player (OBSTACLE_ATOM_COLLISION, key = the type): blind for 5 s. */
    public void onMeteorHit(Char chr, int key) {
        if (key != SEREN_METEOR_TYPE || chr.getField() == null || chr.getField().getId() != serenP1Field(mode())
                || chr.isDead()) {
            return;
        }
        MobSkillModule.applyEffect(chr, groundExplosionMiss(), null);
    }

    /** MobSkill 121 level 29 (5 s), as the sword strike leaves it. */
    private static MobSkill groundExplosionMiss() {
        MobSkill miss = new MobSkill();
        miss.setSkillID(MobSkillID.Darkness.getVal());
        miss.setLevel(GROUND_EXPLOSION_MISS_LEVEL);
        return miss;
    }

    /** Phase 1's Seren plays her skill (Mob.wz skill{action}) out before any thrust or other attack starts. */
    @Override
    public void onMobSkillStarted(Mob mob, MobSkill skill) {
        if (mob.getTemplateId() == mob(SEREN_P1)) {
            mob.holdForSkill(skill.getAction());
        }
    }

    @Override
    public void onChrHitByMobSkill(Char chr, Mob source, int skillId, int slv) {
        if (skillId == MobSkillID.SerenAttack.getVal() && source != null) {
            onChrHitBySerenStrike(chr, source.getTemplateId());
        }
    }

    private int gaugeMax() {
        return SUN_GAUGE_MAX[mode()];
    }

    @Override
    public void onChrHitByMob(Char chr, int mobTemplateId, int dmgAmount) {
        super.onChrHitByMob(chr, mobTemplateId, dmgAmount);
        if (rayKey != 0 && mobTemplateId == mob(SEREN_RAY_REF) && fieldId == serenP2Field(mode())
                && rayHitAt.putIfAbsent(chr.getId(), System.currentTimeMillis()) == null) {
            sunGauge.put(chr.getId(), 0);
            chr.write(FieldPacket.fieldEffect(FieldEffect.screen(SEREN_DEATH_SCREEN)));
            onCurseFull();
            chr.write(FieldPacket.playEventSound(SEREN_DEATH_SOUND));
            dieAfterHit(chr);
            return;
        }
        if (fieldId != serenP2Field(mode()) || FORMS[form] != SEREN_DAWN || dmgAmount <= 0) {
            return;
        }
        growShield(mobTemplateId == mob(SEREN_AVATAR_OF_NEROTA) ? SHIELD_PER_AVATAR_HIT : SHIELD_PER_HIT, true);
    }

    @Override
    public void onWarp(Char chr, Field oldField, Field newField) {
        super.onWarp(chr, oldField, newField);
        if (newField == null || newField.getId() != serenP2Field(mode())) {
            chr.setHealReceivedPercent(100);
        }
    }

    @Override
    public void onChrHitByMobAttack(Char chr, int mobTemplateId, int attackIdx, int dmgAmount) {
        if (attackIdx < 0 || isBossDead() || chr.getField() == null) {
            return;
        }
        int fid = chr.getField().getId();
        boolean phase2 = fid == serenP2Field(mode());
        if (!phase2 && fid != serenP1Field(mode()) || phase2 && FORMS[form] == SEREN_TWILIGHT) {
            return;
        }
        if (!phase2 && mobTemplateId == mob(SEREN_P1 + 1) && attackIdx == GROUND_EXPLOSION_ATTACK) {
            // a light pillar leaves Miss for 5 s; the attack has no disease in Mob.wz
            MobSkillModule.applyEffect(chr, groundExplosionMiss(), groundExplosion);
        }
        int[] perAttack = SUN_GAUGE_PER_ATTACK.get(mobTemplateId - serenMob(mode(), 0));
        int add = perAttack == null || attackIdx >= perAttack.length ? 0 : perAttack[attackIdx];
        addSunGauge(chr, add, phase2);
    }

    private static final int GROUND_EXPLOSION_MISS_LEVEL = 29;
    /** Phase 1's sword strike (MobSkill 264, reported as a skill hit, not an attack) fills the sun gauge too. */
    private void onChrHitBySerenStrike(Char chr, int mobTemplateId) {
        if (isBossDead() || chr.getField() == null || chr.getField().getId() != serenP1Field(mode())
                || mobTemplateId != mob(SEREN_P1)) {
            return;
        }
        addSunGauge(chr, SUN_GAUGE_P1_STRIKE, false);
    }

    private void addSunGauge(Char chr, int add, boolean phase2) {
        if (add <= 0) {
            return;
        }
        int gauge = sunGauge.merge(chr.getId(), add, Integer::sum);
        if (gauge < gaugeMax()) {
            chr.write(SerenFieldPacket.sunGauge(gauge, gaugeMax()));
            return;
        }
        sunGauge.put(chr.getId(), 0);
        if (phase2) {
            onCurseFull();
        }
        sunLock(chr);
        chr.write(FieldPacket.fieldEffect(FieldEffect.screen(SEREN_DEATH_SCREEN)));
        chr.write(FieldPacket.playEventSound(SEREN_DEATH_SOUND));
        chr.write(SerenFieldPacket.sunGauge(0, gaugeMax()));
        if (phase2) {
            dieAfterHit(chr);
        }
    }

    private static void sunLock(Char chr) {
        MobSkillInfo msi = SkillData.getMobSkillInfoByIdAndLevel(MobSkillID.GiveMeHeal.getVal(), SUN_LOCK_LEVEL);
        if (msi == null) {
            log.warn("No mob skill {} level {} for Seren's sun lock (char {})", MobSkillID.GiveMeHeal.getVal(),
                    SUN_LOCK_LEVEL, chr.getId());
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        putSunLock(tsm, (int) TimeUnit.SECONDS.toMillis(msi.getSkillStatIntValue(MobSkillStat.time)));
        tsm.sendSetStatPacket();
    }

    /** GiveMeHeal for the lock's time, and only if it landed its two companions (no dispel, no recovery) with it. */
    static void putSunLock(TemporaryStatManager tsm, int ms) {
        Option lock = sunLockOption(ms);
        tsm.putCharacterStatValueFromMobSkill(CharacterTemporaryStat.GiveMeHeal, lock);
        if (tsm.getOption(CharacterTemporaryStat.GiveMeHeal) != lock) {
            return;
        }
        for (CharacterTemporaryStat cts : SUN_LOCK_COMPANIONS) {
            Option o = sunLockOption(ms);
            o.byMob = true;
            o.rOption = lock.rOption;
            tsm.putCharacterStatValue(cts, o, true);
        }
    }

    private static Option sunLockOption(int ms) {
        Option o = new Option(1, MobSkillID.GiveMeHeal.getVal(), SUN_LOCK_LEVEL, ms);
        o.setInMillis(true);
        return o;
    }

    /** Phase 2's curse kills: after the hit that filled it is done, so a revive skill can't take the death back. */
    private void dieAfterHit(Char chr) {
        EventManager.addEvent(() -> {
            if (chr.getHP() > 0 && chr.getField() != null && chr.getField().getId() == serenP2Field(mode())) {
                chr.die();
            }
        }, 0);
    }

    /** Every second the gauge moves by the phase's rate (phase 1 drains, phase 2 by the sun's segment), never by itself to full. */
    private void gaugeTick() {
        Field field = getField();
        if (field == null || isBossDead()) {
            return;
        }
        boolean phase2 = fieldId == serenP2Field(mode());
        if (!phase2 && fieldId != serenP1Field(mode())) {
            return;
        }
        int rate = phase2 ? SUN_GAUGE_FORM_TICK[form] : SUN_GAUGE_P1_TICK;
        int cap = gaugeMax() - SUN_GAUGE_TICK_MARGIN;
        for (Char chr : field.getChars()) {
            int gauge = sunGauge.compute(chr.getId(),
                    (id, cur) -> Math.max(0, Math.min(cap, (cur == null ? 0 : cur) + rate)));
            chr.write(SerenFieldPacket.sunGauge(gauge, gaugeMax()));
        }
    }

    @Override
    public void onMobDeath(Field field, Mob mob) {
        int m = mode();
        if (mob.getTemplateId() == mob(SEREN_P1) && field.getId() == serenP1Field(m)) {
            field.broadcastPacket(FieldPacket.obstacleSuppressKey(NO_OBSTACLE_KEY));
            despawn(groundExplosion);
            groundExplosion = null;
            EventManager.addEvent(() -> {
                fieldId = serenP2Field(m);
                sunGauge.clear();
                startDial();
                getInstance().warp(serenP2Field(m));
                getField().broadcastPacket(SerenFieldPacket.sunClock(SerenSunClock.start(SUN_CYCLE_MS, arcs)));
                systemNotice(FORM_NOTICES[0]);
            }, 3000);
            return;
        }
        boolean finalForm = getBossIds().contains(mob.getTemplateId()) && !isBossDead();
        super.onMobDeath(field, mob);
        if (finalForm) {
            EventManager.addEvent(() -> {
                fieldId = serenRewardField(m);
                getInstance().warp(serenRewardField(m));
            }, 4000);
        }
    }

    // phase 2: a full curse gauge moves Midnight's degrees to the current segment, a clean segment (not Midnight)
    // gives some back from the next one; when Midnight is gone the fight is lost. Dawn: Avatars of Nerota
    // (invincible; more as her HP drops), Nerota's Power every 15 s (up to 6, gone after 22 s), and a white shield (9.52% of her HP, +0.031%/s) that heals her on Midday by what's left
    private final Map<Integer, Long> powerSpawned = new ConcurrentHashMap<>();
    private volatile boolean cleanSegment = true;
    private long nextPower = 0;

    // Dawn's white shield takes her damage first; its gauge (MOB_PERCENT_AND_MAX on her and her body) is 1.05B of her
    // 2.1B bar, so the full gauge is half her HP and the shield starts just above 19 (shown as 20)
    private static final long SHIELD_GAUGE_MAX = 1_050_000_000L;
    private static final double SHIELD_START = 0.0952;
    private static final double SHIELD_PER_SECOND = 0.00031;
    private static final double SHIELD_PER_HIT = 0.00167;
    private static final double SHIELD_PER_AVATAR_HIT = 0.00126;
    private static final long SHIELD_REFRESH_MS = 5_800;
    private static final String SHIELD_EFFECT = "Mob/%d/info/shield";
    private static final int SHIELD_EFFECT_PLACEMENT = 2;
    private final Object shieldLock = new Object();
    private boolean shieldUp;
    private long shieldLeft;
    private long shieldFull;
    private int shieldPercent;
    private long shieldRefreshedAt;

    private synchronized void startDial() {
        form = 0;
        System.arraycopy(SUN_ARCS, 0, arcs, 0, arcs.length);
        segmentStartAngle = DEGREES - arcs[0] / 2;
        sentAngle = segmentStartAngle;
        segmentStartTime = System.currentTimeMillis();
        dialPaused = false;
    }

    private long segmentEndTime() {
        return segmentStartTime + (long) arcs[form] * SUN_CYCLE_MS / DEGREES;
    }

    /** The sun moves one degree on the dial per cycle/360. */
    private synchronized void dialTick() {
        Field field = getField();
        if (field == null || fieldId != serenP2Field(mode()) || dialPaused || isBossDead()) {
            return;
        }
        long elapsed = System.currentTimeMillis() - segmentStartTime;
        int angle = segmentStartAngle + (int) Math.min(arcs[form], elapsed * DEGREES / SUN_CYCLE_MS);
        if (angle != sentAngle) {
            sentAngle = angle;
            field.broadcastPacket(SerenFieldPacket.sunClock(SerenSunClock.angle(angle % DEGREES)));
        }
    }

    private int avatarCount(double hp) {
        int m = mode();
        if (m == 0) {
            return hp < 0.41 ? 2 : 1;
        }
        if (m == 1) {
            return hp < 0.21 ? 3 : hp < 0.41 ? 2 : 1;
        }
        return hp < 0.51 ? 3 : hp < 0.76 ? 2 : 1;
    }

    /** A player's curse gauge filled in phase 2: Midnight gets shorter. */
    private synchronized void onCurseFull() {
        cleanSegment = false;
        if (form != MIDNIGHT) {
            int shift = Math.min(CURSE_ARC_SHIFT, arcs[MIDNIGHT]);
            arcs[MIDNIGHT] -= shift;
            arcs[form] += shift;
            getField().broadcastPacket(SerenFieldPacket.sunClock(SerenSunClock.arcs(arcs, NO_START_SHIFT)));
        }
        if (arcs[MIDNIGHT] <= 0) {
            notice("Midnight has vanished. The sun swallows the Barrier Between Worlds...");
            EventManager.addEvent(() -> {
                if (getInstance() != null) {
                    getInstance().clear();
                }
            }, 3000);
        } else {
            systemNotice(INTENSITY_GROWS_NOTICE);
        }
    }

    private void tick() {
        gaugeTick();
        if (fieldId != serenP2Field(mode())) {
            return;
        }
        Mob boss = getBoss();
        if (boss == null) {
            return;
        }
        if (countAlive(mob(SEREN_RAY_REF)) == 0) {
            // GMS keeps the shared body in the map for the whole phase; the Ray of Light hits as its attack
            spawnAdd(mob(SEREN_RAY_REF), BODY_POS, Long.MAX_VALUE / 4);
        }
        long now = System.currentTimeMillis();
        if (FORMS[form] == SEREN_DAWN) {
            shieldTick(now);
            int powerId = mob(SEREN_NEROTAS_POWER);
            for (Mob m : new ArrayList<>(getField().getMobs())) {
                Long born = powerSpawned.get(m.getObjectId());
                if (born != null && now - born > 22_000) {
                    powerSpawned.remove(m.getObjectId());
                    despawn(m);
                }
            }
            if (now >= nextPower && countAlive(powerId) < 6) {
                Mob p = spawnAdd(powerId, randomGround(), SEREN_AVATAR_HP[mode()]);
                if (p != null) {
                    powerSpawned.put(p.getObjectId(), now);
                }
                nextPower = now + 15_000;
            }
        }
        if (now < segmentEndTime()) {
            return;
        }
        if (rayKey == 0) {
            startRayOfLight();
            return;
        }
        if (now >= rayEndsAt) {
            changeForm();
        }
    }

    /** The segment ends with the Ray of Light; the sun moves on when the clients say it is over. */
    private synchronized void startRayOfLight() {
        int m = mode();
        rayKey = Math.max(1, (int) (System.nanoTime() & 0x7fffffff));
        int ms = RAY_DELAY[m] + 150;
        rayEndsAt = System.currentTimeMillis() + ms + 1000;
        rayHitAt.clear();
        int[] forms = {mob(SEREN_DAWN), mob(SEREN_MIDDAY), mob(SEREN_DUSK), mob(SEREN_TWILIGHT)};
        var ray = new SerenMegaAttack(RAY_LEVEL[m], RAYS, Util.getRandom(1, RAYS - 1), RAY_DELAY[m],
                RAY_WHITE_OUT[m], mob(SEREN_RAY_REF), forms);
        Field field = getField();
        dialPaused = true;
        field.broadcastPacket(SerenFieldPacket.fieldReset());
        field.broadcastPacket(FieldPacket.obstacleSuppressKey(NO_OBSTACLE_KEY));
        field.broadcastPacket(FieldPacket.fieldSkillClear());
        field.broadcastPacket(FieldPacket.fieldSkill(ray));
        systemNotice(TIME_FLOWS_NOTICE[m]);
        field.broadcastPacket(SerenFieldPacket.rayOfLight(rayKey, ms));
        field.broadcastPacket(SerenFieldPacket.sunClock(SerenSunClock.pause(true)));
    }

    /** SEREN_RAY_OF_LIGHT_END from a client: its timer for the ray with this key ran out. */
    public void onRayOfLightEnd(Char chr, int key) {
        if (key != 0 && key == rayKey && chr.getField() != null && chr.getField().getId() == serenP2Field(mode())) {
            changeForm();
        }
    }

    private synchronized void changeForm() {
        if (rayKey == 0 || fieldId != serenP2Field(mode())) {
            return;
        }
        rayKey = 0;
        Mob boss = getBoss();
        if (boss == null) {
            return;
        }
        long now = System.currentTimeMillis();
        int oldForm = form;
        form = (form + 1) % FORMS.length;
        boolean wanes = false;
        if (cleanSegment && oldForm != MIDNIGHT) {
            int giver = form == MIDNIGHT ? DAWN : form;
            int shift = Math.min(CLEAN_SEGMENT_ARC_SHIFT, Math.min(SUN_ARCS[MIDNIGHT] - arcs[MIDNIGHT], arcs[giver]));
            if (shift > 0) {
                arcs[MIDNIGHT] += shift;
                arcs[giver] -= shift;
                wanes = true;
            }
        }
        cleanSegment = true;
        segmentStartAngle = (segmentStartAngle + arcs[oldForm]) % DEGREES;
        segmentStartTime = now;
        long hp = boss.getHp();
        long maxHp = boss.getMaxHp();
        int avatarId = mob(SEREN_AVATAR_OF_NEROTA);
        int powerId = mob(SEREN_NEROTAS_POWER);
        if (FORMS[oldForm] == SEREN_DAWN) {
            // the shield left over heals her; the Avatars and Nerota's Power leave
            for (Mob mob : new ArrayList<>(getField().getMobs())) {
                if (mob.getTemplateId() == avatarId || mob.getTemplateId() == powerId) {
                    despawn(mob);
                }
            }
            powerSpawned.clear();
            hp = Math.min(maxHp, hp + dropShield());
        }
        // Dusk: healing from items and skills is cut by 80%
        int healPercent = FORMS[form] == SEREN_DUSK ? 20 : 100;
        for (Char c : getField().getChars()) {
            c.setHealReceivedPercent(healPercent);
        }
        Position pos = boss.getPosition();
        despawn(boss);
        Mob next = getField().spawnMob(mob(FORMS[form]), pos.getX(), pos.getY(), false, maxHp);
        next.setHp(hp);
        Field field = getField();
        field.broadcastPacket(SerenFieldPacket.sunPhase(form + 1));
        if (wanes) {
            field.broadcastPacket(SerenFieldPacket.sunClock(SerenSunClock.arcs(arcs, NO_START_SHIFT)));
            systemNotice(INTENSITY_WANES_NOTICE);
        }
        field.broadcastPacket(SerenFieldPacket.sunClock(SerenSunClock.pause(false)));
        systemNotice(FORM_NOTICES[form]);
        dialPaused = false;
        sentAngle = segmentStartAngle;
        field.broadcastPacket(SerenFieldPacket.sunClock(SerenSunClock.angle(segmentStartAngle)));
        if (FORMS[form] == SEREN_DAWN) {
            raiseShield(next, now);
            nextPower = now + 15_000;
            int avatars = avatarCount(hp / (double) Math.max(1, maxHp));
            for (int i = 0; i < avatars; i++) {
                spawnAdd(avatarId, randomGround(), Long.MAX_VALUE / 4); // they can't be killed
            }
        }
    }

    private void raiseShield(Mob dawn, long now) {
        long barHp = MobData.getMobInfoById(dawn.getTemplateId()).getForcedMobStat().getMaxHP();
        if (barHp <= 0) {
            return;
        }
        synchronized (shieldLock) {
            shieldFull = Math.max(1, (long) (dawn.getMaxHp() * ((double) SHIELD_GAUGE_MAX / barHp)));
            shieldLeft = (long) (dawn.getMaxHp() * SHIELD_START);
            shieldUp = true;
            refreshShield(dawn, now, false);
            dawn.getField().broadcastPacket(shieldGauge(dawn, shieldPercent));
        }
    }

    /** Takes the shield down; returns the damage it still held. */
    private long dropShield() {
        synchronized (shieldLock) {
            long left = shieldUp ? shieldLeft : 0;
            shieldUp = false;
            shieldLeft = 0;
            return left;
        }
    }

    private void growShield(double ratio, boolean hit) {
        Mob dawn = getBoss();
        if (dawn == null) {
            return;
        }
        synchronized (shieldLock) {
            if (!shieldUp) {
                return;
            }
            shieldLeft = Math.min(shieldFull, shieldLeft + (long) (dawn.getMaxHp() * ratio));
            refreshShield(dawn, System.currentTimeMillis(), hit);
        }
    }

    /** GMS re-sets the shield on Seren and her body every few seconds and shows the body's gauge every second. */
    private void shieldTick(long now) {
        long elapsed;
        synchronized (shieldLock) {
            if (!shieldUp) {
                return;
            }
            elapsed = now - shieldRefreshedAt;
            if (elapsed < SHIELD_REFRESH_MS) {
                Mob body = body();
                if (body != null && shieldPercent > 0) {
                    body.getField().broadcastPacket(shieldGauge(body, shieldPercent));
                }
                return;
            }
        }
        growShield(SHIELD_PER_SECOND * elapsed / TimeUnit.SECONDS.toMillis(1), false);
    }

    /** The shield stat on her body (with its gauge) and on her, and on a hit the shield effect with her sound. */
    private void refreshShield(Mob dawn, long now, boolean hit) {
        Mob body = body();
        shieldRefreshedAt = now;
        shieldPercent = shieldPercent();
        if (body != null) {
            setShieldStat(body);
            body.getField().broadcastPacket(shieldGauge(body, shieldPercent));
        }
        setShieldStat(dawn);
        if (hit) {
            dawn.getField().broadcastPacket(shieldEffect(dawn));
        }
    }

    static OutPacket shieldGauge(Mob mob, int percent) {
        return MobPool.percentAndMax(mob.getObjectId(), percent, SHIELD_GAUGE_MAX);
    }

    static OutPacket shieldEffect(Mob dawn) {
        return MobPool.pathEffect(dawn.getObjectId(), String.format(SHIELD_EFFECT, dawn.getTemplateId()),
                SHIELD_EFFECT_PLACEMENT, false, dawn.getTemplateId());
    }

    static void setShieldStat(Mob mob) {
        mob.getTemporaryStat().addStatOptions(MobStat.ShieldGauge, new Option());
        // GMS raises Seren's calcDamageStatIndex by two for each shield set
        mob.nextCalcDamageIndex();
        mob.getField().broadcastPacket(mob.getTemporaryStat().statSetPacket((short) 0));
    }

    private int shieldPercent() {
        return shieldFull <= 0 ? 0 : (int) Math.ceil(shieldLeft * 100.0 / shieldFull);
    }

    private Mob body() {
        Field field = getField();
        if (field == null) {
            return null;
        }
        int bodyId = mob(SEREN_RAY_REF);
        for (Mob m : field.getMobs()) {
            if (m.getTemplateId() == bodyId && !m.isDead()) {
                return m;
            }
        }
        return null;
    }

    /** Dawn's shield takes her damage first; at 0 every hit still shows both gauges empty, as on GMS. */
    @Override
    public long onMobHit(Mob mob, Char dealer, long damage) {
        if (mob.getHpTagFace() == mob && getBossIds().contains(mob.getTemplateId())) {
            mob.setHpTagFace(barFace());
        }
        if (damage <= 0 || mob.getTemplateId() != mob(SEREN_DAWN)) {
            return damage;
        }
        synchronized (shieldLock) {
            if (!shieldUp) {
                return damage;
            }
            long taken = Math.min(shieldLeft, damage);
            shieldLeft -= taken;
            int percent = shieldPercent();
            if (percent != shieldPercent || percent == 0) {
                shieldPercent = percent;
                mob.getField().broadcastPacket(shieldGauge(mob, percent));
                Mob body = body();
                if (body != null) {
                    body.getField().broadcastPacket(shieldGauge(body, percent));
                }
            }
            return damage - taken;
        }
    }
}
