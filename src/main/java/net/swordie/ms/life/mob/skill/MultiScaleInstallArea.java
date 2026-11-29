package net.swordie.ms.life.mob.skill;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One level of a mob skill's multiScaleInstallArea (Skill.wz MobSkill 248, Verus Hilla's poison mist): a round area
 * at a random spot that grows and shrinks in timed steps, one of the level's scaleInfo patterns per cast.
 */
public final class MultiScaleInstallArea {

    private static final Logger log = LogManager.getLogger(MultiScaleInstallArea.class);
    private static final int AREA_INDEX = 0;
    /** Levels are keyed skill * LEVEL_KEY + level, as the other MobSkill caches. */
    private static final int LEVEL_KEY = 1000;
    static final int NEXT_AREA_TICK_MS = 1000;

    /** One step of a scale pattern: how long it lasts, the size it grows or shrinks to (%), the tile it shows. */
    public record Step(int time, int scale, String tile) {
    }

    /** The area one cast makes, in the block AFFECTED_AREA_CREATED carries for it (272 0x140deac90). */
    public record Shape(int areaIndex, int radius, int scale, List<Step> steps) {

        public int duration() {
            return steps.stream().mapToInt(Step::time).sum();
        }

        public void encode(OutPacket outPacket) {
            outPacket.encodeInt(areaIndex);
            outPacket.encodeInt(radius);
            outPacket.encodeInt(duration());
            outPacket.encodeInt(scale);
            outPacket.encodeInt(scale);
            outPacket.encodeInt(steps.size());
            for (Step step : steps) {
                outPacket.encodeInt(step.time());
                outPacket.encodeInt(step.scale());
                outPacket.encodeString(step.tile());
            }
        }
    }

    private static volatile Map<Integer, MultiScaleInstallArea> levels;

    private final int radius;
    private final int scale;
    private final int randomDelay;
    private final Position lt;
    private final Position rb;
    private final List<List<Step>> patterns;

    public MultiScaleInstallArea(int radius, int scale, int randomDelay, Position lt, Position rb, List<List<Step>> patterns) {
        this.radius = radius;
        this.scale = scale;
        this.randomDelay = randomDelay;
        this.lt = lt;
        this.rb = rb;
        this.patterns = List.copyOf(patterns);
    }

    public int getRadius() {
        return radius;
    }

    public List<List<Step>> getPatterns() {
        return patterns;
    }

    /** The area of one cast: one of the scale patterns, picked at random. */
    public Shape pickShape() {
        return new Shape(AREA_INDEX, radius, scale, Util.getRandomFromCollection(patterns));
    }

    /** Where the area's centre goes: a random spot in info lt/rb (field coordinates, as on GMS), else the fallback. */
    public Position pickCenter(Position fallback) {
        if (lt == null || rb == null) {
            return fallback;
        }
        return new Position(Util.getRandom(lt.getX(), rb.getX()), Util.getRandom(lt.getY(), rb.getY()));
    }

    /** The area's spawn delay in the area packet's 100 ms steps, below info randomDelay. */
    public short pickDelay() {
        return (short) Util.getRandom(0, randomDelay / AffectedArea.DELAY_STEP_MS);
    }

    /**
     * The delay of an area cast as the previous one ends: below info randomDelay, plus the skill's interval when that is
     * longer than an area lasts (GMS: 0-14 on Hard, level 1, 10 s; 201-205 on Normal, level 3, 20 s).
     */
    public short pickFollowUpDelay(Shape shape, int intervalMs) {
        int wait = intervalMs > randomDelay + shape.duration() + NEXT_AREA_TICK_MS ? intervalMs : 0;
        return (short) (pickDelay() + wait / AffectedArea.DELAY_STEP_MS);
    }

    /** When the next area is cast: once this one has shown and run out, on the next server tick (GMS: 0.1-1 s later). */
    public static long nextAreaIn(AffectedArea aa) {
        return (long) aa.getDelay() * AffectedArea.DELAY_STEP_MS + aa.getDuration() + Util.getRandom(0, NEXT_AREA_TICK_MS);
    }

