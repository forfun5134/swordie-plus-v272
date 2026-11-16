package net.swordie.ms;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.registry.WorldRegistryImport;
import net.swordie.ms.world.settings.WorldSettingsStartup;
import org.junit.Assume;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

/**
 * Starts the real bootstrap in a fresh JVM, stopping before game listeners at the missing-WZ guard: the migrations
 * (with the world settings and world registry tables), then the world files' import and the world settings, committed
 * before the game data loads, and the worlds the start would open. A later start opens the registry's worlds whatever
 * the files say. A test server (test.readMostly) on the same database writes nothing: before the live server has
 * imported the worlds it stops, after that it only reads them.
 */
public class ServerDatabaseStartupIntegrationTest {
    private static final Path WORLD_SETTINGS_MIGRATION = Path.of("sql", "migration", WorldSettingsStartup.MIGRATION);
    private static final Path WORLD_REGISTRY_MIGRATION = Path.of("sql", "migration", WorldRegistryImport.MIGRATION);
    private static final String OPENS = "OPENS=";
    private static final String WORLD_FILE = "Bera.properties";
    private static final int BERA = 1;
    private static final String COMMON = "db.backup.beforeMigration=false\ndata.wzDir=missing-startup-test-wz\n";
    /** A test server's first start, before the live server ran this update; it may migrate, as it's told to. */
    private static final String TEST_SERVER_FIRST = "test.readMostly=true\ndb.migrateOnStart=true\n" + COMMON;
    private static final String LIVE_SERVER = "db.migrateOnStart=true\n" + COMMON;
    private static final String TEST_SERVER = "test.readMostly=true\n" + COMMON;
    private static final String STOPS = "stops";
    private static final String FULL = "full";

