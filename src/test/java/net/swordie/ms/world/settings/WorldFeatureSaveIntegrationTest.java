package net.swordie.ms.world.settings;

import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import net.swordie.ms.world.settings.WorldFeatureStore.StaleRevisionException;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;

import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static net.swordie.ms.mockutil.HeroicTestDatabase.rows;
import static net.swordie.ms.world.settings.WorldFeatureBootstrapIntegrationTest.*;
import static org.junit.Assert.*;

/** Saving one world's settings: one revision and one history row per changed setting, or nothing at all. */
public class WorldFeatureSaveIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    static final int BERA = WorldId.Bera.getVal();
    static final int KRONOS = WorldId.Kronos.getVal();
    static final int AURORA = WorldId.Aurora.getVal();
    /** A world only an account is in: its file is gone. */
    static final int RETAINED = WorldId.Kradia.getVal();
    public static final int FIXTURE_ACCOUNT = 2_000_000_200;
    public static final int FIXTURE_CHARACTER = 2_000_000_200;
    static final String ACTOR = "admin";
    static final Feature LIVE = MOB_SPAWN_RATE;
    static final Feature RESTART = CUSTOM_EXP_CURVE;

    private File worlds;

    @Before
    public void savedWorlds() throws Exception {
        worlds = prepareWorlds(db, folder);
    }

    @After
    public void restoreDatabase() throws Exception {
        clearWorlds(db);
    }

    /**
     * A fresh install's profiles: Bera (Interactive) and Kronos (Heroic) enabled, Aurora disabled, and a retained
     * profile for an account whose world file is gone.
     *
     * @return the world files' folder
     */
    public static File prepareWorlds(HeroicTestDatabase db, TemporaryFolder folder) throws Exception {
        clearWorlds(db);
        db.sql("UPDATE world_feature_bootstrap SET install_origin = '"
                + WorldFeatureBootstrap.InstallOrigin.FRESH.name() + "'");
        db.sql("INSERT INTO accounts (id, worldid) VALUES (" + FIXTURE_ACCOUNT + ", " + RETAINED + ")");
        File worlds = folder.newFolder("world");
        configure(worlds, "Bera.properties", "world.enabled=true", "world.id=Bera", "world.name=Bera",
                "world.maxChannels=2");
        configure(worlds, "Kronos.properties", "world.enabled=true", "world.id=Kronos", "world.name=Kronos",
                "world.type=heroic", "world.maxChannels=2");
        configure(worlds, "Aurora.properties", "world.enabled=false", "world.id=Aurora", "world.name=Aurora",
                "world.maxChannels=2");
        startServer(db, worlds);
        return worlds;
    }

    public static void clearWorlds(HeroicTestDatabase db) throws Exception {
        clearWorldFeatures(db);
        db.sql("SET FOREIGN_KEY_CHECKS = 0",
                "DELETE FROM characters WHERE id BETWEEN " + FIXTURE_CHARACTER + " AND " + (FIXTURE_CHARACTER + 99),
                "DELETE FROM avatardata WHERE id BETWEEN " + FIXTURE_CHARACTER + " AND " + (FIXTURE_CHARACTER + 99),
                "DELETE FROM characterstats WHERE id BETWEEN " + FIXTURE_CHARACTER + " AND "
                        + (FIXTURE_CHARACTER + 99),
                "DELETE FROM accounts WHERE id BETWEEN " + FIXTURE_ACCOUNT + " AND " + (FIXTURE_ACCOUNT + 99),
                "SET FOREIGN_KEY_CHECKS = 1");
    }

    /** The settings part of a server start: every world gets or keeps its profile, committed. */
    public static Map<Integer, Profile> startServer(HeroicTestDatabase db, File worlds) throws Exception {
        try (Connection con = transaction(db)) {
            WorldInventory.Snapshot inventory = SettingsRouteFixture.inventory(con, worlds);
            Map<Integer, Profile> profiles = WorldFeatureBootstrap.initialize(
                    HeroicTestDatabase.callerTransaction(con), inventory, null);
            con.commit();
            return profiles;
        }
    }

    /** @return the ids of the enabled world files, the worlds a start runs */
    public static Set<Integer> enabledIds(HeroicTestDatabase db, File worlds) throws Exception {
        Set<Integer> enabled = new TreeSet<>();
        for (WorldConfig.Descriptor world : SettingsRouteFixture.inventory(db, worlds).configured().values()) {
            if (world.enabled()) {
                enabled.add(world.worldId());
            }
        }
        return enabled;
    }

    static Profile read(HeroicTestDatabase db, int worldId) throws SQLException {
        try (Connection con = db.open()) {
            return WorldFeatureStore.read(con, worldId);
        }
    }

    /** Every profile, value and history row of every world, exactly as stored. */
    static List<List<Object>> worldRows(HeroicTestDatabase db) throws SQLException {
        try (Connection con = db.open()) {
            List<List<Object>> all = new ArrayList<>(
                    rows(con, "SELECT * FROM world_feature_profiles ORDER BY world_id"));
            all.addAll(rows(con, "SELECT * FROM world_feature_values ORDER BY world_id, name"));
            all.addAll(historyRows(con));
            return all;
        }
    }

    static List<List<Object>> historyRows(HeroicTestDatabase db) throws SQLException {
        try (Connection con = db.open()) {
            return historyRows(con);
        }
    }

    private static List<List<Object>> historyRows(Connection con) throws SQLException {
        return rows(con, "SELECT * FROM world_feature_log ORDER BY id");
    }

    /** @return a valid live value other than the current one */
    static int otherLiveValue(Profile profile) {
        return profile.saved().getInt(LIVE) == 150 ? 175 : 150;
    }

    private Profile save(int worldId, long expectedRevision, Map<Feature, Object> changes) throws Exception {
        try (Connection con = transaction(db)) {
            Profile saved = WorldFeatureStore.save(HeroicTestDatabase.callerTransaction(con), worldId,
                    expectedRevision, changes, ACTOR);
            con.commit();
            return saved;
        }
    }

    private List<List<Object>> changes(int worldId) throws SQLException {
        try (Connection con = db.open()) {
            return rows(con, "SELECT world_id, name, old_value, new_value, changed_by FROM world_feature_log "
                    + "WHERE world_id = " + worldId + " ORDER BY id");
        }
    }

    @Test
    public void revisionAndHistoryAreAtomic() throws Exception {
        Profile before = read(db, BERA);
        int live = otherLiveValue(before);
        boolean restart = !before.saved().on(RESTART);
        Map<Feature, Object> batch = Map.of(LIVE, live, RESTART, restart, AUTO_LOOT, before.saved().get(AUTO_LOOT));

        Profile saved = save(BERA, before.revision(), batch);

        assertEquals("one revision for the batch", before.revision() + 1, saved.revision());
        assertEquals(saved, read(db, BERA));
        assertEquals(before.defaults(), saved.defaults());
        assertTrue(RESTART.ordinal() < LIVE.ordinal());
        assertEquals("a history row for each changed setting in catalogue order, none for the unchanged one", List.of(
                List.of(BERA, RESTART.getKey(), RESTART.format(before.saved().get(RESTART)), RESTART.format(restart),
                        ACTOR),
                List.of(BERA, LIVE.getKey(), LIVE.format(before.saved().get(LIVE)), LIVE.format(live), ACTOR)),
                changes(BERA));

        List<List<Object>> beforeRows = worldRows(db);
        try (Connection con = transaction(db)) {
            AtomicInteger historyWrites = new AtomicInteger();
            Connection failing = HeroicTestDatabase.callerTransaction(con, sql -> {
                if (sql.startsWith("INSERT INTO " + WorldFeatureStore.LOG_TABLE)
                        && historyWrites.incrementAndGet() == 2) {
                    throw new SQLException("Injected history failure");
                }
            });
            SQLException failure = assertThrows(SQLException.class, () -> WorldFeatureStore.save(failing, BERA,
                    saved.revision(), Map.of(LIVE, before.saved().get(LIVE), RESTART, !restart), ACTOR));
            assertEquals("Injected history failure", failure.getMessage());
            assertEquals("the first change was written before the failure", 2, historyWrites.get());
            con.rollback();
        }
        List<List<Object>> rowsAfterFailedWrite = worldRows(db);
        assertEquals(beforeRows, rowsAfterFailedWrite);

        List<List<Object>> beforeHistory = historyRows(db);
        StaleRevisionException conflict = assertThrows(StaleRevisionException.class,
                () -> save(BERA, before.revision(), Map.of(LIVE, before.saved().get(LIVE))));
        assertEquals(BERA, conflict.getWorldId());
        assertEquals(before.revision(), conflict.getExpected());
        assertEquals(saved.revision(), conflict.getActual());
        List<List<Object>> historyAfterConflict = historyRows(db);
        assertEquals(beforeHistory, historyAfterConflict);
        assertEquals(beforeRows, worldRows(db));

        Profile next = save(BERA, saved.revision(), Map.of(LIVE, before.saved().get(LIVE)));
        assertEquals(saved.revision() + 1, next.revision());
        assertEquals(before.saved().get(LIVE), read(db, BERA).saved().get(LIVE));
    }

    @Test
    public void noOpBatchWritesNothing() throws Exception {
        Profile before = read(db, BERA);
        List<List<Object>> beforeRows = worldRows(db);

        Profile saved = save(BERA, before.revision(), Map.of(LIVE, before.saved().get(LIVE),
                RESTART, before.saved().get(RESTART)));

        assertEquals(before, saved);
        assertEquals("no revision, value or history row changes", beforeRows, worldRows(db));
        assertThrows("a no-op batch still checks the revision", StaleRevisionException.class,
                () -> save(BERA, before.revision() + 1, Map.of(LIVE, before.saved().get(LIVE))));
        assertEquals(beforeRows, worldRows(db));
    }

    @Test
    public void invalidBatchOrAutocommitWritesNothing() throws Exception {
        Profile before = read(db, BERA);
        List<List<Object>> beforeRows = worldRows(db);
        try (Connection autocommit = db.open()) {
            assertTrue(autocommit.getAutoCommit());
            assertThrows(IllegalArgumentException.class, () -> WorldFeatureStore.save(autocommit, BERA,
                    before.revision(), Map.of(LIVE, otherLiveValue(before)), ACTOR));
        }
        Map<Feature, Object> outOfRange = Map.of(LIVE, otherLiveValue(before), RESTART, !before.saved().on(RESTART),
                LUCK_BOOST, LUCK_BOOST.getMax() + 1);
        IllegalArgumentException invalid = assertThrows(IllegalArgumentException.class,
                () -> save(BERA, before.revision(), outOfRange));
        assertTrue(invalid.getMessage(), invalid.getMessage().contains(LUCK_BOOST.getKey()));
        IllegalArgumentException shared = assertThrows(IllegalArgumentException.class,
                () -> save(BERA, before.revision(), Map.of(LIVE, otherLiveValue(before), AUTOSAVE_MINUTES, 1)));
        assertTrue(shared.getMessage(), shared.getMessage().contains(AUTOSAVE_MINUTES.toString()));
        assertThrows(IllegalArgumentException.class, () -> save(WorldId.Tespia.getVal(), 0, Map.of(LIVE, 150)));
        assertEquals(beforeRows, worldRows(db));
    }

    @Test
    public void presetStagingKeepsFrozenDefaults() throws Exception {
        Profile before = read(db, BERA);
        assertEquals(Preset.GMS_LIKE, before.initialPreset());
        Map<Feature, Object> staged = worldScope(Preset.CASUAL.getValues());
        long differing = staged.entrySet().stream()
                .filter(e -> !e.getValue().equals(before.saved().get(e.getKey()))).count();
        assertTrue(differing > 1);

        Profile saved = save(BERA, before.revision(), staged);

        assertEquals(staged, saved.saved().values());
        assertEquals("the reset baseline stays the world's initial defaults", before.defaults(), saved.defaults());
        assertEquals(Preset.GMS_LIKE, saved.initialPreset());
        assertEquals(before.revision() + 1, saved.revision());
        assertEquals(differing, changes(BERA).size());
        assertEquals(saved, read(db, BERA));
    }

    @Test
    public void catalogueUpdateAddsOnlyMissingKeysAfterEdits() throws Exception {
        Profile before = read(db, KRONOS);
        int live = otherLiveValue(before);
        Profile edited = save(KRONOS, before.revision(), Map.of(LIVE, live, RESTART, !before.saved().on(RESTART)));
        List<List<Object>> historyBefore = historyRows(db);
        db.sql("DELETE FROM world_feature_values WHERE world_id = " + KRONOS + " AND name = '"
                        + NEW_PLAYER_MODE.getKey() + "'",
                "UPDATE world_feature_profiles SET catalogue_revision = 0",
                "UPDATE world_feature_bootstrap SET catalogue_revision = 0");

        Profile later = startServer(db, worlds).get(KRONOS);

        assertEquals(edited.saved(), later.saved());
        assertEquals(edited.defaults(), later.defaults());
        assertEquals(Preset.HEROIC.getValues().get(NEW_PLAYER_MODE), later.saved().get(NEW_PLAYER_MODE));
        assertEquals("a catalogue update is not an edit", edited.revision(), later.revision());
        assertEquals(WorldFeatureStore.CATALOGUE_REVISION, later.catalogueRevision());
        assertEquals(historyBefore, historyRows(db));
        assertEquals(later, read(db, KRONOS));
    }
}
