package net.swordie.ms.world.settings;

import net.swordie.ms.constants.FeatureDates;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.settings.WorldFeatureStore.SettingRefusedException;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.sql.Connection;
import java.util.Map;

import static net.swordie.ms.world.settings.WorldFeatureBootstrapIntegrationTest.transaction;
import static org.junit.Assert.*;

/**
 * The Winter Countdown keys came back after a release without them: a world_feature_values row left from before is
 * read as it was, and a save that breaks the dates' order is refused.
 */
public class WinterSettingsRestoredIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int WORLD = WorldFeatureSaveIntegrationTest.BERA;
    private static final int SAVED_PRICE = 4321;
    private File worlds;

    @Before
    public void savedWorlds() throws Exception {
        worlds = WorldFeatureSaveIntegrationTest.prepareWorlds(db, folder);
    }

    @After
    public void restoreDatabase() throws Exception {
        WorldFeatureSaveIntegrationTest.clearWorlds(db);
    }

    @Test
    public void restoredKeysKeepSavedValues() throws Exception {
        db.sql("UPDATE world_feature_values SET saved_value = '" + SAVED_PRICE + "' WHERE world_id = " + WORLD
                + " AND name = '" + Feature.WINTER_PASS_PRICE.getKey() + "'");

        WorldFeatureSaveIntegrationTest.startServer(db, worlds);

        assertEquals("the row a start finds is read back unchanged", SAVED_PRICE,
                WorldFeatureSaveIntegrationTest.read(db, WORLD).saved().getInt(Feature.WINTER_PASS_PRICE));
    }

    @Test
    public void everyWorldHasARowForEveryWinterKey() throws Exception {
        for (Feature f : new Feature[]{Feature.WINTER_COUNTDOWN, Feature.WINTER_START, Feature.WINTER_DDAY,
                Feature.WINTER_END, Feature.WINTER_PASS_PRICE, Feature.WINTER_KILLS_PER_FILL,
                Feature.WINTER_FILLS_PER_WEEK}) {
            assertNotNull(f.getKey(), WorldFeatureSaveIntegrationTest.read(db, WORLD).saved().get(f));
        }
    }

    @Test
    public void datesThatBreakTheOrderAreRefusedAndNothingIsWritten() throws Exception {
        long revision = WorldFeatureSaveIntegrationTest.read(db, WORLD).revision();
        try (Connection con = transaction(db)) {
            SettingRefusedException refused = assertThrows(SettingRefusedException.class,
                    () -> WorldFeatureStore.save(con, WORLD, revision, Map.of(Feature.WINTER_END, 20261101), "admin"));
            assertEquals(Feature.WINTER_END, refused.getFeature());
            con.rollback();
        }
        assertEquals(FeatureDates.WINTER_CLIENT_END,
                WorldFeatureSaveIntegrationTest.read(db, WORLD).saved().getInt(Feature.WINTER_END));
        assertEquals(revision, WorldFeatureSaveIntegrationTest.read(db, WORLD).revision());
    }
}
