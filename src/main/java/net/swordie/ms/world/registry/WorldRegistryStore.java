package net.swordie.ms.world.registry;

import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * The world registry's records: one per world, deleted ones included. Every method works in its caller's transaction
 * and never commits. Types are kept as a world file's world.type writes them (interactive, heroic).
 */
public final class WorldRegistryStore {

    public static final String TABLE = "world_registry";
    public static final String IMPORT_TABLE = "world_registry_import";
    public static final String FILES_TABLE = "world_registry_files";
    static final int IMPORT_ROW = 1;
    /** The most characters the name column holds. */
    static final int NAME_LENGTH = 255;
    private static final String COLUMNS = "world_id, name, world_type, channels, is_open, first_opened_at, "
            + "had_character, pending_type, type_unverified, deleted, revision";

    /** A change was made against an older revision of the record: someone changed it in between. Nothing written. */
    public static final class StaleRevisionException extends Exception {
        private final int worldId;
        private final long expected;
        private final long actual;

        StaleRevisionException(int worldId, long expected, long actual) {
            super(String.format("World %d's record is at revision %d, not %d: someone changed it in between", worldId,
                    actual, expected));
            this.worldId = worldId;
            this.expected = expected;
            this.actual = actual;
        }

        public int getWorldId() {
            return worldId;
        }

        public long getExpected() {
            return expected;
        }

        public long getActual() {
            return actual;
        }
    }

    private WorldRegistryStore() {
    }

