package net.swordie.ms.world.settings;

import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.registry.WorldRecord;
import net.swordie.ms.world.registry.WorldRegistryStore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The worlds that need game settings: every world of the registry that isn't deleted, open or closed, and every world
 * an account is in, even one the registry doesn't have. A deleted world is left out, accounts or not. A world the
 * import found only accounts in is retained, not configured, until it is reopened. Nothing here creates a World or
 * reads a world file.
 */
public final class WorldInventory {

    /** The registry's worlds by world id, as world files would describe them, and the world ids accounts are in. */
    public record Snapshot(Map<Integer, WorldConfig.Descriptor> configured, Set<Integer> accountWorldIds) {
        public Snapshot {
            configured = Collections.unmodifiableMap(new TreeMap<>(configured));
            accountWorldIds = Collections.unmodifiableSortedSet(new TreeSet<>(accountWorldIds));
        }

        /** @return every world id: the configured ones and the ones only accounts name */
        public SortedSet<Integer> worldIds() {
            SortedSet<Integer> ids = new TreeSet<>(configured.keySet());
            ids.addAll(accountWorldIds);
            return Collections.unmodifiableSortedSet(ids);
        }

        /** @return the open worlds: the ones a start runs */
        public SortedSet<Integer> enabledIds() {
            SortedSet<Integer> ids = new TreeSet<>();
            configured.forEach((worldId, world) -> {
                if (world.enabled()) {
                    ids.add(worldId);
                }
            });
            return Collections.unmodifiableSortedSet(ids);
        }
    }

    private WorldInventory() {
    }

    /** @return the registry's worlds that aren't deleted, enabled when open, and the accounts' worlds that aren't */
    public static Snapshot read(Connection con) throws SQLException {
        Map<Integer, WorldConfig.Descriptor> configured = new TreeMap<>();
        Set<Integer> deleted = new TreeSet<>();
        for (WorldRecord record : WorldRegistryStore.readAll(con).values()) {
            if (record.deleted()) {
                deleted.add(record.worldId());
            } else if (!record.typeUnverified() || record.open()) {
                configured.put(record.worldId(), record.descriptor());
            }
        }
        Set<Integer> accountWorldIds = accountWorldIds(con);
        accountWorldIds.removeAll(deleted);
        return new Snapshot(configured, accountWorldIds);
    }

    /** @return every world id an account is in, deleted worlds included */
    public static Set<Integer> accountWorldIds(Connection con) throws SQLException {
        Set<Integer> ids = new TreeSet<>();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT DISTINCT worldid FROM accounts WHERE worldid IS NOT NULL");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getInt(1));
            }
        }
        return ids;
    }
}
