package net.swordie.ms.handlers;

import net.swordie.ms.EnvOverrides;
import net.swordie.ms.Server;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.registry.WorldRecord;
import net.swordie.ms.world.registry.WorldRegistryService;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.ms.world.settings.WorldFeatureService;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import static org.junit.Assert.*;

/** A world's first character is recorded in the registry, on a test server sharing the live database too. */
public class CharacterMadeRecordIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final int WORLD = WorldId.Challenger.getVal();
    private static final String READ_MOSTLY = "READ_MOSTLY=";
    private static final String DATABASE_URL = "url";
    private static final String DATABASE_USER = "username";
    private static final String DATABASE_PASSWORD = "password";

    @Before
    @After
    public void emptyRegistry() throws Exception {
        SettingsRouteFixture.clearWorldRegistry(db);
    }

    @Test
    public void aTestServerSharingTheLiveDatabaseRecordsTheFirstCharacter() throws Exception {
        try (Connection con = SettingsRouteFixture.transaction(db.open())) {
            WorldRegistryStore.insert(con, new WorldRecord(WORLD, "Challenger-Heroic", WorldType.Reboot, 1, true,
                    Instant.now(), false, null, false, false, 0), "tester");
            con.commit();
        }
        Map<String, String> environment = new HashMap<>(db.serverDatabaseSettings());
        environment.put(EnvOverrides.name(EnvOverrides.PREFIX, "test.readMostly"), Boolean.TRUE.toString());

        String printed = HeroicTestDatabase.runJava(TestServer.class, environment, String.valueOf(WORLD));

        assertTrue(printed, printed.contains(READ_MOSTLY + true));
        try (Connection con = db.open()) {
            assertTrue(WorldRegistryStore.read(con, WORLD).hadCharacter());
        }
    }

    /** A test.readMostly server's character creation records the character on the given world. */
    public static class TestServer {
        public static void main(String[] args) throws Exception {
            int worldId = Integer.parseInt(args[0]);
            Properties credentials = new Properties();
            credentials.setProperty("user", EnvOverrides.get(EnvOverrides.DB_PREFIX, DATABASE_USER));
            credentials.setProperty("password", EnvOverrides.get(EnvOverrides.DB_PREFIX, DATABASE_PASSWORD));
            credentials.setProperty("allowPublicKeyRetrieval", "true");
            credentials.setProperty("useSSL", "false");
            String url = EnvOverrides.get(EnvOverrides.DB_PREFIX, DATABASE_URL);
            WorldFeatureService.Connections connections = () -> DriverManager.getConnection(url, credentials);
            // the Kotlin field is `registry` (it can't be `worldRegistry`: that would clash with getWorldRegistry())
            Field registry = Server.class.getDeclaredField("registry");
            registry.setAccessible(true);
            registry.set(Server.getInstance(), new WorldRegistryService(connections,
                    new WorldFeatureService(connections), id -> true));
            LoginHandler.recordCharacterMade(null, worldId);
            System.out.println(READ_MOSTLY + Server.TEST_READ_MOSTLY);
            System.exit(0);
        }
    }
}
