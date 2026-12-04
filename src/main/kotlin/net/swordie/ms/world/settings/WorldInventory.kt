package net.swordie.ms.world.settings

import net.swordie.ms.world.WorldConfig
import net.swordie.ms.world.registry.WorldRegistryStore
import java.sql.Connection
import java.sql.SQLException
import java.util.Collections
import java.util.SortedSet
import java.util.TreeMap
import java.util.TreeSet

/**
 * The worlds that need game settings: every world of the registry that isn't deleted, open or closed, and every world
 * an account is in, even one the registry doesn't have. A deleted world is left out, accounts or not. A world the
 * import found only accounts in is retained, not configured, until it is reopened. Nothing here creates a World or
 * reads a world file.
 */
object WorldInventory {

    /** The registry's worlds by world id, as world files would describe them, and the world ids accounts are in. */
    class Snapshot(configured: Map<Int, WorldConfig.Descriptor>, accountWorldIds: Set<Int>) {

        private val configuredWorlds: Map<Int, WorldConfig.Descriptor> =
            Collections.unmodifiableMap(TreeMap(configured))

        private val accountWorldIdsSet: Set<Int> = Collections.unmodifiableSortedSet(TreeSet(accountWorldIds))

        /** @return the registry's worlds by world id, in world-id order */
        fun configured(): Map<Int, WorldConfig.Descriptor> = configuredWorlds

        /** @return the world ids accounts are in, in id order */
        fun accountWorldIds(): Set<Int> = accountWorldIdsSet

        /** @return every world id: the configured ones and the ones only accounts name */
        fun worldIds(): SortedSet<Int> {
            val ids = TreeSet(configuredWorlds.keys)
            ids.addAll(accountWorldIdsSet)
            return Collections.unmodifiableSortedSet(ids)
        }

        /** @return the open worlds: the ones a start runs */
        fun enabledIds(): SortedSet<Int> {
            val ids = TreeSet<Int>()
            configuredWorlds.forEach { (worldId, world) ->
                if (world.enabled) {
                    ids.add(worldId)
                }
            }
            return Collections.unmodifiableSortedSet(ids)
        }

        override fun equals(other: Any?): Boolean {
            if (this === other) {
                return true
            }
            if (other !is Snapshot) {
                return false
            }
            return configuredWorlds == other.configuredWorlds &&
                accountWorldIdsSet == other.accountWorldIdsSet
        }

        override fun hashCode(): Int = 31 * configuredWorlds.hashCode() + accountWorldIdsSet.hashCode()

        override fun toString(): String =
            "Snapshot[configured=$configuredWorlds, accountWorldIds=$accountWorldIdsSet]"
    }

    /** @return the registry's worlds that aren't deleted, enabled when open, and the accounts' worlds that aren't */
    @JvmStatic
    @Throws(SQLException::class)
    fun read(con: Connection): Snapshot {
        val configured = TreeMap<Int, WorldConfig.Descriptor>()
        val deleted = TreeSet<Int>()
        for (record in WorldRegistryStore.readAll(con).values) {
            if (record.deleted) {
                deleted.add(record.worldId)
            } else if (!record.typeUnverified || record.open) {
                configured[record.worldId] = record.descriptor()
            }
        }
        val accountWorldIds = accountWorldIds(con)
        accountWorldIds.removeAll(deleted)
        return Snapshot(configured, accountWorldIds)
    }

    /** @return every world id an account is in, deleted worlds included */
    @JvmStatic
    @Throws(SQLException::class)
    fun accountWorldIds(con: Connection): MutableSet<Int> {
        val ids = TreeSet<Int>()
        con.prepareStatement("SELECT DISTINCT worldid FROM accounts WHERE worldid IS NOT NULL").use { ps ->
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    ids.add(rs.getInt(1))
                }
            }
        }
        return ids
    }
}
