package net.swordie.ms.world.settings;

import net.swordie.ms.constants.FeatureDates;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.constants.ServerFeatures.Scope;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Each world's game settings: a profile per world id with a row for every world setting, holding its saved value and
 * the value a reset goes back to, in the same text form as server_features. Every method works in its caller's
 * transaction and never commits. Each saved change is logged in world_feature_log.
 */
public final class WorldFeatureStore {

    public static final String PROFILE_TABLE = "world_feature_profiles";
    public static final String VALUE_TABLE = "world_feature_values";
    public static final String LOG_TABLE = "world_feature_log";
    /** The world settings a profile has rows for; raise it in the release that adds world settings. */
    public static final int CATALOGUE_REVISION = 1;

    /** Where a profile's first values came from. */
    public enum Origin {
        /** the server's shared settings from before worlds had their own */
        LEGACY,
        /** the preset for the world's type */
        TYPE_PRESET
    }

    /**
     * @param initialPreset the preset the first values came from (null: a legacy server without features.preset)
     * @param revision      raised by each saved change, for concurrent edits
     */
    public record Profile(int worldId, Origin origin, Preset initialPreset, int catalogueRevision, long revision,
                          FeatureValues saved, FeatureValues defaults) {
    }

    /** A save was made against an older revision of the profile: someone saved in between. Nothing was written. */
    public static final class StaleRevisionException extends Exception {
        private final int worldId;
        private final long expected;
        private final long actual;

