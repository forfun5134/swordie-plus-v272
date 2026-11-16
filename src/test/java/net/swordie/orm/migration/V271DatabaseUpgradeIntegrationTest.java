package net.swordie.orm.migration;

import net.swordie.ms.EnvOverrides;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.settings.FreshWorldSettingsIntegrationTest.FirstStartMigrations;
import org.junit.Rule;
import org.junit.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

import static net.swordie.ms.mockutil.HeroicTestDatabase.rows;
import static org.junit.Assert.*;

/**
 * A v271.5 database started by v272 (in place, or copied over as docs/transfer-from-271.html does) ends with the same
 * tables, columns, keys and indexes as a brand new v272 database, whatever v271.5 migration it stopped at, on either
 * of its lines (below V1000 and from V1000).
 */
public class V271DatabaseUpgradeIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    /**
     * A fresh v271.5 install: the v271.5 tree's sql/init/swordie271.sql at its V294_Meso_Market, gzipped. Its
     * migrations from V287 on have other numbers and names than v272's.
     */
    private static final Path V271_AT_V294 = Path.of("src", "test", "resources", "upgrade", "v271-at-V294.sql.gz");
    /** Tables only v271.5 has; v272 leaves them, and their rows, alone. */
    private static final Set<String> V271_ONLY_TABLES = Set.of("meso_market_orders", "meso_market_trades");
    /** The first v272 migration a v271.5 database records under another name. */
    private static final int FIRST_DIVERGED = 287;
    /** The files an older v272 server ran on a v271.5 database at V294: everything above its newest number. */
    private static final int OLD_RUNNER_FIRST = 295;
    private static final int OLD_RUNNER_LAST = 299;
    /**
     * v271.5's own line from V1000 (the burning events, Winter Countdown). Those v272 has run here as v272 runs them;
     * the others are only recorded, as the tables they make are v271.5's alone until v272 has the file.
     */
    private static final List<String> V271_SIDE_LINE = List.of("V1000_Burning_Event_Runs.sql",
            "V1001_Burning_Event_Recipients.sql", "V1002_Burning_Event_Tera_Missions.sql",
            "V1003_Burning_Event_Tera_Grants.sql", "V1004_Burning_Event_Item_Equipment.sql",
            "V1005_Burning_Event_Item_Missions.sql", "V1006_Burning_Event_Tera_Login_Keys.sql",
            "V1007_Burning_Event_Run_Overrides.sql", "V1008_Winter_Countdown_Accounts.sql");

    private static Map<String, String> freshSchema;

    private Map<String, String> start() {
        Map<String, String> environment = new HashMap<>(db.serverDatabaseSettings());
        environment.put(EnvOverrides.name(EnvOverrides.PREFIX, "db.backup.beforeMigration"), "false");
        return environment;
    }

    private Map<String, String> fresh() throws Exception {
        if (freshSchema == null) {
            db.recreateSchema();
            HeroicTestDatabase.runJava(FirstStartMigrations.class, start());
            freshSchema = schema();
        }
        return freshSchema;
    }

    private void loadV271() throws Exception {
        db.recreateSchema();
        try (InputStream in = new GZIPInputStream(Files.newInputStream(V271_AT_V294))) {
            db.runScript(V271_AT_V294.getFileName().toString(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        assertEquals(294, db.scalar("SELECT MAX(version) FROM migration_history"));
    }

    private static List<String> migrationFiles() throws Exception {
        try (Stream<Path> list = Files.list(Path.of("sql", "migration"))) {
            return list.map(f -> f.getFileName().toString()).filter(n -> n.matches("V\\d+_.+\\.sql")).sorted().toList();
        }
    }

    private static int version(String file) {
        return Integer.parseInt(file.substring(1, file.indexOf('_')));
    }

    /** Every column, index and foreign key of the database, keyed by table, so two databases compare as maps. */
    private Map<String, String> schema() throws Exception {
        Map<String, String> schema = new TreeMap<>();
        try (Connection con = db.open()) {
            for (List<Object> r : rows(con, "SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, "
                    + "EXTRA FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE()")) {
                schema.put(r.get(0) + " column " + r.get(1), r.get(2) + " null=" + r.get(3) + " default=" + r.get(4)
                        + " " + r.get(5));
            }
            for (List<Object> r : rows(con, "SELECT TABLE_NAME, INDEX_NAME, NON_UNIQUE, GROUP_CONCAT(COLUMN_NAME ORDER "
                    + "BY SEQ_IN_INDEX) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() "
                    + "GROUP BY TABLE_NAME, INDEX_NAME, NON_UNIQUE")) {
                schema.put(r.get(0) + " index " + r.get(1), "nonunique=" + r.get(2) + " (" + r.get(3) + ")");
            }
            for (List<Object> r : rows(con, "SELECT TABLE_NAME, CONSTRAINT_NAME, REFERENCED_TABLE_NAME, "
                    + "GROUP_CONCAT(COLUMN_NAME ORDER BY ORDINAL_POSITION), GROUP_CONCAT(REFERENCED_COLUMN_NAME ORDER BY "
                    + "ORDINAL_POSITION) FROM information_schema.KEY_COLUMN_USAGE WHERE TABLE_SCHEMA = DATABASE() "
                    + "AND REFERENCED_TABLE_NAME IS NOT NULL GROUP BY TABLE_NAME, CONSTRAINT_NAME, REFERENCED_TABLE_NAME")) {
                schema.put(r.get(0) + " foreign key " + r.get(1), "(" + r.get(3) + ") -> " + r.get(2) + "(" + r.get(4) + ")");
            }
        }
        return schema;
    }

    private static Set<String> tables(Map<String, String> schema) {
        return schema.keySet().stream().map(k -> k.substring(0, k.indexOf(' '))).collect(Collectors.toCollection(TreeSet::new));
    }

    private static List<String> differences(Map<String, String> expected, Map<String, String> actual) {
        List<String> out = new ArrayList<>();
        for (var e : expected.entrySet()) {
            String got = actual.get(e.getKey());
            if (!e.getValue().equals(got)) {
                out.add(e.getKey() + ": v272 " + e.getValue() + ", upgraded " + got);
            }
        }
        actual.keySet().stream().filter(k -> !expected.containsKey(k)).forEach(k -> out.add(k + ": only upgraded"));
        return out;
    }

    /** Starts v272 on the database and checks it came out as a fresh v272 database, plus the v271.5-only tables. */
    private void assertUpgradedLikeFresh() throws Exception {
        HeroicTestDatabase.runJava(FirstStartMigrations.class, start());
        Map<String, String> upgraded = schema();
        Set<String> freshTables = tables(fresh());
        assertEquals(V271_ONLY_TABLES, tables(upgraded).stream().filter(t -> !freshTables.contains(t))
                .collect(Collectors.toSet()));
        upgraded.keySet().removeIf(k -> V271_ONLY_TABLES.contains(k.substring(0, k.indexOf(' '))));
        assertEquals(List.of(), differences(fresh(), upgraded));
    }

    /** Each v272 file from the divergence on ran under its own name, the ones v271.5 ran under another one too. */
    private void assertEveryV272FileRan() throws Exception {
        Set<String> recorded;
        try (Connection con = db.open()) {
            recorded = rows(con, "SELECT script_name FROM migration_history").stream()
                    .map(r -> (String) r.get(0)).collect(Collectors.toSet());
        }
        List<String> missing = migrationFiles().stream().filter(f -> version(f) >= FIRST_DIVERGED)
                .filter(f -> !recorded.contains(f)).toList();
        assertEquals("every v272 migration from the divergence on ran", List.of(), missing);
    }

    @Test
    public void aV271DatabaseAtItsNewestMigrationComesOutAsV272() throws Exception {
        Map<String, String> expected = fresh();
        loadV271();
        assertNotEquals(expected, schema());
        assertUpgradedLikeFresh();
        assertEveryV272FileRan();
    }

    @Test
    public void aV271DatabaseWithItsOwnV1000LineComesOutAsV272() throws Exception {
        fresh();
        loadV271();
        List<String> ours = migrationFiles();
        for (String file : V271_SIDE_LINE) {
            if (ours.contains(file)) {
                db.runScripts(List.of(Path.of("sql", "migration", file)));
            }
            db.sql("INSERT INTO migration_history (version, script_name, executed_at) VALUES (" + version(file) + ", '"
                    + file + "', NOW())");
        }
        assertUpgradedLikeFresh();
        assertEveryV272FileRan();
    }

    @Test
    public void aV271DatabaseAnOlderV272AlreadyStartedOnGetsWhatItSkipped() throws Exception {
        fresh();
        loadV271();
        for (String file : migrationFiles()) {
            int version = version(file);
            if (version >= OLD_RUNNER_FIRST && version <= OLD_RUNNER_LAST) {
                db.runScripts(List.of(Path.of("sql", "migration", file)));
                db.sql("INSERT INTO migration_history (version, script_name, executed_at) VALUES (" + version + ", '"
                        + file + "', NOW())");
            }
        }
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() "
                + "AND TABLE_NAME = 'items' AND COLUMN_NAME = 'jeweloptions'"));
        assertUpgradedLikeFresh();
    }
}
