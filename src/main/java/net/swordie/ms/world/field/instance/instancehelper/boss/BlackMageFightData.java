package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.field.MapDynamicObjects;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * The Black Mage fight's schedule (resources/data/blackmage-fight.tsv, by mode and phase) and the field skill data it
 * runs on: the crimson columns of the phase 2 timer (Skill.wz FieldSkill.img 100017 BMTrigger2), the phase 3 power of
 * creation and destruction (100006 BMTrigger3), the falling obstacles (100010 BMObstacle, with the per-atom values of
 * resources/data/blackmage-obstacles.tsv), the summons (100005) and the phase 3 platforms (the map's dynamic objects).
 */
public final class BlackMageFightData {

    private static final Logger log = LogManager.getLogger(BlackMageFightData.class);

    public enum Kind {holder, linked, ref, skill, attack, wave, timer, timerskill, walls, trigger, marks, notice, popup, clear,
        obstacle, zone, summon, scene, shield}

    /** One row; times in ms from the phase's start. */
    public record Entry(Kind kind, int id, int level, int x, int y, int first, int period, int action, int actor,
                        int arg, int lead, int ms, int[] xs, int[] xs2, String text) {
    }

    /** A column of the crimson lightning: a segment with a width. */
    public record Column(int sx, int sy, int ex, int ey, int width) {
        boolean contains(int x, int y) {
            double dx = ex - sx, dy = ey - sy, len2 = dx * dx + dy * dy;
            double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, ((x - sx) * dx + (y - sy) * dy) / len2));
            double px = sx + t * dx - x, py = sy + t * dy - y;
            return px * px + py * py <= (width / 2.0) * (width / 2.0);
        }
    }

    /** One BMTrigger2 set: picked by the boss's action, its columns strike delay ms after actionDelay. */
    public record Trigger(int index, int action, int actionDelay, int delay, int duration, List<Column> columns) {
        public boolean hits(int x, int y) {
            for (Column c : columns) {
                if (c.contains(x, y)) {
                    return true;
                }
            }
            return false;
        }
    }

    /** The power of creation and destruction: the sets the boss's action picks (action, delay), its area and time. */
    public record Ultimate(List<int[]> sets, int ltX, int ltY, int rbX, int rbY, int time) {
        public boolean inArea(int x, int y) {
            return x >= ltX && x <= rbX && y >= ltY && y <= rbY;
        }
    }

    /** A BMObstacle level: atoms of one type in a row from lt to rb, widthGap apart, one after another. */
    public record Obstacle(int atomType, int gapMin, int gapMax, boolean dirShuffle, boolean dirToLeft, int delay,
                           int delayGap, int delayOffMin, int delayOffMax, int ltX, int y, int rbX) {
    }

    /** Values of one atom type that the client does not have (blackmage-obstacles.tsv); endY null = the floor. */
    public record AtomInfo(int createType, int range, int damR, int height, int speedMin, int speedMax, int maxPMin,
                           int maxPMax, double angle, Integer endY) {
    }

    /** A summon level: type 0 = every position, 1 = count of them at random; mobs.get(i) goes to positions.get(i). */
    public record Summon(int type, int count, List<Integer> mobs, List<Point> positions) {
    }

    /** A platform of the phase 3 map: its dynamic object and the foothold it carries (x1-x2 at fy). */
    public record Platform(String name, int x, int y, int x1, int x2, int fy) {
    }

    private static final Supplier<Map<String, Map<Integer, List<Entry>>>> FIGHT = DataTable.cached("blackmage-fight",
            BlackMageFightData::build);
    private static final Supplier<Map<Integer, AtomInfo>> ATOMS = DataTable.cached("blackmage-obstacles",
            BlackMageFightData::buildAtoms);
    private static final Map<String, List<Trigger>> TRIGGERS = new ConcurrentHashMap<>();
    private static final Map<String, Optional<Ultimate>> ULTIMATES = new ConcurrentHashMap<>();
    private static final Map<String, Optional<Obstacle>> OBSTACLES = new ConcurrentHashMap<>();
    private static final Map<String, Optional<Summon>> SUMMONS = new ConcurrentHashMap<>();
    private static final Map<Integer, List<Platform>> PLATFORMS = new ConcurrentHashMap<>();

    private BlackMageFightData() {
    }

    private static Map<String, Map<Integer, List<Entry>>> build(DataTable t) {
        Map<String, Map<Integer, List<Entry>>> res = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            try {
                Entry e = new Entry(Kind.valueOf(r.str("kind").trim()), r.i("id", 0), r.i("level", 0), r.i("x", 0),
                        r.i("y", 0), r.i("first", 0), r.i("period", 0), r.i("action", -1), r.i("actor", 0),
                        r.i("arg", 0), r.i("lead", 0), r.i("ms", 0), r.ints("xs"), r.ints("xs2"), r.str("text"));
                res.computeIfAbsent(r.str("mode").trim(), k -> new HashMap<>())
                        .computeIfAbsent(r.i("phase"), k -> new ArrayList<>()).add(e);
            } catch (RuntimeException ex) {
                log.error("blackmage-fight.tsv line " + r.line() + " skipped", ex);
            }
        }
        return res;
    }

    private static Map<Integer, AtomInfo> buildAtoms(DataTable t) {
        Map<Integer, AtomInfo> res = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            try {
                res.put(r.i("atom"), new AtomInfo(r.i("createType", 0), r.i("range"), r.i("damR"), r.i("height", 0),
                        r.i("speedMin"), r.i("speedMax"), r.i("maxPMin"), r.i("maxPMax"), r.has("angle") ? r.d("angle") : 0,
                        r.has("endY") ? r.i("endY") : null));
            } catch (RuntimeException ex) {
                log.error("blackmage-obstacles.tsv line " + r.line() + " skipped", ex);
            }
        }
        return res;
    }

    /** The rows of one mode's phase (1-4); empty when the table has none. */
    public static List<Entry> phase(String mode, int phase) {
        return FIGHT.get().getOrDefault(mode, Collections.emptyMap()).getOrDefault(phase, Collections.emptyList());
    }

    /** The first row of a kind in a phase, or null. */
    public static Entry first(String mode, int phase, Kind kind) {
        for (Entry e : phase(mode, phase)) {
            if (e.kind() == kind) {
                return e;
            }
        }
        return null;
    }

    /** BMTrigger2 of a field skill level; read once, empty when the data is missing. */
    public static List<Trigger> triggers(int skillId, int slv) {
        return TRIGGERS.computeIfAbsent(skillId + "/" + slv, k -> readTriggers(skillId, slv));
    }

    private static List<Trigger> readTriggers(int skillId, int slv) {
        List<Trigger> res = new ArrayList<>();
        try {
            WzObject<?, ?> img = new WzFile(ServerConstants.WZ_DIR + "/Skill.wz").getChild("FieldSkill.img");
            WzObject<?, ?> sets = img == null ? null : img.getChildByPath(skillId + "/level/" + slv + "/BMTrigger2");
            if (sets == null) {
                log.warn("FieldSkill.img " + skillId + " level " + slv + " has no BMTrigger2");
                return res;
            }
            for (WzObject<?, ?> set : sets) {
                WzObject<?, ?> p1 = (WzObject<?, ?>) set.getChild("phase1");
                List<Column> cols = new ArrayList<>();
                WzObject<?, ?> areas = p1 == null ? null : (WzObject<?, ?>) p1.getChild("area");
                if (areas != null) {
                    for (WzObject<?, ?> a : areas) {
                        Point s = vec(a.getChild("start")), e = vec(a.getChild("end"));
                        cols.add(new Column(s.x, s.y, e.x, e.y, num(a.getChild("width"))));
                    }
                }
                res.add(new Trigger(Integer.parseInt(set.getName()), num(set.getChild("action")),
                        num(set.getChild("actionDelay")), p1 == null ? 0 : num(p1.getChild("delay")),
                        p1 == null ? 0 : num(p1.getChild("duration")), cols));
            }
        } catch (Exception e) {
            log.error("Could not read FieldSkill.img " + skillId + " level " + slv + " BMTrigger2", e);
        }
        return res;
    }

    /** The values of an atom type, or null when blackmage-obstacles.tsv has none. */
    public static AtomInfo atom(int atomType) {
        return ATOMS.get().get(atomType);
    }

    private static WzObject<?, ?> fieldSkillLevel(int skillId, int slv) {
        WzObject<?, ?> img = new WzFile(ServerConstants.WZ_DIR + "/Skill.wz").getChild("FieldSkill.img");
        return img == null ? null : img.getChildByPath(skillId + "/level/" + slv);
    }

    /** 100006 of a level (BMTrigger3, area, time); null when the data is missing. */
    public static Ultimate ultimate(int skillId, int slv) {
        return ULTIMATES.computeIfAbsent(skillId + "/" + slv, k -> {
            try {
                WzObject<?, ?> lv = fieldSkillLevel(skillId, slv);
                WzObject<?, ?> sets = lv == null ? null : (WzObject<?, ?>) lv.getChild("BMTrigger3");
                if (sets == null) {
                    log.warn("FieldSkill.img " + skillId + " level " + slv + " has no BMTrigger3");
                    return Optional.empty();
                }
                List<int[]> res = new ArrayList<>();
                for (WzObject<?, ?> set : sets) {
                    res.add(new int[]{num(set.getChild("action")), num(set.getChild("delay"))});
                }
                Point lt = vec(lv.getChild("lt")), rb = vec(lv.getChild("rb"));
                return Optional.of(new Ultimate(res, lt.x, lt.y, rb.x, rb.y, num(lv.getChild("time"))));
            } catch (Exception e) {
                log.error("Could not read FieldSkill.img " + skillId + " level " + slv + " BMTrigger3", e);
                return Optional.empty();
            }
        }).orElse(null);
    }

    /** 100010 of a level (BMObstacle); null when the data is missing. */
    public static Obstacle obstacle(int skillId, int slv) {
        return OBSTACLES.computeIfAbsent(skillId + "/" + slv, k -> {
            try {
                WzObject<?, ?> lv = fieldSkillLevel(skillId, slv);
                WzObject<?, ?> o = lv == null ? null : (WzObject<?, ?>) lv.getChild("BMObstacle");
                if (o == null) {
                    log.warn("FieldSkill.img " + skillId + " level " + slv + " has no BMObstacle");
                    return Optional.empty();
                }
                Point lt = vec(o.getChild("lt")), rb = vec(o.getChild("rb"));
                return Optional.of(new Obstacle(num(o.getChild("atomType")), num(o.getChild("widthGapMin")),
                        num(o.getChild("widthGapMax")), num(o.getChild("dirShuffle")) != 0,
                        num(o.getChild("dirToLeft")) != 0, num(o.getChild("delay")), num(o.getChild("delayGapBase")),
                        num(o.getChild("delayGapOffsetMin")), num(o.getChild("delayGapOffsetMax")), lt.x, lt.y, rb.x));
            } catch (Exception e) {
                log.error("Could not read FieldSkill.img " + skillId + " level " + slv + " BMObstacle", e);
                return Optional.empty();
            }
        }).orElse(null);
    }

    /** 100005 of a level (summonMobID, summonPos, summonCount, type); null when the data is missing. */
    public static Summon summon(int skillId, int slv) {
        return SUMMONS.computeIfAbsent(skillId + "/" + slv, k -> {
            try {
                WzObject<?, ?> lv = fieldSkillLevel(skillId, slv);
                WzObject<?, ?> mobs = lv == null ? null : (WzObject<?, ?>) lv.getChild("summonMobID");
                WzObject<?, ?> pos = lv == null ? null : (WzObject<?, ?>) lv.getChild("summonPos");
                if (mobs == null || pos == null) {
                    log.warn("FieldSkill.img " + skillId + " level " + slv + " has no summonMobID/summonPos");
                    return Optional.empty();
                }
                List<Integer> ids = new ArrayList<>();
                for (WzObject<?, ?> m : mobs) {
                    ids.add(num(m));
                }
                List<Point> points = new ArrayList<>();
                for (WzObject<?, ?> p : pos) {
                    points.add(vec(p));
                }
                return Optional.of(new Summon(num(lv.getChild("type")), num(lv.getChild("summonCount")), ids, points));
            } catch (Exception e) {
                log.error("Could not read FieldSkill.img " + skillId + " level " + slv + " summons", e);
                return Optional.empty();
            }
        }).orElse(null);
    }

    /** The map's dynamic objects on layer 0 with the foothold of their piece (the phase 3 platforms); read once. */
    public static List<Platform> platforms(int fieldId) {
        return PLATFORMS.computeIfAbsent(fieldId, id -> {
            List<Platform> res = new ArrayList<>();
            try {
                WzObject<?, ?> map = new WzFile(ServerConstants.WZ_DIR + "/Map.wz")
                        .getChildByPath("Map/Map" + id / 100_000_000 + "/" + id + ".img");
                WzObject<?, ?> fhs = map == null ? null : map.getChildByPath("foothold/0");
                if (fhs == null) {
                    log.warn("Map " + id + " has no layer 0 objects or footholds for the Black Mage platforms");
                    return res;
                }
                Map<Integer, int[]> byPiece = new HashMap<>();
                for (WzObject<?, ?> group : fhs) {
                    for (WzObject<?, ?> fh : group) {
                        byPiece.put(num(fh.getChild("piece")), new int[]{num(fh.getChild("x1")), num(fh.getChild("x2")),
                                num(fh.getChild("y1"))});
                    }
                }
                for (MapDynamicObjects.DynamicObject o : MapDynamicObjects.of(id)) {
                    int[] fh = byPiece.get(o.piece());
                    if (o.layer() != 0 || fh == null) {
                        continue;
                    }
                    res.add(new Platform(o.name(), o.x(), o.y(), Math.min(fh[0], fh[1]), Math.max(fh[0], fh[1]), fh[2]));
                }
            } catch (Exception e) {
                log.error("Could not read the platforms of map " + id, e);
            }
            return res;
        });
    }

    private static int num(Object node) {
        return node instanceof WzProperty<?> p ? p.getIntValue() : 0;
    }

    private static Point vec(Object node) {
        return node instanceof WzProperty<?> p && p.getValue() instanceof Point pt ? pt : new Point();
    }
}
