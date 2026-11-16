package net.swordie.ms.world.settings;

import net.swordie.ms.Server;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.constants.ServerRates.Rate;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.mockutil.SettingsRouteFixture.Session;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.registry.WorldRecord;
import net.swordie.ms.world.registry.WorldRegistryImport;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.ms.world.settings.WorldFeatureService.ApplyStatus;
import net.swordie.ms.world.settings.WorldFeatureService.State;
import net.swordie.ms.world.settings.WorldFeatureStore.Origin;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.migration.MigrationManager;
import net.swordie.webapi.routes.AdminRoute;
import net.swordie.webapi.routes.FeaturesRoute;
import net.swordie.webapi.routes.WorldsRoute;
import org.apache.logging.log4j.Level;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static net.swordie.ms.mockutil.HeroicTestDatabase.rows;
import static net.swordie.ms.mockutil.SettingsRouteFixture.*;
import static org.junit.Assert.*;

/**
 * An existing server takes the update as a host installs it: the database as the release before left it, then the
 * production start (Server.start, with the real migration runner) on the disposable database. The world files are
 * imported into the world registry and every world from the old shared settings, one world is edited through the
 * admin route, the server restarts, two world files are added (and change nothing) and both scopes are read back
 * through the routes. Rates, the old rows and the players' accounts stay exactly as they were throughout. The steps a
 * test can't run (game data, worlds, ports) are recorded stand-ins.
 */
public class WorldSettingsUpgradeAcceptanceTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final Preset CONFIGURED = Preset.CASUAL;
    private static final String BACKUP_PROPERTY = "db.backup.beforeMigration";
    /**
     * A fresh install of the public release d7763e16 (11-10), before any world settings migration: its sql/init files
     * in order (migration_history at V252), dumped. Rebuild: python -I tools/sql_baseline.py --fixture d7763e16
     * src/test/resources/upgrade/release-before-world-settings.sql.gz
     */
    private static final Path RELEASE_BEFORE = Path.of("src", "test", "resources", "upgrade",
            "release-before-world-settings.sql.gz");
    private static final int BERA = WorldId.Bera.getVal();
    private static final int KRONOS = WorldId.Kronos.getVal();
    private static final int AURORA = WorldId.Aurora.getVal();
    /** Accounts are in it, but its world file is gone. */
    private static final int KRADIA = WorldId.Kradia.getVal();
    private static final int ELYSIUM = WorldId.Elysium.getVal();
    private static final int NOVA = WorldId.Nova.getVal();
    private static final Set<Integer> IMPORTED = Set.of(BERA, KRADIA, AURORA, KRONOS);
    private static final Feature LIVE = MOB_SPAWN_RATE;
    private static final Feature RESTART = CUSTOM_EXP_CURVE;
    private static final int EDITED_LIVE = 150;
    /**
     * The old server's saved rows: custom values (one equal to its default), a restart-only change still waiting for
     * its restart, an invalid and an unknown row, and two of the settings every world shares.
     */
    private static final Map<String, String> LEGACY_ROWS = Map.of(
            AUTO_LOOT.getKey(), AUTO_LOOT.format(AUTO_LOOT.getDefaultValue()),
            LIVE.getKey(), "125",
            NEW_PLAYER_MODE.getKey(), "express",
            LUCK_BOOST.getKey(), "invalid",
            "unknown_legacy_key", "keep",
            AUTOSAVE_MINUTES.getKey(), "9",
            RESET_TIME_ZONE.getKey(), "UTC");
    private static final Map<Rate, Double> LEGACY_RATES = Map.of(Rate.EXP, 3D, Rate.EXP_LOW, 2D, Rate.DROP, 2D,
            Rate.MESO, 4D, Rate.BUFFED_EXP, 3D);
    private static final int FIXTURE_USER = 2_000_000_600;
    private static final int BERA_ACCOUNT = 2_000_000_601;
    private static final int KRONOS_ACCOUNT = 2_000_000_602;
    private static final int KRADIA_ACCOUNT = 2_000_000_603;
    private static final int FIXTURE_TRUNK = 2_000_000_604;
    private static final int FIXTURE_CHARACTER = 2_000_000_605;
    private static final String INTERRUPTION = "injected: the database went away during the copy";
    private static final List<String> CLEAN_START = List.of("migrate", "settingsConnection", "commit", "loadData",
            "buildWorlds", "openLogin", "openWorlds", "settingsConnection", "commit");

    private File worlds;
    private Properties settings;
    private String presetBefore;
    private String backupBefore;
    private List<List<Object>> featureRowsBefore;
    private long lastFeatureLog;
    private List<List<Object>> rateRowsBefore;
    private List<List<Object>> migrationRowsBefore;
    /** The newest migration the release before recorded. */
    private long newestBefore;
    /** The columns each earned-state table had in the release before; later migrations may add more. */
    private final Map<String, String> earnedColumns = new TreeMap<>();

    @Before
    public void serverOfTheReleaseBefore() throws Exception {
        Field props = ServerSettings.class.getDeclaredField("PROPS");
        props.setAccessible(true);
        settings = (Properties) props.get(null);
        presetBefore = settings.getProperty(ServerFeatures.PRESET_PROPERTY);
        backupBefore = settings.getProperty(BACKUP_PROPERTY);
        databaseOfTheReleaseBefore();
        try (Connection con = db.open()) {
            for (List<Object> row : rows(con, "SELECT TABLE_NAME, GROUP_CONCAT(CONCAT('`', COLUMN_NAME, '`') ORDER BY "
                    + "ORDINAL_POSITION) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME "
                    + "IN ('users', 'accounts', 'trunks', 'characters', 'characterstats', 'coin_rewards') "
                    + "GROUP BY TABLE_NAME")) {
                earnedColumns.put((String) row.get(0), (String) row.get(1));
            }
        }
        try (Connection con = db.open()) {
            featureRowsBefore = rows(con, "SELECT name, value, updated_at, updated_by FROM " + ServerFeatures.TABLE
                    + " ORDER BY name");
            rateRowsBefore = rateRows(con);
            migrationRowsBefore = rows(con, "SELECT version, script_name, executed_at FROM "
                    + MigrationManager.MIGRATION_HISTORY_TABLE_NAME + " WHERE script_name = '"
                    + WorldSettingsStartup.MIGRATION + "'");
        }
        lastFeatureLog = db.scalar("SELECT COALESCE(MAX(id), 0) FROM " + ServerFeatures.LOG_TABLE);

        db.sql("DROP TABLE IF EXISTS " + WorldFeatureStore.VALUE_TABLE + ", " + WorldFeatureStore.LOG_TABLE + ", "
                        + WorldFeatureStore.PROFILE_TABLE + ", " + WorldFeatureBootstrap.TABLE,
                "DELETE FROM " + MigrationManager.MIGRATION_HISTORY_TABLE_NAME + " WHERE script_name = '"
                        + WorldSettingsStartup.MIGRATION + "'");
        newestBefore = db.scalar("SELECT MAX(version) FROM " + MigrationManager.MIGRATION_HISTORY_TABLE_NAME);
        try (Connection con = db.open(); Statement s = con.createStatement()) {
            s.execute("DELETE FROM " + ServerFeatures.TABLE);
            try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + ServerFeatures.TABLE
                    + " (name, value, updated_by) VALUES (?, ?, 'admin')")) {
                for (Map.Entry<String, String> row : LEGACY_ROWS.entrySet()) {
                    ps.setString(1, row.getKey());
                    ps.setString(2, row.getValue());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            s.execute("INSERT INTO " + ServerFeatures.LOG_TABLE + " (name, old_value, new_value, changed_by) VALUES ('"
                    + LIVE.getKey() + "', '100', '125', 'admin')");
            try (PreparedStatement ps = con.prepareStatement("REPLACE INTO " + ServerRates.TABLE
                    + " (name, value) VALUES (?, ?)")) {
                for (Map.Entry<Rate, Double> rate : LEGACY_RATES.entrySet()) {
                    ps.setString(1, rate.getKey().getKey());
                    ps.setDouble(2, rate.getValue());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        }
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "INSERT INTO users (id, name, characterslots, maplePoints) VALUES (" + FIXTURE_USER
                        + ", 'upgrade-fixture', 12, 500)",
                "INSERT INTO trunks (id, slotcount, money) VALUES (" + FIXTURE_TRUNK + ", 24, 123456)",
                "INSERT INTO accounts (id, worldid, userid, trunkid, nxCredit, nxPrepaid) VALUES (" + BERA_ACCOUNT
                        + ", " + BERA + ", " + FIXTURE_USER + ", " + FIXTURE_TRUNK + ", 1000, 250), (" + KRONOS_ACCOUNT
                        + ", " + KRONOS + ", " + FIXTURE_USER + ", NULL, 0, 0), (" + KRADIA_ACCOUNT + ", " + KRADIA
                        + ", " + FIXTURE_USER + ", NULL, 0, 0)",
                "INSERT INTO characters (id, accid, userid) VALUES (" + FIXTURE_CHARACTER + ", " + BERA_ACCOUNT + ", "
                        + FIXTURE_USER + ")",
                "INSERT INTO characterstats (id, characterid, worldidforlog, name, level, exp, money) VALUES ("
                        + FIXTURE_CHARACTER + ", " + FIXTURE_CHARACTER + ", " + BERA + ", 'Upgraded', 200, "
                        + "'123456789', '5200000')",
                "INSERT INTO coin_rewards (accid, kind, rkey, period, amount) VALUES (" + BERA_ACCOUNT
                        + ", 'burn', 'hyper', 'all', 1)",
                "SET FOREIGN_KEY_CHECKS=1");

        worlds = folder.newFolder("world");
        configure("Bera.properties", "world.enabled=true", "world.id=Bera", "world.name=Bera", "world.maxChannels=2");
        configure("Kronos.properties", "world.enabled=true", "world.id=Kronos", "world.name=Kronos",
                "world.type=heroic", "world.maxChannels=2");
        configure("Aurora.properties", "world.enabled=false", "world.id=Aurora", "world.name=Aurora",
                "world.maxChannels=20");
        settings.setProperty(ServerFeatures.PRESET_PROPERTY, CONFIGURED.name().toLowerCase());
        settings.setProperty(BACKUP_PROPERTY, Boolean.FALSE.toString());
    }

    @After
    public void restore() throws Exception {
        FeatureOverrides.clear();
        restoreProperty(ServerFeatures.PRESET_PROPERTY, presetBefore);
        restoreProperty(BACKUP_PROPERTY, backupBefore);
        try (Connection con = db.open(); Statement s = con.createStatement()) {
            s.execute("DELETE FROM " + ServerFeatures.TABLE);
            put(con, "INSERT INTO " + ServerFeatures.TABLE + " (name, value, updated_at, updated_by) "
                    + "VALUES (?, ?, ?, ?)", featureRowsBefore);
            s.execute("DELETE FROM " + ServerFeatures.LOG_TABLE + " WHERE id > " + lastFeatureLog);
            s.execute("DELETE FROM " + ServerRates.TABLE);
            put(con, "INSERT INTO " + ServerRates.TABLE + " (name, value, updated_at) VALUES (?, ?, ?)",
                    rateRowsBefore);
            s.execute("DELETE FROM " + MigrationManager.MIGRATION_HISTORY_TABLE_NAME + " WHERE script_name = '"
                    + WorldSettingsStartup.MIGRATION + "'");
            put(con, "INSERT INTO " + MigrationManager.MIGRATION_HISTORY_TABLE_NAME
                    + " (version, script_name, executed_at) VALUES (?, ?, ?)", migrationRowsBefore);
            s.execute("SET FOREIGN_KEY_CHECKS=0");
            s.execute("DELETE FROM coin_rewards WHERE accid BETWEEN " + BERA_ACCOUNT + " AND " + KRADIA_ACCOUNT);
            s.execute("DELETE FROM characterstats WHERE id = " + FIXTURE_CHARACTER);
            s.execute("DELETE FROM characters WHERE id = " + FIXTURE_CHARACTER);
            s.execute("DELETE FROM accounts WHERE userid = " + FIXTURE_USER);
            s.execute("DELETE FROM trunks WHERE id = " + FIXTURE_TRUNK);
            s.execute("DELETE FROM users WHERE id = " + FIXTURE_USER);
            s.execute("SET FOREIGN_KEY_CHECKS=1");
        }
        SettingsRouteFixture.clearWorldSettings(db);
        SettingsRouteFixture.clearWorldRegistry(db);
    }

    @Test
    public void anExistingServerUpgradesWithoutLosingAnyWorldsSettings() throws Exception {
        upgradeEditRestartAndAddWorlds(false);
    }

    @Test
    public void anUpgradeInterruptedPartWayImportsOnTheNextStart() throws Exception {
        upgradeEditRestartAndAddWorlds(true);
    }

    private void upgradeEditRestartAndAddWorlds(boolean interrupted) throws Exception {
        assertEquals(CONFIGURED, ServerFeatures.configuredPreset());
        assertFalse(LIVE.getKey() + " applies at once", LIVE.isRestartRequired());
        assertTrue(RESTART.getKey() + " waits for a restart", RESTART.isRestartRequired());
        Map<Feature, Object> legacyEffective = FeatureOverrides.worldScope(ServerFeatures.resolve(CONFIGURED,
                LEGACY_ROWS, new ArrayList<>()));
        Map<Feature, Object> legacyDefaults = FeatureOverrides.worldScope(ServerFeatures.resolve(CONFIGURED, Map.of(),
                new ArrayList<>()));
        assertNotEquals("the configured preset matters to this import", FeatureOverrides.worldScope(
                ServerFeatures.resolve(null, LEGACY_ROWS, new ArrayList<>())), legacyEffective);
        List<List<Object>> beforeRateRows = rateRows();
        List<List<Object>> legacyRecords = legacyRecords();
        List<List<Object>> beforeEarnedState = earnedState();
        assertEquals("the fixture's users, accounts, trunk, character and burn", 8, beforeEarnedState.size());

        if (interrupted) {
            Start broken = new Start();
            AtomicInteger copies = new AtomicInteger();
            broken.hook = sql -> {
                if (sql.startsWith("INSERT INTO " + WorldFeatureStore.VALUE_TABLE) && copies.incrementAndGet() == 2) {
                    throw new SQLException(INTERRUPTION);
                }
            };
            assertFalse("a start whose copy fails part way opens nothing", broken.run());
            assertEquals("the copy failed after one world's values were written", 2, copies.get());
            assertFalse("a start whose world settings failed loaded game data: " + broken.startEvents,
                    broken.startEvents.contains("loadData"));
            assertEquals(List.of("migrate", "settingsConnection", "rollback", "stopped"), broken.startEvents);
            assertTrue(broken.stopReason, broken.stopReason.startsWith(
                    "Setting up the world settings failed and was rolled back: " + INTERRUPTION));
            assertNull("nothing was put in effect", inEffect());
            assertMigratedOnce();
            assertEquals("the copy was rolled back: only what the migration itself wrote is left",
                    List.of(List.of(Arrays.asList(1, WorldFeatureBootstrap.InstallOrigin.LEGACY.name(), false, 0,
                            null, null)), List.of(), List.of(), List.of()), worldSettingsRows());
            assertEquals(beforeRateRows, rateRows());
            assertEquals(legacyRecords, legacyRecords());
            assertEquals(beforeEarnedState, earnedState());
            assertEquals("the world files' import was rolled back with it", Map.of(), registry());
            assertFalse(importCompleted());
        }

        // the first start of the new build: the migrations, then the imports, before anything reads a setting
        Start upgrade = new Start();
        upgrade.opens();
        assertMigratedOnce();
        assertTrue(importCompleted());
        Map<Integer, WorldRecord> records = registry();
        assertEquals(IMPORTED, records.keySet());
        assertEquals(List.of(BERA, KRONOS), upgrade.builtWorldIds);
        assertEquals(List.of(2, 2), upgrade.builtChannels);
        assertTrue(records.get(BERA).open());
        assertTrue("its account has a character", records.get(BERA).hadCharacter());
        assertEquals(WorldType.Reboot, records.get(KRONOS).type());
        assertTrue(records.get(KRONOS).open());
        assertFalse(records.get(AURORA).open());
        assertEquals(20, records.get(AURORA).channels());
        assertFalse(records.get(AURORA).everOpened());
        assertFalse(records.get(KRADIA).open());
        assertTrue("an account's world without a file: its type is a guess", records.get(KRADIA).typeUnverified());
        assertTrue(records.get(KRADIA).everOpened());
        WorldFeatureService imported = upgrade.inEffectAtFirstLoader;
        assertEquals(IMPORTED, upgrade.committedAtFirstLoader.keySet());
        for (int worldId : IMPORTED) {
            State state = imported.state(worldId);
            Map<Feature, Object> valuesImmediatelyAfterImport = state.profile().saved().values();
            assertEquals("world " + worldId + " imports what the old server played (features.preset="
                    + CONFIGURED.name().toLowerCase() + " and its saved rows), whatever its type", legacyEffective,
                    valuesImmediatelyAfterImport);
            assertEquals("world " + worldId + "'s reset values are the preset's", legacyDefaults,
                    state.profile().defaults().values());
            assertEquals(Origin.LEGACY, state.profile().origin());
            assertEquals(CONFIGURED, state.profile().initialPreset());
            assertEquals("the restart-only change waiting at the last stop is in effect now", legacyEffective,
                    state.runtime().values());
        }
        assertTrue(imported.runs(BERA));
        assertTrue(imported.runs(KRONOS));
        assertFalse("a disabled world keeps its settings without playing", imported.runs(AURORA));
        assertFalse("an account's world without a file is kept, not played", imported.runs(KRADIA));
        assertEquals(Set.of(BERA, KRONOS, AURORA), imported.configured().keySet());
        assertEquals(List.of(List.of(WorldFeatureBootstrap.InstallOrigin.LEGACY.name(), true)), installState());
        assertEquals("the upgrade writes no rate", beforeRateRows, rateRows());
        assertEquals("the old rows and their history stay as they were", legacyRecords, legacyRecords());
        assertEquals(beforeEarnedState, earnedState());

        // one world's live and restart settings edited through the admin route
        List<Object> untouchedWorldBefore = untouched(imported, KRONOS);
        List<List<Object>> keptWorldsBefore = worldRecords(AURORA, KRADIA);
        Map<Feature, Object> expectedEditedWorld = new EnumMap<>(legacyEffective);
        expectedEditedWorld.put(LIVE, EDITED_LIVE);
        expectedEditedWorld.put(RESTART, !(Boolean) legacyEffective.get(RESTART));
        try (Session session = Session.open(db, BERA, KRONOS)) {
            FeaturesRoute features = SettingsRouteFixture.features(new AtomicBoolean(), db::open);
            String bera = String.valueOf(BERA);
            Map<String, Object> loaded = features.features("world", bera, session.admin);
            assertEquals("the editor shows the imported value", legacyEffective.get(LIVE),
                    row(loaded, LIVE).get("saved"));
            Map<String, Object> answer = features.save(worldSave((long) loaded.get("revision"), Map.of(LIVE,
                    EDITED_LIVE, RESTART, expectedEditedWorld.get(RESTART))), "world", bera, session.admin);
            assertEquals("SAVED", answer.get("outcome"));
            assertEquals(ApplyStatus.PENDING_RESTART.name(), answer.get("applicationStatus"));
            State edited = imported.state(BERA);
            assertEquals(expectedEditedWorld, edited.profile().saved().values());
            assertEquals("a live setting is in effect at once", EDITED_LIVE, edited.runtime().get(LIVE));
            assertEquals("a restart setting keeps its start value until the restart", legacyEffective.get(RESTART),
                    edited.runtime().get(RESTART));
            assertEquals("the edit's history", Set.of(
                            List.of(LIVE.getKey(), LIVE.format(legacyEffective.get(LIVE)), LIVE.format(EDITED_LIVE)),
                            List.of(RESTART.getKey(), RESTART.format(legacyEffective.get(RESTART)),
                                    RESTART.format(expectedEditedWorld.get(RESTART)))),
                    new HashSet<>(worldHistory(db, BERA).stream().map(r -> r.subList(0, 3)).toList()));
            assertEquals("the edit stays in its world", untouchedWorldBefore, untouched(imported, KRONOS));
            assertEquals(keptWorldsBefore, worldRecords(AURORA, KRADIA));
            assertEquals("an edit writes no rate", beforeRateRows, rateRows());
            assertEquals(legacyRecords, legacyRecords());
            assertEquals(beforeEarnedState, earnedState());
        }
        List<List<List<Object>>> afterEdit = worldSettingsRows();

        // the restart
        Start restart = new Start();
        restart.opens();
        assertEquals("a restart rewrites no world's settings", afterEdit, worldSettingsRows());
        WorldFeatureService restarted = restart.inEffectAtFirstLoader;
        Map<Feature, Object> editedWorldAfterRestart = restarted.state(BERA).runtime().values();
        assertEquals("the edited world plays both edits after the restart", expectedEditedWorld,
                editedWorldAfterRestart);
        assertEquals(ApplyStatus.APPLIED, restarted.state(BERA).status());
        List<Object> untouchedWorldAfterRestart = untouched(restarted, KRONOS);
        assertEquals("the other world is as the import left it", untouchedWorldBefore, untouchedWorldAfterRestart);
        assertEquals(keptWorldsBefore, worldRecords(AURORA, KRADIA));
        assertEquals(beforeRateRows, rateRows());

        // two world files added, an Interactive world and a disabled Heroic one, and Bera's rewritten: nothing applies
        Map<Integer, List<List<Object>>> existingBefore = new TreeMap<>();
        for (int worldId : IMPORTED) {
            existingBefore.put(worldId, worldRows(db, worldId));
        }
        Map<Integer, WorldRecord> registryBefore = registry();
        configure("Elysium.properties", "world.enabled=true", "world.id=Elysium", "world.name=Elysium",
                "world.type=interactive", "world.maxChannels=2");
        configure("Nova.properties", "world.enabled=false", "world.id=Nova", "world.name=Nova", "world.type=heroic",
                "world.maxChannels=2");
        configure("Bera.properties", "world.enabled=false", "world.id=Bera", "world.name=Bera", "world.maxChannels=5");
        Start added = new Start();
        List<String> warnings;
        try (SettingsRouteFixture.Logs logs = SettingsRouteFixture.Logs.of(WorldSettingsStartup.class.getName())) {
            added.opens();
            warnings = logs.messages(Level.WARN);
        }
        WorldFeatureService configured = added.inEffectAtFirstLoader;
        assertEquals("the files define no world now", Set.of(BERA, KRONOS, AURORA), configured.configured().keySet());
        assertEquals(List.of(BERA, KRONOS), added.builtWorldIds);
        assertEquals(List.of(2, 2), added.builtChannels);
        assertFalse(configured.runs(ELYSIUM));
        assertEquals(registryBefore, registry());
        assertTrue(warnings.toString(), warnings.stream().anyMatch(m -> m.contains("Bera.properties")
                && m.contains("Elysium.properties") && m.contains("Nova.properties")));
        for (int worldId : List.of(ELYSIUM, NOVA)) {
            assertEquals("world " + worldId + " got no settings from a file", List.of(), worldRows(db, worldId));
        }
        for (int worldId : IMPORTED) {
            assertEquals("world " + worldId + " is untouched by the files", existingBefore.get(worldId),
                    worldRows(db, worldId));
        }
        List<List<Object>> afterAddedWorldRateRows = rateRows();
        assertEquals("a file resets no rate", beforeRateRows, afterAddedWorldRateRows);
        List<List<Object>> afterConfigurationEarnedState = earnedState();
        assertEquals("no account, character or burn changed", beforeEarnedState, afterConfigurationEarnedState);
        assertEquals(legacyRecords, legacyRecords());

        // both scopes, read back through the routes
        Map<Integer, Map<Feature, Object>> expectedSaved = new TreeMap<>(Map.of(BERA, expectedEditedWorld,
                KRONOS, legacyEffective, AURORA, legacyEffective));
        try (Session session = Session.open(db, BERA, KRONOS)) {
            WorldsRoute worldsRoute = SettingsRouteFixture.worlds(new AtomicBoolean(), db::open, null);
            FeaturesRoute features = SettingsRouteFixture.features(new AtomicBoolean(), db::open);
            List<Integer> listed = new ArrayList<>();
            for (Object choice : (List<?>) worldsRoute.list(session.admin).get("worlds")) {
                Integer id = (Integer) ((Map<?, ?>) choice).get("id");
                // the shared test database keeps other tests' account-only worlds with characters, which are listed
                if (IMPORTED.contains(id)) {
                    listed.add(id);
                }
            }
            assertEquals("every world of the registry, by id; the account-only world without characters isn't listed",
                    new ArrayList<>(expectedSaved.keySet()), listed);
            for (Map.Entry<Integer, Map<Feature, Object>> world : expectedSaved.entrySet()) {
                Map<String, Object> view = features.features("world", String.valueOf(world.getKey()), session.admin);
                assertEquals(world.getKey(), view.get("worldId"));
                assertEquals((configured.runs(world.getKey()) ? ApplyStatus.APPLIED : ApplyStatus.WAITING_FOR_START)
                        .name(), view.get("applicationStatus"));
                assertEquals("world " + world.getKey() + " as the admin page shows it", world.getValue(), saved(view));
            }
            assertEquals("the account-only world is kept for recovery, not edited", 404, refused(
                    () -> features.features("world", String.valueOf(KRADIA), session.admin)).getStatus());
            Map<String, Object> shared = features.features("server", null, session.admin);
            assertEquals(AUTOSAVE_MINUTES.parse("9"), row(shared, AUTOSAVE_MINUTES).get("saved"));
            assertEquals(RESET_TIME_ZONE.parse("UTC"), row(shared, RESET_TIME_ZONE).get("saved"));
            Map<String, String> oldWorldRows = new TreeMap<>(LEGACY_ROWS);
            oldWorldRows.remove(AUTOSAVE_MINUTES.getKey());
            oldWorldRows.remove(RESET_TIME_ZONE.getKey());
            assertEquals("the old world rows are kept as evidence, not played", oldWorldRows, shared.get("unused"));
            Map<String, Object> savedRates = new TreeMap<>();
            for (Object rate : (List<?>) new AdminRoute().rates(session.admin).get("rates")) {
                savedRates.put((String) ((Map<?, ?>) rate).get("key"), ((Map<?, ?>) rate).get("saved"));
            }
            Map<String, Object> storedRates = new TreeMap<>();
            for (Rate rate : Rate.values()) {
                storedRates.put(rate.getKey(), rate.getDefaultValue());
            }
            for (List<Object> rate : beforeRateRows) {
                storedRates.put((String) rate.get(0), rate.get(1));
            }
            assertEquals("the rates page shows the old rates (a rate without a row at its default)", storedRates,
                    savedRates);
            for (Map.Entry<Rate, Double> rate : LEGACY_RATES.entrySet()) {
                assertEquals(rate.getValue(), savedRates.get(rate.getKey().getKey()));
            }
        }
    }

    /**
     * One server start through the production {@link Server}'s start, which is package-private and is reached by
     * reflection; its steps are this object's. Each start is a new process: nothing of an earlier one is in effect.
     */
    private final class Start implements InvocationHandler {
        private final List<String> events = Collections.synchronizedList(new ArrayList<>());
        HeroicTestDatabase.StatementHook hook = sql -> {
        };
        List<Integer> builtWorldIds = List.of();
        List<Integer> builtChannels = List.of();
        List<String> startEvents = List.of();
        String stopReason;
        Boolean inEffectAtCommit;
        WorldFeatureService inEffectAtFirstLoader;
        Map<Integer, Profile> committedAtFirstLoader;

        /** @return what the start returned: false when it stopped */
        boolean run() throws Exception {
            FeatureOverrides.set(Map.of());
            FeatureOverrides.installWorldFeatures(null);
            Class<?> steps = Class.forName(Server.class.getName() + "$Startup");
            Method start = Server.class.getDeclaredMethod("start", steps);
            start.setAccessible(true);
            Object startup = Proxy.newProxyInstance(steps.getClassLoader(), new Class<?>[]{steps}, this);
            try {
                return (boolean) start.invoke(new Server(), startup);
            } catch (InvocationTargetException e) {
                if (e.getCause() instanceof Error error) {
                    throw error;
                }
                throw (Exception) e.getCause();
            } finally {
                startEvents = List.copyOf(events);
            }
        }

        /** A start that opens, with each world's settings committed and in effect before anything read them. */
        void opens() throws Exception {
            boolean opened = run();
            assertTrue("the start stopped: " + stopReason + " after " + startEvents, opened);
            assertSettingsCameFirst();
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            return switch (method.getName()) {
                case "migrate" -> record(method, MigrationManager.start());
                case "migratesOnStart" -> true;
                case "sharesLiveDatabase" -> false;
                case "settingsConnection" -> settingsConnection();
                case "worldDirectory" -> worlds;
                case "stopped" -> {
                    stopReason = (String) args[0];
                    yield record(method, null);
                }
                case "loadData" -> loadData();
                case "buildWorlds" -> {
                    List<?> worlds = (List<?>) args[0];
                    builtWorldIds = worlds.stream().map(w -> ((WorldConfig.Descriptor) w).worldId()).toList();
                    builtChannels = worlds.stream().map(w -> ((WorldConfig.Descriptor) w).maxChannels()).toList();
                    yield record(method, null);
                }
                case "openLogin", "openWorlds" -> record(method, null);
                default -> {
                    if (method.getDeclaringClass() != Object.class) {
                        throw new AssertionError("Server.start has a step this test doesn't stand in for: "
                                + method.getName());
                    }
                    yield method.invoke(this, args);
                }
            };
        }

        private Object record(Method step, Object result) {
            events.add(step.getName());
            return result;
        }

        /** The pool's connection, as the live start takes it, watched; its commit checks what is in effect. */
        private Connection settingsConnection() throws SQLException {
            events.add("settingsConnection");
            Connection pooled = HeroicTestDatabase.watched(HikariCPDataSource.getConnection(),
                    sql -> hook.beforeExecute(sql));
            return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Connection.class},
                    (proxy, method, args) -> {
                        if (method.getName().equals("commit")) {
                            if (inEffectAtCommit == null) {
                                inEffectAtCommit = inEffect() != null;
                            }
                            events.add("commit");
                        } else if (method.getName().equals("rollback")) {
                            events.add("rollback");
                        }
                        try {
                            return method.invoke(pooled, args);
                        } catch (InvocationTargetException e) {
                            throw e.getCause();
                        }
                    });
        }

        /** The first loader: what is in effect and what another connection sees committed, then the shared ones. */
        private boolean loadData() throws SQLException {
            events.add("loadData");
            inEffectAtFirstLoader = inEffect();
            try (Connection other = db.open()) {
                committedAtFirstLoader = WorldFeatureStore.readAll(other);
            } catch (SQLException | IllegalStateException notThere) {
                committedAtFirstLoader = null;
            }
            ServerFeatures.load();
            return true;
        }

        void assertSettingsCameFirst() {
            assertEquals("nothing was in effect when the world settings were committed", Boolean.FALSE,
                    inEffectAtCommit);
            assertNotNull("each world's settings were in effect before the first loader ran", inEffectAtFirstLoader);
            assertNotNull("each world's settings were committed before the first loader ran", committedAtFirstLoader);
            for (Map.Entry<Integer, Profile> committed : committedAtFirstLoader.entrySet()) {
                assertEquals("what was in effect for world " + committed.getKey() + " was already committed",
                        committed.getValue(), inEffectAtFirstLoader.state(committed.getKey()).profile());
            }
            assertEquals(CLEAN_START, startEvents);
        }
    }

    private static WorldFeatureService inEffect() {
        try {
            return ServerFeatures.getWorldFeatures();
        } catch (IllegalStateException nothingInEffect) {
            return null;
        }
    }

    private void configure(String fileName, String... lines) throws Exception {
        Files.writeString(new File(worlds, fileName).toPath(), String.join("\n", lines) + "\n");
    }

    private void restoreProperty(String key, String value) {
        if (value == null) {
            settings.remove(key);
        } else {
            settings.setProperty(key, value);
        }
    }

    private static void put(Connection con, String sql, List<List<Object>> rows) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (List<Object> row : rows) {
                for (int i = 0; i < row.size(); i++) {
                    ps.setObject(i + 1, row.get(i));
                }
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /**
     * The database the release before left, whatever newer migrations this build has: {@link #RELEASE_BEFORE}, then
     * each migration below the world settings one, run and recorded as the runner does. The start runs the rest, the
     * world registry's included.
     */
    private void databaseOfTheReleaseBefore() throws Exception {
        db.recreateSchema();
        try (InputStream in = new GZIPInputStream(Files.newInputStream(RELEASE_BEFORE))) {
            db.runScript(RELEASE_BEFORE.getFileName().toString(),
                    new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        long recorded = db.scalar("SELECT MAX(version) FROM " + MigrationManager.MIGRATION_HISTORY_TABLE_NAME);
        int ours = version(WorldSettingsStartup.MIGRATION);
        for (Path file : sqlFiles("migration")) {
            String name = file.getFileName().toString();
            int version = version(name);
            if (version > recorded && version < ours) {
                assertTrue(name, DatabaseManager.executeFile(file.toFile()));
                db.sql("INSERT INTO " + MigrationManager.MIGRATION_HISTORY_TABLE_NAME + " (version, script_name, "
                        + "executed_at) VALUES (" + version + ", '" + name + "', NOW())");
            }
        }
    }

    /**
     * The release before is at the newest migration below the world settings one; the runner runs ours there once, and
     * the registry's after it.
     */
    private void assertMigratedOnce() throws SQLException, IOException {
        assertEquals(WorldRegistryImport.MIGRATION + " ran once", 1, db.scalar("SELECT COUNT(*) FROM "
                + MigrationManager.MIGRATION_HISTORY_TABLE_NAME + " WHERE script_name = '"
                + WorldRegistryImport.MIGRATION + "'"));
        int version = version(WorldSettingsStartup.MIGRATION);
        String fixed = WorldSettingsStartup.MIGRATION + " keeps its number (databases already record it); a newer "
                + "migration takes a higher one";
        assertEquals("the release before ran every migration below V" + version + ". " + fixed,
                newestMigrationBelow(version), newestBefore);
        assertEquals("the migration runner ran " + WorldSettingsStartup.MIGRATION + " once on a database at V"
                + newestBefore + ". " + fixed, 1, db.scalar("SELECT COUNT(*) FROM "
                + MigrationManager.MIGRATION_HISTORY_TABLE_NAME + " WHERE version = " + version + " AND script_name = '"
                + WorldSettingsStartup.MIGRATION + "'"));
    }

    /** @return the version a migration file's name starts with (281 for V281_...) */
    private static int version(String script) {
        return Integer.parseInt(script.substring(1, script.indexOf('_')));
    }

    /** @return the files of sql/{directory}, migrations in the runner's order (by version, then name) */
    private static List<Path> sqlFiles(String directory) throws IOException {
        try (Stream<Path> files = Files.list(Path.of("sql", directory))) {
            return files.filter(f -> f.getFileName().toString().endsWith(".sql"))
                    .sorted(Comparator.comparing((Path f) -> directory.equals("migration")
                            ? version(f.getFileName().toString()) : 0).thenComparing(f -> f.getFileName().toString()))
                    .toList();
        }
    }

    /** @return the newest version among the files in sql/migration below this one */
    private static int newestMigrationBelow(int version) throws IOException {
        return sqlFiles("migration").stream().mapToInt(f -> version(f.getFileName().toString()))
                .filter(v -> v < version).max().orElseThrow();
    }

    private static List<List<Object>> rateRows(Connection con) throws SQLException {
        return rows(con, "SELECT name, value, updated_at FROM " + ServerRates.TABLE + " ORDER BY name");
    }

    private List<List<Object>> rateRows() throws SQLException {
        try (Connection con = db.open()) {
            return rateRows(con);
        }
    }

    /** The old shared settings rows and their history. */
    private List<List<Object>> legacyRecords() throws SQLException {
        try (Connection con = db.open()) {
            List<List<Object>> records = new ArrayList<>(rows(con, "SELECT * FROM " + ServerFeatures.TABLE
                    + " ORDER BY name"));
            records.addAll(rows(con, "SELECT * FROM " + ServerFeatures.LOG_TABLE + " ORDER BY id"));
            return records;
        }
    }

    /** The fixture's login, accounts, trunk, character and burn ledger, every column. */
    private List<List<Object>> earnedState() throws SQLException {
        List<List<Object>> state = new ArrayList<>();
        try (Connection con = db.open()) {
            for (String[] query : new String[][]{{"users", "id = " + FIXTURE_USER},
                    {"accounts", "userid = " + FIXTURE_USER + " ORDER BY id"},
                    {"trunks", "id = " + FIXTURE_TRUNK},
                    {"characters", "userid = " + FIXTURE_USER},
                    {"characterstats", "characterid = " + FIXTURE_CHARACTER},
                    {"coin_rewards", "accid BETWEEN " + BERA_ACCOUNT + " AND " + KRADIA_ACCOUNT}}) {
                state.addAll(rows(con, "SELECT " + earnedColumns.get(query[0]) + " FROM " + query[0] + " WHERE "
                        + query[1]));
            }
        }
        return state;
    }

    /** Every row of the four world settings tables. */
    private List<List<List<Object>>> worldSettingsRows() throws SQLException {
        try (Connection con = db.open()) {
            return List.of(rows(con, "SELECT * FROM " + WorldFeatureBootstrap.TABLE),
                    rows(con, "SELECT * FROM " + WorldFeatureStore.PROFILE_TABLE + " ORDER BY world_id"),
                    rows(con, "SELECT * FROM " + WorldFeatureStore.VALUE_TABLE + " ORDER BY world_id, name"),
                    rows(con, "SELECT * FROM " + WorldFeatureStore.LOG_TABLE + " ORDER BY id"));
        }
    }

    /** Every record of the world registry, by world id. */
    private Map<Integer, WorldRecord> registry() throws SQLException {
        try (Connection con = db.open()) {
            return WorldRegistryStore.readAll(con);
        }
    }

    private boolean importCompleted() throws SQLException {
        try (Connection con = db.open()) {
            return WorldRegistryStore.importCompleted(con);
        }
    }

    private List<List<Object>> installState() throws SQLException {
        try (Connection con = db.open()) {
            return rows(con, "SELECT install_origin, completed FROM " + WorldFeatureBootstrap.TABLE);
        }
    }

    private List<List<Object>> worldRecords(int... worldIds) throws SQLException {
        List<List<Object>> records = new ArrayList<>();
        for (int worldId : worldIds) {
            records.addAll(worldRows(db, worldId));
        }
        return records;
    }

    /** A world's stored rows and the values it plays. */
    private List<Object> untouched(WorldFeatureService service, int worldId) throws SQLException {
        return List.of(worldRows(db, worldId), service.state(worldId).runtime());
    }

    /** @return each setting's saved value in a world's admin view */
    private static Map<Feature, Object> saved(Map<String, Object> view) {
        Map<Feature, Object> saved = new EnumMap<>(Feature.class);
        for (Map<String, Object> row : SettingsRouteFixture.rows(view)) {
            saved.put(Feature.getByKey((String) row.get("key")), row.get("saved"));
        }
        return saved;
    }
}
