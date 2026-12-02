package net.swordie.ms.client.character.home;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Opt-in read-only WZ diagnostic to compare the blank type-500 Home instance map
 * with the house template map. This does not patch client assets or send packets.
 */
final class HomeMapProbe {
    private static final Logger log = LogManager.getLogger(HomeMapProbe.class);
    private static final int MAP_BUCKET_SIZE = 100000000;
    private static final Set<Integer> REPORTED = ConcurrentHashMap.newKeySet();

    private HomeMapProbe() {
    }

    static void report(int template, int templateMap) {
        if (!REPORTED.add(template)) {
            return;
        }
        try {
            WzFile wz = new WzFile(ServerConstants.WZ_DIR + "/Map002.wz");
            WzObject<?, ?> root = wz.getChild("Map");
            if (root == null) {
                log.warn("[HomeWZ] No Map root in Map002.wz");
                return;
            }
            reportMap(root, Home.HOME_FIELD, "instance");
            reportMap(root, templateMap, "Construction " + template);
        } catch (RuntimeException e) {
            log.warn("[HomeWZ] Cannot inspect Home WZ data: {}", e.toString());
        }
    }

    private static void reportMap(WzObject<?, ?> root, int mapId, String label) {
        String mapBucket = "Map" + (mapId / MAP_BUCKET_SIZE);
        WzObject<?, ?> region = root.getChild(mapBucket);
        WzObject<?, ?> map = region == null ? null : region.getChild(mapId + ".img");
        if (map == null) {
            log.warn("[HomeWZ] {} map {} MISSING under {}", label, mapId, mapBucket);
            return;
        }
        WzObject<?, ?> info = map.getChild("info");
        String link = value(info == null ? null : info.getChild("link"));
        String fieldType = value(info == null ? null : info.getChild("fieldType"));
        List<String> sections = new ArrayList<>();
        for (Object child : map) {
            if (child instanceof WzObject<?, ?> object) {
                sections.add(object.getName());
            }
        }
        log.info("[HomeWZ] {} map {}: fieldType={} info/link={} sections={} hasHousingGrid={}",
                label, mapId, fieldType, link, sections, map.getChild("housingGrid") != null);
    }

    private static String value(WzObject<?, ?> object) {
        if (object == null) {
            return "<absent>";
        }
        if (object instanceof WzProperty<?> prop) {
            return String.valueOf(prop.getValue());
        }
        return object.getName();
    }
}
