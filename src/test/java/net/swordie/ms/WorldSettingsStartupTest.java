package net.swordie.ms;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.registry.WorldRecord;
import net.swordie.ms.world.registry.WorldRegistryImport;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.ms.world.settings.WorldFeatureBootstrap;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureStore;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import net.swordie.ms.world.settings.WorldInventory;
import net.swordie.ms.world.settings.WorldSettingsStartup;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.Level;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static net.swordie.ms.mockutil.HeroicTestDatabase.rows;
import static org.junit.Assert.*;

/**
 * The real start, from the migrations to the acceptors, with each step a recorded stand-in: each world's game settings
 * are set up, committed and in effect before anything reads them, and a start whose settings can't be set up opens
 * nothing. A test server that shares the live database (test.readMostly) only reads them. No game data is loaded and
 * no socket is opened.
 */
public class WorldSettingsStartupTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final String UPGRADE_MIGRATION = WorldSettingsStartup.MIGRATION;
    private static final String MIGRATE = "migrate";
    private static final String CONNECTION = "connection";
    private static final String COMMIT = "commit";
    private static final String ROLLBACK = "rollback";
    private static final String STOPPED = "stopped";
    private static final String LOAD_DATA = "load data";
    private static final String BUILD_WORLDS = "build worlds";
    private static final String OPEN_LOGIN = "open login";
    private static final String OPEN_WORLDS = "open worlds";
    private static final String LIVE_SERVER_FIRST = "Start the live server once with this update first";
    /** A live start: the settings committed, then the worlds and their ports, then their first openings committed. */
    private static final List<String> LIVE_START = List.of(MIGRATE, CONNECTION, COMMIT, LOAD_DATA, BUILD_WORLDS,
            OPEN_LOGIN, OPEN_WORLDS, CONNECTION, COMMIT);
    private static final int BERA = 1;
    private static final int KRADIA = 7;
    private static final int AURORA = 17;
    private static final int ELYSIUM = 18;
    private static final int KRONOS = 45;
    /** An account only this test makes, in a world without a file. */
    private static final int FIXTURE_ACCOUNT = 2_000_000_400;
    /** A statement that writes or locks. */
    private static final Pattern WRITE = Pattern.compile(
            "^\\s*(INSERT|UPDATE|DELETE|REPLACE|CREATE|DROP|ALTER)\\b|\\bFOR\\s+(UPDATE|SHARE)\\b",
            Pattern.CASE_INSENSITIVE);
    /** Saved rows from before the upgrade: a restart-only change waiting, a custom value, an invalid, an unknown row. */
    private static final Map<String, String> LEGACY_ROWS = Map.of(
            NEW_PLAYER_MODE.getKey(), "express",
            MOB_SPAWN_RATE.getKey(), "125",
            LUCK_BOOST.getKey(), "invalid",
            "unknown_legacy_key", "keep");

    private File worlds;
    private List<List<Object>> featureRowsBefore;
    private Properties settings;
    private String presetBefore;

    @Before
    public void upgradedServer() throws Exception {
        resetWorldSettings();
        try (Connection con = db.open()) {
            featureRowsBefore = rows(con, "SELECT name, value, updated_at, updated_by FROM server_features "
                    + "ORDER BY name");
        }
        Field props = ServerSettings.class.getDeclaredField("PROPS");
        props.setAccessible(true);
        settings = (Properties) props.get(null);
        presetBefore = settings.getProperty(ServerFeatures.PRESET_PROPERTY);
        worlds = folder.newFolder("world");
        configure("Bera.properties", "world.enabled=true", "world.id=Bera", "world.name=Bera", "world.maxChannels=2");
        configure("Kronos.properties", "world.enabled=true", "world.id=Kronos", "world.name=Kronos",
                "world.type=heroic", "world.maxChannels=2");
        configure("Aurora.properties", "world.enabled=false", "world.id=Aurora", "world.name=Aurora",
                "world.maxChannels=20");
        // nothing in effect: the start puts its own world settings in place
        FeatureOverrides.installWorldFeatures(null);
    }

    @After
    public void restore() throws Exception {
        FeatureOverrides.clear();
        if (presetBefore == null) {
            settings.remove(ServerFeatures.PRESET_PROPERTY);
        } else {
            settings.setProperty(ServerFeatures.PRESET_PROPERTY, presetBefore);
        }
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
            s.execute("DELETE FROM accounts WHERE id = " + FIXTURE_ACCOUNT);
        }
        resetWorldSettings();
    }

    /**
     * What V273 and V275 leave on an existing database: their tables, the legacy row, no profiles, an empty registry
     * not imported yet (quietly, no echo).
     */
    private void resetWorldSettings() throws Exception {
        db.migrate(UPGRADE_MIGRATION);
        db.sql("DELETE FROM world_feature_values", "DELETE FROM world_feature_log",
                "DELETE FROM world_feature_profiles", "DELETE FROM world_feature_bootstrap",
                "INSERT INTO world_feature_bootstrap (id, install_origin) VALUES (1, 'LEGACY')");
        SettingsRouteFixture.clearWorldRegistry(db);
    }

    private void configure(String fileName, String... lines) throws IOException {
        Files.writeString(new File(worlds, fileName).toPath(), String.join("\n", lines) + "\n");
    }

    private void legacyRows(Map<String, String> rows) throws Exception {
        try (Connection con = db.open(); Statement s = con.createStatement()) {
            s.execute("DELETE FROM server_features");
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO server_features (name, value) VALUES (?, ?)")) {
                for (Map.Entry<String, String> row : rows.entrySet()) {
                    ps.setString(1, row.getKey());
                    ps.setString(2, row.getValue());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        }
    }

    /** Records every step of a start; the settings connection is a real one from the pool, watched. */
    private final class RecordedStartup implements Server.Startup {
        final List<String> events = Collections.synchronizedList(new ArrayList<>());
        final List<String> statements = Collections.synchronizedList(new ArrayList<>());
        boolean migrates = true;
        boolean migratesOnStart = true;
        boolean sharesLiveDatabase;
        boolean commitFails;
        boolean closeFails;
        boolean buildWorldsFails;
        HeroicTestDatabase.StatementHook hook = sql -> {
        };
        String stopReason;
        List<WorldConfig.Descriptor> built = List.of();
        WorldFeatureService inEffectAtFirstRead;
        Map<Integer, Profile> committedAtFirstRead;

        @Override
        public boolean migrate() {
            events.add(MIGRATE);
            return migrates;
        }

        @Override
        public boolean migratesOnStart() {
            return migratesOnStart;
        }

        @Override
        public boolean sharesLiveDatabase() {
            return sharesLiveDatabase;
        }

        @Override
        public Connection settingsConnection() throws SQLException {
            events.add(CONNECTION);
            Connection pooled = HeroicTestDatabase.watched(HikariCPDataSource.getConnection(), sql -> {
                statements.add(sql);
                hook.beforeExecute(sql);
            });
            return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Connection.class},
                    (proxy, method, args) -> {
                        if (method.getName().equals(COMMIT)) {
                            if (commitFails) {
                                throw new SQLException("injected: the commit didn't go through");
                            }
                            events.add(COMMIT);
                        } else if (method.getName().equals(ROLLBACK)) {
                            events.add(ROLLBACK);
                        }
                        Object result;
                        try {
                            result = method.invoke(pooled, args);
                        } catch (InvocationTargetException e) {
                            throw e.getCause();
                        }
                        if (closeFails && method.getName().equals("close")) {
                            throw new SQLException("injected: the connection didn't close");
                        }
                        return result;
                    });
        }

        @Override
        public File worldDirectory() {
            return worlds;
        }

        @Override
        public void stopped(String reason, Exception cause) {
            events.add(STOPPED);
            stopReason = reason;
        }

        @Override
        public boolean loadData() {
            events.add(LOAD_DATA);
            try {
                inEffectAtFirstRead = ServerFeatures.getWorldFeatures();
            } catch (IllegalStateException nothingInEffect) {
                inEffectAtFirstRead = null;
            }
            try (Connection other = db.open()) {
                committedAtFirstRead = WorldFeatureStore.readAll(other);
            } catch (SQLException e) {
                throw new AssertionError(e);
            } catch (IllegalStateException rowsThisBuildLacks) {
                committedAtFirstRead = null;
            }
            return true;
        }

        @Override
        public void buildWorlds(List<WorldConfig.Descriptor> worlds) {
            events.add(BUILD_WORLDS);
            if (buildWorldsFails) {
                throw new IllegalStateException("injected: a world can't be made");
            }
            built = List.copyOf(worlds);
        }

        @Override
        public void openLogin() {
            events.add(OPEN_LOGIN);
        }

        @Override
        public void openWorlds() {
            events.add(OPEN_WORLDS);
        }

        int count(String event) {
            return Collections.frequency(events, event);
        }

        List<Integer> builtWorldIds() {
            return built.stream().map(WorldConfig.Descriptor::worldId).toList();
        }

        int channelsOf(int worldId) {
            return built.stream().filter(w -> w.worldId() == worldId).findFirst().orElseThrow().maxChannels();
        }

        int acceptorsOpened() {
            return count(OPEN_LOGIN) + count(OPEN_WORLDS);
        }

        /** @return every statement on the settings connection that wrote or locked something */
        List<String> writes() {
            return statements.stream().filter(sql -> WRITE.matcher(sql).find()).toList();
        }
    }

    /** A test server's start against the same database. */
    private RecordedStartup testServer() {
        RecordedStartup startup = new RecordedStartup();
        startup.sharesLiveDatabase = true;
        startup.migratesOnStart = false;
        return startup;
    }

    /** The live server's start, as a new process: its own service, nothing of an earlier start in effect. */
    private RecordedStartup start(RecordedStartup startup) {
        FeatureOverrides.installWorldFeatures(null);
        assertTrue(startup.events + " " + startup.stopReason, new Server().start(startup));
        return startup;
    }

    /** A start as a new process. @return whether it opened (one that stops installs nothing) */
    private boolean startsFresh(RecordedStartup startup) {
        FeatureOverrides.installWorldFeatures(null);
        return new Server().start(startup);
    }

    private long profileRows() throws SQLException {
        return db.scalar("SELECT COUNT(*) FROM world_feature_profiles");
    }

    private long completed() throws SQLException {
        return db.scalar("SELECT completed FROM world_feature_bootstrap");
    }

    /** Every row of the four world settings tables, revisions, times and the state row included. */
    private List<List<List<Object>>> worldSettingsRows() throws SQLException {
        try (Connection con = db.open()) {
            return List.of(rows(con, "SELECT * FROM world_feature_bootstrap"),
                    rows(con, "SELECT * FROM world_feature_profiles ORDER BY world_id"),
                    rows(con, "SELECT * FROM world_feature_values ORDER BY world_id, name"),
                    rows(con, "SELECT * FROM world_feature_log ORDER BY id"));
        }
    }

    /** @return the worlds of the registry and the accounts, as committed */
    private Set<Integer> inventory() throws Exception {
        try (Connection con = db.open()) {
            return WorldInventory.read(con).worldIds();
        }
    }

    private WorldRecord record(int worldId) throws SQLException {
        try (Connection con = db.open()) {
            return WorldRegistryStore.read(con, worldId);
        }
    }

    private List<List<Object>> registryRows() throws SQLException {
        try (Connection con = db.open()) {
            return Stream.of(WorldRegistryStore.TABLE, WorldRegistryStore.IMPORT_TABLE, WorldRegistryStore.FILES_TABLE)
                    .flatMap(table -> {
                        try {
                            return rows(con, "SELECT * FROM " + table).stream();
                        } catch (SQLException e) {
                            throw new AssertionError(e);
                        }
                    }).toList();
        }
    }

    /** What the launcher's Launch saves: the world opens at the next start. */
    private void launch(int worldId) throws SQLException, WorldRegistryStore.StaleRevisionException {
        try (Connection con = SettingsRouteFixture.transaction(db.open())) {
            WorldRecord before = WorldRegistryStore.read(con, worldId);
            WorldRegistryStore.update(con, new WorldRecord(worldId, before.name(), before.type(), before.channels(),
                    true, before.firstOpenedAt(), before.hadCharacter(), before.pendingType(),
                    before.typeUnverified(), before.deleted(), before.revision()), before.revision(), "tester");
            con.commit();
        }
    }

    private static Map<Feature, Object> worldScope(Map<Feature, Object> all) {
        Map<Feature, Object> world = new EnumMap<>(Feature.class);
        all.forEach((feature, value) -> {
            if (feature.getScope() == Scope.WORLD) {
                world.put(feature, value);
            }
        });
        return world;
    }

    private static Map<Feature, Object> resolved(Preset preset, Map<String, String> rows) {
        return worldScope(ServerFeatures.resolve(preset, rows, new ArrayList<>()));
    }

    @Test
    public void settingsAreCommittedAndInEffectBeforeAnythingReadsThem() throws Exception {
        RecordedStartup startup = new RecordedStartup();
        Map<String, String> legacyRows;
        try (Connection con = db.open()) {
            legacyRows = ServerFeatures.readRaw(con);
        }

        assertTrue(new Server().start(startup));

        Set<Integer> inventory = inventory();
        assertTrue(inventory.containsAll(Set.of(BERA, AURORA, KRONOS)));
        int commitEventIndex = startup.events.indexOf(COMMIT);
        int firstSettingsConsumerIndex = startup.events.indexOf(LOAD_DATA);
        assertTrue(startup.events.toString(), commitEventIndex >= 0);
        assertTrue(commitEventIndex < firstSettingsConsumerIndex);
        assertEquals(LIVE_START, startup.events);
        assertSame(ServerFeatures.getWorldFeatures(), startup.inEffectAtFirstRead);
        // read on another connection while the data loaded: what's in effect was already committed
        assertEquals(inventory, startup.committedAtFirstRead.keySet());
        FeatureValues legacy = new FeatureValues(resolved(ServerFeatures.configuredPreset(), legacyRows));
        for (int worldId : inventory) {
            WorldFeatureService.State state = startup.inEffectAtFirstRead.state(worldId);
            assertEquals(startup.committedAtFirstRead.get(worldId), state.profile());
            assertEquals(startup.committedAtFirstRead.get(worldId).saved(), state.runtime());
            assertEquals("an upgrade keeps what the shared settings resolved to", legacy, state.runtime());
        }
        assertTrue(startup.inEffectAtFirstRead.state(BERA).enabled());
        assertTrue(startup.inEffectAtFirstRead.state(KRONOS).enabled());
        assertFalse(startup.inEffectAtFirstRead.state(AURORA).enabled());
        assertEquals(1, completed());
    }

    @Test
    public void theConfiguredPresetAndSavedRowsComeThroughAndLaterStartsChangeNothing() throws Exception {
        legacyRows(LEGACY_ROWS);
        settings.setProperty(ServerFeatures.PRESET_PROPERTY, "heroic");
        assertEquals(Preset.HEROIC, ServerFeatures.configuredPreset());
        Map<Feature, Object> expected = resolved(Preset.HEROIC, LEGACY_ROWS);
        Map<Feature, Object> withoutPreset = resolved(null, LEGACY_ROWS);
        // a setting no row saves, which the preset gives another value than the defaults
        Feature fromPreset = null;
        for (Feature feature : expected.keySet()) {
            if (!LEGACY_ROWS.containsKey(feature.getKey())
                    && !expected.get(feature).equals(withoutPreset.get(feature))) {
                fromPreset = feature;
                break;
            }
        }
        assertNotNull("the Heroic preset differs from the defaults somewhere", fromPreset);

        WorldFeatureService first = start(new RecordedStartup()).inEffectAtFirstRead;

        for (int worldId : inventory()) {
            Profile profile = first.state(worldId).profile();
            assertEquals(expected, first.state(worldId).runtime().values());
            assertNotEquals(withoutPreset, first.state(worldId).runtime().values());
            assertEquals(resolved(Preset.HEROIC, Map.of()), profile.defaults().values());
            assertEquals(Preset.HEROIC, profile.initialPreset());
            assertEquals(WorldFeatureStore.Origin.LEGACY, profile.origin());
        }
        FeatureValues bera = first.state(BERA).runtime();
        assertEquals("a saved row wins over the preset", 125, bera.get(MOB_SPAWN_RATE));
        assertEquals("the restart-only change waiting for the restart", "express", bera.get(NEW_PLAYER_MODE));
        assertEquals("an invalid row falls back to the preset", expected.get(LUCK_BOOST), bera.get(LUCK_BOOST));
        assertEquals(expected.get(fromPreset), bera.get(fromPreset));

        // the next start finds another preset and other rows: every world keeps what it was given
        List<List<List<Object>>> imported = worldSettingsRows();
        settings.setProperty(ServerFeatures.PRESET_PROPERTY, "casual");
        legacyRows(Map.of(MOB_SPAWN_RATE.getKey(), "175", LUCK_BOOST.getKey(), "150"));
        RecordedStartup later = start(new RecordedStartup());

        assertEquals(imported, worldSettingsRows());
        for (int worldId : inventory()) {
            assertEquals(first.state(worldId).profile(), later.inEffectAtFirstRead.state(worldId).profile());
            assertEquals(expected, later.inEffectAtFirstRead.state(worldId).runtime().values());
        }
    }

    @Test
    public void aTestServerOnlyReadsTheLiveServersSettings() throws Exception {
        legacyRows(LEGACY_ROWS);
        start(new RecordedStartup());
        List<List<List<Object>>> live = worldSettingsRows();
        Map<Integer, Profile> liveProfiles;
        try (Connection con = db.open()) {
            liveProfiles = WorldFeatureStore.readAll(con);
        }

        RecordedStartup test = start(testServer());

        assertEquals("no write and no lock: " + test.writes(), List.of(), test.writes());
        assertEquals(0, test.count(COMMIT));
        assertEquals(live, worldSettingsRows());
        assertEquals(List.of(MIGRATE, CONNECTION, ROLLBACK, LOAD_DATA, BUILD_WORLDS, OPEN_LOGIN, OPEN_WORLDS),
                test.events);
        for (Map.Entry<Integer, Profile> e : liveProfiles.entrySet()) {
            assertEquals(e.getValue(), test.inEffectAtFirstRead.state(e.getKey()).profile());
            assertEquals(e.getValue().saved(), test.inEffectAtFirstRead.state(e.getKey()).runtime());
        }
        assertTrue(test.inEffectAtFirstRead.runs(BERA));
        assertFalse(test.inEffectAtFirstRead.runs(AURORA));
    }

    @Test
    public void aTestServerStopsWhileTheLiveServerHasNotSetTheWorldsUp() throws Exception {
        List<List<List<Object>>> before = worldSettingsRows();
        RecordedStartup test = testServer();

        assertFalse(startsFresh(test));

        assertEquals(0, test.acceptorsOpened());
        assertEquals(0, test.count(BUILD_WORLDS));
        assertEquals(0, test.count(LOAD_DATA));
        assertEquals("no write and no lock: " + test.writes(), List.of(), test.writes());
        assertTrue(test.stopReason, test.stopReason.contains("haven't been imported into the world registry"));
        assertTrue(test.stopReason, test.stopReason.contains(LIVE_SERVER_FIRST));
        assertFalse(test.stopReason, test.stopReason.contains("db.migrateOnStart"));
        assertThrows(IllegalStateException.class, ServerFeatures::getWorldFeatures);
        assertEquals(before, worldSettingsRows());
        assertEquals(0, profileRows());
    }

    @Test
    public void readMostlyServerWithoutAnImportStops() throws Exception {
        start(new RecordedStartup());
        SettingsRouteFixture.clearWorldRegistry(db);
        List<List<List<Object>>> live = worldSettingsRows();
        List<List<Object>> registry = registryRows();
        RecordedStartup test = testServer();

        assertFalse(startsFresh(test));

        String stoppedReason = test.stopReason;
        assertTrue(stoppedReason, stoppedReason.contains("Start the live server once with this update first"));
        assertTrue(stoppedReason, stoppedReason.contains("haven't been imported into the world registry"));
        assertEquals(0, test.acceptorsOpened());
        assertEquals(0, test.count(BUILD_WORLDS));
        assertEquals(0, test.count(LOAD_DATA));
        assertEquals("no write and no lock: " + test.writes(), List.of(), test.writes());
        assertEquals("the test server doesn't import the files itself", registry, registryRows());
        assertEquals(live, worldSettingsRows());
    }

    @Test
    public void firstStartImportsThenBuildsFromTheRegistry() throws Exception {
        configure("Kronos.properties", "world.enabled=false", "world.id=Kronos", "world.name=Kronos",
                "world.type=heroic", "world.maxChannels=2");
        RecordedStartup startup = start(new RecordedStartup());

        List<Integer> builtWorldIds = startup.builtWorldIds();
        assertEquals(List.of(1), builtWorldIds);
        assertEquals(2, startup.channelsOf(1));
        assertEquals(new WorldConfig.Descriptor(BERA, "Bera", WorldType.Normal, true, 2), startup.built.get(0));
        try (Connection con = db.open()) {
            assertTrue(WorldRegistryStore.importCompleted(con));
            assertTrue(WorldRegistryStore.readAll(con).keySet().containsAll(Set.of(BERA, AURORA, KRONOS)));
        }
        try (Connection con = db.open()) {
            assertEquals("the worlds are the registry's, as the settings were made ready for them",
                    WorldInventory.read(con).configured(), startup.inEffectAtFirstRead.configured());
        }
        assertTrue(startup.inEffectAtFirstRead.runs(BERA));
        assertFalse(startup.inEffectAtFirstRead.runs(KRONOS));
    }

    @Test
    public void laterStartIgnoresChangedFiles() throws Exception {
        configure("Kronos.properties", "world.enabled=false", "world.id=Kronos", "world.name=Kronos",
                "world.type=heroic", "world.maxChannels=2");
        start(new RecordedStartup());
        List<List<Object>> imported = registryRows();
        List<List<List<Object>>> settingsBefore = worldSettingsRows();
        configure("Bera.properties", "world.enabled=false", "world.id=Bera", "world.name=Bera",
                "world.maxChannels=5");
        configure("Elysium.properties", "world.enabled=true", "world.id=Elysium", "world.name=Elysium",
                "world.maxChannels=2");

        RecordedStartup later;
        List<String> logs;
        try (SettingsRouteFixture.Logs captured = SettingsRouteFixture.Logs.of(WorldSettingsStartup.class.getName())) {
            later = start(new RecordedStartup());
            logs = captured.messages(Level.WARN);
        }

        List<Integer> builtWorldIds = later.builtWorldIds();
        assertEquals(List.of(1), builtWorldIds);
        assertEquals(2, later.channelsOf(1));
        assertEquals("one line a start: " + logs, 1, logs.size());
        String line = logs.get(0);
        assertTrue(line, line.contains("Bera.properties") && line.contains("Elysium.properties")
                && line.contains("launcher"));
        assertEquals("nothing in the files was applied", imported, registryRows());
        assertEquals(settingsBefore, worldSettingsRows());
        assertFalse(later.inEffectAtFirstRead.configured().containsKey(ELYSIUM));

        RecordedStartup test;
        try (SettingsRouteFixture.Logs captured = SettingsRouteFixture.Logs.of(WorldSettingsStartup.class.getName())) {
            test = start(testServer());
            assertTrue(captured.messages(Level.WARN).toString(), captured.messages(Level.WARN).stream()
                    .anyMatch(m -> m.contains("Bera.properties")));
        }
        assertEquals(List.of(1), test.builtWorldIds());
        assertEquals(2, test.channelsOf(1));
        assertEquals(List.of(), test.writes());
    }

    @Test
    public void openWorldsGetTheirFirstOpening() throws Exception {
        start(new RecordedStartup());
        assertNull("Aurora's file is disabled: imported as never launched", record(AURORA).firstOpenedAt());
        launch(AURORA);

        RecordedStartup test = start(testServer());
        assertTrue(test.builtWorldIds().contains(AURORA));
        assertNull("a test server records no opening", record(AURORA).firstOpenedAt());
        assertEquals(List.of(), test.writes());

        long revision = record(AURORA).revision();
        RecordedStartup live = start(new RecordedStartup());
        assertEquals(List.of(BERA, AURORA, KRONOS), live.builtWorldIds());
        assertEquals(LIVE_START, live.events);
        try (Connection con = db.open()) {
            assertNotNull(WorldRegistryStore.read(con, 17).firstOpenedAt());
        }
        assertEquals("an edit made before the opening is stale", revision + 1, record(AURORA).revision());
        WorldRecord opened = record(AURORA);
        start(new RecordedStartup());
        assertEquals("the first opening is recorded once", opened, record(AURORA));
    }

    @Test
    public void aPendingTypeIsAppliedBeforeTheWorldIsBuiltAndATestServerLeavesIt() throws Exception {
        start(new RecordedStartup());
        launch(AURORA);
        start(new RecordedStartup());
        try (Connection con = SettingsRouteFixture.transaction(db.open())) {
            WorldRecord live = WorldRegistryStore.read(con, AURORA);
            WorldRegistryStore.update(con, new WorldRecord(AURORA, live.name(), live.type(), live.channels(), true,
                    live.firstOpenedAt(), live.hadCharacter(), WorldType.Reboot, false, false, live.revision()),
                    live.revision(), "tester");
            con.commit();
        }
        List<List<Object>> before = registryRows();

        RecordedStartup test = start(testServer());
        assertEquals(List.of(), test.writes());
        assertEquals(before, registryRows());
        RecordedStartup live = start(new RecordedStartup());

        assertEquals(WorldType.Reboot, record(AURORA).type());
        assertNull(record(AURORA).pendingType());
        assertEquals(WorldType.Reboot, live.built.stream().filter(w -> w.worldId() == AURORA).findFirst()
                .orElseThrow().type());
        try (Connection con = db.open()) {
            assertEquals(Preset.HEROIC, WorldFeatureStore.read(con, AURORA).initialPreset());
        }
        assertEquals(1, ServerFeatures.getWorldFeatures().startNotices().size());
    }

    @Test
    public void aFirstOpeningThatCantBeWrittenKeepsTheServerUpAndIsWrittenNextStart() throws Exception {
        start(new RecordedStartup());
        launch(AURORA);
        RecordedStartup failing = new RecordedStartup();
        failing.hook = sql -> {
            if (sql.startsWith("UPDATE " + WorldRegistryStore.TABLE + " SET first_opened_at")) {
                throw new SQLException("injected: the opening can't be written");
            }
        };

        start(failing);

        assertEquals(List.of(MIGRATE, CONNECTION, COMMIT, LOAD_DATA, BUILD_WORLDS, OPEN_LOGIN, OPEN_WORLDS, CONNECTION,
                ROLLBACK), failing.events);
        assertNull(record(AURORA).firstOpenedAt());
        start(new RecordedStartup());
        assertNotNull(record(AURORA).firstOpenedAt());
    }

    @Test
    public void aRecordTheGameHasNoWorldForStopsTheStartBeforeTheSettingsCommit() throws Exception {
        start(new RecordedStartup());
        int unknown = 99;
        try (Connection con = SettingsRouteFixture.transaction(db.open())) {
            WorldRegistryStore.insert(con, new WorldRecord(unknown, "Nowhere", WorldType.Normal, 1, true, null,
                    false, null, false, false, 0), "tester");
            con.commit();
        }
        List<List<List<Object>>> before = worldSettingsRows();

        for (RecordedStartup startup : List.of(new RecordedStartup(), testServer())) {
            assertFalse(startsFresh(startup));

            assertEquals(List.of(MIGRATE, CONNECTION, ROLLBACK, STOPPED), startup.events);
            assertTrue(startup.stopReason, startup.stopReason.contains("World " + unknown + " (Nowhere) is in the "
                    + "world registry, but the game has no world with that number"));
            assertEquals(0, startup.acceptorsOpened());
            assertThrows(IllegalStateException.class, ServerFeatures::getWorldFeatures);
        }
        assertEquals("no settings were made for it", before, worldSettingsRows());
        assertNull(record(unknown).firstOpenedAt());
    }

    @Test
    public void aWorldFolderRemovedAfterTheImportOnlyWarns() throws Exception {
        configure("Kronos.properties", "world.enabled=false", "world.id=Kronos", "world.name=Kronos",
                "world.type=heroic", "world.maxChannels=2");
        start(new RecordedStartup());
        List<List<Object>> imported = registryRows();
        for (File file : worlds.listFiles()) {
            Files.delete(file.toPath());
        }
        Files.delete(worlds.toPath());

        for (RecordedStartup startup : List.of(new RecordedStartup(), testServer())) {
            List<String> warnings;
            try (SettingsRouteFixture.Logs logs = SettingsRouteFixture.Logs.of(WorldSettingsStartup.class.getName())) {
                start(startup);
                warnings = logs.messages(Level.WARN);
            }
            assertEquals(List.of(1), startup.builtWorldIds());
            assertEquals(2, startup.channelsOf(1));
            assertTrue(warnings.toString(), warnings.stream().anyMatch(m -> m.contains("couldn't be checked")));
        }
        assertEquals(imported, registryRows());
    }

    @Test
    public void aWorldFolderMissingAtTheImportStopsTheStart() throws Exception {
        for (File file : worlds.listFiles()) {
            Files.delete(file.toPath());
        }
        Files.delete(worlds.toPath());
        RecordedStartup startup = new RecordedStartup();

        assertFalse(startsFresh(startup));

        assertEquals(List.of(MIGRATE, CONNECTION, ROLLBACK, STOPPED), startup.events);
        assertTrue(startup.stopReason, startup.stopReason.contains("Can't list the world files"));
        try (Connection con = db.open()) {
            assertFalse(WorldRegistryStore.importCompleted(con));
        }
        assertEquals(0, profileRows());
    }

    @Test
    public void aTestServerStopsForAWorldTheLiveServerHasNoSettingsFor() throws Exception {
        start(new RecordedStartup());
        List<List<List<Object>>> live = worldSettingsRows();

        // a world created after the live server's start
        try (Connection con = SettingsRouteFixture.transaction(db.open())) {
            WorldRegistryStore.insert(con, new WorldRecord(ELYSIUM, "Elysium", WorldType.Normal, 2, true, null,
                    false, null, false, false, 0), "tester");
            con.commit();
        }
        RecordedStartup newWorld = testServer();
        assertFalse(startsFresh(newWorld));
        assertTrue(newWorld.stopReason, newWorld.stopReason.contains("world " + ELYSIUM + " (Elysium) has no game "
                + "settings there yet"));

        db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + ELYSIUM);
        db.sql("INSERT INTO accounts (id, worldid) VALUES (" + FIXTURE_ACCOUNT + ", " + KRADIA + ")");
        RecordedStartup accountWorld = testServer();
        assertFalse(startsFresh(accountWorld));
        assertTrue(accountWorld.stopReason, accountWorld.stopReason.contains("world " + KRADIA
                + " (which accounts are in) has no game settings there yet"));

        for (RecordedStartup test : List.of(newWorld, accountWorld)) {
            assertTrue(test.stopReason, test.stopReason.contains(LIVE_SERVER_FIRST));
            assertEquals(0, test.acceptorsOpened());
            assertEquals(0, test.count(BUILD_WORLDS));
            assertEquals("no write and no lock: " + test.writes(), List.of(), test.writes());
        }
        assertEquals(live, worldSettingsRows());
    }

    @Test
    public void aTestServerOnANewerBuildPlaysItsNewSettingsWithoutWritingThem() throws Exception {
        legacyRows(LEGACY_ROWS);
        start(new RecordedStartup());
        // as the live server left it with an older catalogue: no row yet for a setting this build has
        db.sql("DELETE FROM world_feature_values WHERE world_id = " + BERA + " AND name = '" + MOB_SPAWN_RATE.getKey()
                        + "'",
                "UPDATE world_feature_profiles SET catalogue_revision = 0 WHERE world_id = " + BERA,
                "UPDATE world_feature_bootstrap SET catalogue_revision = 0");
        List<List<List<Object>>> live = worldSettingsRows();

        RecordedStartup test = start(testServer());

        assertEquals("no write and no lock: " + test.writes(), List.of(), test.writes());
        assertEquals(live, worldSettingsRows());
        assertEquals("the value a start that sets it up would add", resolved(null, LEGACY_ROWS).get(MOB_SPAWN_RATE),
                test.inEffectAtFirstRead.state(BERA).runtime().get(MOB_SPAWN_RATE));
        assertEquals(0, test.inEffectAtFirstRead.state(BERA).profile().catalogueRevision());
    }

    @Test
    public void aBootstrapThatFailsBeforeItsCommitOpensNothing() throws Exception {
        RecordedStartup startup = new RecordedStartup();
        startup.hook = sql -> {
            if (sql.startsWith("UPDATE " + WorldFeatureBootstrap.TABLE + " SET completed")) {
                throw new SQLException("injected: the completion can't be written");
            }
        };

        assertFalse(startsFresh(startup));

        int acceptorsOpenedAfterBootstrapFailure = startup.acceptorsOpened();
        int worldsConstructedAfterBootstrapFailure = startup.count(BUILD_WORLDS);
        assertEquals(0, acceptorsOpenedAfterBootstrapFailure);
        assertEquals(0, worldsConstructedAfterBootstrapFailure);
        assertEquals(0, startup.count(LOAD_DATA));
        assertEquals(0, startup.count(COMMIT));
        assertEquals(1, startup.count(STOPPED));
        assertTrue(startup.stopReason, startup.stopReason.contains("injected: the completion can't be written"));
        assertThrows(IllegalStateException.class, ServerFeatures::getWorldFeatures);
        assertEquals(0, profileRows());
        assertEquals(0, completed());
    }

    @Test
    public void aCommitThatFailsOpensNothing() throws Exception {
        RecordedStartup startup = new RecordedStartup();
        startup.commitFails = true;

        assertFalse(startsFresh(startup));

        assertEquals(0, startup.acceptorsOpened());
        assertEquals(0, startup.count(BUILD_WORLDS));
        assertEquals(0, startup.count(LOAD_DATA));
        assertTrue(startup.stopReason, startup.stopReason.contains("injected: the commit didn't go through"));
        assertThrows(IllegalStateException.class, ServerFeatures::getWorldFeatures);
        assertEquals(0, profileRows());
        assertEquals(0, completed());
    }

    @Test
    public void aConnectionThatWontCloseAfterTheCommitIsReportedAsThat() throws Exception {
        RecordedStartup startup = new RecordedStartup();
        startup.closeFails = true;

        assertFalse(startsFresh(startup));

        assertEquals(0, startup.acceptorsOpened());
        assertEquals(0, startup.count(LOAD_DATA));
        assertTrue(startup.stopReason, startup.stopReason.startsWith("The world settings were set up and committed, "
                + "but their database connection couldn't be closed (injected: the connection didn't close)"));
        assertThrows(IllegalStateException.class, ServerFeatures::getWorldFeatures);
        assertEquals("the commit stands; the next start loads it", 1, completed());
    }

    @Test
    public void missingWorldSettingsTablesStopTheStartWithTheUpdateToRun() throws Exception {
        db.sql("DROP TABLE world_feature_values", "DROP TABLE world_feature_log", "DROP TABLE world_feature_profiles",
                "DROP TABLE world_feature_bootstrap");
        String worldTables = "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() "
                + "AND TABLE_NAME LIKE 'world\\_feature\\_%'";
        for (boolean migratesOnStart : List.of(false, true)) {
            RecordedStartup startup = new RecordedStartup();
            startup.migratesOnStart = migratesOnStart;

            assertFalse(startsFresh(startup));

            assertEquals(0, startup.acceptorsOpened());
            assertEquals(0, startup.count(BUILD_WORLDS));
            assertEquals(0, startup.count(LOAD_DATA));
            String reason = startup.stopReason;
            assertTrue(reason, reason.contains(WorldFeatureBootstrap.TABLE));
            assertTrue(reason, reason.contains(UPGRADE_MIGRATION));
            assertEquals(reason, !migratesOnStart, reason.contains("db.migrateOnStart=true"));
            assertThrows(IllegalStateException.class, ServerFeatures::getWorldFeatures);
            assertEquals("no tables made and no defaults played instead", 0, db.scalar(worldTables));
        }
        RecordedStartup test = testServer();
        assertFalse(startsFresh(test));
        assertTrue(test.stopReason, test.stopReason.contains(WorldFeatureBootstrap.TABLE));
        assertTrue(test.stopReason, test.stopReason.contains(LIVE_SERVER_FIRST));
        assertFalse("a test server must not migrate the live database: " + test.stopReason,
                test.stopReason.contains("db.migrateOnStart"));
        assertEquals(List.of(), test.writes());
        assertEquals(0, db.scalar(worldTables));
    }

    @Test
    public void aFailedMigrationOpensNothing() {
        RecordedStartup startup = new RecordedStartup();
        startup.migrates = false;

        assertFalse(startsFresh(startup));

        assertEquals(List.of(MIGRATE), startup.events);
        assertThrows(IllegalStateException.class, ServerFeatures::getWorldFeatures);
    }

    @Test
    public void worldsThatCantBeMadeOpenNothing() throws Exception {
        RecordedStartup startup = new RecordedStartup();
        startup.buildWorldsFails = true;

        assertFalse(startsFresh(startup));

        assertEquals(List.of(MIGRATE, CONNECTION, COMMIT, LOAD_DATA, BUILD_WORLDS, STOPPED), startup.events);
        assertEquals(0, startup.acceptorsOpened());
        assertTrue(startup.stopReason, startup.stopReason.contains("injected: a world can't be made"));
    }

    @Test
    public void onlyTheWorldsTheSettingsWereMadeReadyForAreMade() throws Exception {
        WorldFeatureService ready = start(new RecordedStartup()).inEffectAtFirstRead;
        WorldConfig.Descriptor bera = open(BERA, "Bera");

        Server.requireWorldSettings(List.of(bera), ready);
        assertEquals(List.of(BERA, KRONOS), Server.worldsToOpen(ready).stream().map(WorldConfig.Descriptor::worldId)
                .toList());
        for (WorldConfig.Descriptor since : List.of(open(AURORA, "Aurora"), open(ELYSIUM, "Elysium"))) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> Server.requireWorldSettings(List.of(bera, since), ready));
            assertTrue(e.getMessage(), e.getMessage().contains("(" + since.name() + ") isn't one the game settings "
                    + "were made ready"));
        }
    }

    private static WorldConfig.Descriptor open(int worldId, String name) {
        return new WorldConfig.Descriptor(worldId, name, WorldType.Normal, true, 1);
    }

    @Test
    public void theBootstrapRefusesAConnectionWithoutATransaction() throws Exception {
        try (Connection con = db.open()) {
            assertTrue(con.getAutoCommit());
            WorldInventory.Snapshot inventory = WorldInventory.read(con);
            assertThrows(IllegalArgumentException.class, () -> WorldFeatureBootstrap.initialize(con, inventory, null));
        }
        assertEquals(0, profileRows());
        assertEquals(0, completed());
    }

    @Test
    public void thePoolRollsBackWhatAClosedConnectionLeftUncommitted() throws Exception {
        try (Connection con = HikariCPDataSource.getConnection()) {
            assertFalse(con.getAutoCommit());
            assertTrue(WorldRegistryImport.run(con, worlds));
            Map<Integer, Profile> written = WorldFeatureBootstrap.initialize(con, WorldInventory.read(con), null);
            assertTrue(written.keySet().containsAll(Set.of(BERA, AURORA, KRONOS)));
        }
        assertEquals(0, profileRows());
        assertEquals(0, completed());
        try (Connection con = db.open()) {
            assertFalse(WorldRegistryStore.importCompleted(con));
        }
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + WorldRegistryStore.TABLE));
    }
}