    /** @return every record by world id, deleted ones included */
    public static Map<Integer, WorldRecord> readAll(Connection con) throws SQLException {
        Map<Integer, WorldRecord> records = new TreeMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNS + " FROM " + TABLE);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                WorldRecord record = record(rs);
                records.put(record.worldId(), record);
            }
        }
        return Collections.unmodifiableMap(records);
    }

    /** @return the world's record, deleted or not, or null when it has none */
    public static WorldRecord read(Connection con, int worldId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNS + " FROM " + TABLE
                + " WHERE world_id = ?")) {
            ps.setInt(1, worldId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? record(rs) : null;
            }
        }
    }

    /**
     * @return the world's record, deleted or not, locked until the caller's transaction ends so changes to it queue;
     * null when it has none
     */
    public static WorldRecord lock(Connection con, int worldId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNS + " FROM " + TABLE
                + " WHERE world_id = ? FOR UPDATE")) {
            ps.setInt(1, worldId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? record(rs) : null;
            }
        }
    }

    /** Takes the world's record out of the registry, for a world renamed before its launch or made again. */
    public static void remove(Connection con, int worldId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM " + TABLE + " WHERE world_id = ?")) {
            ps.setInt(1, worldId);
            ps.executeUpdate();
        }
    }

    /** Adds a record; one that exists for the world makes it fail. */
    public static void insert(Connection con, WorldRecord record, String actor) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + TABLE + " (" + COLUMNS + ", updated_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setInt(1, record.worldId());
            ps.setString(2, record.name());
            ps.setString(3, WorldConfig.typeName(record.type()));
            ps.setInt(4, record.channels());
            ps.setBoolean(5, record.open());
            ps.setTimestamp(6, record.firstOpenedAt() == null ? null : Timestamp.from(record.firstOpenedAt()));
            ps.setBoolean(7, record.hadCharacter());
            ps.setString(8, typeText(record.pendingType()));
            ps.setBoolean(9, record.typeUnverified());
            ps.setBoolean(10, record.deleted());
            ps.setLong(11, record.revision());
            ps.setString(12, actor);
            ps.executeUpdate();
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
    public static WorldRecord update(Connection con, WorldRecord changed, long expectedRevision, String actor)
            throws SQLException, StaleRevisionException {
        if (con.getAutoCommit()) {
            throw new IllegalArgumentException("Changing world " + changed.worldId() + "'s record needs a transaction, "
                    + "not a connection that commits each statement");
        }
        long revision = lockRevision(con, changed.worldId());
        if (revision != expectedRevision) {
            throw new StaleRevisionException(changed.worldId(), expectedRevision, revision);
        }
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + TABLE + " SET name = ?, world_type = ?, "
                + "channels = ?, is_open = ?, pending_type = ?, type_unverified = ?, deleted = ?, "
                + "revision = revision + 1, updated_by = ?, updated_at = CURRENT_TIMESTAMP WHERE world_id = ?")) {
            ps.setString(1, changed.name());
            ps.setString(2, WorldConfig.typeName(changed.type()));
            ps.setInt(3, changed.channels());
            ps.setBoolean(4, changed.open());
            ps.setString(5, typeText(changed.pendingType()));
            ps.setBoolean(6, changed.typeUnverified());
            ps.setBoolean(7, changed.deleted());
            ps.setString(8, actor);
            ps.setInt(9, changed.worldId());
            ps.executeUpdate();
        }
        return read(con, changed.worldId());
    }

    /**
     * Records that a start opened these worlds' channels: the first opening of a world that had none, and a type the
     * import guessed counts as known from now on. Each record this changes moves to a new revision, so an edit made
     * against the record from before is refused.
     */
    public static void markOpened(Connection con, Collection<Integer> worldIds) throws SQLException {
        if (worldIds.isEmpty()) {
            return;
        }
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + TABLE + " SET first_opened_at = "
                + "COALESCE(first_opened_at, CURRENT_TIMESTAMP), type_unverified = FALSE, revision = revision + 1 "
                + "WHERE world_id = ? AND (first_opened_at IS NULL OR type_unverified)")) {
            for (int worldId : worldIds) {
                ps.setInt(1, worldId);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Records that a character was made on the world; set once and never cleared, with a new revision. */
    public static void markHadCharacter(Connection con, int worldId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + TABLE + " SET had_character = TRUE, "
                + "revision = revision + 1 WHERE world_id = ? AND NOT had_character")) {
            ps.setInt(1, worldId);
            ps.executeUpdate();
        }
    }

    /** @return whether a character is in the world now, by the world of its account */
    public static boolean hasCharacters(Connection con, int worldId) throws SQLException {
        return exists(con, "SELECT 1 FROM characters c JOIN accounts a ON c.accid = a.id WHERE a.worldid = ? LIMIT 1",
                worldId);
    }

    /** @return each world's character count now, by the world of each character's account; empty worlds left out */
    public static Map<Integer, Integer> characterCounts(Connection con) throws SQLException {
        Map<Integer, Integer> counts = new TreeMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT a.worldid, COUNT(*) FROM characters c "
                + "JOIN accounts a ON c.accid = a.id WHERE a.worldid IS NOT NULL GROUP BY a.worldid");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getInt(1), rs.getInt(2));
            }
        }
        return counts;
    }

    /** @return whether an account is in the world */
    public static boolean hasAccounts(Connection con, int worldId) throws SQLException {
        return exists(con, "SELECT 1 FROM accounts WHERE worldid = ? LIMIT 1", worldId);
    }

    private static boolean exists(Connection con, String sql, int worldId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, worldId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** @return whether the world files were imported into the registry */
    public static boolean importCompleted(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT completed FROM " + IMPORT_TABLE + " WHERE id = ?")) {
            ps.setInt(1, IMPORT_ROW);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    /** @return each world file's SHA-256 as the import recorded it, by file name */
    static Map<String, String> readFileDigests(Connection con) throws SQLException {
        Map<String, String> digests = new TreeMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT file_name, sha256 FROM " + FILES_TABLE);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                digests.put(rs.getString(1), rs.getString(2));
            }
        }
        return digests;
    }

    static void insertFileDigests(Connection con, Map<String, String> digests) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + FILES_TABLE + " (file_name, sha256) "
                + "VALUES (?, ?)")) {
            for (Map.Entry<String, String> e : digests.entrySet()) {
                ps.setString(1, e.getKey());
                ps.setString(2, e.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static long lockRevision(Connection con, int worldId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT revision FROM " + TABLE
                + " WHERE world_id = ? FOR UPDATE")) {
            ps.setInt(1, worldId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("World " + worldId + " isn't in the world registry");
                }
                return rs.getLong(1);
            }
        }
    }

    private static WorldRecord record(ResultSet rs) throws SQLException {
        int worldId = rs.getInt(1);
        Timestamp firstOpened = rs.getTimestamp(6);
        return new WorldRecord(worldId, rs.getString(2), type(worldId, rs.getString(3)), rs.getInt(4),
                rs.getBoolean(5), firstOpened == null ? null : firstOpened.toInstant(), rs.getBoolean(7),
                rs.getString(8) == null ? null : type(worldId, rs.getString(8)), rs.getBoolean(9), rs.getBoolean(10),
                rs.getLong(11));
    }

    private static WorldType type(int worldId, String text) {
        try {
            return WorldConfig.parseWorldType(text);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("World " + worldId + "'s record has an unknown type (" + text + ")", e);
        }
    }

    private static String typeText(WorldType type) {
        return type == null ? null : WorldConfig.typeName(type);
    }
}