        StaleRevisionException(int worldId, long expected, long actual) {
            super(String.format("World %d's game settings are at revision %d, not %d: someone saved them in between",
                    worldId, actual, expected));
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

    /** A save the settings' own rules refuse, about one setting. Nothing was written. */
    public static final class SettingRefusedException extends IllegalArgumentException {
        private final Feature feature;

        public SettingRefusedException(Feature feature, String message) {
            super(message);
            this.feature = feature;
        }

        public Feature getFeature() {
            return feature;
        }
    }

    /** A profile's rows as saved, before they are checked against this release's settings. */
    record StoredProfile(int worldId, Origin origin, Preset initialPreset, int catalogueRevision, long revision,
                         Map<Feature, String> saved, Map<Feature, String> defaults) {

        /** @return the world settings this profile has no row for yet (added after it was made) */
        Set<Feature> missingFeatures() {
            Set<Feature> missing = EnumSet.noneOf(Feature.class);
            for (Feature feature : Feature.values()) {
                if (feature.getScope() == Scope.WORLD && !saved.containsKey(feature)) {
                    missing.add(feature);
                }
            }
            return missing;
        }

        /** @return this profile with these values for settings it has no row for, in memory only */
        StoredProfile withValues(Map<Feature, Object> addedSaved, Map<Feature, Object> addedDefaults) {
            Map<Feature, String> allSaved = new EnumMap<>(Feature.class);
            Map<Feature, String> allDefaults = new EnumMap<>(Feature.class);
            allSaved.putAll(saved);
            allDefaults.putAll(defaults);
            addedSaved.forEach((feature, value) -> allSaved.put(feature, feature.format(value)));
            addedDefaults.forEach((feature, value) -> allDefaults.put(feature, feature.format(value)));
            return new StoredProfile(worldId, origin, initialPreset, catalogueRevision, revision,
                    Collections.unmodifiableMap(allSaved), Collections.unmodifiableMap(allDefaults));
        }

        /** @throws IllegalStateException a row is missing or holds a value this release can't read */
        Profile toProfile() {
            return new Profile(worldId, origin, initialPreset, catalogueRevision, revision, parse(saved, "saved"),
                    parse(defaults, "default"));
        }

        private FeatureValues parse(Map<Feature, String> texts, String column) {
            Map<Feature, Object> values = new EnumMap<>(Feature.class);
            for (Map.Entry<Feature, String> e : texts.entrySet()) {
                Object value = e.getKey().parse(e.getValue());
                if (value == null) {
                    throw new IllegalStateException("World " + worldId + " has an invalid " + column + " value for "
                            + e.getKey().getKey() + " (" + e.getValue() + ")");
                }
                values.put(e.getKey(), value);
            }
            try {
                return new FeatureValues(values);
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("World " + worldId + "'s game settings: " + e.getMessage(), e);
            }
        }
    }

    private WorldFeatureStore() {
    }

    /** @return the world's profile, or null when it has none */
    public static Profile read(Connection con, int worldId) throws SQLException {
        StoredProfile stored = readStored(con, worldId, false).get(worldId);
        return stored == null ? null : stored.toProfile();
    }

    /** @return every profile by world id, including worlds whose file is gone */
    public static Map<Integer, Profile> readAll(Connection con) throws SQLException {
        return toProfiles(readStored(con, null, false));
    }

    static Map<Integer, Profile> toProfiles(Map<Integer, StoredProfile> stored) {
        Map<Integer, Profile> profiles = new TreeMap<>();
        for (StoredProfile profile : stored.values()) {
            profiles.put(profile.worldId(), profile.toProfile());
        }
        return Collections.unmodifiableMap(profiles);
    }

    /**
     * Saves the changed values of one world and logs each one, in the caller's transaction. The profile row stays
     * locked until the caller commits or rolls back, so saves of one world queue, and each checks the revision the one
     * before it left. Values equal to the saved ones are left alone; the revision rises once if anything changed.
     * Reset values are never written.
     *
     * @param expectedRevision the revision the changes were made against
     * @return the profile as it now stands in the caller's transaction
     * @throws StaleRevisionException   the profile is at another revision; nothing was written
     * @throws IllegalArgumentException the connection commits each statement, the world has no profile, or a change
     *                                  isn't a world setting with a valid value; nothing was written
     */
    public static Profile save(Connection con, int worldId, long expectedRevision, Map<Feature, Object> changes,
                               String actor) throws SQLException, StaleRevisionException {
        if (con.getAutoCommit()) {
            throw new IllegalArgumentException("Saving world " + worldId + "'s game settings needs a transaction, "
                    + "not a connection that commits each statement");
        }
        long revision = lockRevision(con, worldId);
        if (revision != expectedRevision) {
            throw new StaleRevisionException(worldId, expectedRevision, revision);
        }
        StoredProfile stored = readStored(con, worldId, true).get(worldId);
        Profile current = stored.toProfile();
        Map<Feature, Object> merged = new EnumMap<>(Feature.class);
        merged.putAll(current.saved().values());
        merged.putAll(changes);
        FeatureValues next;
        try {
            next = new FeatureValues(merged);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("World " + worldId + ": " + e.getMessage(), e);
        }
        if (changes.keySet().stream().anyMatch(FeatureDates.WINTER_DATES::contains)) {
            FeatureDates.Refusal refusal = FeatureDates.winterRefusal(next);
            if (refusal != null) {
                throw new SettingRefusedException(refusal.feature(), refusal.message());
            }
        }
        boolean changed = false;
        try (PreparedStatement value = con.prepareStatement("UPDATE " + VALUE_TABLE + " SET saved_value = ?, "
                + "updated_by = ? WHERE world_id = ? AND name = ?");
             PreparedStatement history = con.prepareStatement("INSERT INTO " + LOG_TABLE
                     + " (world_id, name, old_value, new_value, changed_by) VALUES (?, ?, ?, ?, ?)")) {
            for (Feature feature : Feature.values()) {
                if (!changes.containsKey(feature) || next.get(feature).equals(current.saved().get(feature))) {
                    continue;
                }
                String text = feature.format(next.get(feature));
                value.setString(1, text);
                value.setString(2, actor);
                value.setInt(3, worldId);
                value.setString(4, feature.getKey());
                if (value.executeUpdate() != 1) {
                    throw new IllegalStateException("World " + worldId + " has no row for " + feature.getKey());
                }
                history.setInt(1, worldId);
                history.setString(2, feature.getKey());
                history.setString(3, stored.saved().get(feature));
                history.setString(4, text);
                history.setString(5, actor);
                history.executeUpdate();
                changed = true;
            }
        }
        if (!changed) {
            return current;
        }
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + PROFILE_TABLE + " SET revision = revision + 1 "
                + "WHERE world_id = ?")) {
            ps.setInt(1, worldId);
            ps.executeUpdate();
        }
        return new Profile(worldId, current.origin(), current.initialPreset(), current.catalogueRevision(),
                revision + 1, next, current.defaults());
    }

