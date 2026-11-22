package net.swordie.ms.world.registry;

import net.swordie.ms.enums.WorldId;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The world names a new world can have: the world numbers the v271 client lists at world select with their own icon
 * and label, each once. The client draws a button from its own data for the number and ignores the name the server
 * sends, so a world is named by the client's label. 49 and 51 are left out: they show 48's and 50's labels. 272 adds
 * Scania (19) and Hyperion (70).
 */
public final class WorldNames {

    private enum Offered {
        BERA(WorldId.Bera, "Bera"),
        SCANIA(WorldId.Scania2, "Scania"),
        LUNA(WorldId.LunaEU, "Luna"),
        QUANAH(WorldId.Quanah, "Quanah"),
        KRONOS(WorldId.Kronos, "Kronos"),
        SOLIS(WorldId.Euboot, "Solis"),
        CHALLENGER_INTERACTIVE(WorldId.Burning, "Challenger-Interactive", "Burning"),
        YETI_X_PINK_BEAN(WorldId.ArcaneKR, "Yeti x Pink Bean"),
        CHALLENGER_HEROIC(WorldId.Challenger, "Challenger-Heroic", "Challenger"),
        HYPERION(WorldId.Hyperion, "Hyperion");

        private final WorldId world;
        private final String label;
        private final String name;

        Offered(WorldId world, String label) {
            this(world, label, label);
        }

        Offered(WorldId world, String label, String name) {
            this.world = world;
            this.label = label;
            this.name = name;
        }
    }

    private WorldNames() {
    }

    /** @return every name a world can have, in world number order */
    public static List<WorldId> offered() {
        return Arrays.stream(Offered.values()).map(o -> o.world).toList();
    }

    /** @return the label the client shows for this world number, or null when it isn't offered */
    public static String label(int worldId) {
        for (Offered offered : Offered.values()) {
            if (offered.world.getVal() == worldId) {
                return offered.label;
            }
        }
        return null;
    }

    /**
     * @return the name a new world of this number gets and the client is sent (WORLD_INFORMATION, shown at character
     * select): GMS v272 sends "Burning" for 48 and "Challenger" for 52; null when not offered
     */
    public static String serverName(int worldId) {
        for (Offered offered : Offered.values()) {
            if (offered.world.getVal() == worldId) {
                return offered.name;
            }
        }
        return null;
    }

    /** @return the offered names no record uses; a deleted record frees its name */
    public static List<WorldId> available(Collection<WorldRecord> records) {
        Set<Integer> used = records.stream().filter(r -> !r.deleted()).map(WorldRecord::worldId)
                .collect(Collectors.toSet());
        return offered().stream().filter(world -> !used.contains(world.getVal())).toList();
    }
}