    /** The level's data, or null when the skill level has no multiScaleInstallArea. */
    public static MultiScaleInstallArea get(int skill, int level) {
        if (levels == null) {
            load();
        }
        return levels.get(skill * LEVEL_KEY + level);
    }

    private static synchronized void load() {
        if (levels != null) {
            return;
        }
        Map<Integer, MultiScaleInstallArea> read = new HashMap<>();
        try {
            var file = new WzFile(ServerConstants.WZ_DIR + "/Skill001.wz");
            WzObject<?, ?> mobSkill = file.getChild("MobSkill");
            int skill = MobSkillID.TrueHillaMultiScaleInstallArea.getVal();
            WzObject<?, ?> node = mobSkill == null ? null : mobSkill.getChild(skill + ".img");
            if (node == null) {
                log.warn("multiScaleInstallArea: no MobSkill " + skill + " in " + file.getSource());
            } else {
                read.putAll(levelsOf(skill, node));
            }
            file.clear();
        } catch (RuntimeException e) {
            log.warn("multiScaleInstallArea: can't read Skill.wz MobSkill: " + e);
        }
        levels = read;
    }

    /** The levels of one MobSkill image that have a multiScaleInstallArea, as skill * LEVEL_KEY + level. */
    static Map<Integer, MultiScaleInstallArea> levelsOf(int skill, WzObject<?, ?> skillNode) {
        Map<Integer, MultiScaleInstallArea> read = new HashMap<>();
        WzObject<?, ?> levelTop = skillNode.getChild("level");
        if (levelTop == null) {
            return read;
        }
        for (WzObject<?, ?> level : levelTop) {
            WzObject<?, ?> msia = level.getChild("multiScaleInstallArea");
            if (!Util.isNumber(level.getName()) || msia == null) {
                continue;
            }
            MultiScaleInstallArea area = of(msia);
            if (area != null) {
                read.put(skill * LEVEL_KEY + Integer.parseInt(level.getName()), area);
            }
        }
        return read;
    }

    static MultiScaleInstallArea of(WzObject<?, ?> msia) {
        WzObject<?, ?> areaInfo = child(msia, "areaInfo", String.valueOf(AREA_INDEX), "info");
        WzObject<?, ?> scaleInfo = child(msia, "areaInfo", String.valueOf(AREA_INDEX), "scaleInfo");
        WzObject<?, ?> info = msia.getChild("info");
        if (areaInfo == null || scaleInfo == null) {
            return null;
        }
        List<List<Step>> patterns = new ArrayList<>();
        for (int p = 0; scaleInfo.getChild(String.valueOf(p)) != null; p++) {
            WzObject<?, ?> pattern = scaleInfo.getChild(String.valueOf(p));
            List<Step> steps = new ArrayList<>();
            for (int s = 0; pattern.getChild(String.valueOf(s)) != null; s++) {
                WzObject<?, ?> step = pattern.getChild(String.valueOf(s));
                WzObject<?, ?> tile = step.getChild("tile");
                steps.add(new Step(intOf(step, "time"), intOf(step, "scale"), tile == null ? "" : tile.toString()));
            }
            if (!steps.isEmpty()) {
                patterns.add(steps);
            }
        }
        if (patterns.isEmpty()) {
            return null;
        }
        return new MultiScaleInstallArea(intOf(areaInfo, "radius"), intOf(areaInfo, "scale"),
                info == null ? 0 : intOf(info, "randomDelay"),
                info == null ? null : vectorOf(info, "lt"), info == null ? null : vectorOf(info, "rb"), patterns);
    }

    private static WzObject<?, ?> child(WzObject<?, ?> node, String... path) {
        WzObject<?, ?> at = node;
        for (String name : path) {
            at = at == null ? null : at.getChild(name);
        }
        return at;
    }

    private static int intOf(WzObject<?, ?> node, String name) {
        return node.getChild(name) instanceof WzProperty<?> p ? p.getIntValue() : 0;
    }

    private static Position vectorOf(WzObject<?, ?> node, String name) {
        return node.getChild(name) instanceof WzProperty<?> p && p.getValue() instanceof Point point ? new Position(point) : null;
    }
}
