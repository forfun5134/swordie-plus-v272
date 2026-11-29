package net.swordie.ms.world.settings;

import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;
import org.json.JSONException;
import org.json.JSONObject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The game-settings presets a server's admins saved themselves, kept apart from the built-in ones in the code so an
 * update never changes them. Each holds a world's settings as key -> saved text, as world_feature_values has them.
 * Every method works in its caller's transaction and never commits.
 */
public final class UserPresetStore {

    public static final String TABLE = "user_presets";
    public static final String MIGRATION = "V349_User_Presets.sql";
    public static final int MAX_PRESETS = 50;
    public static final int MAX_NAME_LENGTH = 40;

    private static final String COLUMNS = "id, name, world_type, values_json, created_by, created_at, updated_at";

    /**
     * @param worldType the type of the world it was saved from
     * @param values    setting key -> saved text; keys a later version dropped stay until the preset is saved again
     * @param createdBy the login id of the admin who first saved it
     */
    public record UserPreset(long id, String name, WorldType worldType, Map<String, String> values, int createdBy,
                             Instant createdAt, Instant updatedAt) {
    }

    private UserPresetStore() {
    }

    /** @return every saved preset, by name */
    public static List<UserPreset> list(Connection con) throws SQLException {
        List<UserPreset> res = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNS + " FROM " + TABLE + " ORDER BY name, id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                res.add(read(rs));
            }
        }
        return res;
    }

    /** @return the preset with this id, locked for the rest of the transaction; null when there is none */
    public static UserPreset lock(Connection con, long id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNS + " FROM " + TABLE
                + " WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        }
    }

    /** @return the preset with this name as the table compares names (case and accents aside); null when there is none */
    public static UserPreset byName(Connection con, String name) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNS + " FROM " + TABLE
                + " WHERE name = ? FOR UPDATE")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        }
    }

    /** @return how many presets are saved, with every row locked so two saves can't both pass the limit */
    public static int lockedCount(Connection con) throws SQLException {
        int count = 0;
        try (PreparedStatement ps = con.prepareStatement("SELECT id FROM " + TABLE + " FOR UPDATE");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                count++;
            }
        }
        return count;
    }

    /** @return the new preset's id */
    public static long insert(Connection con, String name, WorldType type, Map<String, String> values, int createdBy)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + TABLE
                + " (name, world_type, values_json, created_by) VALUES (?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, WorldConfig.typeName(type));
            ps.setString(3, new JSONObject(values).toString());
            ps.setInt(4, createdBy);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("The new " + TABLE + " row came back without its id");
                }
                return keys.getLong(1);
            }
        }
    }

    /** @return whether a preset with this id was there to take the values */
    public static boolean replaceValues(Connection con, long id, WorldType type, Map<String, String> values)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + TABLE
                + " SET world_type = ?, values_json = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?")) {
            ps.setString(1, WorldConfig.typeName(type));
            ps.setString(2, new JSONObject(values).toString());
            ps.setLong(3, id);
            return ps.executeUpdate() == 1;
        }
    }

    /** @return whether a preset with this id was there to rename */
    public static boolean rename(Connection con, long id, String name) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + TABLE
                + " SET name = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?")) {
            ps.setString(1, name);
            ps.setLong(2, id);
            return ps.executeUpdate() == 1;
        }
    }

    /** @return whether a preset with this id was there to delete */
    public static boolean delete(Connection con, long id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM " + TABLE + " WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    private static UserPreset read(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        String type = rs.getString("world_type");
        WorldType worldType;
        try {
            worldType = WorldConfig.parseWorldType(type);
        } catch (IllegalArgumentException e) {
            throw new SQLException(TABLE + " row " + id + " has the world type \"" + type + "\": " + e.getMessage(), e);
        }
        return new UserPreset(id, rs.getString("name"), worldType, values(id, rs.getString("values_json")),
                rs.getInt("created_by"), instant(rs.getTimestamp("created_at")), instant(rs.getTimestamp("updated_at")));
    }

    private static Map<String, String> values(long id, String json) throws SQLException {
        JSONObject object;
        try {
            object = new JSONObject(json);
        } catch (JSONException e) {
            throw new SQLException(TABLE + " row " + id + " holds values that aren't JSON: " + e.getMessage(), e);
        }
        Map<String, String> res = new LinkedHashMap<>();
        for (String key : object.keySet()) {
            Object value = object.get(key);
            res.put(key, value == JSONObject.NULL ? null : String.valueOf(value));
        }
        return Collections.unmodifiableMap(res);
    }

    private static Instant instant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}
