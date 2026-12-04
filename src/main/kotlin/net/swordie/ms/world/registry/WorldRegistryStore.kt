package net.swordie.ms.world.registry

import net.swordie.ms.world.WorldConfig
import net.swordie.ms.world.WorldType
import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.SQLException
import java.sql.Timestamp
import java.util.Collections
import java.util.TreeMap

/**
 * The world registry's records: one per world, deleted ones included. Every method works in its caller's transaction
 * and never commits. Types are kept as a world file's world.type writes them (interactive, heroic).
 */
object WorldRegistryStore {

    const val TABLE: String = "world_registry"
    const val IMPORT_TABLE: String = "world_registry_import"
    const val FILES_TABLE: String = "world_registry_files"
    const val IMPORT_ROW: Int = 1

    /** The most characters the name column holds. */
    const val NAME_LENGTH: Int = 255

    private const val COLUMNS =
        "world_id, name, world_type, channels, is_open, first_opened_at, " +
            "had_character, pending_type, type_unverified, deleted, revision"

    /** A change was made against an older revision of the record: someone changed it in between. Nothing written. */
    class StaleRevisionException internal constructor(
        private val worldId: Int,
        private val expected: Long,
        private val actual: Long,
    ) : Exception(
        String.format(
            "World %d's record is at revision %d, not %d: someone changed it in between", worldId,
            actual, expected
        )
    ) {

        fun getWorldId(): Int = worldId

        fun getExpected(): Long = expected

        fun getActual(): Long = actual
    }

