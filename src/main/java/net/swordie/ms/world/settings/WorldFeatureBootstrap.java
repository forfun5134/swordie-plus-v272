package net.swordie.ms.world.settings;

import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.settings.WorldFeatureStore.Origin;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import net.swordie.ms.world.settings.WorldFeatureStore.StoredProfile;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Gives every world its own game settings before the game opens. The first start after the upgrade copies what the
 * shared server_features rows resolved to (a valid saved row, else the configured preset's value, else the default)
 * into every world, whatever its type; a reset goes back to the preset's value or the default. A database made by
 * sql/init instead gives each configured world the preset for its type. Later starts only add profiles for new worlds
 * and rows for settings added since; saved and reset values are never rewritten, and server_features and
 * server_rates are only read.
 * <p>
 * Everything runs in the caller's transaction and nothing is committed or rolled back here: the caller commits, then
 * puts the returned profiles in effect, or rolls back and stops the start.
 */
public final class WorldFeatureBootstrap {
    private static final Logger log = LogManager.getLogger();

    public static final String TABLE = "world_feature_bootstrap";
    private static final int STATE_ROW = 1;
    static final String IMPORT_ACTOR = "legacy import";
    static final String NEW_WORLD_ACTOR = "new world";
    static final String CATALOGUE_ACTOR = "catalogue update";
    private static final String DIGEST_ALGORITHM = "SHA-256";

    /** How the database was made: only sql/init writes FRESH, so anything else (no row too) is an existing server. */
    public enum InstallOrigin {
        LEGACY, FRESH
    }

    private record State(InstallOrigin origin, boolean completed, int catalogueRevision) {
    }

    /** A start that may not write found something only a start that sets the world settings up can make. */
    public static final class NotSetUpException extends Exception {
        NotSetUpException(String message) {
            super(message);
        }
    }

    /** The values a profile starts with: saved, and what a reset goes back to. */
    private record Start(Map<Feature, Object> saved, Map<Feature, Object> defaults) {
        Start only(Set<Feature> features) {
            Map<Feature, Object> someSaved = new EnumMap<>(Feature.class);
            Map<Feature, Object> someDefaults = new EnumMap<>(Feature.class);
            for (Feature feature : features) {
                someSaved.put(feature, saved.get(feature));
                someDefaults.put(feature, defaults.get(feature));
            }
            return new Start(someSaved, someDefaults);
        }
    }

    private WorldFeatureBootstrap() {
    }

    /**
     * @param con          a connection in a transaction: autocommit would release the state row's lock after each
     *                     statement and keep half a copy when one fails
     * @param legacyPreset features.preset as the server reads it ({@link ServerFeatures#configuredPreset()})
     * @return every profile by world id
     * @throws IllegalArgumentException the connection commits each statement on its own; nothing was read or written
     * @throws IllegalStateException    a copy doesn't match its source, or a saved profile can't be read
     */
    public static Map<Integer, Profile> initialize(Connection con, WorldInventory.Snapshot inventory,
                                                   Preset legacyPreset) throws SQLException {
        if (con.getAutoCommit()) {
            throw new IllegalArgumentException("The world settings are set up in one transaction, not with autocommit");
        }
        State state = lockState(con);
        Map<String, String> legacyRows = ServerFeatures.readRaw(con);
        Map<String, Double> rates = readRates(con);
        Map<Integer, StoredProfile> before = WorldFeatureStore.readStored(con, null, true);
        boolean importing = state.origin() == InstallOrigin.LEGACY && !state.completed();

        Map<Integer, Start> written = new TreeMap<>();
        List<Integer> fromLegacy = new ArrayList<>();
        Start legacy = null;
        for (int worldId : inventory.worldIds()) {
            if (before.containsKey(worldId)) {
                continue;
            }
            WorldConfig.Descriptor world = inventory.configured().get(worldId);
            if (importing || world == null) {
                if (legacy == null) {
                    legacy = legacyStart(legacyPreset, legacyRows);
                }
                if (createProfile(con, worldId, Origin.LEGACY, legacyPreset, legacy, IMPORT_ACTOR)) {
                    written.put(worldId, legacy);
                    fromLegacy.add(worldId);
                }
            } else {
                Start start = createFromType(con, world);
                if (start != null) {
                    written.put(worldId, start);
                }
            }
        }
        addMissingFeatures(con, before, legacyRows, written);

        Map<Integer, StoredProfile> after = WorldFeatureStore.readStored(con, null, true);
        Map<Integer, Profile> profiles = WorldFeatureStore.toProfiles(after);
        verify(con, inventory, before, after, profiles, written, legacyRows, rates);
        if (!state.completed()) {
            complete(con, profiles);
        } else if (state.catalogueRevision() < WorldFeatureStore.CATALOGUE_REVISION) {
            raiseCatalogueRevision(con);
        }
        if (!fromLegacy.isEmpty()) {
            log.info(String.format("[World settings] World(s) %s start from the shared game settings%s.", fromLegacy,
                    legacyPreset == null ? "" : " with the " + legacyPreset.getName() + " preset"));
        }
        return profiles;
    }

    /**
     * Reads every profile as it is, for a server that shares another server's database and must not change it
     * (test.readMostly): no state row, profile, value or revision is written, and nothing is locked. A setting this
     * build has that a profile has no row for yet gets, for this process only, the value a start that sets the
     * settings up would add.
     *
     * @throws NotSetUpException the settings were never set up there, or a world of the inventory has no profile
     */
    public static Map<Integer, Profile> readWithoutWriting(Connection con, WorldInventory.Snapshot inventory)
            throws SQLException, NotSetUpException {
        State state = readState(con);
        if (state == null || !state.completed()) {
            throw new NotSetUpException("each world's game settings haven't been set up there yet");
        }
        Map<Integer, StoredProfile> stored = WorldFeatureStore.readStored(con, null, false);
        List<String> missing = new ArrayList<>();
        for (int worldId : inventory.worldIds()) {
            if (!stored.containsKey(worldId)) {
                WorldConfig.Descriptor world = inventory.configured().get(worldId);
                missing.add(world == null ? "world " + worldId + " (which accounts are in)"
                        : "world " + worldId + " (" + world.name() + ")");
            }
        }
        if (!missing.isEmpty()) {
            throw new NotSetUpException(String.join(", ", missing) + (missing.size() == 1 ? " has" : " have")
                    + " no game settings there yet");
        }
        Map<String, String> legacyRows = null;
        Map<Integer, Profile> profiles = new TreeMap<>();
        Map<Integer, Set<Feature>> added = new TreeMap<>();
        for (StoredProfile profile : stored.values()) {
            Set<Feature> newFeatures = profile.missingFeatures();
            if (newFeatures.isEmpty()) {
                profiles.put(profile.worldId(), profile.toProfile());
                continue;
            }
            if (legacyRows == null) {
                legacyRows = ServerFeatures.readRaw(con);
            }
            Start start = startOf(profile, legacyRows).only(newFeatures);
            profiles.put(profile.worldId(), profile.withValues(start.saved(), start.defaults()).toProfile());
            added.put(profile.worldId(), newFeatures);
        }
        if (!added.isEmpty()) {
            log.info("[World settings] This build has settings the shared database has no rows for yet; until a start "
                    + "that sets them up adds them, this process plays them at their start values: " + added);
        }
        return Collections.unmodifiableMap(profiles);
    }

    /**
     * Gives a world without a profile the preset for its type: Heroic for a Heroic world, GMS-like for any other. A
     * world with a profile keeps it, whatever its name or type is now.
     */
    public static Profile initializeNewWorld(Connection con, WorldConfig.Descriptor world) throws SQLException {
        createFromType(con, world);
        return WorldFeatureStore.readStored(con, world.worldId(), true).get(world.worldId()).toProfile();
    }

    /**
     * Gives a world the preset for its type as both its saved and its reset values, after its type changed or for a
     * world made again: a history entry for each saved value that changes, and a new revision. A world without a profile
     * gets one.
     *
     * @param con a connection in a transaction, which the caller commits
     * @return the profile as it now stands in the caller's transaction
     */
    public static Profile resetToType(Connection con, WorldConfig.Descriptor world, String actor) throws SQLException {
        if (createFromType(con, world) == null) {
            Preset preset = presetFor(world.type());
            WorldFeatureStore.resetValues(con, world.worldId(), Origin.TYPE_PRESET, preset,
                    presetValues(world.worldId(), preset), actor);
            log.info(String.format("[World settings] %s reset world %d's game settings to the %s preset.", actor,
                    world.worldId(), preset.getName()));
        }
        return WorldFeatureStore.readStored(con, world.worldId(), true).get(world.worldId()).toProfile();
    }

    private static Preset presetFor(WorldType type) {
        return type.isHeroic() ? Preset.HEROIC : Preset.GMS_LIKE;
    }

    /**
     * The preset's world settings; a world the client lists as a Challenger World starts as one, as on GMS, with the
     * job story SKIP / PLAY choice a new character gets there.
     */
    static Map<Feature, Object> presetValues(int worldId, Preset preset) {
        Map<Feature, Object> values = new EnumMap<>(worldScope(preset.getValues()));
        boolean challenger = ChallengerWorld.isClientChallengerWorld(worldId);
        values.put(Feature.CHALLENGER_WORLD, challenger);
        if (challenger) {
            values.put(Feature.STORY_SKIP, true);
        }
        return Collections.unmodifiableMap(values);
    }

    /** @return the values written, or null when the world already had a profile */
    private static Start createFromType(Connection con, WorldConfig.Descriptor world) throws SQLException {
        Preset preset = presetFor(world.type());
        Map<Feature, Object> values = presetValues(world.worldId(), preset);
        Start start = new Start(values, values);
        if (!createProfile(con, world.worldId(), Origin.TYPE_PRESET, preset, start, NEW_WORLD_ACTOR)) {
            return null;
        }
        log.info(String.format("[World settings] World %d starts from the %s preset.", world.worldId(),
                preset.getName()));
        return start;
    }

    private static boolean createProfile(Connection con, int worldId, Origin origin, Preset preset, Start start,
                                         String actor) throws SQLException {
        if (!WorldFeatureStore.insertProfile(con, worldId, origin, preset)) {
            return false;
        }
        WorldFeatureStore.insertValues(con, worldId, start.saved(), start.defaults(), actor);
        return true;
    }

    /** The legacy resolver's results: what the old server played with, and its values without saved rows. */
    private static Start legacyStart(Preset preset, Map<String, String> legacyRows) {
        List<String> problems = new ArrayList<>();
        Start start = new Start(worldScope(ServerFeatures.resolve(preset, legacyRows, problems)),
                worldScope(ServerFeatures.resolve(preset, Map.of(), new ArrayList<>())));
        if (!problems.isEmpty()) {
            log.warn("[World settings] " + ServerFeatures.TABLE + ": " + String.join("; ", problems)
                    + ". Those rows stay as they are; the worlds use the preset or default value, as before.");
        }
        return start;
    }

    private static Map<Feature, Object> worldScope(Map<Feature, Object> all) {
        Map<Feature, Object> world = new EnumMap<>(Feature.class);
        all.forEach((feature, value) -> {
            if (feature.getScope() == Scope.WORLD) {
                world.put(feature, value);
            }
        });
        return Collections.unmodifiableMap(world);
    }

    /** Settings added since a profile was made get rows from the profile's own origin and preset. */
    private static void addMissingFeatures(Connection con, Map<Integer, StoredProfile> profiles,
                                           Map<String, String> legacyRows, Map<Integer, Start> written)
            throws SQLException {
        for (StoredProfile profile : profiles.values()) {
            Set<Feature> missing = profile.missingFeatures();
            if (!missing.isEmpty()) {
                Start start = startOf(profile, legacyRows).only(missing);
                WorldFeatureStore.insertValues(con, profile.worldId(), start.saved(), start.defaults(), CATALOGUE_ACTOR);
                written.put(profile.worldId(), start);
                log.info(String.format("[World settings] World %d has new settings: %s", profile.worldId(), missing));
            }
            if (profile.catalogueRevision() < WorldFeatureStore.CATALOGUE_REVISION) {
                WorldFeatureStore.raiseCatalogueRevision(con, profile.worldId());
            }
        }
    }

    private static Start startOf(StoredProfile profile, Map<String, String> legacyRows) {
        if (profile.origin() == Origin.LEGACY) {
            return legacyStart(profile.initialPreset(), legacyRows);
        }
        if (profile.initialPreset() == null) {
            throw new IllegalStateException("World " + profile.worldId() + " came from a preset but names none");
        }
        Map<Feature, Object> values = presetValues(profile.worldId(), profile.initialPreset());
        return new Start(values, values);
    }

    /** Before anything is committed: every world has a full profile, holding what was copied and nothing else. */
    private static void verify(Connection con, WorldInventory.Snapshot inventory, Map<Integer, StoredProfile> before,
                               Map<Integer, StoredProfile> after, Map<Integer, Profile> profiles,
                               Map<Integer, Start> written, Map<String, String> legacyRows, Map<String, Double> rates)
            throws SQLException {
        for (int worldId : inventory.worldIds()) {
            if (!profiles.containsKey(worldId)) {
                throw new IllegalStateException("World " + worldId + " has no game settings after setting them up");
            }
        }
        for (Map.Entry<Integer, Start> e : written.entrySet()) {
            Profile profile = profiles.get(e.getKey());
            check(e.getKey(), "saved", e.getValue().saved(), profile.saved());
            check(e.getKey(), "default", e.getValue().defaults(), profile.defaults());
        }
        for (StoredProfile old : before.values()) {
            StoredProfile now = after.get(old.worldId());
            if (now == null || !now.saved().entrySet().containsAll(old.saved().entrySet())
                    || !now.defaults().entrySet().containsAll(old.defaults().entrySet())) {
                throw new IllegalStateException("World " + old.worldId() + "'s saved game settings changed while "
                        + "setting up the others");
            }
        }
        if (!ServerFeatures.readRaw(con).equals(legacyRows)) {
            throw new IllegalStateException(ServerFeatures.TABLE + " changed while setting up the world settings");
        }
        if (!readRates(con).equals(rates)) {
            throw new IllegalStateException(ServerRates.TABLE + " changed while setting up the world settings");
        }
    }

    private static void check(int worldId, String column, Map<Feature, Object> expected, FeatureValues actual) {
        for (Map.Entry<Feature, Object> e : expected.entrySet()) {
            Object value = actual.get(e.getKey());
            if (!e.getValue().equals(value)) {
                throw new IllegalStateException(String.format("World %d's %s %s is %s instead of %s", worldId, column,
                        e.getKey().getKey(), value, e.getValue()));
            }
        }
    }

    /** Every rate row as saved, unknown names included. */
    private static Map<String, Double> readRates(Connection con) throws SQLException {
        Map<String, Double> rates = new TreeMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT name, value FROM " + ServerRates.TABLE);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rates.put(rs.getString(1), rs.getDouble(2));
            }
        }
        return rates;
    }

    /** @return the one state row as it is, without locking or writing it, or null when there is none */
    private static State readState(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT install_origin, completed, catalogue_revision FROM "
                + TABLE + " WHERE id = ?")) {
            ps.setInt(1, STATE_ROW);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? state(rs) : null;
            }
        }
    }

    private static State state(ResultSet rs) throws SQLException {
        InstallOrigin origin = InstallOrigin.FRESH.name().equals(rs.getString(1))
                ? InstallOrigin.FRESH : InstallOrigin.LEGACY;
        return new State(origin, rs.getBoolean(2), rs.getInt(3));
    }

    /** Locks the one state row until the caller's transaction ends, so a second start waits for the first. */
    private static State lockState(Connection con) throws SQLException {
        // an upsert takes the row's exclusive lock at once; INSERT IGNORE would share-lock it and two starts deadlock
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + TABLE + " (id, install_origin) VALUES (?, ?) "
                + "ON DUPLICATE KEY UPDATE id = id")) {
            ps.setInt(1, STATE_ROW);
            ps.setString(2, InstallOrigin.LEGACY.name());
            ps.executeUpdate();
        }
        try (PreparedStatement ps = con.prepareStatement("SELECT install_origin, completed, catalogue_revision FROM "
                + TABLE + " WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, STATE_ROW);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("No " + TABLE + " row after writing it");
                }
                return state(rs);
            }
        }
    }

    private static void complete(Connection con, Map<Integer, Profile> profiles) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + TABLE + " SET completed = TRUE, "
                + "catalogue_revision = ?, import_digest = ?, completed_at = CURRENT_TIMESTAMP WHERE id = ?")) {
            ps.setInt(1, WorldFeatureStore.CATALOGUE_REVISION);
            ps.setString(2, digest(profiles));
            ps.setInt(3, STATE_ROW);
            ps.executeUpdate();
        }
    }

    private static void raiseCatalogueRevision(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + TABLE + " SET catalogue_revision = ? WHERE id = ?")) {
            ps.setInt(1, WorldFeatureStore.CATALOGUE_REVISION);
            ps.setInt(2, STATE_ROW);
            ps.executeUpdate();
        }
    }

    /** SHA-256 of every profile as verified at completion. */
    private static String digest(Map<Integer, Profile> profiles) {
        StringBuilder text = new StringBuilder();
        for (Profile profile : profiles.values()) {
            text.append(profile.worldId()).append(' ').append(profile.origin()).append(' ')
                    .append(profile.initialPreset()).append('\n');
            for (Map.Entry<Feature, Object> e : profile.saved().values().entrySet()) {
                Feature feature = e.getKey();
                text.append(feature.getKey()).append('=').append(feature.format(e.getValue())).append(' ')
                        .append(feature.format(profile.defaults().get(feature))).append('\n');
            }
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(DIGEST_ALGORITHM)
                    .digest(text.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
