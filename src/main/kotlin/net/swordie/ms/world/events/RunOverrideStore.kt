package net.swordie.ms.world.events

import net.swordie.ms.world.events.RunOverrideStore.Scope
import net.swordie.ms.world.events.RunOverrideStore.Stored
import java.sql.Connection
import java.sql.ResultSet
import java.sql.SQLException
import java.time.Instant

/**
 * The per-run overrides of the burning-event settings (V328). Values are stored as given: a DIALOGUE value is a JSON
 * array of strings and the SUMMONS value (key "table") a JSON array of level, hp and exp objects, and a REWARD value (key
 * kind:level:slot) a JSON object of item, count and symbolLevel. Every method works
 * on the caller's connection and transaction; none commits or rolls back.
 */
object RunOverrideStore {

    const val MIGRATION: String = "V328_Burning_Event_Run_Overrides.sql"

    const val TABLE: String = "burning_event_run_overrides"

    private const val COLUMNS = "run_id, scope, item_key, value"

    private const val ORDER = " ORDER BY run_id, scope, item_key"

    private const val UPSERT = "INSERT INTO " + TABLE + " (run_id, scope, item_key, value, updated_by, " +
        "updated_at_ms) VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE value = VALUES(value), " +
        "updated_by = VALUES(updated_by), updated_at_ms = VALUES(updated_at_ms)"

    private const val READ_ALL = "SELECT " + COLUMNS + " FROM " + TABLE + ORDER
    private const val READ_RUN = "SELECT " + COLUMNS + " FROM " + TABLE + " WHERE run_id = ?" + ORDER

    enum class Scope {
        RULE, DIALOGUE, SUMMONS, REWARD
    }

    @JvmRecord
    data class Stored(val runId: Long, val scope: Scope, val key: String, val value: String)

    /** @return every run's overrides, by run id */
    @Throws(SQLException::class)
    @JvmStatic
    fun readAll(con: Connection): Map<Long, List<Stored>> {
        val res = LinkedHashMap<Long, MutableList<Stored>>()
        con.prepareStatement(READ_ALL).use { ps ->
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    val stored = stored(rs)
                    res.computeIfAbsent(stored.runId) { ArrayList() }.add(stored)
                }
            }
        }
        return res
    }

    @Throws(SQLException::class)
    @JvmStatic
    fun read(con: Connection, runId: Long): List<Stored> {
        val res = ArrayList<Stored>()
        con.prepareStatement(READ_RUN).use { ps ->
            ps.setLong(1, runId)
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    res.add(stored(rs))
                }
            }
        }
        return res
    }

    /** Inserts the row, or replaces the value of the run's row with that scope and key. */
    @Throws(SQLException::class)
    @JvmStatic
    fun put(con: Connection, runId: Long, scope: Scope, key: String?, value: String?, actor: String?,
            now: Instant) {
        con.prepareStatement(UPSERT).use { ps ->
            ps.setLong(1, runId)
            ps.setString(2, scope.name)
            ps.setString(3, key)
            ps.setString(4, value)
            ps.setString(5, BurningEventService.actor(actor))
            ps.setLong(6, now.toEpochMilli())
            ps.executeUpdate()
        }
    }

    /** @return whether the row existed */
    @Throws(SQLException::class)
    @JvmStatic
    fun remove(con: Connection, runId: Long, scope: Scope, key: String?): Boolean {
        con.prepareStatement(
            "DELETE FROM " + TABLE +
                " WHERE run_id = ? AND scope = ? AND item_key = ?"
        ).use { ps ->
            ps.setLong(1, runId)
            ps.setString(2, scope.name)
            ps.setString(3, key)
            return ps.executeUpdate() == 1
        }
    }

    @Throws(SQLException::class)
    private fun stored(rs: ResultSet): Stored {
        return Stored(rs.getLong(1), Scope.valueOf(rs.getString(2)), rs.getString(3), rs.getString(4))
    }
}