    @Test public void migrationsCreateReceiptTablesBeforeItemIdsAndReplayPreservesHighWater() throws Exception {
        GameDataAssume.wz();
        String url = System.getenv("HEROIC_TEST_JDBC_URL");
        Assume.assumeTrue("Disposable JDBC required", url != null);
        if (!url.matches("jdbc:mysql://(?:localhost|127\\.0\\.0\\.1):[0-9]+/swordie_heroic_test_[a-zA-Z0-9_]+(?:\\?.*)?")) {
            throw new IllegalArgumentException("Disposable local database only");
        }
        String schema = "swordie_heroic_test_boot_" + UUID.randomUUID().toString().replace("-", "");
        String bootUrl = url.replaceFirst("/swordie_heroic_test_[a-zA-Z0-9_]+", "/" + schema);
        Properties credentials = new Properties();
        credentials.setProperty("user", System.getenv("HEROIC_TEST_JDBC_USER"));
        credentials.setProperty("password", System.getenv("HEROIC_TEST_JDBC_PASSWORD"));
        credentials.setProperty("allowPublicKeyRetrieval", "true");
        credentials.setProperty("useSSL", "false");
        Path runtime = Files.createTempDirectory("heroic-startup-");
        Path dbFile = runtime.resolve("database.properties");
        try (var admin = DriverManager.getConnection(url, credentials); var setup = admin.createStatement()) {
            setup.execute("CREATE DATABASE " + schema);
            try {
                try (var db = DriverManager.getConnection(bootUrl, credentials); var sql = db.createStatement()) {
                    for (String table : new String[]{"items", "cashiteminfos", "matrix_records", "auction_items", "familiars"}) {
                        sql.execute("CREATE TABLE " + table + " (id BIGINT PRIMARY KEY)");
                    }
                    sql.execute("CREATE TABLE migration_history (version INT, script_name VARCHAR(255), executed_at DATETIME)");
                    sql.execute("CREATE TABLE server_rates (name VARCHAR(64), value DOUBLE)");
                    sql.execute("CREATE TABLE server_features (name VARCHAR(64), value VARCHAR(64))");
                    sql.execute("CREATE TABLE accounts (id INT PRIMARY KEY, worldid INT)");
                    sql.execute("CREATE TABLE characters (id INT PRIMARY KEY, accid INT)");
                }
                Properties config = new Properties();
                config.setProperty("url", bootUrl);
                config.setProperty("username", credentials.getProperty("user"));
                config.setProperty("password", credentials.getProperty("password"));
                try (var out = Files.newOutputStream(dbFile)) { config.store(out, "Disposable startup regression"); }
                // no mysqldump in any start: the probe isn't about backups, and a dump needs more grants
                Path worlds = Files.createDirectories(runtime.resolve("resources/world"));
                Files.writeString(worlds.resolve(WORLD_FILE),
                        "world.enabled=true\nworld.id=Bera\nworld.name=Bera\nworld.maxChannels=2\n");
                Path migrations = Files.createDirectories(runtime.resolve("sql/migration"));
                Files.writeString(migrations.resolve("V1_Receipt_Identity_Fixture.sql"), """
                        CREATE TABLE heroic_crystal_sales (item_id BIGINT PRIMARY KEY);
                        CREATE TABLE heroic_rp_purchase_items (item_id BIGINT PRIMARY KEY);
                        CREATE TABLE heroic_cash_purchase_items (item_id BIGINT PRIMARY KEY);
                        CREATE TABLE heroic_collection_box_states (item_serial BIGINT PRIMARY KEY);
                        INSERT INTO heroic_collection_box_states VALUES (9000001);
                        """);
                Files.copy(WORLD_SETTINGS_MIGRATION, migrations.resolve("V2_World_Feature_Profiles.sql"));
                Files.copy(WORLD_REGISTRY_MIGRATION, migrations.resolve("V3_World_Registry.sql"));
                // the test server first: it migrates as told, then stops without importing or setting the worlds up
                String output = start(runtime, TEST_SERVER_FIRST, STOPS);
                assertTrue(output, output.contains("Stopped Server start: This test server (test.readMostly) "
                        + "shares the live database, where the world files haven't been imported into the world "
                        + "registry yet. Start the live server once with this update first"));
                assertTrue(output, output.contains("WORLDS=0"));
                assertFalse("it stopped before the game data: " + output, output.contains("missing-startup-test-wz"));
                try (var db = DriverManager.getConnection(bootUrl, credentials)) {
                    assertEquals(List.of(List.of(3L)),
                            HeroicTestDatabase.rows(db, "SELECT COUNT(*) FROM migration_history"));
                    assertEquals("only what the migration itself wrote", List.of(Arrays.asList(1, false, null)),
                            HeroicTestDatabase.rows(db, "SELECT * FROM world_registry_import"));
                    assertEquals(List.of(), HeroicTestDatabase.rows(db, "SELECT * FROM world_registry"));
                    assertEquals("only what the migration itself wrote",
                            List.of(Arrays.asList(1, "LEGACY", false, 0, null, null)),
                            HeroicTestDatabase.rows(db, "SELECT * FROM world_feature_bootstrap"));
                    for (String table : new String[]{"world_feature_profiles", "world_feature_values", "world_feature_log"}) {
                        assertEquals(table, List.of(), HeroicTestDatabase.rows(db, "SELECT * FROM " + table));
                    }
                }

                // the live server: imports and sets the worlds up, committed before the game data is tried
                output = start(runtime, LIVE_SERVER, FULL);
                assertTrue("Receipt high-water was not applied: " + output, output.contains("NEXT_ITEM_ID=9000002"));
                List<String> builtWorldIds = opens(output);
                assertEquals("first start imports, then builds from the registry: world 1 with 2 channels",
                        List.of(BERA + ":2"), builtWorldIds);
                int settingsReady = output.indexOf("[World settings] Ready for world(s) [" + BERA + "]");
                int gameData = output.indexOf("missing-startup-test-wz");
                assertTrue("The world settings come before the game data: " + output,
                        settingsReady >= 0 && settingsReady < gameData);
                List<List<List<Object>>> live;
                try (var db = DriverManager.getConnection(bootUrl, credentials)) {
                    assertEquals("Restart must not replay the migrations", List.of(List.of(3L)),
                            HeroicTestDatabase.rows(db, "SELECT COUNT(*) FROM migration_history"));
                    assertEquals(List.of(Arrays.asList(BERA, "Bera", "interactive", 2, true)), HeroicTestDatabase.rows(
                            db, "SELECT world_id, name, world_type, channels, is_open FROM world_registry"));
                    assertEquals(List.of(List.of(true)),
                            HeroicTestDatabase.rows(db, "SELECT completed FROM world_registry_import"));
                    assertEquals(List.of(List.of(BERA)),
                            HeroicTestDatabase.rows(db, "SELECT world_id FROM world_feature_profiles"));
                    assertEquals(List.of(List.of(Boolean.TRUE)),
                            HeroicTestDatabase.rows(db, "SELECT completed FROM world_feature_bootstrap"));
                    live = worldSettingsRows(db);
                    assertFalse(live.get(2).isEmpty());
                }

                // a later start with Bera's file rewritten (5 channels, disabled): the registry still decides
                Files.writeString(worlds.resolve(WORLD_FILE),
                        "world.enabled=false\nworld.id=Bera\nworld.name=Bera\nworld.maxChannels=5\n");
                output = start(runtime, LIVE_SERVER, FULL);
                List<String> logs = output.lines().filter(line -> line.contains("[World registry]")).toList();
                assertTrue(output, logs.stream().anyMatch(line -> line.contains(WORLD_FILE)));
                builtWorldIds = opens(output);
                assertEquals("the changed file applies nothing", List.of(BERA + ":2"), builtWorldIds);
                try (var db = DriverManager.getConnection(bootUrl, credentials)) {
                    assertEquals("a later start writes no world's settings", live, worldSettingsRows(db));
                    assertEquals(List.of(Arrays.asList(BERA, 2, true)), HeroicTestDatabase.rows(db,
                            "SELECT world_id, channels, is_open FROM world_registry"));
                    live = worldSettingsRows(db);
                }

                // the world folder removed after the import: the start only warns, the registry still decides
                Files.delete(worlds.resolve(WORLD_FILE));
                Files.delete(worlds);
                List<List<Object>> registry;
                try (var db = DriverManager.getConnection(bootUrl, credentials)) {
                    registry = HeroicTestDatabase.rows(db, "SELECT * FROM world_registry");
                }
                output = start(runtime, LIVE_SERVER, FULL);
                assertTrue(output, output.contains("couldn't be checked against what was imported"));
                assertEquals(List.of(BERA + ":2"), opens(output));

                // the test server again: it reads what the live server set up and changes none of it
                output = start(runtime, TEST_SERVER, FULL);
                assertTrue(output, output.contains("couldn't be checked against what was imported"));
                assertTrue("Receipt high-water was not applied: " + output, output.contains("NEXT_ITEM_ID=9000002"));
                assertEquals(List.of(BERA + ":2"), opens(output));
                int settingsRead = output.indexOf("[World settings] Read for world(s) [" + BERA + "]");
                assertTrue("The world settings come before the game data: " + output,
                        settingsRead >= 0 && settingsRead < output.indexOf("missing-startup-test-wz"));
                try (var db = DriverManager.getConnection(bootUrl, credentials)) {
                    assertEquals(List.of(List.of(3L)), HeroicTestDatabase.rows(db, "SELECT COUNT(*) FROM migration_history"));
                    assertEquals("rows, revisions and the state row as the live server left them", live,
                            worldSettingsRows(db));
                    assertEquals(registry, HeroicTestDatabase.rows(db, "SELECT * FROM world_registry"));
                }
            } finally {
                setup.execute("DROP DATABASE " + schema);
                Files.deleteIfExists(dbFile);
            }
        }
    }

