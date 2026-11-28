package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.field.LimboFieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.enums.WeatherEffNoticeType;
import net.swordie.ms.handlers.MobPatternHandler;
import net.swordie.ms.handlers.PatternHotfixHandler;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.MapDynamicObjects;
import net.swordie.ms.world.field.Portal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limbo (maplestorywiki.net, GMS): Normal, Hard; level 285, 30 minutes, 1-3 players, no death count.
 * <ul>
 *     <li>Phase 1: Specter A and Specter B take turns; they share Test Subject AB's HP.</li>
 *     <li>Phase 2: Specter C for half of Test Subject CD's HP, then Specter D for the other half.</li>
 *     <li>Phase 3: Limbo Enlightened by Dark Truth and by Light Truth take turns (one HP).</li>
 * </ul>
 * Erosion is kept per player: a death adds 150, falling into a pit portal 50, an erosion area 10 then 3 a second,
 * a pattern hit its PatternSystem SkillData incFailGauge (Normal / Hard values, e.g. the legs 10 / 15), and at each
 * turn the risk left (1000 at the turn's start, 100 less per Spirit Purification) adds risk / 10;
 * 1000 takes the player out. Spirit Purification energy fills by 15 every second tick and by 20 once the player has
 * gone a while unhit, a hit takes 70 off, and a full gauge lets the Interact key purify, which brings back the broken
 * Phase 1 platform nearest the player. Specter B's platform patterns break one platform, or two two apart. Not run:
 * Phase 2's rising risk, the Soul Blossoms, the Shadow of the Source and the polluted areas.
 */
public class LimboInstanceHelper extends StagedBossHelper {

    /** Limbo's PatternSystem categories: Specter A 1010 to Limbo's last special pattern 1035. */
    private static final int PATTERN_CATEGORY_FIRST = 1010;
    private static final int PATTERN_CATEGORY_LAST = 1035;
    private static final int KEY_PER_CATEGORY = 100_000;
    /** SkillData key of the erosion a pattern hit adds. */
    private static final String HIT_EROSION_KEY = "incFailGauge";
    private static final int PIT_EROSION = 50;
    /** Specter D's pit portal fires again while the player is still inside it; repeats this close count once. */
    private static final long PIT_REPEAT_MS = 3000;
    /**
     * Phase 1's area pit counts again only after this long (inferred: GMS gives Erosion to falls 630 ms apart, so a
     * repeat sooner than that is the same fall).
     */
    private static final long AREA_PIT_REPEAT_MS = 500;
    /** How far above a platform's foothold GMS puts a player back from the pit (y -2 over Phase 1's platforms at 3). */
    private static final int PIT_RETURN_LIFT = 5;
    private static final int AREA_ENTER_EROSION = 10;
    private static final int AREA_TICK_EROSION = 3;
    private static final long AREA_TICK_MIN_MS = 900;
    private static final int ENERGY_MAX = 100;
    private static final int ENERGY_GAIN = 15;
    private static final int ENERGY_GAIN_TICKS = 2;
    private static final long ENERGY_TICK_MS = 1150;
    private static final int CALM_ENERGY_GAIN = 20;
    private static final long CALM_MS = 3400;
    private static final int HIT_ENERGY_LOSS = 70;
    private static final int RISK_MAX = 1000;
    private static final int PURIFY_RISK = 100;
    private static final int RISK_PER_EROSION = 10;
    private static final int PURIFY_SKILL_FIRST = 80003732;
    private static final int PURIFY_SKILL_LAST = 80003736;
    private static final String PLATFORM_PREFIX = "limbo1_";
    private static final int ONE_PLATFORM_CATEGORY = 1013;
    private static final int ONE_PLATFORM_PATTERN = 2;
    private static final int TWO_PLATFORMS_CATEGORY = 1012;
    private static final int TWO_PLATFORMS_PATTERN = 1;
    private static final int TWO_PLATFORMS_GAP = 2;
    private static final int PLATFORM_SHOWN = 1;
    private static final long TURN_MS = 105_600;
    private static final long TURN_NOTICE_LEAD_MS = 7_500;
    private static final long TURN_SOON_LEAD_MS = 3_250;
    private static final int TURN_SHOUT_MS = 2500;
    /** phase() of field type 383, whose client reads the turn packets without the side byte (272 vtable 0x147d2cb98). */
    private static final int SIDELESS_TURN_PHASE = 2;
    private static final String TURN_SOON = "The space will transform soon transform. If you don't use enough cleansing energy, your erosion will worsen.";
    private static final String EROSION_WORSENED = "The erosion worsened because you didn't use enough cleansing energy.";
    private static final String FIRST_FORM_TURN = "A powerful soul created an erosive area.";
    private static final String SECOND_FORM_TURN = "The platform will occasionally sink due to the source.";
    /** PatternSystem.img bossData/limbo/common/weatherMsg/0: the notice GMS shows with TURN_SOON in phase 1. */
    static final String TURN_SOON_SHOUT = "Squirm all you want, but there is no escape!";
    private static final String FIRST_FORM_SHOUT = "Despair bears down upon you!";
    private static final String SECOND_FORM_SHOUT = "Ha ha ha! You've nowhere to run!";
    private static final String SOUL_AREA_TOUCHED = "Touching areas of overwhelming souls will cause the erosion to worsen.";

    private volatile int mode = -1;
    private Stage[] stages;
    private final Map<Integer, Long> lastFall = new ConcurrentHashMap<>();
    private final Map<Integer, Long> lastAreaTick = new ConcurrentHashMap<>();
    private final Map<Integer, Integer> energyByChar = new ConcurrentHashMap<>();
    private final Map<Integer, Long> calmSince = new ConcurrentHashMap<>();
    private final Set<String> brokenPlatforms = ConcurrentHashMap.newKeySet();
    private long energyTicks;
    private volatile int risk = RISK_MAX;

    private int mode() {
        if (mode < 0) {
            Object prop = getInstance() == null ? null : getInstance().getProperty(BossConstants.LIMBO_MODE_KEY);
            int m = prop instanceof Number n ? n.intValue() : -1;
            if (m < 0 && getInstance() != null) {
                m = BossConstants.modeByFieldBase(BossConstants.LIMBO_FIELD_BASE, getInstance().getEnterFieldId());
            }
            mode = Math.max(0, Math.min(1, m));
        }
        return mode;
    }

    @Override
    protected synchronized Stage[] stages() {
        if (stages == null) {
            int m = mode();
            int f = BossConstants.LIMBO_FIELD_BASE[m];
            int b = BossConstants.LIMBO_BASE[m];
            stages = new Stage[]{
                    new Stage(f + 100, b + 6, BossConstants.LIMBO_P1_HP[m], new int[]{b, b + 2}, 0, 2, 3),
                    new Stage(f + 300, b + 35, BossConstants.LIMBO_P2_HALF_HP[m], new int[]{b + 13}, 0, 5, 1),
                    new Stage(f + 500, b + 35, BossConstants.LIMBO_P2_HALF_HP[m], new int[]{b + 15}, 0, 4, -14),
                    new Stage(f + 700, b + 32, BossConstants.LIMBO_P3_HP[m], new int[]{b + 20, b + 25}, 0, 4,
                            -18)};
        }
        return stages;
    }

    /**
     * Fallback attacks, from PatternSystem.img (fixDamR % max HP, cooltimeMS) of each Specter's pattern category:
     * A 1010, B 1012, C 1018, D 1021, Dark 1023, Light 1029; Normal / Hard.
     */
    @Override
    protected FallbackAttack[] fallbackAttacks(int stage, int fighterId) {
        boolean hard = mode() == 1;
        return switch (fighterId - BossConstants.LIMBO_BASE[mode()]) {
            case 0 -> new FallbackAttack[]{new FallbackAttack(20, 10_000, 1400, 350),
                    new FallbackAttack(30, 10_000, 1500, 300), new FallbackAttack(30, 10_000, 1200, 300),
                    new FallbackAttack(20, 25_000, 1500, 600)};
            case 2 -> new FallbackAttack[]{new FallbackAttack(hard ? 60 : 50, 8_000, 1200, 300),
                    new FallbackAttack(40, 60_000, 1500, 500), new FallbackAttack(80, 45_000, 1500, 250)};
            case 13 -> new FallbackAttack[]{new FallbackAttack(30, 6_000, 1200, 300),
                    new FallbackAttack(25, 12_000, 1600, 400), new FallbackAttack(25, 12_000, 1600, 400)};
            case 15 -> new FallbackAttack[]{new FallbackAttack(hard ? 45 : 40, 20_000, 1200, 500),
                    new FallbackAttack(hard ? 45 : 40, 8_000, 2000, 300)};
            case 20 -> new FallbackAttack[]{new FallbackAttack(hard ? 25 : 20, 8_000, 1100, 300),
                    new FallbackAttack(hard ? 35 : 30, 13_000, 1500, 300), new FallbackAttack(20, 23_000, 1200, 250),
                    new FallbackAttack(50, 30_000, 2100, 400)};
            case 25 -> new FallbackAttack[]{new FallbackAttack(hard ? 30 : 20, 6_000, 1400, 300),
                    new FallbackAttack(30, 28_000, 1200, 500)};
            default -> new FallbackAttack[0];
        };
    }

    @Override
    protected int rewardFieldId() {
        return BossConstants.LIMBO_FIELD_BASE[mode()] + 800;
    }

    @Override
    protected int chestId() {
        return BossConstants.LIMBO_BASE[mode()] + 34;
    }

    @Override
    protected Position chestPos() {
        return new Position(331, 754);
    }

    @Override
    protected String bossName() {
        return "Limbo";
    }

    @Override
    protected Gauge gauge() {
        return Gauge.PER_PLAYER_RISING;
    }

    @Override
    protected String gaugeName() {
        return "Erosion";
    }

    @Override
    protected int[] gaugeCost() {
        return new int[]{150};
    }

    @Override
    protected boolean gaugeChat() {
        return false;
    }

    /** A fall into Specter D's pit (Phase 2, a script portal). */
    public void onPitFall(Char chr) {
        long now = System.currentTimeMillis();
        Long last = lastFall.put(chr.getId(), now);
        if (last != null && now - last < PIT_REPEAT_MS) {
            return;
        }
        chr.write(WvsContext.message(MessagePacket.systemMessage(SOUL_AREA_TOUCHED)));
        changePlayerGauge(chr, PIT_EROSION, "fall");
    }

    /**
     * A fall below Specter A and B's platforms (Phase 1, the area portal pt04): GMS puts the player back on the middle
     * of the standing platform nearest the fall with Specter B's platform hit, then gives the notice, the area
     * portal's unlock (if a USER_PORTAL_AREA_REQUEST awaits it) and the Erosion.
     */
    public void onAreaPitFall(Char chr) {
        Position back = pitReturn(chr);
        if (back != null) {
            chr.write(UserLocal.bossPatternTeleport(PatternHotfixHandler.patternKey(ONE_PLATFORM_CATEGORY, mode(),
                    ONE_PLATFORM_PATTERN), back.getX(), back.getY()));
        }
        long now = System.currentTimeMillis();
        Long last = lastFall.put(chr.getId(), now);
        if (last != null && now - last < AREA_PIT_REPEAT_MS) {
            chr.unlockPortalArea();
            return;
        }
        chr.write(WvsContext.message(MessagePacket.systemMessage(SOUL_AREA_TOUCHED)));
        chr.unlockPortalArea();
        changePlayerGauge(chr, PIT_EROSION, "fall");
    }

    /** The middle of the standing Phase 1 platform nearest the character; the map's start point when none stands. */
    private Position pitReturn(Char chr) {
        Field field = getField();
        if (field == null || stageIndex() != 0 || chr.getPosition() == null) {
            return null;
        }
        int x = chr.getPosition().getX();
        return MapDynamicObjects.platforms(field.getId()).stream()
                .filter(p -> p.object().name().startsWith(PLATFORM_PREFIX) && !brokenPlatforms.contains(p.object().name()))
                .min(Comparator.comparingInt(p -> Math.abs(p.centerX() - x)))
                .map(p -> new Position(p.centerX(), p.y() - PIT_RETURN_LIFT))
                .orElseGet(() -> {
                    Portal start = field.getInfo() == null ? null : field.getInfo().getDefaultPortal();
                    return start == null ? null : new Position(start.getX(), start.getY());
                });
    }

    public void onErosionArea(Char chr, boolean stillInside) {
        if (chr.getField() != getField()) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = lastAreaTick.get(chr.getId());
        if (stillInside && last != null && now - last < AREA_TICK_MIN_MS) {
            return;
        }
        lastAreaTick.put(chr.getId(), now);
        changePlayerGauge(chr, stillInside ? AREA_TICK_EROSION : AREA_ENTER_EROSION, "area");
    }

    public synchronized void onPurify(Char chr, int skillId, int x) {
        Integer energy = energyByChar.get(chr.getId());
        if (chr.getField() != getField() || skillId < PURIFY_SKILL_FIRST || skillId > PURIFY_SKILL_LAST
                || energy == null || energy < ENERGY_MAX) {
            return;
        }
        energyByChar.put(chr.getId(), 0);
        chr.write(LimboFieldPacket.energy(phase(), 0, true));
        risk = Math.max(0, risk - PURIFY_RISK);
        broadcastFight(LimboFieldPacket.risk(risk));
        platforms().stream()
                .filter(p -> brokenPlatforms.contains(p.name()))
                .min(Comparator.comparingInt(p -> Math.abs(p.x() - x)))
                .ifPresent(p -> {
                    brokenPlatforms.remove(p.name());
                    broadcastFight(LimboFieldPacket.platformsRestored(skillId, List.of(p.name())));
                    broadcastFight(FieldPacket.dynamicObjVisible(p.name(), PLATFORM_SHOWN, stamp()));
                });
    }

    /** Phase 1's breakable platforms (limbo1_0 to limbo1_8, left to right), from the map's dynamic objects. */
    private List<MapDynamicObjects.DynamicObject> platforms() {
        Field field = getField();
        if (field == null || stageIndex() != 0) {
            return List.of();
        }
        return MapDynamicObjects.of(field.getId()).stream()
                .filter(o -> o.name().startsWith(PLATFORM_PREFIX))
                .sorted(Comparator.comparingInt(o -> platformIndex(o.name())))
                .toList();
    }

    private static int platformIndex(String name) {
        try {
            return Integer.parseInt(name.substring(PLATFORM_PREFIX.length()));
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }

    /**
     * Specter B's sinking platforms: pattern 1013 n002 breaks one standing platform, 1012 n001 a platform and the
     * one two to its left (only those still standing).
     */
    @Override
    public synchronized MobPatternHandler.RunObjects patternObjects(Mob mob,
                                                                    PatternHotfixHandler.PatternInfo pattern) {
        boolean one = pattern.id()
                == PatternHotfixHandler.patternKey(ONE_PLATFORM_CATEGORY, mode(), ONE_PLATFORM_PATTERN);
        boolean two = pattern.id()
                == PatternHotfixHandler.patternKey(TWO_PLATFORMS_CATEGORY, mode(), TWO_PLATFORMS_PATTERN);
        if (!one && !two) {
            return MobPatternHandler.RunObjects.NONE;
        }
        List<String> standing = platforms().stream().map(MapDynamicObjects.DynamicObject::name)
                .filter(n -> !brokenPlatforms.contains(n)).toList();
        List<String> first = two ? standing.stream().filter(n -> platformIndex(n) >= TWO_PLATFORMS_GAP).toList()
                : standing;
        if (first.isEmpty()) {
            return MobPatternHandler.RunObjects.NONE;
        }
        String pick = Util.getRandomFromCollection(first);
        List<String> names = new ArrayList<>(List.of(pick));
        if (two) {
            String other = PLATFORM_PREFIX + (platformIndex(pick) - TWO_PLATFORMS_GAP);
            if (standing.contains(other)) {
                names.add(other);
            }
        }
        brokenPlatforms.addAll(names);
        return new MobPatternHandler.RunObjects(names, stamp());
    }

    @Override
    public void onChrHitByMob(Char chr, int mobTemplateId, int dmgAmount) {
        super.onChrHitByMob(chr, mobTemplateId, dmgAmount);
        if (dmgAmount <= 0 || chr.getField() != getField()) {
            return;
        }
        synchronized (this) {
            calmSince.put(chr.getId(), System.currentTimeMillis());
            Integer energy = energyByChar.get(chr.getId());
            if (energy != null && energy > 0) {
                int left = Math.max(0, energy - HIT_ENERGY_LOSS);
                energyByChar.put(chr.getId(), left);
                chr.write(LimboFieldPacket.energy(phase(), left, false));
            }
        }
    }

    /**
     * The client's report of a pattern attack hitting this player (its global pattern key): as on GMS, the pattern's
     * SkillData incFailGauge is added to the player's Erosion; a pattern without one adds nothing.
     */
    public void onPatternAttackHit(Char chr, int patternKey) {
        int category = patternKey / KEY_PER_CATEGORY;
        if (chr.getField() != getField() || category < PATTERN_CATEGORY_FIRST || category > PATTERN_CATEGORY_LAST) {
            return;
        }
        PatternHotfixHandler.PatternInfo pattern = PatternHotfixHandler.pattern(patternKey);
        int erosion = pattern == null ? 0 : pattern.skill(HIT_EROSION_KEY);
        if (erosion > 0) {
            changePlayerGauge(chr, erosion, "hit");
        }
    }

    /**
     * A pattern's SkillData/message, shown as on GMS before the run starts: the chat line, then the weather notice
     * (Specter A's Abyss Watcher, Limbo's platform interference, Specter C's chain explosion, ...).
     */
    @Override
    public void onPatternStarting(Mob mob, PatternHotfixHandler.PatternInfo pattern) {
        super.onPatternStarting(mob, pattern);
        int category = pattern.id() / KEY_PER_CATEGORY;
        PatternHotfixHandler.GaugeMessage message = pattern.message();
        if (message == null || category < PATTERN_CATEGORY_FIRST || category > PATTERN_CATEGORY_LAST) {
            return;
        }
        if (message.system() != null) {
            broadcastFight(WvsContext.message(MessagePacket.systemMessage(message.system())));
        }
        if (message.weather() != null) {
            broadcastFight(WvsContext.weatherEffectNotice(message.type(), message.weather(), message.durationMs()));
        }
    }

    @Override
    protected void startMechanics() {
        super.startMechanics();
        every(ENERGY_TICK_MS, this::energyTick);
    }

    private synchronized void energyTick() {
        Field field = getField();
        if (field == null) {
            return;
        }
        boolean gain = ++energyTicks % ENERGY_GAIN_TICKS == 0;
        long now = System.currentTimeMillis();
        for (Char chr : new ArrayList<>(field.getChars())) {
            if (chr.getHP() <= 0 || !energyByChar.containsKey(chr.getId())) {
                continue;
            }
            if (gain) {
                addEnergy(chr, ENERGY_GAIN);
            }
            long calm = calmSince.getOrDefault(chr.getId(), now);
            if (now - calm >= CALM_MS && energyByChar.get(chr.getId()) < ENERGY_MAX) {
                calmSince.put(chr.getId(), now);
                addEnergy(chr, CALM_ENERGY_GAIN);
            }
        }
    }

    private void addEnergy(Char chr, int gain) {
        int energy = energyByChar.get(chr.getId());
        if (energy < ENERGY_MAX) {
            int next = Math.min(ENERGY_MAX, energy + gain);
            energyByChar.put(chr.getId(), next);
            chr.write(LimboFieldPacket.energy(phase(), next, false));
        }
    }

    @Override
    protected void onStageStarted(int index) {
        brokenPlatforms.clear();
        risk = RISK_MAX;
        if (stages()[index].forms().length > 1) {
            scheduleTurn(index);
        }
    }

    private void scheduleTurn(int index) {
        later(TURN_MS - TURN_NOTICE_LEAD_MS, () -> turnWarning(index));
        later(TURN_MS - TURN_SOON_LEAD_MS, () -> {
            if (stageIndex() == index) {
                broadcastFight(phase() == SIDELESS_TURN_PHASE ? LimboFieldPacket.turnSoon()
                        : LimboFieldPacket.turnSoon(formTurn() % 2 == 0));
            }
        });
        later(TURN_MS, () -> turn(index));
    }

    /** The warning before the space transforms: the chat line, and in phase 1 also Limbo's notice, as on GMS. */
    void turnWarning(int index) {
        if (stageIndex() != index) {
            return;
        }
        systemNotice(TURN_SOON);
        if (index == 0) {
            bossNotice(WeatherEffNoticeType.Limbo, TURN_SOON_SHOUT, TURN_SHOUT_MS);
        }
    }

    private void turn(int index) {
        if (stageIndex() != index) {
            return;
        }
        int left;
        synchronized (this) {
            left = risk;
            risk = RISK_MAX;
        }
        if (left > 0) {
            systemNotice(EROSION_WORSENED);
        }
        if (left < RISK_MAX) {
            broadcastFight(LimboFieldPacket.risk(RISK_MAX));
        }
        boolean firstForm = formTurn() % 2 == 1;
        broadcastFight(phase() == SIDELESS_TURN_PHASE ? LimboFieldPacket.turn(firstForm ? 0 : 1)
                : LimboFieldPacket.turn(firstForm));
        if (index == 0) {
            systemNotice(firstForm ? FIRST_FORM_TURN : SECOND_FORM_TURN);
            bossNotice(WeatherEffNoticeType.Limbo, firstForm ? FIRST_FORM_SHOUT : SECOND_FORM_SHOUT, TURN_SHOUT_MS);
        }
        swapForm();
        Field field = getField();
        if (left > 0 && field != null) {
            for (Char chr : new ArrayList<>(field.getChars())) {
                changePlayerGauge(chr, left / RISK_PER_EROSION, "turn");
            }
        }
        scheduleTurn(index);
    }

    @Override
    public void onWarp(Char chr, Field oldField, Field newField) {
        energyByChar.remove(chr.getId());
        calmSince.remove(chr.getId());
        super.onWarp(chr, oldField, newField);
    }

    @Override
    public void onLeave(Char chr, Field oldField, Field newField) {
        super.onLeave(chr, oldField, newField);
        energyByChar.remove(chr.getId());
        calmSince.remove(chr.getId());
        lastAreaTick.remove(chr.getId());
        if (oldField != null && oldField == getField()) {
            OutPacket remove = LimboFieldPacket.erosionRemove(stamp(), chr.getId());
            for (Char other : new ArrayList<>(oldField.getChars())) {
                if (other != chr) {
                    other.write(remove);
                }
            }
        }
    }

    private void broadcastFight(OutPacket packet) {
        Field field = getField();
        if (field != null) {
            field.broadcastPacket(packet);
        }
    }

    private static int stamp() {
        return (int) System.currentTimeMillis();
    }

    /** The client's phase number for each stage's field type (380 / 381 / 382 / 383). */
    private int phase() {
        return switch (stageIndex()) {
            case 0 -> 0;
            case 1, 2 -> 1;
            default -> 2;
        };
    }

    @Override
    protected void sendGauge(Char chr, int value) {
        Map<Integer, Integer> erosion = new LinkedHashMap<>();
        erosion.put(chr.getId(), value);
        Field field = getField();
        if (field != null) {
            for (Char other : new ArrayList<>(field.getChars())) {
                erosion.putIfAbsent(other.getId(), gaugeValue(other));
            }
        }
        if (stageIndex() == 0 && field != null) {
            chr.write(FieldPacket.footholdAppear(MapDynamicObjects.of(field.getId()).stream()
                    .filter(o -> !brokenPlatforms.contains(o.name()))
                    .sorted(Comparator.comparing(MapDynamicObjects.DynamicObject::name))
                    .toList()));
        }
        int stamp = stamp();
        chr.write(LimboFieldPacket.erosionList(stamp, erosion));
        chr.write(LimboFieldPacket.erosionList(stamp, erosion));
        energyByChar.put(chr.getId(), 0);
        calmSince.put(chr.getId(), System.currentTimeMillis());
        chr.write(LimboFieldPacket.init(phase(), 0, risk));
    }

    @Override
    protected void sendGaugeChange(Char chr, int value) {
        broadcastFight(LimboFieldPacket.erosionList(stamp(), Map.of(chr.getId(), value)));
    }
}
