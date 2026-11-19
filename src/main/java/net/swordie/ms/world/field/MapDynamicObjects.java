package net.swordie.ms.world.field;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A map's named dynamic objects (Map.wz &lt;layer&gt;/obj/n with dynamic 1 and a name): the platforms and parts the
 * client shows, hides or moves by name (FOOT_HOLD_APPEAR, FIELD_DYNAMIC_OBJ_VISIBLE), layer by layer in Map.wz order;
 * read once per map.
 */
public final class MapDynamicObjects {
    private static final Logger log = LogManager.getLogger(MapDynamicObjects.class);
    private static final int LAYERS = 8;
    private static final Map<Integer, List<DynamicObject>> CACHE = new ConcurrentHashMap<>();

    private static final Map<Integer, List<Platform>> PLATFORMS = new ConcurrentHashMap<>();

    /** start = the object's state when the map loads; piece = the foothold piece it carries. */
    public record DynamicObject(String name, int layer, int x, int y, int start, int piece) {
    }

    /** A dynamic object with the foothold of its piece on its layer (x1 <= x2, at y). */
    public record Platform(DynamicObject object, int x1, int x2, int y) {
        public int centerX() {
            return Math.floorDiv(x1 + x2, 2);
        }
    }

    private MapDynamicObjects() {
    }

    public static List<DynamicObject> of(int fieldId) {
        return CACHE.computeIfAbsent(fieldId, MapDynamicObjects::read);
    }

    /** The dynamic objects that carry a foothold piece of their own layer, with that foothold; read once per map. */
    public static List<Platform> platforms(int fieldId) {
        return PLATFORMS.computeIfAbsent(fieldId, MapDynamicObjects::readPlatforms);
    }

    private static List<Platform> readPlatforms(int fieldId) {
        List<Platform> res = new ArrayList<>();
        try {
            WzObject<?, ?> map = mapImage(fieldId);
            Map<Integer, Map<Integer, int[]>> byLayer = new HashMap<>();
            for (DynamicObject o : of(fieldId)) {
                int[] fh = byLayer.computeIfAbsent(o.layer(), layer -> footholdsByPiece(map, layer)).get(o.piece());
                if (fh != null) {
                    res.add(new Platform(o, Math.min(fh[0], fh[1]), Math.max(fh[0], fh[1]), fh[2]));
                }
            }
        } catch (Exception e) {
            log.error("Could not read the platforms of map " + fieldId, e);
        }
        return List.copyOf(res);
    }

    private static Map<Integer, int[]> footholdsByPiece(WzObject<?, ?> map, int layer) {
        Map<Integer, int[]> byPiece = new HashMap<>();
        WzObject<?, ?> fhs = map == null ? null : map.getChildByPath("foothold/" + layer);
        if (fhs == null) {
            return byPiece;
        }
        for (WzObject<?, ?> group : fhs) {
            for (WzObject<?, ?> fh : group) {
                byPiece.put(num(fh.getChild("piece")), new int[]{num(fh.getChild("x1")), num(fh.getChild("x2")),
                        num(fh.getChild("y1"))});
            }
        }
        return byPiece;
    }

    /** The map's own Map.wz image, read without the rest of Map.wz; null if there is none. */
    public static WzObject<?, ?> mapImage(int fieldId) {
        return WzFile.image(ServerConstants.WZ_DIR + "/Map.wz",
                String.format("Map/Map%d/%09d.img", fieldId / 100_000_000, fieldId));
    }

    private static List<DynamicObject> read(int fieldId) {
        try {
            return objectsOf(mapImage(fieldId));
        } catch (Exception e) {
            log.error("Could not read the dynamic objects of map " + fieldId, e);
            return List.of();
        }
    }

    static List<DynamicObject> objectsOf(WzObject<?, ?> map) {
        List<DynamicObject> res = new ArrayList<>();
        for (int layer = 0; map != null && layer < LAYERS; layer++) {
            WzObject<?, ?> objs = map.getChildByPath(layer + "/obj");
            if (objs == null) {
                continue;
            }
            for (WzObject<?, ?> o : objs) {
                if (num(o.getChild("dynamic")) != 0 && o.getChild("name") instanceof WzProperty<?> n) {
                    res.add(new DynamicObject(String.valueOf(n.getValue()), layer, num(o.getChild("x")),
                            num(o.getChild("y")), num(o.getChild("start")), num(o.getChild("piece"))));
                }
            }
        }
        return List.copyOf(res);
    }

    private static int num(Object node) {
        return node instanceof WzProperty<?> p ? p.getIntValue() : 0;
    }
}