    /** Runs the probe in its own JVM with these server.properties; a failed or hung run fails the test. */
    private static String start(Path runtime, String serverProperties, String probeMode) throws Exception {
        Files.writeString(runtime.resolve("server.properties"), serverProperties);
        Path log = Files.createTempFile(runtime, "boot-", ".log");
        String classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Duser.dir=" + runtime, "-cp", classpath, Probe.class.getName(), probeMode)
                .directory(runtime.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        assertTrue("Startup probe did not exit; inspect " + log, process.waitFor(30, TimeUnit.SECONDS));
        String output = Files.readString(log);
        assertEquals(output, 0, process.exitValue());
        return output;
    }

    /** @return the worlds the probe's start would open, as world:channels, from its {@link #OPENS} line */
    private static List<String> opens(String output) {
        String line = output.lines().filter(l -> l.startsWith(OPENS)).findFirst().orElseThrow(
                () -> new AssertionError("no " + OPENS + " line: " + output));
        String worlds = line.substring(OPENS.length());
        return worlds.isEmpty() ? List.of() : List.of(worlds.split(","));
    }

    /** Every row of the four world settings tables, revisions, times and the state row included. */
    private static List<List<List<Object>>> worldSettingsRows(Connection db) throws Exception {
        return List.of(HeroicTestDatabase.rows(db, "SELECT * FROM world_feature_bootstrap"),
                HeroicTestDatabase.rows(db, "SELECT * FROM world_feature_profiles ORDER BY world_id"),
                HeroicTestDatabase.rows(db, "SELECT * FROM world_feature_values ORDER BY world_id, name"),
                HeroicTestDatabase.rows(db, "SELECT * FROM world_feature_log ORDER BY id"));
    }

    public static class Probe {
        /** @param args "stops" for a start expected to stop before the data: it then only says how many worlds it made */
        public static void main(String[] args) {
            int status = 1;
            try {
                try {
                    Server.main(new String[0]);
                } catch (net.swordie.ms.jwzlib.WzDataException expected) {
                    if (!expected.getMessage().contains("missing-startup-test-wz")) throw expected;
                }
                if (args.length > 0 && args[0].equals(STOPS)) {
                    System.out.println("WORLDS=" + Server.getInstance().getWorlds().size());
                    status = 0;
                    return;
                }
                Item item = new Item();
                item.assignId();
                System.out.println("NEXT_ITEM_ID=" + item.getId());
                System.out.println(OPENS + Server.worldsToOpen(ServerFeatures.getWorldFeatures()).stream()
                        .map(world -> world.worldId() + ":" + world.maxChannels()).collect(Collectors.joining(",")));
                status = 0;
            } catch (Throwable failure) {
                failure.printStackTrace();
            } finally {
                // No listeners/players were started; finish this probe's data-loader workers too.
                System.exit(status);
            }
        }
    }
}