    /** @return every record by world id, deleted ones included */
    @JvmStatic
    @Throws(SQLException::class)
    fun readAll(con: Connection): Map<Int, WorldRecord> {
        val records = TreeMap<Int, WorldRecord>()
        con.prepareStatement("SELECT " + COLUMNS + " FROM " + TABLE).use { ps ->
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    val record = record(rs)
                    records[record.worldId] = record
                }
            }
        }
        return Collections.unmodifiableMap(records)
    }

    /** @return the world's record, deleted or not, or null when it has none */
    @JvmStatic
    @Throws(SQLException::class)
    fun read(con: Connection, worldId: Int): WorldRecord? {
        con.prepareStatement(
            "SELECT " + COLUMNS + " FROM " + TABLE +
                " WHERE world_id = ?"
        ).use { ps ->
            ps.setInt(1, worldId)
            ps.executeQuery().use { rs ->
                return if (rs.next()) record(rs) else null
            }
        }
    }

    /**
     * @return the world's record, deleted or not, locked until the caller's transaction ends so changes to it queue;
     * null when it has none
     */
    @JvmStatic
    @Throws(SQLException::class)
    fun lock(con: Connection, worldId: Int): WorldRecord? {
        con.prepareStatement(
            "SELECT " + COLUMNS + " FROM " + TABLE +
                " WHERE world_id = ? FOR UPDATE"
        ).use { ps ->
            ps.setInt(1, worldId)
            ps.executeQuery().use { rs ->
                return if (rs.next()) record(rs) else null
            }
        }
    }

    /** Takes the world's record out of the registry, for a world renamed before its launch or made again. */
    @JvmStatic
    @Throws(SQLException::class)
    fun remove(con: Connection, worldId: Int) {
        con.prepareStatement("DELETE FROM " + TABLE + " WHERE world_id = ?").use { ps ->
            ps.setInt(1, worldId)
            ps.executeUpdate()
        }
    }

    /** Adds a record; one that exists for the world makes it fail. */
    @JvmStatic
    @Throws(SQLException::class)
    fun insert(con: Connection, record: WorldRecord, actor: String?) {
        con.prepareStatement(
            "INSERT INTO " + TABLE + " (" + COLUMNS + ", updated_by) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
        ).use { ps ->
            ps.setInt(1, record.worldId)
            ps.setString(2, record.name)
            ps.setString(3, WorldConfig.typeName(record.type))
            ps.setInt(4, record.channels)
            ps.setBoolean(5, record.open)
            ps.setTimestamp(6, if (record.firstOpenedAt == null) null else Timestamp.from(record.firstOpenedAt))
            ps.setBoolean(7, record.hadCharacter)
            ps.setString(8, typeText(record.pendingType))
            ps.setBoolean(9, record.typeUnverified)
            ps.setBoolean(10, record.deleted)
            ps.setLong(11, record.revision)
            ps.setString(12, actor)
            ps.executeUpdate()
        }
    }

    /**
     * Saves what an edit can change: name, type, channel count, open, pending type, the unverified type and deleted.
     * The first opening and having had a character are facts the server records and stay as they are. The record
     * stays locked until the caller's transaction ends, so edits of one world queue.
     *
     * @param expectedRevision the revision the change was made against
     * @return the record as it now stands in the caller's transaction, its revision one higher
     * @throws StaleRevisionException   the record is at another revision; nothing was written
     * @throws IllegalArgumentException the connection commits each statement, or the world has no record
     */
    @JvmStatic
    @Throws(SQLException::class, StaleRevisionException::class)
    fun update(con: Connection, changed: WorldRecord, expectedRevision: Long, actor: String?): WorldRecord? {
        if (con.autoCommit) {
            throw IllegalArgumentException(
                "Changing world " + changed.worldId + "'s record needs a transaction, " +
                    "not a connection that commits each statement"
            )
        }
        val revision = lockRevision(con, changed.worldId)
        if (revision != expectedRevision) {
            throw StaleRevisionException(changed.worldId, expectedRevision, revision)
        }
        con.prepareStatement(
            "UPDATE " + TABLE + " SET name = ?, world_type = ?, " +
                "channels = ?, is_open = ?, pending_type = ?, type_unverified = ?, deleted = ?, " +
                "revision = revision + 1, updated_by = ?, updated_at = CURRENT_TIMESTAMP WHERE world_id = ?"
        ).use { ps ->
            ps.setString(1, changed.name)
            ps.setString(2, WorldConfig.typeName(changed.type))
            ps.setInt(3, changed.channels)
            ps.setBoolean(4, changed.open)
            ps.setString(5, typeText(changed.pendingType))
            ps.setBoolean(6, changed.typeUnverified)
            ps.setBoolean(7, changed.deleted)
            ps.setString(8, actor)
            ps.setInt(9, changed.worldId)
            ps.executeUpdate()
        }
        return read(con, changed.worldId)
    }

    /**
     * Records that a start opened these worlds' channels: the first opening of a world that had none, and a type the
     * import guessed counts as known from now on. Each record this changes moves to a new revision, so an edit made
     * against the record from before is refused.
     */
    @JvmStatic
    @Throws(SQLException::class)
    fun markOpened(con: Connection, worldIds: Collection<Int>) {
        if (worldIds.isEmpty()) {
            return
        }
        con.prepareStatement(
            "UPDATE " + TABLE + " SET first_opened_at = " +
                "COALESCE(first_opened_at, CURRENT_TIMESTAMP), type_unverified = FALSE, revision = revision + 1 " +
                "WHERE world_id = ? AND (first_opened_at IS NULL OR type_unverified)"
        ).use { ps ->
            for (worldId in worldIds) {
                ps.setInt(1, worldId)
                ps.addBatch()
            }
            ps.executeBatch()
        }
    }

    /** Records that a character was made on the world; set once and never cleared, with a new revision. */
    @JvmStatic
    @Throws(SQLException::class)
    fun markHadCharacter(con: Connection, worldId: Int) {
        con.prepareStatement(
            "UPDATE " + TABLE + " SET had_character = TRUE, " +
                "revision = revision + 1 WHERE world_id = ? AND NOT had_character"
        ).use { ps ->
            ps.setInt(1, worldId)
            ps.executeUpdate()
        }
    }

    /** @return whether a character is in the world now, by the world of its account */
    @JvmStatic
    @Throws(SQLException::class)
    fun hasCharacters(con: Connection, worldId: Int): Boolean {
        return exists(
            con, "SELECT 1 FROM characters c JOIN accounts a ON c.accid = a.id WHERE a.worldid = ? LIMIT 1",
            worldId
        )
    }

    /** @return each world's character count now, by the world of each character's account; empty worlds left out */
    @JvmStatic
    @Throws(SQLException::class)
    fun characterCounts(con: Connection): MutableMap<Int, Int> {
        val counts = TreeMap<Int, Int>()
        con.prepareStatement(
            "SELECT a.worldid, COUNT(*) FROM characters c " +
                "JOIN accounts a ON c.accid = a.id WHERE a.worldid IS NOT NULL GROUP BY a.worldid"
        ).use { ps ->
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    counts[rs.getInt(1)] = rs.getInt(2)
                }
            }
        }
        return counts
    }

    /** @return whether an account is in the world */
    @JvmStatic
    @Throws(SQLException::class)
    fun hasAccounts(con: Connection, worldId: Int): Boolean {
        return exists(con, "SELECT 1 FROM accounts WHERE worldid = ? LIMIT 1", worldId)
    }

    @Throws(SQLException::class)
    private fun exists(con: Connection, sql: String, worldId: Int): Boolean {
        con.prepareStatement(sql).use { ps ->
            ps.setInt(1, worldId)
            ps.executeQuery().use { rs ->
                return rs.next()
            }
        }
    }

    /** @return whether the world files were imported into the registry */
    @JvmStatic
    @Throws(SQLException::class)
    fun importCompleted(con: Connection): Boolean {
        con.prepareStatement("SELECT completed FROM " + IMPORT_TABLE + " WHERE id = ?").use { ps ->
            ps.setInt(1, IMPORT_ROW)
            ps.executeQuery().use { rs ->
                return rs.next() && rs.getBoolean(1)
            }
        }
    }

    /** @return each world file's SHA-256 as the import recorded it, by file name */
    @JvmStatic
    @Throws(SQLException::class)
    fun readFileDigests(con: Connection): MutableMap<String, String> {
        val digests = TreeMap<String, String>()
        con.prepareStatement("SELECT file_name, sha256 FROM " + FILES_TABLE).use { ps ->
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    digests[rs.getString(1)] = rs.getString(2)
                }
            }
        }
        return digests
    }

    @JvmStatic
    @Throws(SQLException::class)
    fun insertFileDigests(con: Connection, digests: Map<String, String>) {
        con.prepareStatement(
            "INSERT INTO " + FILES_TABLE + " (file_name, sha256) " +
                "VALUES (?, ?)"
        ).use { ps ->
            for ((key, value) in digests) {
                ps.setString(1, key)
                ps.setString(2, value)
                ps.addBatch()
            }
            ps.executeBatch()
        }
    }

    @Throws(SQLException::class)
    private fun lockRevision(con: Connection, worldId: Int): Long {
        con.prepareStatement(
            "SELECT revision FROM " + TABLE +
                " WHERE world_id = ? FOR UPDATE"
        ).use { ps ->
            ps.setInt(1, worldId)
            ps.executeQuery().use { rs ->
                if (!rs.next()) {
                    throw IllegalArgumentException("World " + worldId + " isn't in the world registry")
                }
                return rs.getLong(1)
            }
        }
    }

    @Throws(SQLException::class)
    private fun record(rs: ResultSet): WorldRecord {
        val worldId = rs.getInt(1)
        val firstOpened: Timestamp? = rs.getTimestamp(6)
        return WorldRecord(
            worldId, rs.getString(2), type(worldId, rs.getString(3)), rs.getInt(4),
            rs.getBoolean(5), if (firstOpened == null) null else firstOpened.toInstant(), rs.getBoolean(7),
            if (rs.getString(8) == null) null else type(worldId, rs.getString(8)), rs.getBoolean(9), rs.getBoolean(10),
            rs.getLong(11)
        )
    }

    private fun type(worldId: Int, text: String?): WorldType {
        try {
            return WorldConfig.parseWorldType(text)
        } catch (e: IllegalArgumentException) {
            throw IllegalStateException("World " + worldId + "'s record has an unknown type (" + text + ")", e)
        }
    }

    private fun typeText(type: WorldType?): String? {
        return if (type == null) null else WorldConfig.typeName(type)
    }
}
