package net.swordie.ms.world.settings;

import net.swordie.ms.EnvOverrides;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.world.registry.WorldRegistryImport;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.ms.world.settings.WorldFeatureStore.Origin;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import net.swordie.orm.migration.MigrationManager;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static net.swordie.ms.constants.ServerRates.Rate.*;
import static net.swordie.ms.mockutil.HeroicTestDatabase.rows;
import static net.swordie.ms.world.settings.WorldFeatureBootstrapIntegrationTest.*;
import static org.junit.Assert.*;

/** A brand new database (the first start sets it up, SETUP.md step 3) against an existing one that merely looks new. */
public class FreshWorldSettingsIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final File SHIPPED_WORLDS = new File("resources/world");
    private static final Set<String> BASE_RATES = Set.of(EXP.getKey(), EXP_LOW.getKey(), DROP.getKey(), MESO.getKey());

    /** The database part of a server start: Server.init's migration step, in its own JVM like a real start. */
    public static class FirstStartMigrations {
        public static void main(String[] args) {
            int status = 1;
            try {
                DatabaseManager.init();
                status = MigrationManager.start() ? 0 : 1;
            } catch (Throwable failure) {
                failure.printStackTrace();
            } finally {
                System.exit(status);
            }
        }
    }

    private Map<String, String> firstStartEnvironment() {
        Map<String, String> environment = new HashMap<>(db.serverDatabaseSettings());
        environment.put(EnvOverrides.name(EnvOverrides.PREFIX, "db.backup.beforeMigration"), "false");
        return environment;
    }

    private static List<List<Object>> otherRates(List<List<Object>> rates) {
        return rates.stream().filter(row -> !BASE_RATES.contains((String) row.get(0))).toList();
    }

    @Test
    public void firstStartOnAnEmptyDatabaseIsOneTimes() throws Exception {
        db.recreateSchema();
        HeroicTestDatabase.runJava(FirstStartMigrations.class, firstStartEnvironment());

        long recorded = db.scalar("SELECT COUNT(*) FROM migration_history");
        Map<Integer, Profile> profiles;
        try (Connection con = transaction(db)) {
            assertEquals(1, count(con, "SELECT COUNT(*) FROM migration_history WHERE script_name = '"
                    + UPGRADE_MIGRATION.getName() + "'"));
            assertEquals("a new database imports the world files at its first start, as an existing one does", 1,
                    count(con, "SELECT COUNT(*) FROM migration_history WHERE script_name = '"
                            + WorldRegistryImport.MIGRATION + "'"));

            Map<ServerRates.Rate, Double> rates = ServerRates.readSaved(con);
            assertEquals(1D, rates.get(EXP), 0D);
            assertEquals(1D, rates.get(EXP_LOW), 0D);
            assertEquals(1D, rates.get(DROP), 0D);
            assertEquals(1D, rates.get(MESO), 0D);
            List<List<Object>> seededRates = readRateRows(con);
            assertEquals(List.of(List.of("FRESH", false)), readInstallState(con));
            assertEquals("a new database starts on UTC", List.of(List.of("reset_time_zone", "UTC")),
                    rows(con, "SELECT name, value FROM server_features WHERE name = 'reset_time_zone'"));
            assertFalse(WorldRegistryStore.importCompleted(con));
            assertEquals(0, count(con, "SELECT COUNT(*) FROM " + WorldRegistryStore.TABLE));

            assertTrue(WorldRegistryImport.run(HeroicTestDatabase.callerTransaction(con), SHIPPED_WORLDS));
            WorldInventory.Snapshot inventory = WorldInventory.read(con);
            // Quanah ships open next to Challenger since 0ae2cdc80
            assertEquals("a new server opens Challenger and Quanah, as shipped",
                    Set.of(WorldId.Challenger.getVal(), WorldId.Quanah.getVal()), inventory.enabledIds());
            profiles = WorldFeatureBootstrap.initialize(HeroicTestDatabase.callerTransaction(con), inventory, null);
            con.commit();

            Map<Feature, Object> gmsWorldValues = worldScope(Preset.GMS_LIKE.getValues());
            Map<Feature, Object> heroicWorldValues = worldScope(Preset.HEROIC.getValues());
            assertEquals(inventory.worldIds(), profiles.keySet());
            assertEquals(gmsWorldValues, profiles.get(1).saved().values());
            assertEquals(heroicWorldValues, profiles.get(45).saved().values());
            Map<Feature, Object> challengerValues = new EnumMap<>(heroicWorldValues);
            challengerValues.put(Feature.CHALLENGER_WORLD, true);
            challengerValues.put(Feature.STORY_SKIP, true); // a new Challenger World offers the story skip since 2395400ed
            assertEquals("Challenger is a Challenger World on the Heroic rules", challengerValues,
                    profiles.get(WorldId.Challenger.getVal()).saved().values());
            for (Profile profile : profiles.values()) {
                assertEquals(Origin.TYPE_PRESET, profile.origin());
                assertEquals(profile.saved(), profile.defaults());
            }
            assertEquals(Preset.HEROIC, profiles.get(WorldId.Kronos.getVal()).initialPreset());
            assertEquals(Preset.GMS_LIKE, profiles.get(1).initialPreset());
            assertEquals(List.of(List.of("FRESH", true)), readInstallState(con));
            assertEquals("the other rates keep their seeds", otherRates(seededRates), otherRates(readRateRows(con)));
        }

        assertTrue("the upgrade migration again", DatabaseManager.executeFile(UPGRADE_MIGRATION));
        HeroicTestDatabase.runJava(FirstStartMigrations.class, firstStartEnvironment());
        try (Connection con = transaction(db)) {
            assertEquals(recorded, count(con, "SELECT COUNT(*) FROM migration_history"));
            assertEquals(List.of(List.of("FRESH", true)), readInstallState(con));
            assertFalse(WorldRegistryImport.run(HeroicTestDatabase.callerTransaction(con), SHIPPED_WORLDS));
            Map<Integer, Profile> later = WorldFeatureBootstrap.initialize(HeroicTestDatabase.callerTransaction(con),
                    WorldInventory.read(con), Preset.CASUAL);
            con.commit();
            assertEquals(profiles, later);
            assertEquals(1D, ServerRates.readSaved(con).get(EXP), 0D);
        }
    }

    @Test
    public void emptyLegacyIsNotFresh() throws Exception {
        File worlds = folder.newFolder("world");
        configure(worlds, "Bera.properties", "world.enabled=true", "world.id=Bera", "world.maxChannels=2");
        configure(worlds, "Kronos.properties", "world.enabled=false", "world.id=Kronos", "world.type=heroic",
                "world.maxChannels=2");
        Map<Feature, Object> enumDefaults = worldScope(ServerFeatures.defaults());
        for (boolean legacyRowWritten : List.of(true, false)) {
            String label = legacyRowWritten ? "with V273's row" : "without a row";
            clearWorldFeatures(db);
            if (!legacyRowWritten) {
                db.sql("DELETE FROM world_feature_bootstrap");
            }
            try (Connection con = transaction(db)) {
                noCharactersOrAccounts(con);
                try (Statement s = con.createStatement()) {
                    s.execute("DELETE FROM server_features");
                }
                List<List<Object>> beforeRates = readRateRows(con);

                Map<Integer, Profile> profiles = WorldFeatureBootstrap.initialize(
                        HeroicTestDatabase.callerTransaction(con), SettingsRouteFixture.inventory(con, worlds), null);

                assertEquals(label, Set.of(1, WorldId.Kronos.getVal()), profiles.keySet());
                for (Profile profile : profiles.values()) {
                    assertEquals(label, Origin.LEGACY, profile.origin());
                    assertEquals(label, enumDefaults, profile.saved().values());
                    assertEquals(label, enumDefaults, profile.defaults().values());
                }
                assertNotEquals(label, worldScope(Preset.GMS_LIKE.getValues()), profiles.get(1).saved().values());
                assertNotEquals(label, worldScope(Preset.HEROIC.getValues()),
                        profiles.get(WorldId.Kronos.getVal()).saved().values());
                assertEquals(label, beforeRates, readRateRows(con));
                assertEquals(label, List.of(List.of("LEGACY", true)), readInstallState(con));
                assertEquals(label, "America/Los_Angeles", ServerFeatures.resolve(null, ServerFeatures.readRaw(con), new ArrayList<>())
                        .get(Feature.RESET_TIME_ZONE));
                con.rollback();
            }
        }
        clearWorldFeatures(db);
    }
}
