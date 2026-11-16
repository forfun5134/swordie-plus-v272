package net.swordie.ms.loaders;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.jwzlib.WzDataException;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.Map;

public final class ForceAtomData {
    private static final Logger log = LogManager.getLogger(ForceAtomData.class);

    private ForceAtomData() {
    }

    private static class MotionTable {
        private static final Map<Integer, Motion> VALUES = loadDefault();
    }

    public static Motion getMotion(int type) {
        return MotionTable.VALUES.get(type);
    }

    private static Map<Integer, Motion> loadDefault() {
        try {
            WzObject<?, ?> root = new WzFile(ServerConstants.WZ_DIR + "/Etc.wz").getChild("ForceAtomInfo.img");
            if (root == null) {
                log.warn("Etc.wz has no ForceAtomInfo.img: scattered force atoms use their default motion");
            }
            return read(root);
        } catch (WzDataException e) {
            log.error("Etc.wz ForceAtomInfo.img could not be read: scattered force atoms use their default motion", e);
            return Map.of();
        }
    }

    static Map<Integer, Motion> read(WzObject<?, ?> root) {
        if (root == null) {
            return Map.of();
        }
        Map<Integer, Motion> motions = new HashMap<>();
        for (var row : root) {
            if (row.getName().matches("[0-9]+") && row.getChild("firstImpactMin") != null) {
                motions.put(Integer.parseInt(row.getName()), new Motion(range(row, "firstImpact"),
                        range(row, "secondImpact"), range(row, "angle"), range(row, "startDelay")));
            }
        }
        return Map.copyOf(motions);
    }

    private static Range range(WzObject<?, ?> row, String name) {
        int min = ((WzProperty<?>) row.getChild(name + "Min", 0)).getIntValue();
        int max = ((WzProperty<?>) row.getChild(name + "Max", min)).getIntValue();
        return new Range(min, max);
    }

    public record Range(int min, int max) {
        int roll() {
            return Util.getRandomInclUpperBound(min, max);
        }
    }

    public record Motion(Range firstImpact, Range secondImpact, Range angle, Range startDelay) {
        public ForceAtomInfo create(int key, int inc, int createTime, int effectIdx, Position position) {
            return new ForceAtomInfo(key, inc, firstImpact.roll(), secondImpact.roll(), angle.roll(),
                    startDelay.roll(), createTime, 0, effectIdx, position);
        }
    }
}
