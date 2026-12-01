package net.swordie.ms.world.events;

import net.swordie.ms.EnvOverrides;
import net.swordie.ms.client.character.challenger.ChallengerPassStore;
import net.swordie.ms.client.character.events.BurningExpressStore;
import net.swordie.ms.client.character.events.ShinePassStore;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.settings.FreshWorldSettingsIntegrationTest.FirstStartMigrations;
import net.swordie.orm.migration.MigrationManager;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static net.swordie.ms.mockutil.HeroicTestDatabase.rows;
import static org.junit.Assert.*;

/**
 * The scheduled event runs' tables are V321-V332. A fresh install reaches V332 with every table, and a database that
 * 271.5 made (the same tables, recorded at V1000-V1009) runs V321-V332 over them without losing a row: each file only
 * makes what is missing. Each start is its own JVM, as a real start is.
 */
public class BurningEventsUpgradeAcceptanceTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int FIRST_EVENT_MIGRATION = 321;
    private static final int LAST_EVENT_MIGRATION = 332;
    /** the newest file 271.5 had under its own number */
    private static final int LAST_271_5_FILE = 330;
    private static final int FIRST_271_5_MIGRATION = 1000;
    private static final String EVENT_TABLES = "burning\\_event\\_%";
    private static final String WINTER_TABLE = "winter_countdown_accounts";
    /**
     * V321 five, V322-V324 one each, V325 two, V326 four; V327 adds keys only; V328 one; V330 one; V331 keys only;
     * V332 (Winter rewards) is not a burning_event table. Later migrations (V359+) add additional burning_event_* tables.
     */
    private static final List<String> CORE_EVENT_TABLES = List.of(
            "burning_event_runs",
            "burning_event_run_worlds",
            "burning_event_run_tracks",
            "burning_event_enrollments",
            "burning_event_claims",
            "burning_event_recipients",
            "burning_event_tera_missions",
            "burning_event_tera_grants",
            "burning_event_item_progress",
            "burning_event_item_bindings",
            "burning_event_item_boss_proofs",
            "burning_event_item_crest_weeks",
            "burning_event_item_stage_claims",
            "burning_event_item_keys",
            "burning_event_run_overrides",
            "burning_event_default_runs");
    private static final long RUN_START_MS = 1_800_000_000_000L;

    @After
    public void leaveAFreshlyMigratedSchema() throws Exception {
        // the other database tests expect every migration: whatever this test reached, end on a fresh install
        db.recreateSchema();
        start(Path.of(System.getProperty("user.dir")));
    }

    @Test
    public void aFreshInstallReachesV332WithEveryEventTable() throws Exception {
        db.recreateSchema();

        start(Path.of(System.getProperty("user.dir")));

        for (int version = FIRST_EVENT_MIGRATION; version <= LAST_EVENT_MIGRATION; version++) {
            assertEquals("V" + version + " ran once", 1, db.scalar("SELECT COUNT(*) FROM "
                    + MigrationManager.MIGRATION_HISTORY_TABLE_NAME + " WHERE version = " + version));
        }
        assertEquals("no 271.5 row on a fresh install", 0, db.scalar("SELECT COUNT(*) FROM "
                + MigrationManager.MIGRATION_HISTORY_TABLE_NAME + " WHERE version >= " + FIRST_271_5_MIGRATION));
        assertEventTablesExist();
        assertEquals("no run, claim or designation appears by itself", 0, db.scalar("SELECT COUNT(*) FROM "
                + "burning_event_runs"));
    }

    @Test
    public void aDatabaseHoldingThe271_5TablesAndV1000RowsKeepsItsRows() throws Exception {
        List<String> files = eventFiles(LAST_271_5_FILE);
        assertEquals(LAST_271_5_FILE - FIRST_EVENT_MIGRATION + 1, files.size());
        db.recreateSchema();
        start(buildBefore(FIRST_EVENT_MIGRATION));
        assertEquals("v272 before the event tables has none", List.of(), eventTables());
        db.migrate(files.toArray(String[]::new));
        for (int i = 0; i < files.size(); i++) {
            String name = files.get(i);
            db.sql("INSERT INTO " + MigrationManager.MIGRATION_HISTORY_TABLE_NAME + " (version, script_name, "
                    + "executed_at) VALUES (" + (FIRST_271_5_MIGRATION + i) + ", 'V" + (FIRST_271_5_MIGRATION + i) + "_"
                    + name.substring(name.indexOf('_') + 1) + "', NOW())");
        }
        db.sql("INSERT INTO burning_event_runs (name, profile_id, starts_at_ms, ends_at_ms, claims_end_at_ms, "
                + "equipment_expires_at_ms, phase_recorded_at_ms, created_at_ms, updated_at_ms) VALUES ('271.5 run', "
                + "'v271_burning_events_2026', " + RUN_START_MS + ", " + (RUN_START_MS + 1) + ", "
                + (RUN_START_MS + 2) + ", " + (RUN_START_MS + 3) + ", " + RUN_START_MS + ", " + RUN_START_MS + ", "
                + RUN_START_MS + ")");
        db.sql("INSERT INTO burning_event_run_worlds (run_id, world_id) SELECT id, 1 FROM burning_event_runs");
        Map<String, List<List<Object>>> before = eventRows();
        assertEquals(1, before.get("burning_event_runs").size());

        start(Path.of(System.getProperty("user.dir")));

        List<String> all = eventFiles(LAST_EVENT_MIGRATION);
        List<List<Object>> history = history(FIRST_EVENT_MIGRATION).stream()
                .filter(row -> ((Number) row.get(0)).longValue() < FIRST_271_5_MIGRATION).toList();
        assertEquals("every event file ran once over the 271.5 tables", all.size(), history.size());
        for (int i = 0; i < all.size(); i++) {
            assertEquals(all.get(i), history.get(i).get(1));
            assertEquals((long) FIRST_EVENT_MIGRATION + i, ((Number) history.get(i).get(0)).longValue());
        }
        assertEquals("the rows come through unchanged", before, eventRows());
        assertEventTablesExist();

        long recorded = db.scalar("SELECT COUNT(*) FROM " + MigrationManager.MIGRATION_HISTORY_TABLE_NAME);
        start(Path.of(System.getProperty("user.dir")));
        assertEquals("a second start runs nothing", recorded,
                db.scalar("SELECT COUNT(*) FROM " + MigrationManager.MIGRATION_HISTORY_TABLE_NAME));
    }

    /** @return the event files' names through that version, V321 first */
    private static List<String> eventFiles(int last) throws IOException {
        try (Stream<Path> list = Files.list(Path.of("sql", "migration"))) {
            return list.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".sql"))
                    .filter(n -> version(n) >= FIRST_EVENT_MIGRATION && version(n) <= last)
                    .sorted((a, b) -> Integer.compare(version(a), version(b))).toList();
        }
    }

    /** A server folder whose own sql/migration holds only the files below the given version. */
    private Path buildBefore(int below) throws IOException {
        Path release = folder.newFolder("before-event-tables").toPath();
        copy(Path.of("sql", "init"), release.resolve("sql").resolve("init"));
        Path migrations = Files.createDirectories(release.resolve("sql").resolve("migration"));
        try (Stream<Path> files = Files.list(Path.of("sql", "migration"))) {
            for (Path file : files.toList()) {
                if (version(file.getFileName().toString()) < below) {
                    Files.copy(file, migrations.resolve(file.getFileName()));
                }
            }
        }
        Path resources = Files.createDirectories(release.resolve("resources"));
        Files.copy(Path.of("resources", "server.defaults.properties"), resources.resolve("server.defaults.properties"));
        return release;
    }

    /** A server start's database step (migrations, and sql/init on an empty schema) in its own JVM, in that folder. */
    private void start(Path directory) throws IOException, InterruptedException {
        Map<String, String> environment = new HashMap<>(db.serverDatabaseSettings());
        environment.put(EnvOverrides.name(EnvOverrides.PREFIX, "db.backup.beforeMigration"), "false");
        HeroicTestDatabase.runJava(directory, FirstStartMigrations.class, environment);
    }

    private List<List<Object>> history(int fromVersion) throws SQLException {
        try (Connection con = db.open()) {
            return rows(con, "SELECT version, script_name FROM " + MigrationManager.MIGRATION_HISTORY_TABLE_NAME
                    + " WHERE version >= " + fromVersion + " ORDER BY version");
        }
    }

    private List<String> eventTables() throws SQLException {
        try (Connection con = db.open()) {
            return rows(con, "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND "
                    + "TABLE_NAME LIKE '" + EVENT_TABLES + "' ORDER BY TABLE_NAME").stream()
                    .map(row -> (String) row.get(0)).toList();
        }
    }

    private void assertEventTablesExist() throws SQLException {
        List<String> present = eventTables();
        for (String table : CORE_EVENT_TABLES) {
            assertTrue("Missing V321-V332 event table: " + table, present.contains(table));
        }
        assertTrue("Missing Challenger Pass table: " + ChallengerPassStore.TABLE,
                present.contains(ChallengerPassStore.TABLE));
        assertTrue("Missing Burning Express table: " + BurningExpressStore.TABLE,
                present.contains(BurningExpressStore.TABLE));
        assertTrue("Missing Shine Pass table: " + ShinePassStore.TABLE,
                present.contains(ShinePassStore.TABLE));
        assertEquals(1, tableCount(WINTER_TABLE));
    }

    private long tableCount(String table) throws SQLException {
        return db.scalar("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND "
                + "TABLE_NAME = '" + table + "'");
    }

    private Map<String, List<List<Object>>> eventRows() throws SQLException {
        Map<String, List<List<Object>>> res = new LinkedHashMap<>();
        try (Connection con = db.open()) {
            for (String table : eventTables()) {
                res.put(table, rows(con, "SELECT * FROM " + table));
            }
        }
        return res;
    }

    private static void copy(Path from, Path to) throws IOException {
        Files.createDirectories(to);
        try (Stream<Path> files = Files.list(from)) {
            for (Path file : files.toList()) {
                Files.copy(file, to.resolve(file.getFileName()));
            }
        }
    }

    /** @return the version a migration file's name starts with (322 for V322_...), or -1 */
    private static int version(String script) {
        int end = script.indexOf('_');
        if (!script.startsWith("V") || end < 2) {
            return -1;
        }
        try {
            return Integer.parseInt(script.substring(1, end));
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
