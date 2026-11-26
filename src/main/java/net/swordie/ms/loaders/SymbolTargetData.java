package net.swordie.ms.loaders;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Character.wz AuthenticForce info/specificTarget_bdR: the boss damage a symbol gives on its area's bosses from a
 * symbol level (v272: Tallahart and Geardock, +20% on Baldrix and Jupiter from Lv. 11). The equips dat doesn't keep it.
 */
public final class SymbolTargetData {

    private static final Logger log = LogManager.getLogger();

    private SymbolTargetData() {
    }

    public record Target(int bossDamage, int symbolLevel, Set<Integer> mobs) {
        public boolean applies(int level, int mobTemplateId) {
            return level >= symbolLevel && mobs.contains(mobTemplateId);
        }
    }

    private static final class Loaded {
        static final Map<Integer, Target> TARGETS = load();
    }

    /** Set once the data is read; lets {@link #peek} answer without waiting on the class that is reading it. */
    private static volatile Map<Integer, Target> ready;

    /**
     * Reads the data ahead of time. Reading Character.wz takes half a minute, and the first attack that asked for it
     * used to wait that long on the packet thread.
     */
    public static void warmUp() {
        Loaded.TARGETS.size();
    }

    /** @return the symbol's target bonus, or null when its data has none */
    public static Target get(int itemId) {
        return Loaded.TARGETS.get(itemId);
    }

    /**
     * Like {@link #get}, but never waits for the half-minute read of Character.wz: null until it is done. For
     * simulated hits (journey bots), which would otherwise stall their tick in the class initialiser for that long.
     */
    public static Target peek(int itemId) {
        Map<Integer, Target> data = ready;
        return data == null ? null : data.get(itemId);
    }

    private static Map<Integer, Target> load() {
        Map<Integer, Target> data = read();
        ready = data;
        return data;
    }

    private static Map<Integer, Target> read() {
        try {
            var dir = new WzFile(ServerConstants.WZ_DIR + "/Character.wz").getChild("AuthenticForce");
            if (dir != null) {
                Map<Integer, Target> targets = read(dir);
                log.info("Loaded {} symbol boss damage targets", targets.size());
                return targets;
            }
            log.warn("Character.wz AuthenticForce is missing; symbols give no boss damage on their targets");
        } catch (RuntimeException e) {
            log.warn("Could not read Character.wz AuthenticForce; symbols give no boss damage on their targets", e);
        }
        return Map.of();
    }

    static Map<Integer, Target> read(WzObject<?, ?> dir) {
        Map<Integer, Target> targets = new HashMap<>();
        for (var image : dir) {
            String name = image.getName().replace(".img", "");
            WzObject<?, ?> target = image.getChildByPath("info/specificTarget_bdR");
            if (!Util.isNumber(name) || target == null) {
                continue;
            }
            Set<Integer> mobs = new HashSet<>();
            WzObject<?, ?> mobIds = target.getChild("mobID");
            if (mobIds != null) {
                for (var mob : mobIds) {
                    mobs.add(((WzProperty<?>) mob).getIntValue());
                }
            }
            WzObject<?, ?> cond = target.getChild("cond");
            int level = cond == null ? 0 : ((WzProperty<?>) cond.getChild("symbolLevel", 0)).getIntValue();
            int value = ((WzProperty<?>) target.getChild("value", 0)).getIntValue();
            if (value > 0 && !mobs.isEmpty()) {
                targets.put(Integer.parseInt(name), new Target(value, level, Set.copyOf(mobs)));
            }
        }
        return Map.copyOf(targets);
    }
}
