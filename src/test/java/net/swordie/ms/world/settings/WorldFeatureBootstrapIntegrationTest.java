package net.swordie.ms.world.settings;

import net.swordie.ms.EnvOverrides;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.world.settings.WorldFeatureStore.Origin;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static net.swordie.ms.mockutil.HeroicTestDatabase.rows;
import static org.junit.Assert.*;

/** Upgrades of an existing server: every world starts from what the shared settings resolved to before. */
public class WorldFeatureBootstrapIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    static final File UPGRADE_MIGRATION = new File("sql/migration", WorldSettingsStartup.MIGRATION);
    private static final int FIXTURE_ACCOUNT = 2_000_000_000;
    private static final int ORPHAN_WORLD = WorldId.Kradia.getVal();
    private static final long WAIT_SECONDS = 60;
    /**
     * Saved rows from before the upgrade: custom values (one equal to its enum default), an invalid and an unknown row,
     * a restart-only change still waiting for its restart, and two server-wide settings.
     */
    private static final Map<String, String> LEGACY_ROWS = Map.of(
            AUTO_LOOT.getKey(), AUTO_LOOT.format(AUTO_LOOT.getDefaultValue()),
            MOB_SPAWN_RATE.getKey(), "125",
            NEW_PLAYER_MODE.getKey(), "express",
            LUCK_BOOST.getKey(), "invalid",
            "unknown_legacy_key", "keep",
            AUTOSAVE_MINUTES.getKey(), "9",
            RESET_TIME_ZONE.getKey(), "UTC");

    /** A saved Sol Erda Fragment chance, per 10,000. */
    private static final int LEGACY_FRAGMENT_CHANCE = 45;

    private File worlds;
    private List<List<Object>> featureRowsBefore;

    @Before
    public void upgradedDatabase() throws Exception {
        clearWorldFeatures(db);
        try (Connection con = db.open()) {
            featureRowsBefore = rows(con, "SELECT name, value, updated_at, updated_by FROM server_features ORDER BY name");
        }
        worlds = folder.newFolder("world");
        configure(worlds, "Bera.properties", "world.enabled=true", "world.id=Bera", "world.name=Bera",
                "world.maxChannels=2");
        configure(worlds, "Kronos.properties", "world.enabled=false", "world.id=Reboot", "world.name=Kronos",
                "world.type=heroic", "world.maxChannels=2");
        configure(worlds, "Aurora.properties", "world.enabled=false", "world.id=Aurora", "world.name=Aurora",
                "world.maxChannels=20");
    }

    @After
    public void restoreDatabase() throws Exception {
        clearWorldFeatures(db);
        try (Connection con = db.open(); Statement s = con.createStatement()) {
            s.execute("DELETE FROM server_features");
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO server_features (name, value, updated_at, updated_by) VALUES (?, ?, ?, ?)")) {
                for (List<Object> row : featureRowsBefore) {
                    for (int i = 0; i < row.size(); i++) {
                        ps.setObject(i + 1, row.get(i));
                    }
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            s.execute("DELETE FROM accounts WHERE id BETWEEN " + FIXTURE_ACCOUNT + " AND " + (FIXTURE_ACCOUNT + 99));
        }
    }

    /** The state V273 leaves on an existing database: the tables, and the legacy row only. */
    static void clearWorldFeatures(HeroicTestDatabase db) throws Exception {
        assertTrue("V273 runs through the migration runner", DatabaseManager.executeFile(UPGRADE_MIGRATION));
        db.sql("DELETE FROM world_feature_values", "DELETE FROM world_feature_log",
                "DELETE FROM world_feature_profiles", "DELETE FROM world_feature_bootstrap");
        assertTrue(DatabaseManager.executeFile(UPGRADE_MIGRATION));
    }

    static void configure(File directory, String fileName, String... lines) throws IOException {
        Files.writeString(new File(directory, fileName).toPath(), String.join("\n", lines) + "\n");
    }

    static Connection transaction(HeroicTestDatabase db) throws SQLException {
        Connection con = db.open();
        con.setAutoCommit(false);
        return con;
    }

    static Map<Feature, Object> worldScope(Map<Feature, Object> all) {
        return scope(all, Scope.WORLD);
    }

    private static Map<Feature, Object> scope(Map<Feature, Object> all, Scope scope) {
        Map<Feature, Object> res = new EnumMap<>(Feature.class);
        all.forEach((feature, value) -> {
            if (feature.getScope() == scope) {
                res.put(feature, value);
            }
        });
        return res;
    }

    private static Map<Feature, Object> legacyEffective(Preset preset, Map<String, String> rows) {
        return worldScope(ServerFeatures.resolve(preset, rows, new ArrayList<>()));
    }

    private static Map<Feature, Object> legacyDefaults(Preset preset) {
        return worldScope(ServerFeatures.resolve(preset, Map.of(), new ArrayList<>()));
    }

    static long count(Connection con, String sql) throws SQLException {
        return ((Number) rows(con, sql).get(0).get(0)).longValue();
    }

    static List<List<Object>> readRateRows(Connection con) throws SQLException {
        return rows(con, "SELECT name, value, updated_at FROM server_rates ORDER BY name");
    }

    private static List<List<Object>> readLegacyRows(Connection con) throws SQLException {
        List<List<Object>> rows = new ArrayList<>(
                rows(con, "SELECT name, value, updated_at, updated_by FROM server_features ORDER BY name"));
        rows.addAll(rows(con, "SELECT id, name, old_value, new_value, changed_by, changed_at FROM server_feature_log "
                + "ORDER BY id"));
        return rows;
    }

    private static Map<Feature, Object> readSharedEffectiveValues(Connection con, Preset preset) throws SQLException {
        return scope(ServerFeatures.resolve(preset, ServerFeatures.readRaw(con), new ArrayList<>()), Scope.SERVER);
    }

    static List<List<Object>> readInstallState(Connection con) throws SQLException {
        return rows(con, "SELECT install_origin, completed FROM world_feature_bootstrap");
    }

    private static void writeLegacyRows(Connection con, Map<String, String> rows) throws SQLException {
        try (Statement s = con.createStatement()) {
            s.execute("DELETE FROM server_features");
        }
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO server_features (name, value, updated_by) VALUES (?, ?, 'admin')")) {
            for (Map.Entry<String, String> row : rows.entrySet()) {
                ps.setString(1, row.getKey());
                ps.setString(2, row.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void writeLegacyHistory(Connection con) throws SQLException {
        try (Statement s = con.createStatement()) {
            s.execute("INSERT INTO server_feature_log (name, old_value, new_value, changed_by) "
                    + "VALUES ('auto_loot', '0', '1', 'admin')");
        }
    }

    private static void account(Connection con, int fixture, int worldId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO accounts (id, worldid) VALUES (?, ?)")) {
            ps.setInt(1, FIXTURE_ACCOUNT + fixture);
            ps.setInt(2, worldId);
            ps.executeUpdate();
        }
    }

    /** Inside the caller's transaction only: an existing server whose players have no characters or accounts. */
    static void noCharactersOrAccounts(Connection con) throws SQLException {
        try (Statement s = con.createStatement()) {
            s.execute("SET FOREIGN_KEY_CHECKS = 0");
            s.execute("DELETE FROM characters");
            s.execute("DELETE FROM accounts");
            s.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
    }

    private Map<Integer, Profile> start(Connection con, Preset preset) throws Exception {
        WorldInventory.Snapshot inventory = SettingsRouteFixture.inventory(con, worlds);
        return WorldFeatureBootstrap.initialize(HeroicTestDatabase.callerTransaction(con), inventory, preset);
    }

    /** One server start: its own transaction, committed. */
    private Map<Integer, Profile> importAgain(Preset preset) throws Exception {
        try (Connection con = transaction(db)) {
            Map<Integer, Profile> profiles = start(con, preset);
            con.commit();
            return profiles;
        }
    }

    private static void assertEveryFeature(String what, Map<Feature, Object> expected, FeatureValues actual) {
        for (Feature feature : Feature.values()) {
            if (feature.getScope() == Scope.WORLD) {
                assertEquals(what + " " + feature.getKey(), expected.get(feature), actual.get(feature));
            }
        }
    }

    @Test
    public void importMatchesTheLegacyResolverForEveryPresetAndNoPreset() throws Exception {
        List<Preset> presets = new ArrayList<>(Arrays.asList(Preset.values()));
        presets.add(null);
        for (Preset preset : presets) {
            String label = "preset " + preset;
            try (Connection con = transaction(db)) {
                noCharactersOrAccounts(con);
                writeLegacyRows(con, LEGACY_ROWS);
                writeLegacyHistory(con);
                account(con, 0, ORPHAN_WORLD);
                List<List<Object>> beforeRates = readRateRows(con);
                List<List<Object>> beforeLegacyRows = readLegacyRows(con);
                Map<Feature, Object> beforeSharedValues = readSharedEffectiveValues(con, preset);
                WorldInventory.Snapshot inventory = SettingsRouteFixture.inventory(con, worlds);

                Map<Integer, Profile> importedProfiles = WorldFeatureBootstrap.initialize(
                        HeroicTestDatabase.callerTransaction(con), inventory, preset);

                Map<Feature, Object> legacyEffective = legacyEffective(preset, LEGACY_ROWS);
                Map<Feature, Object> legacyDefaults = legacyDefaults(preset);
                assertEquals(label, Set.of(1, WorldId.Aurora.getVal(), WorldId.Kronos.getVal(), ORPHAN_WORLD),
                        importedProfiles.keySet());
                for (Profile imported : importedProfiles.values()) {
                    assertEquals(label, Origin.LEGACY, imported.origin());
                    assertEquals(label, preset, imported.initialPreset());
                    assertEquals(label, WorldFeatureStore.CATALOGUE_REVISION, imported.catalogueRevision());
                    assertEquals(legacyEffective, imported.saved().values());
                    assertEquals(legacyDefaults, imported.defaults().values());
                }
                Profile bera = importedProfiles.get(1);
                assertEquals(label + ": a saved enum default stays saved over the preset",
                        AUTO_LOOT.getDefaultValue(), bera.saved().get(AUTO_LOOT));
                assertEquals(label, legacyDefaults.get(AUTO_LOOT), bera.defaults().get(AUTO_LOOT));
                assertEquals(label, 125, bera.saved().get(MOB_SPAWN_RATE));
                assertEquals(label + ": the restart-only change waiting at the last stop", "express",
                        bera.saved().get(NEW_PLAYER_MODE));
                // the old server started with its default; the import takes the change waiting for the restart
                assertNotEquals(label, NEW_PLAYER_MODE.getDefaultValue(), bera.saved().get(NEW_PLAYER_MODE));
                assertEquals(label + ": an invalid row falls back as it did", legacyDefaults.get(LUCK_BOOST),
                        bera.saved().get(LUCK_BOOST));
                assertFalse(bera.saved().values().containsKey(AUTOSAVE_MINUTES));
                assertEquals(beforeRates, readRateRows(con));
                assertEquals(beforeLegacyRows, readLegacyRows(con));
                assertEquals(beforeSharedValues, readSharedEffectiveValues(con, preset));
                assertFalse(inventory.configured().containsKey(ORPHAN_WORLD));
                assertTrue(importedProfiles.containsKey(ORPHAN_WORLD));
                assertEquals(0, count(con, "SELECT COUNT(*) FROM characters"));
                assertEquals(List.of(List.of("LEGACY", true)), readInstallState(con));
                assertEquals("history is for edits; the import is attributed on the values", 0,
                        count(con, "SELECT COUNT(*) FROM world_feature_log"));
                assertEquals(List.of(List.of(WorldFeatureBootstrap.IMPORT_ACTOR)),
                        rows(con, "SELECT DISTINCT updated_by FROM world_feature_values"));
                assertEquals(importedProfiles, WorldFeatureStore.readAll(con));
                assertEquals(bera, WorldFeatureStore.read(con, 1));
                assertNull(WorldFeatureStore.read(con, WorldId.Tespia.getVal()));
                con.rollback();
            }
        }
    }

    @Test
    public void configuredPresetUsesEnvironmentOverride() throws Exception {
        List<String> rowArgs = new ArrayList<>();
        LEGACY_ROWS.forEach((name, value) -> rowArgs.add(name + "=" + value));
        String printed = HeroicTestDatabase.runJava(PresetProbe.class,
                Map.of(EnvOverrides.name(EnvOverrides.PREFIX, ServerFeatures.PRESET_PROPERTY), "heroic"),
                rowArgs.toArray(new String[0]));
        Map<String, String> resolved = new HashMap<>();
        for (String line : printed.split("\\R")) {
            if (line.startsWith(PresetProbe.LINE)) {
                String[] pair = line.substring(PresetProbe.LINE.length()).split("=", 2);
                resolved.put(pair[0], pair[1]);
            }
        }
        Preset preset = Preset.valueOf(resolved.remove(PresetProbe.PRESET));
        assertEquals(Preset.HEROIC, preset);
        Map<Feature, Object> childValues = new EnumMap<>(Feature.class);
        resolved.forEach((key, text) -> {
            Feature feature = Feature.getByKey(key);
            childValues.put(feature, feature.parse(text));
        });
        try (Connection con = transaction(db)) {
            writeLegacyRows(con, LEGACY_ROWS);
            Map<Integer, Profile> imported = start(con, preset);
            assertEquals(childValues, imported.get(1).saved().values());
            assertEquals(childValues, imported.get(WorldId.Aurora.getVal()).saved().values());
            assertNotEquals(legacyEffective(null, LEGACY_ROWS), imported.get(1).saved().values());
            assertEquals(legacyDefaults(Preset.HEROIC), imported.get(1).defaults().values());
            con.rollback();
        }
    }

    /** Prints the configured preset and what the saved rows in its arguments resolve to, without a database. */
    public static class PresetProbe {
        static final String LINE = "RESOLVED ";
        static final String PRESET = "preset";

        public static void main(String[] args) {
            Preset preset = ServerFeatures.configuredPreset();
            Map<String, String> raw = new HashMap<>();
            for (String arg : args) {
                String[] pair = arg.split("=", 2);
                raw.put(pair[0], pair[1]);
            }
            Map<Feature, Object> resolved = ServerFeatures.resolve(preset, raw, new ArrayList<>());
            System.out.println(LINE + PRESET + "=" + (preset == null ? "" : preset.name()));
            for (Feature feature : Feature.values()) {
                if (feature.getScope() == Scope.WORLD) {
                    System.out.println(LINE + feature.getKey() + "=" + feature.format(resolved.get(feature)));
                }
            }
        }
    }

    @Test
    public void failedCopyRollsBack() throws Exception {
        try (Connection con = db.open()) {
            writeLegacyRows(con, LEGACY_ROWS);
            account(con, 0, ORPHAN_WORLD);
        }
        try (Connection con = transaction(db)) {
            List<List<Object>> beforeRates = readRateRows(con);
            List<List<Object>> beforeLegacyRows = readLegacyRows(con);
            WorldInventory.Snapshot inventory = SettingsRouteFixture.inventory(con, worlds);
            AtomicInteger copies = new AtomicInteger();
            Connection failing = HeroicTestDatabase.callerTransaction(con, sql -> {
                if (sql.startsWith("INSERT INTO " + WorldFeatureStore.VALUE_TABLE) && copies.incrementAndGet() == 2) {
                    throw new SQLException("Injected copy failure");
                }
            });
            SQLException failure = assertThrows(SQLException.class,
                    () -> WorldFeatureBootstrap.initialize(failing, inventory, Preset.CASUAL));
            assertEquals("Injected copy failure", failure.getMessage());
            con.rollback();

            assertEquals(0, count(con, "SELECT COUNT(*) FROM world_feature_profiles"));
            assertEquals(0, count(con, "SELECT COUNT(*) FROM world_feature_values"));
            assertEquals(List.of(List.of("LEGACY", false)), readInstallState(con));
            assertEquals(beforeRates, readRateRows(con));
            assertEquals(beforeLegacyRows, readLegacyRows(con));

            Map<Integer, Profile> retried = start(con, Preset.CASUAL);
            con.commit();
            Map<Feature, Object> legacyEffective = legacyEffective(Preset.CASUAL, LEGACY_ROWS);
            Map<Feature, Object> legacyDefaults = legacyDefaults(Preset.CASUAL);
            assertEquals(inventory.worldIds(), retried.keySet());
            for (Profile profile : retried.values()) {
                assertEveryFeature("world " + profile.worldId() + " saved", legacyEffective, profile.saved());
                assertEveryFeature("world " + profile.worldId() + " default", legacyDefaults, profile.defaults());
            }
            assertEquals(List.of(List.of("LEGACY", true)), readInstallState(con));
            assertEquals(beforeRates, readRateRows(con));
            assertEquals(beforeLegacyRows, readLegacyRows(con));
        }
    }

    @Test
    public void concurrentImportHasOneCompletion() throws Exception {
        try (Connection con = db.open()) {
            writeLegacyRows(con, LEGACY_ROWS);
            account(con, 0, ORPHAN_WORLD);
        }
        long worldFeatures = Arrays.stream(Feature.values()).filter(f -> f.getScope() == Scope.WORLD).count();
        for (boolean legacyRowWritten : List.of(true, false)) {
            clearWorldFeatures(db);
            if (!legacyRowWritten) {
                db.sql("DELETE FROM world_feature_bootstrap");
            }
            WorldInventory.Snapshot inventory = SettingsRouteFixture.inventory(db, worlds);
            AtomicInteger completions = new AtomicInteger();
            CyclicBarrier together = new CyclicBarrier(2);
            Callable<Map<Integer, Profile>> serverStart = () -> {
                try (Connection con = transaction(db)) {
                    together.await(WAIT_SECONDS, TimeUnit.SECONDS);
                    Map<Integer, Profile> profiles = WorldFeatureBootstrap.initialize(
                            HeroicTestDatabase.callerTransaction(con, sql -> {
                                if (sql.startsWith("UPDATE " + WorldFeatureBootstrap.TABLE)) {
                                    completions.incrementAndGet();
                                }
                            }), inventory, Preset.GMS_LIKE);
                    con.commit();
                    return profiles;
                }
            };
            ExecutorService starts = Executors.newFixedThreadPool(2);
            try {
                Future<Map<Integer, Profile>> first = starts.submit(serverStart);
                Future<Map<Integer, Profile>> second = starts.submit(serverStart);
                Map<Integer, Profile> firstProfiles = first.get(WAIT_SECONDS, TimeUnit.SECONDS);
                Map<Integer, Profile> secondProfiles = second.get(WAIT_SECONDS, TimeUnit.SECONDS);
                String label = legacyRowWritten ? "with V273's row" : "without a row";
                assertEquals(label, 1, completions.get());
                assertEquals(label, firstProfiles, secondProfiles);
                try (Connection con = db.open()) {
                    assertEquals(label, inventory.worldIds(), firstProfiles.keySet());
                    assertEquals(label, firstProfiles, WorldFeatureStore.readAll(con));
                    assertEquals(label, firstProfiles.size(), count(con, "SELECT COUNT(*) FROM world_feature_profiles"));
                    assertEquals(label, firstProfiles.size() * worldFeatures,
                            count(con, "SELECT COUNT(*) FROM world_feature_values"));
                    assertEquals(label, 0, count(con, "SELECT COUNT(*) FROM world_feature_log"));
                    assertEquals(label, List.of(List.of("LEGACY", true)), readInstallState(con));
                }
            } finally {
                starts.shutdownNow();
            }
        }
    }

    @Test
    public void renameRestoreAndReenableReuseProfile() throws Exception {
        try (Connection con = db.open()) {
            writeLegacyRows(con, LEGACY_ROWS);
            account(con, 0, 1);
        }
        importAgain(Preset.SWORDIE_PLUS);
        db.sql("UPDATE world_feature_values SET saved_value = '0', updated_by = 'admin' "
                        + "WHERE world_id = 1 AND name = '" + AUTO_LOOT.getKey() + "'",
                "UPDATE world_feature_profiles SET revision = revision + 1 WHERE world_id = 1");
        Profile editedProfile;
        try (Connection con = db.open()) {
            editedProfile = WorldFeatureStore.read(con, 1);
        }
        assertEquals(false, editedProfile.saved().get(AUTO_LOOT));
        assertEquals(1L, editedProfile.revision());
        assertEquals(editedProfile, importAgain(Preset.GMS_LIKE).get(1));

        configure(worlds, "Bera.properties", "world.enabled=false", "world.id=Bera", "world.name=Renamed Bera",
                "world.maxChannels=4");
        assertEquals("renamed and disabled", editedProfile, importAgain(Preset.GMS_LIKE).get(1));

        Files.delete(new File(worlds, "Bera.properties").toPath());
        assertEquals("file gone, account still there", editedProfile, importAgain(Preset.GMS_LIKE).get(1));

        configure(worlds, "Bera.properties", "world.enabled=true", "world.id=Bera", "world.name=Bera",
                "world.type=heroic", "world.maxChannels=2");
        assertEquals("restored as a Heroic world", editedProfile, importAgain(Preset.HEROIC).get(1));
    }

    @Test
    public void newWorldDoesNotResetRates() throws Exception {
        Files.delete(new File(worlds, "Kronos.properties").toPath());
        Files.delete(new File(worlds, "Aurora.properties").toPath());
        try (Connection con = db.open()) {
            writeLegacyRows(con, LEGACY_ROWS);
        }
        Map<Integer, Profile> imported = importAgain(Preset.CASUAL);
        assertFalse(imported.containsKey(WorldId.Kronos.getVal()));
        assertFalse(imported.containsKey(WorldId.Aurora.getVal()));
        List<List<Object>> beforeRates;
        List<List<Object>> beforeLegacyRows;
        try (Connection con = db.open()) {
            beforeRates = readRateRows(con);
            beforeLegacyRows = readLegacyRows(con);
        }
        configure(worlds, "Kronos.properties", "world.enabled=true", "world.id=Kronos", "world.name=Kronos",
                "world.type=heroic", "world.maxChannels=2");
        configure(worlds, "Aurora.properties", "world.enabled=false", "world.id=Aurora", "world.name=Aurora",
                "world.type=interactive", "world.maxChannels=20");

        Map<Integer, Profile> later = importAgain(Preset.CASUAL);

        assertEquals(imported.get(1), later.get(1));
        Map<Feature, Object> heroicWorldValues = worldScope(Preset.HEROIC.getValues());
        Map<Feature, Object> gmsWorldValues = worldScope(Preset.GMS_LIKE.getValues());
        Profile kronos = later.get(WorldId.Kronos.getVal());
        assertEquals(Origin.TYPE_PRESET, kronos.origin());
        assertEquals(Preset.HEROIC, kronos.initialPreset());
        assertEquals(heroicWorldValues, kronos.saved().values());
        assertEquals(heroicWorldValues, kronos.defaults().values());
        Profile aurora = later.get(WorldId.Aurora.getVal());
        assertEquals(Origin.TYPE_PRESET, aurora.origin());
        assertEquals(Preset.GMS_LIKE, aurora.initialPreset());
        assertEquals(gmsWorldValues, aurora.saved().values());
        assertEquals(gmsWorldValues, aurora.defaults().values());
        try (Connection con = db.open()) {
            assertEquals(beforeRates, readRateRows(con));
            assertEquals(beforeLegacyRows, readLegacyRows(con));
            assertEquals(List.of(List.of(WorldFeatureBootstrap.NEW_WORLD_ACTOR)), rows(con,
                    "SELECT DISTINCT updated_by FROM world_feature_values WHERE world_id = " + WorldId.Kronos.getVal()));
        }
    }

    @Test
    public void missingCatalogueKeysAreAddedWithoutRewritingValues() throws Exception {
        Files.delete(new File(worlds, "Kronos.properties").toPath());
        try (Connection con = db.open()) {
            writeLegacyRows(con, LEGACY_ROWS);
        }
        importAgain(Preset.GMS_LIKE);
        configure(worlds, "Kronos.properties", "world.enabled=true", "world.id=Kronos", "world.type=heroic",
                "world.maxChannels=2");
        Map<Integer, Profile> beforeEdit = importAgain(Preset.GMS_LIKE);
        int kronosId = WorldId.Kronos.getVal();
        db.sql("UPDATE world_feature_values SET saved_value = IF(saved_value = '1', '0', '1') "
                        + "WHERE name = '" + ITEM_VAC.getKey() + "'",
                "DELETE FROM world_feature_values WHERE name IN ('" + MOB_SPAWN_RATE.getKey() + "', '"
                        + NEW_PLAYER_MODE.getKey() + "')",
                "UPDATE world_feature_profiles SET catalogue_revision = 0",
                "UPDATE world_feature_bootstrap SET catalogue_revision = 0");

        Map<Integer, Profile> later = importAgain(Preset.CASUAL);

        Map<Feature, Object> legacyEffective = legacyEffective(Preset.GMS_LIKE, LEGACY_ROWS);
        Map<Feature, Object> legacyDefaults = legacyDefaults(Preset.GMS_LIKE);
        Map<Feature, Object> heroicWorldValues = worldScope(Preset.HEROIC.getValues());
        Profile bera = later.get(1);
        assertEquals(legacyEffective.get(MOB_SPAWN_RATE), bera.saved().get(MOB_SPAWN_RATE));
        assertEquals(legacyDefaults.get(MOB_SPAWN_RATE), bera.defaults().get(MOB_SPAWN_RATE));
        assertEquals("express", bera.saved().get(NEW_PLAYER_MODE));
        assertEquals(legacyDefaults.get(NEW_PLAYER_MODE), bera.defaults().get(NEW_PLAYER_MODE));
        assertEquals(!beforeEdit.get(1).saved().on(ITEM_VAC), bera.saved().get(ITEM_VAC));
        Profile kronos = later.get(kronosId);
        assertEquals(heroicWorldValues.get(MOB_SPAWN_RATE), kronos.saved().get(MOB_SPAWN_RATE));
        assertEquals(heroicWorldValues.get(NEW_PLAYER_MODE), kronos.defaults().get(NEW_PLAYER_MODE));
        assertEquals(!beforeEdit.get(kronosId).saved().on(ITEM_VAC), kronos.saved().get(ITEM_VAC));
        for (Profile profile : later.values()) {
            assertEquals(WorldFeatureStore.CATALOGUE_REVISION, profile.catalogueRevision());
            assertEquals(0L, profile.revision());
        }
        try (Connection con = db.open()) {
            assertEquals(List.of(List.of(WorldFeatureStore.CATALOGUE_REVISION)),
                    rows(con, "SELECT catalogue_revision FROM world_feature_bootstrap"));
            assertEquals(List.of(List.of(WorldFeatureBootstrap.CATALOGUE_ACTOR)), rows(con,
                    "SELECT DISTINCT updated_by FROM world_feature_values WHERE name = '" + MOB_SPAWN_RATE.getKey() + "'"));
        }
    }

    /**
     * A profile made before BEAUTY_ALBUM_COUPONS existed gets the value of its own origin: an imported world the
     * legacy resolver's value for the preset the import recorded, a preset world its preset's.
     */
    @Test
    public void aProfileFromBeforeTheBeautyAlbumSettingGetsItsOriginsValue() throws Exception {
        int kronosId = WorldId.Kronos.getVal();
        int auroraId = WorldId.Aurora.getVal();
        for (Preset recorded : List.of(Preset.HEROIC, Preset.GMS_LIKE, Preset.SWORDIE_PLUS)) {
            Map<Integer, Profile> later = startedBeforeTheSettings(recorded, LEGACY_ROWS, BEAUTY_ALBUM_COUPONS);

            String label = "recorded " + recorded;
            boolean official = recorded == Preset.HEROIC;
            assertEquals(label, official, legacyEffective(recorded, LEGACY_ROWS).get(BEAUTY_ALBUM_COUPONS));
            assertEquals(label + " imported world", official, later.get(1).saved().get(BEAUTY_ALBUM_COUPONS));
            assertEquals(label + " imported world default", legacyDefaults(recorded).get(BEAUTY_ALBUM_COUPONS),
                    later.get(1).defaults().get(BEAUTY_ALBUM_COUPONS));
            assertEquals(label + " Heroic world", true, later.get(kronosId).saved().get(BEAUTY_ALBUM_COUPONS));
            assertEquals(label + " Heroic world default", true,
                    later.get(kronosId).defaults().get(BEAUTY_ALBUM_COUPONS));
            assertEquals(label + " other world", false, later.get(auroraId).saved().get(BEAUTY_ALBUM_COUPONS));
            assertEquals(label + " other world default", false,
                    later.get(auroraId).defaults().get(BEAUTY_ALBUM_COUPONS));
        }
    }

    @Test
    public void profilesFromBeforeLaterSettingsGetTheirOriginsValues() throws Exception {
        int kronosId = WorldId.Kronos.getVal();
        int auroraId = WorldId.Aurora.getVal();
        Map<String, String> rows = new HashMap<>(LEGACY_ROWS);
        rows.put(SOL_ERDA_FRAGMENT_CHANCE.getKey(), String.valueOf(LEGACY_FRAGMENT_CHANCE));
        for (Preset recorded : List.of(Preset.HEROIC, Preset.GMS_LIKE, Preset.SWORDIE_PLUS)) {
            Map<Integer, Profile> later = startedBeforeTheSettings(recorded, rows, GENERIC_LEVEL_DROPS,
                    SOL_ERDA_FRAGMENT_CHANCE);

            String label = "recorded " + recorded;
            Map<Feature, Object> legacy = legacyEffective(recorded, rows);
            for (Feature added : List.of(GENERIC_LEVEL_DROPS, SOL_ERDA_FRAGMENT_CHANCE)) {
                assertEquals(label + " imported world " + added, legacy.get(added), later.get(1).saved().get(added));
                assertEquals(label + " imported world default " + added, legacyDefaults(recorded).get(added),
                        later.get(1).defaults().get(added));
            }
            // the extra level drops stay where the recorded preset kept them; GMS-like and Heroic have none
            assertEquals(label, recorded == Preset.SWORDIE_PLUS, later.get(1).saved().get(GENERIC_LEVEL_DROPS));
            assertEquals(label, LEGACY_FRAGMENT_CHANCE, later.get(1).saved().get(SOL_ERDA_FRAGMENT_CHANCE));
            for (int typed : List.of(kronosId, auroraId)) {
                String world = label + " world " + typed;
                assertEquals(world, false, later.get(typed).saved().get(GENERIC_LEVEL_DROPS));
                assertEquals(world, SOL_ERDA_FRAGMENT_CHANCE.getDefaultValue(),
                        later.get(typed).saved().get(SOL_ERDA_FRAGMENT_CHANCE));
            }
        }
    }

    /**
     * Bera imported under the recorded preset, Heroic Kronos and Interactive Aurora made from their types after it,
     * then these settings' rows taken away (a database from before them) and the next build started.
     */
    private Map<Integer, Profile> startedBeforeTheSettings(Preset recorded, Map<String, String> legacyRows,
                                                           Feature... added) throws Exception {
        clearWorldFeatures(db);
        db.sql("DELETE FROM accounts WHERE id = " + FIXTURE_ACCOUNT);
        try (Connection con = db.open()) {
            writeLegacyRows(con, legacyRows);
            account(con, 0, 1);
        }
        Files.deleteIfExists(new File(worlds, "Kronos.properties").toPath());
        Files.deleteIfExists(new File(worlds, "Aurora.properties").toPath());
        importAgain(recorded);
        configure(worlds, "Kronos.properties", "world.enabled=true", "world.id=Kronos", "world.type=heroic",
                "world.maxChannels=2");
        configure(worlds, "Aurora.properties", "world.enabled=true", "world.id=Aurora", "world.type=interactive",
                "world.maxChannels=2");
        importAgain(recorded);
        for (Feature feature : added) {
            db.sql("DELETE FROM world_feature_values WHERE name = '" + feature.getKey() + "'");
        }
        db.sql("UPDATE world_feature_profiles SET catalogue_revision = 0",
                "UPDATE world_feature_bootstrap SET catalogue_revision = 0");
        // the next build's configured preset doesn't matter to worlds that already exist
        return importAgain(Preset.CASUAL);
    }
}
