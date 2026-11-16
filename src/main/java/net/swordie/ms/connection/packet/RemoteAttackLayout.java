package net.swordie.ms.connection.packet;

import net.swordie.ms.ServerConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Per-skill parts of the v271 remote attack packets, as the client's reader 0x145699040 reads them for each skill
 * (resources/remote-attack-v271.tsv, made from the reader run on every Skill.wz skill with its process types).
 */
public final class RemoteAttackLayout {
    private static final Logger log = LogManager.getLogger(RemoteAttackLayout.class);
    private static final Set<Integer> SHOOT_PASSIVE = new HashSet<>();
    private static final Map<String, RemoteAttackBlock> BLOCKS = new HashMap<>();
    private static final Map<Integer, List<RemoteAttackBlock>> EXTRAS = new HashMap<>();
    private static final Set<Integer> MOB_INT = new HashSet<>();
    private static final Set<Integer> REPEAT_INDEX = new HashSet<>();
    private static final Map<Integer, long[]> LAST_REPEAT = new java.util.concurrent.ConcurrentHashMap<>();
    private static final long REPEAT_GAP_MS = 3000;
    private static boolean loaded;

    private RemoteAttackLayout() {
    }

    private static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        List<String[]> extras = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(Path.of(ServerConstants.RESOURCES_DIR, "remote-attack-v271.tsv"))) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] f = line.split("\t");
                switch (f[0]) {
                    case "shootPassive":
                        SHOOT_PASSIVE.add(Integer.parseInt(f[1]));
                        break;
                    case "repeatIndex":
                        REPEAT_INDEX.add(Integer.parseInt(f[1]));
                        break;
                    case "mobInt":
                        MOB_INT.add(Integer.parseInt(f[1]));
                        break;
                    case "block":
                        RemoteAttackBlock block = new RemoteAttackBlock(f[1], f[2], RemoteAttackBlock.Value.valueOf(f[3]));
                        if (block.isValid()) {
                            BLOCKS.put(f[1], block);
                        } else {
                            log.error("remote-attack-v271.tsv: bad fields in block " + f[1]);
                        }
                        break;
                    case "extras":
                        extras.add(f);
                        break;
                    default:
                        log.error("remote-attack-v271.tsv: unknown row " + f[0]);
                }
            }
        } catch (Exception e) {
            log.error("Could not read remote-attack-v271.tsv", e);
        }
        for (String[] f : extras) {
            List<RemoteAttackBlock> blocks = new ArrayList<>();
            for (String name : f[2].split(",")) {
                RemoteAttackBlock block = BLOCKS.get(name);
                if (block == null) {
                    log.error("remote-attack-v271.tsv: skill " + f[1] + " names an unknown block " + name);
                    blocks = null;
                    break;
                }
                blocks.add(block);
            }
            if (blocks != null) {
                EXTRAS.put(Integer.parseInt(f[1]), blocks);
            }
        }
    }

    /** Whether REMOTE_SHOOT_ATTACK has the passive hyper skill fields for this skill; null if the file is missing. */
    public static Boolean hasShootPassive(int skillId) {
        load();
        return SHOOT_PASSIVE.isEmpty() ? null : SHOOT_PASSIVE.contains(skillId);
    }

    /**
     * The int after the summoned id: GMS numbers the packets of a repeating skill 1, 2, 3... (the client plays the
     * start-only parts below 2); 0 for every other skill.
     */
    public static int repeatIndex(int chrId, int skillId) {
        load();
        if (!REPEAT_INDEX.contains(skillId)) {
            return 0;
        }
        long now = System.currentTimeMillis();
        long[] last = LAST_REPEAT.computeIfAbsent(chrId, k -> new long[3]);
        synchronized (last) {
            if (last[0] != skillId || now - last[2] > REPEAT_GAP_MS) {
                last[0] = skillId;
                last[1] = 0;
            }
            last[1]++;
            last[2] = now;
            return (int) last[1];
        }
    }

    /** The blocks the client reads after the hit list for this skill, in its order (none for most skills). */
    public static List<RemoteAttackBlock> extras(int skillId) {
        load();
        return EXTRAS.getOrDefault(skillId, List.of());
    }

    /** Whether the client reads an int per hit mob before its damage lines (0x145699e5e). */
    public static boolean hasMobInt(int skillId) {
        load();
        return MOB_INT.contains(skillId);
    }
}