    /** @return the profile's revision, its row locked until the caller's transaction ends */
    public static long lockRevision(Connection con, int worldId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT revision FROM " + PROFILE_TABLE
                + " WHERE world_id = ? FOR UPDATE")) {
            ps.setInt(1, worldId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("World " + worldId + " has no game settings to save");
                }
                return rs.getLong(1);
            }
        }
    }

    /**
     * Rows of settings this release doesn't know stay saved and are left out.
     *
     * @param worldId one world, or null for every world
     * @param latest  the latest committed rows, share-locked until the transaction ends, instead of the transaction's
     *                snapshot (which can predate another start's commit)
     */
    static Map<Integer, StoredProfile> readStored(Connection con, Integer worldId, boolean latest) throws SQLException {
        String where = worldId == null ? "" : " WHERE world_id = ?";
        String lock = latest ? " FOR SHARE" : "";
        record Head(int worldId, Origin origin, Preset initialPreset, int catalogueRevision, long revision) {
        }
        List<Head> heads = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT world_id, origin, initial_preset, catalogue_revision, "
                + "revision FROM " + PROFILE_TABLE + where + lock)) {
            if (worldId != null) {
                ps.setInt(1, worldId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt(1);
                    heads.add(new Head(id, origin(id, rs.getString(2)), preset(id, rs.getString(3)), rs.getInt(4),
                            rs.getLong(5)));
                }
            }
        }
        Map<Integer, Map<Feature, String>> saved = new HashMap<>();
        Map<Integer, Map<Feature, String>> defaults = new HashMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT world_id, name, saved_value, default_value FROM "
                + VALUE_TABLE + where + lock)) {
            if (worldId != null) {
                ps.setInt(1, worldId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Feature feature = Feature.getByKey(rs.getString(2));
                    if (feature != null && feature.getScope() == Scope.WORLD) {
                        int id = rs.getInt(1);
                        saved.computeIfAbsent(id, k -> new EnumMap<>(Feature.class)).put(feature, rs.getString(3));
                        defaults.computeIfAbsent(id, k -> new EnumMap<>(Feature.class)).put(feature, rs.getString(4));
                    }
                }
            }
        }
        Map<Integer, StoredProfile> profiles = new TreeMap<>();
        for (Head head : heads) {
            profiles.put(head.worldId(), new StoredProfile(head.worldId(), head.origin(), head.initialPreset(),
                    head.catalogueRevision(), head.revision(), texts(saved.get(head.worldId())),
                    texts(defaults.get(head.worldId()))));
        }
        return Collections.unmodifiableMap(profiles);
    }

    private static Map<Feature, String> texts(Map<Feature, String> read) {
        return read == null ? Map.of() : Collections.unmodifiableMap(read);
    }

    private static Origin origin(int worldId, String text) {
        try {
            return Origin.valueOf(text);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("World " + worldId + " has an unknown settings origin (" + text + ")");
        }
    }

    private static Preset preset(int worldId, String text) {
        if (text == null) {
            return null;
        }
        try {
            return Preset.valueOf(text);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("World " + worldId + " has an unknown initial preset (" + text + ")");
        }
    }

    /** Adds a profile without values. @return false when the world already has one, which stays as it is */
    static boolean insertProfile(Connection con, int worldId, Origin origin, Preset initialPreset) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT IGNORE INTO " + PROFILE_TABLE
                + " (world_id, origin, initial_preset, catalogue_revision) VALUES (?, ?, ?, ?)")) {
            ps.setInt(1, worldId);
            ps.setString(2, origin.name());
            ps.setString(3, initialPreset == null ? null : initialPreset.name());
            ps.setInt(4, CATALOGUE_REVISION);
            return ps.executeUpdate() == 1;
        }
    }

    /** Adds rows for settings the world has none for yet; a row that exists makes it fail. */
    static void insertValues(Connection con, int worldId, Map<Feature, Object> saved, Map<Feature, Object> defaults,
                             String actor) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + VALUE_TABLE
                + " (world_id, name, saved_value, default_value, updated_by) VALUES (?, ?, ?, ?, ?)")) {
            for (Map.Entry<Feature, Object> e : saved.entrySet()) {
                Feature feature = e.getKey();
                ps.setInt(1, worldId);
                ps.setString(2, feature.getKey());
                ps.setString(3, feature.format(e.getValue()));
                ps.setString(4, feature.format(defaults.get(feature)));
                ps.setString(5, actor);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /**
     * Gives a world's profile, values and history to another world number, for a world renamed before its launch.
     *
     * @return false when the world has no profile; nothing changed
     * @throws SQLException the other number already has a profile; the caller rolls back
     */
    public static boolean moveProfile(Connection con, int fromWorldId, int toWorldId) throws SQLException {
        if (!updateWorldId(con, PROFILE_TABLE, fromWorldId, toWorldId)) {
            return false;
        }
        updateWorldId(con, VALUE_TABLE, fromWorldId, toWorldId);
        updateWorldId(con, LOG_TABLE, fromWorldId, toWorldId);
        return true;
    }

    /**
     * Removes a world's profile and values, for a deleted world. Its history stays, as the record of who changed what.
     *
     * @return false when the world had no profile
     */
    public static boolean deleteProfile(Connection con, int worldId) throws SQLException {
        try (PreparedStatement values = con.prepareStatement("DELETE FROM " + VALUE_TABLE + " WHERE world_id = ?");
             PreparedStatement profile = con.prepareStatement("DELETE FROM " + PROFILE_TABLE + " WHERE world_id = ?")) {
            values.setInt(1, worldId);
            values.executeUpdate();
            profile.setInt(1, worldId);
            return profile.executeUpdate() == 1;
        }
    }

    /**
     * Makes these values both the saved and the reset values of a world's profile, with a new origin and preset: a
     * history entry for each saved value that changes, a row for a setting the profile had none for, and a new revision.
     *
     * @throws IllegalArgumentException the connection commits each statement, or the world has no profile
     */
    static void resetValues(Connection con, int worldId, Origin origin, Preset preset, Map<Feature, Object> values,
                            String actor) throws SQLException {
        if (con.getAutoCommit()) {
            throw new IllegalArgumentException("Resetting world " + worldId + "'s game settings needs a transaction, "
                    + "not a connection that commits each statement");
        }
        lockRevision(con, worldId);
        StoredProfile stored = readStored(con, worldId, true).get(worldId);
        Map<Feature, Object> added = new EnumMap<>(Feature.class);
        try (PreparedStatement value = con.prepareStatement("UPDATE " + VALUE_TABLE + " SET saved_value = ?, "
                + "default_value = ?, updated_by = ? WHERE world_id = ? AND name = ?");
             PreparedStatement history = con.prepareStatement("INSERT INTO " + LOG_TABLE
                     + " (world_id, name, old_value, new_value, changed_by) VALUES (?, ?, ?, ?, ?)")) {
            for (Map.Entry<Feature, Object> e : values.entrySet()) {
                Feature feature = e.getKey();
                String text = feature.format(e.getValue());
                String saved = stored.saved().get(feature);
                if (saved == null) {
                    added.put(feature, e.getValue());
                } else if (!text.equals(saved) || !text.equals(stored.defaults().get(feature))) {
                    value.setString(1, text);
                    value.setString(2, text);
                    value.setString(3, actor);
                    value.setInt(4, worldId);
                    value.setString(5, feature.getKey());
                    value.executeUpdate();
                }
                if (!text.equals(saved)) {
                    history.setInt(1, worldId);
                    history.setString(2, feature.getKey());
                    history.setString(3, saved);
                    history.setString(4, text);
                    history.setString(5, actor);
                    history.executeUpdate();
                }
            }
        }
        insertValues(con, worldId, added, added, actor);
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + PROFILE_TABLE + " SET origin = ?, "
                + "initial_preset = ?, revision = revision + 1 WHERE world_id = ?")) {
            ps.setString(1, origin.name());
            ps.setString(2, preset == null ? null : preset.name());
            ps.setInt(3, worldId);
            ps.executeUpdate();
        }
    }

    private static boolean updateWorldId(Connection con, String table, int fromWorldId, int toWorldId)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + table + " SET world_id = ? WHERE world_id = ?")) {
            ps.setInt(1, toWorldId);
            ps.setInt(2, fromWorldId);
            return ps.executeUpdate() > 0;
        }
    }

    static void raiseCatalogueRevision(Connection con, int worldId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + PROFILE_TABLE + " SET catalogue_revision = ? "
                + "WHERE world_id = ? AND catalogue_revision < ?")) {
            ps.setInt(1, CATALOGUE_REVISION);
            ps.setInt(2, worldId);
            ps.setInt(3, CATALOGUE_REVISION);
            ps.executeUpdate();
        }
    }
}
