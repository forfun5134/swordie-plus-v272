package net.swordie.orm.migration;

import net.swordie.ms.EnvOverrides;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.settings.FreshWorldSettingsIntegrationTest.FirstStartMigrations;
import org.junit.Rule;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import static net.swordie.ms.mockutil.HeroicTestDatabase.rows;
import static org.junit.Assert.*;

/** The server's first start on an empty database, and on none at all (SETUP.md step 3). */
public class DatabaseSetupIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private Map<String, String> start() {
        Map<String, String> environment = new HashMap<>(db.serverDatabaseSettings());
        environment.put(EnvOverrides.name(EnvOverrides.PREFIX, "db.backup.beforeMigration"), "false");
        return environment;
    }

    private static TreeMap<Integer, String> migrationFiles() throws Exception {
        TreeMap<Integer, String> files = new TreeMap<>();
        try (Stream<Path> list = Files.list(Path.of("sql", "migration"))) {
            list.map(f -> f.getFileName().toString()).filter(n -> n.matches("V\\d+_.+\\.sql"))
                    .forEach(n -> files.put(Integer.parseInt(n.substring(1, n.indexOf('_'))), n));
        }
        return files;
    }

    private void assertSetUp() throws Exception {
        TreeMap<Integer, String> files = migrationFiles();
        try (Connection con = db.open()) {
            Map<Integer, String> recorded = new TreeMap<>();
            for (List<Object> row : rows(con, "SELECT version, script_name FROM migration_history")) {
                assertNull("recorded once: " + row, recorded.put((Integer) row.get(0), (String) row.get(1)));
            }
            int oldest = recorded.keySet().iterator().next();
            assertEquals("every migration from the baseline's oldest on is recorded",
                    files.tailMap(oldest), recorded);
            assertEquals(List.of(List.of("FRESH", false)),
                    rows(con, "SELECT install_origin, completed FROM world_feature_bootstrap"));
            assertEquals(List.of(List.of("admin")), rows(con, "SELECT name FROM users"));
        }
    }

    @Test
    public void anEmptyDatabaseIsSetUpOnceThenLeftAlone() throws Exception {
        db.recreateSchema();
        HeroicTestDatabase.runJava(FirstStartMigrations.class, start());
        assertSetUp();

        db.sql("UPDATE users SET name = 'renamed' WHERE id = 1");
        long tables = db.scalar("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE()");
        HeroicTestDatabase.runJava(FirstStartMigrations.class, start());
        assertEquals("a database with tables is never set up again", 1,
                db.scalar("SELECT COUNT(*) FROM users WHERE name = 'renamed'"));
        assertEquals(tables,
                db.scalar("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE()"));
    }

    @Test
    public void aMissingDatabaseIsMadeThenSetUp() throws Exception {
        db.dropSchema();
        HeroicTestDatabase.runJava(FirstStartMigrations.class, start());
        assertSetUp();
    }
}
