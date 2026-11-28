package net.swordie.ms.world.events;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The per-run overrides of the burning-event settings (V328). Values are stored as given: a DIALOGUE value is a JSON
 * array of strings and the SUMMONS value (key "table") a JSON array of level, hp and exp objects, and a REWARD value (key
 * kind:level:slot) a JSON object of item, count and symbolLevel. Every method works
 * on the caller's connection and transaction; none commits or rolls back.
 */
public final class RunOverrideStore {

    public static final String MIGRATION = "V328_Burning_Event_Run_Overrides.sql";
    public static final String TABLE = "burning_event_run_overrides";

    private static final String COLUMNS = "run_id, scope, item_key, value";
    private static final String ORDER = " ORDER BY run_id, scope, item_key";
    private static final String UPSERT = "INSERT INTO " + TABLE + " (run_id, scope, item_key, value, updated_by, "
            + "updated_at_ms) VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE value = VALUES(value), "
            + "updated_by = VALUES(updated_by), updated_at_ms = VALUES(updated_at_ms)";

    private static final String READ_ALL = "SELECT " + COLUMNS + " FROM " + TABLE + ORDER;
    private static final String READ_RUN = "SELECT " + COLUMNS + " FROM " + TABLE + " WHERE run_id = ?" + ORDER;

    public enum Scope { RULE, DIALOGUE, SUMMONS, REWARD }

    public record Stored(long runId, Scope scope, String key, String value) {
    }

    private RunOverrideStore() {
    }

    /** @return every run's overrides, by run id */
    public static Map<Long, List<Stored>> readAll(Connection con) throws SQLException {
        Map<Long, List<Stored>> res = new LinkedHashMap<>();
        try (PreparedStatement ps = con.prepareStatement(READ_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Stored stored = stored(rs);
                res.computeIfAbsent(stored.runId(), k -> new ArrayList<>()).add(stored);
            }
        }
        return res;
    }

    public static List<Stored> read(Connection con, long runId) throws SQLException {
        List<Stored> res = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(READ_RUN)) {
            ps.setLong(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(stored(rs));
                }
            }
        }
        return res;
    }

    /** Inserts the row, or replaces the value of the run's row with that scope and key. */
    public static void put(Connection con, long runId, Scope scope, String key, String value, String actor,
                           Instant now) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPSERT)) {
            ps.setLong(1, runId);
            ps.setString(2, scope.name());
            ps.setString(3, key);
            ps.setString(4, value);
            ps.setString(5, BurningEventService.actor(actor));
            ps.setLong(6, now.toEpochMilli());
            ps.executeUpdate();
        }
    }

    /** @return whether the row existed */
    public static boolean remove(Connection con, long runId, Scope scope, String key) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM " + TABLE
                + " WHERE run_id = ? AND scope = ? AND item_key = ?")) {
            ps.setLong(1, runId);
            ps.setString(2, scope.name());
            ps.setString(3, key);
            return ps.executeUpdate() == 1;
        }
    }

    private static Stored stored(ResultSet rs) throws SQLException {
        return new Stored(rs.getLong(1), Scope.valueOf(rs.getString(2)), rs.getString(3), rs.getString(4));
    }
}
