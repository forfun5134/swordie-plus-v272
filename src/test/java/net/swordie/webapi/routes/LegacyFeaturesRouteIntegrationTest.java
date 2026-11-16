package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.mockutil.SettingsRouteFixture.Logs;
import net.swordie.ms.mockutil.SettingsRouteFixture.Session;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureService.State;
import net.swordie.ms.world.settings.WorldFeatureStore;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import org.apache.logging.log4j.Level;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static net.swordie.ms.mockutil.SettingsRouteFixture.*;
import static org.junit.Assert.*;

/**
 * A launcher from before each world had its own settings: it sends no scope and no revision. With exactly one world
 * file it keeps working, its batch split between that world and the shared settings in one transaction; otherwise it
 * is told a world-aware launcher is needed and nothing is written.
 */
public class LegacyFeaturesRouteIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final List<String> BERA_FILE = List.of("world.enabled=true", "world.id=Bera", "world.name=Bera",
            "world.maxChannels=2");
    private static final List<String> AURORA_FILE = List.of("world.enabled=false", "world.id=Aurora",
            "world.name=Aurora", "world.maxChannels=2");

    private Session session;
    private WorldFeatureService service;
    private final AtomicBoolean testServer = new AtomicBoolean();

    @SafeVarargs
    private void start(List<String>... files) throws Exception {
        File worlds = freshWorlds(db, folder, files);
        session = Session.open(db, BERA);
        service = install(db, worlds, db::open);
    }

    @After
    public void restore() throws Exception {
        if (session != null) {
            session.close();
        }
        clearWorldSettings(db);
    }

    private FeaturesRoute features() {
        return SettingsRouteFixture.features(testServer, db::open);
    }

    private FeaturesRoute features(HeroicTestDatabase.StatementHook hook) {
        return SettingsRouteFixture.features(testServer, () -> HeroicTestDatabase.watched(db.open(), hook));
    }

    private Map<String, String> sharedTable() throws SQLException {
        try (Connection con = db.open()) {
            return ServerFeatures.readRaw(con);
        }
    }

    @Test
    public void oneWorldIsShownWithTheSharedSettingsAsBefore() throws Exception {
        start(BERA_FILE);
        Map<String, Object> view = features().features(null, null, session.admin);
        assertEquals("the format old launchers read", List.of("categories", "features", "unused", "presets"),
                List.copyOf(view.keySet()));
        assertEquals("every setting, in one list", Feature.values().length, rows(view).size());
        State bera = service.state(BERA);
        for (Map<String, Object> r : rows(view)) {
            Feature f = Feature.getByKey((String) r.get("key"));
            for (String field : List.of("category", "categoryLabel", "label", "description", "type", "default",
                    "vanilla", "saved", "savedRow", "invalid", "active", "restartRequired")) {
                assertTrue(f.getKey() + " " + field, r.containsKey(field));
            }
            if (f.getScope() == Scope.WORLD) {
                assertEquals(f.getKey(), bera.profile().saved().get(f), r.get("saved"));
                assertEquals("its initial default, what a reset goes back to", bera.profile().defaults().get(f),
                        r.get("default"));
                assertEquals(f.getKey(), bera.runtime().get(f), r.get("active"));
            } else {
                assertEquals(f.getKey(), ServerFeatures.get(f), r.get("active"));
            }
        }
    }

    @Test
    public void singleWorldLegacyBatchRoutesAtomically() throws Exception {
        start(BERA_FILE);
        Profile before = service.state(BERA).profile();
        int live = otherLiveValue(before);
        int minutes = ServerFeatures.getInt(AUTOSAVE_MINUTES) == 9 ? 10 : 9;
        List<List<Object>> worldHistoryBefore = worldHistory(db, BERA);
        long sharedLogBefore = db.scalar("SELECT COUNT(*) FROM " + ServerFeatures.LOG_TABLE);

        Map<String, Object> saved = features().save(values(Map.of(LIVE, live, AUTOSAVE_MINUTES, minutes)), null,
                null, session.admin);

        assertEquals("Saved: " + LIVE.getLabel() + ": " + live + "; " + AUTOSAVE_MINUTES.getLabel() + ": " + minutes
                + ". Takes effect at the next start: " + AUTOSAVE_MINUTES.getLabel() + ".", saved.get("message"));
        assertEquals(live, row(saved, LIVE).get("saved"));
        assertEquals(live, row(saved, LIVE).get("active"));
        assertEquals(minutes, row(saved, AUTOSAVE_MINUTES).get("saved"));
        Profile after = stored(db, BERA);
        assertEquals("open editors see the world was saved", before.revision() + 1, after.revision());
        assertEquals(live, after.saved().get(LIVE));
        assertEquals(live, ServerFeatures.forWorld(BERA).get(LIVE));
        List<List<Object>> worldHistory = worldHistory(db, BERA);
        assertEquals(worldHistoryBefore.size() + 1, worldHistory.size());
        assertEquals(List.of(LIVE.getKey(), text(LIVE, before.saved().get(LIVE)), text(LIVE, live), "settings-Admin"),
                worldHistory.get(worldHistory.size() - 1));
        Map<String, String> sharedTable = sharedTable();
        assertEquals(String.valueOf(minutes), sharedTable.get(AUTOSAVE_MINUTES.getKey()));
        assertNull("a world setting no longer goes to the shared table", sharedTable.get(LIVE.getKey()));
        assertEquals(sharedLogBefore + 1, db.scalar("SELECT COUNT(*) FROM " + ServerFeatures.LOG_TABLE));

        Response stale = refused(() -> features().save(worldSave(before.revision(), Map.of(LIVE, 125)), "world",
                String.valueOf(BERA), session.admin));
        assertEquals("a world-aware editor opened before the old launcher's save gets a conflict", 409,
                stale.getStatus());

        // the old launcher's reset sends each row's default: the world's initial default, stored as a value
        Object initial = row(features().features(null, null, session.admin), LIVE).get("default");
        features().save(values(Map.of(LIVE, initial)), null, null, session.admin);
        assertEquals(before.defaults().get(LIVE), stored(db, BERA).saved().get(LIVE));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + WorldFeatureStore.VALUE_TABLE + " WHERE world_id = "
                + BERA + " AND name = '" + LIVE.getKey() + "'"));

        List<List<Object>> rows = settingsRows(db);
        State state = service.state(BERA);
        for (String failing : List.of("INSERT INTO " + ServerFeatures.LOG_TABLE,
                "INSERT INTO " + WorldFeatureStore.LOG_TABLE)) {
            Response failed;
            try (Logs logs = Logs.settings()) {
                failed = refused(() -> features(sql -> {
                    if (sql.startsWith(failing)) {
                        throw new SQLException("Injected write failure");
                    }
                }).save(values(Map.of(LIVE, live, AUTOSAVE_MINUTES, minutes + 1)), null, null, session.admin));
                logs.assertLogged(Level.ERROR, "Admin page: could not save the settings");
            }
            assertEquals(failing, 503, failed.getStatus());
            assertEquals("neither part was saved", rows, settingsRows(db));
            assertEquals(state, service.state(BERA));
        }
    }

    /** The old launcher sends no revision: its saves of one world queue behind each other instead of conflicting. */
    @Test
    public void concurrentLegacySavesQueue() throws Exception {
        start(BERA_FILE);
        ThreadLocal<String> role = new ThreadLocal<>();
        CountDownLatch firstHoldsTheLock = new CountDownLatch(1);
        CountDownLatch secondConnected = new CountDownLatch(1);
        AtomicLong secondConnection = new AtomicLong();
        AtomicBoolean secondPassedTheLock = new AtomicBoolean();
        FeaturesRoute route = SettingsRouteFixture.features(testServer, () -> {
            Connection con = db.open();
            if ("second".equals(role.get())) {
                secondConnection.set(connectionId(con));
                secondConnected.countDown();
            }
            return HeroicTestDatabase.watched(con, sql -> {
                if ("first".equals(role.get()) && sql.startsWith("INSERT INTO " + WorldFeatureStore.LOG_TABLE)) {
                    firstHoldsTheLock.countDown();
                    try {
                        assertTrue(secondConnected.await(WAIT_SECONDS, TimeUnit.SECONDS));
                        awaitRevisionLock(db, secondConnection.get(), secondPassedTheLock);
                    } catch (InterruptedException e) {
                        throw new SQLException(e);
                    }
                }
                if ("second".equals(role.get()) && sql.startsWith("SELECT world_id, origin")) {
                    secondPassedTheLock.set(true);
                }
            });
        });
        Profile before = service.state(BERA).profile();
        List<List<Object>> historyBefore = worldHistory(db, BERA);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Map<String, Object>> first = pool.submit(() -> {
                role.set("first");
                return route.save(values(Map.of(LIVE, 150)), null, null, session.admin);
            });
            Future<Map<String, Object>> second = pool.submit(() -> {
                role.set("second");
                assertTrue(firstHoldsTheLock.await(WAIT_SECONDS, TimeUnit.SECONDS));
                return route.save(values(Map.of(LIVE, 175)), null, null, session.admin);
            });
            first.get(WAIT_SECONDS, TimeUnit.SECONDS);
            assertEquals(175, row(second.get(WAIT_SECONDS, TimeUnit.SECONDS), LIVE).get("saved"));
        } finally {
            pool.shutdownNow();
        }
        assertEquals("both saved, one after the other", before.revision() + 2, stored(db, BERA).revision());
        assertEquals(historyBefore.size() + 2, worldHistory(db, BERA).size());
        assertEquals(175, stored(db, BERA).saved().get(LIVE));
        assertEquals(175, ServerFeatures.forWorld(BERA).get(LIVE));
    }

    /** A committed old-launcher save is answered from what it wrote: a failing later read can't make it an error. */
    @Test
    public void aCommittedOldLauncherSaveIsAnsweredWithItsOutcome() throws Exception {
        start(BERA_FILE);
        int minutes = ServerFeatures.getInt(AUTOSAVE_MINUTES) == 9 ? 10 : 9;
        FeaturesRoute route = SettingsRouteFixture.features(testServer, firstThen(db, con -> con,
                new AtomicBoolean(true)));
        Map<String, Object> saved = route.save(values(Map.of(LIVE, 150, AUTOSAVE_MINUTES, minutes)), null, null,
                session.admin);
        assertTrue((String) saved.get("message"), ((String) saved.get("message")).startsWith("Saved: "));
        assertEquals(150, row(saved, LIVE).get("saved"));
        assertEquals(minutes, row(saved, AUTOSAVE_MINUTES).get("saved"));
        assertEquals(150, stored(db, BERA).saved().get(LIVE));
    }

    /** An old launcher's save the database didn't confirm names the world's reload, and an editor recovers from it. */
    @Test
    public void anUnconfirmedOldLauncherSaveNamesTheWorldsReload() throws Exception {
        File worlds = freshWorlds(db, folder, BERA_FILE);
        session = Session.open(db, BERA);
        AtomicBoolean broken = new AtomicBoolean();
        service = install(db, worlds, refusable(db, broken));
        Profile before = service.state(BERA).profile();
        int live = otherLiveValue(before);
        FeaturesRoute route = SettingsRouteFixture.features(testServer, firstThen(db,
                SettingsRouteFixture::lostCommitAcknowledgement, broken));
        broken.set(true);
        Response unsure;
        try (Logs logs = Logs.settings()) {
            unsure = refused(() -> route.save(values(Map.of(LIVE, live)), null, null, session.admin));
            logs.assertLogged(Level.ERROR, "Admin page: the database didn't confirm saving the settings");
            logs.assertLogged(Level.ERROR, "Admin page: world 1's settings couldn't be read back");
        }
        assertEquals(500, unsure.getStatus());
        assertEquals(SettingsWrites.Problem.OUTCOME_UNKNOWN.name(), body(unsure).get("code"));
        assertEquals("RELOAD_WORLD", body(unsure).get("retry"));
        assertEquals(BERA, body(unsure).get("worldId"));
        assertTrue((String) body(unsure).get(SettingsWrites.ERROR_TEXT), ((String) body(unsure)
                .get(SettingsWrites.ERROR_TEXT)).contains("Reload"));
        assertEquals("it did commit", live, stored(db, BERA).saved().get(LIVE));
    }

    /** After an old launcher's unconfirmed save, a world-aware editor's load and save get there with one conflict. */
    @Test
    public void anEditorRecoversFromAnUnconfirmedOldLauncherSave() throws Exception {
        File worlds = freshWorlds(db, folder, BERA_FILE);
        session = Session.open(db, BERA);
        AtomicBoolean broken = new AtomicBoolean();
        service = install(db, worlds, refusable(db, broken));
        Profile before = service.state(BERA).profile();
        int live = otherLiveValue(before);
        FeaturesRoute route = SettingsRouteFixture.features(testServer, firstThen(db,
                SettingsRouteFixture::lostCommitAcknowledgement, broken));
        broken.set(true);
        try (Logs logs = Logs.settings()) {
            assertEquals(500, refused(() -> route.save(values(Map.of(LIVE, live)), null, null, session.admin))
                    .getStatus());
            logs.assertLogged(Level.ERROR, "Admin page: world 1's settings couldn't be read back");
        }

        broken.set(false);
        Recovery recovery = loadAndSave(features(), BERA, Map.of(LIVE, live == 125 ? 150 : 125), session.admin);
        assertEquals(1, recovery.conflicts());
        assertEquals(List.of(before.revision(), before.revision() + 1), recovery.revisionsShown());
        assertEquals(before.revision() + 2, recovery.answer().get("revision"));
    }

    /** An old launcher's save that couldn't be put in effect names the world's reload, as a world answer does. */
    @Test
    public void anOldLauncherSaveNotYetInEffectNamesTheWorldsReload() throws Exception {
        start(BERA_FILE);
        Profile before = service.state(BERA).profile();
        int live = otherLiveValue(before);
        FeaturesRoute route = SettingsRouteFixture.features(testServer, firstThen(db,
                SettingsRouteFixture::failingAfterCommit, new AtomicBoolean()));
        Map<String, Object> saved;
        try (Logs logs = Logs.settings()) {
            saved = route.save(values(Map.of(LIVE, live)), null, null, session.admin);
            logs.assertLogged(Level.ERROR, "[World settings] World 1's saved settings (revision "
                    + (before.revision() + 1) + ") couldn't be read back");
        }
        assertEquals(BERA, saved.get("worldId"));
        assertEquals("RELOAD_WORLD", saved.get("retry"));
        assertTrue((String) saved.get("message"), ((String) saved.get("message"))
                .endsWith("reload this world's settings to put them in effect."));
        assertEquals(live, row(saved, LIVE).get("saved"));
        assertEquals(live, stored(db, BERA).saved().get(LIVE));
    }

    /** After an unknown outcome the old launcher's next save catches the world up under its lock, then lands at R+2. */
    @Test
    public void anOldLauncherSaveAfterAnUnknownOutcomeCatchesUpUnderTheLock() throws Exception {
        File worlds = freshWorlds(db, folder, BERA_FILE);
        session = Session.open(db, BERA);
        AtomicBoolean broken = new AtomicBoolean();
        service = install(db, worlds, refusable(db, broken));
        Profile before = service.state(BERA).profile();
        int live = otherLiveValue(before);
        FeaturesRoute lost = SettingsRouteFixture.features(testServer, firstThen(db,
                SettingsRouteFixture::lostCommitAcknowledgement, broken));
        broken.set(true);
        try (Logs logs = Logs.settings()) {
            assertEquals(500, refused(() -> lost.save(values(Map.of(LIVE, live)), null, null, session.admin))
                    .getStatus());
        }
        broken.set(false);
        assertEquals("behind the database here", before.revision(), service.state(BERA).profile().revision());
        assertEquals(before.revision() + 1, stored(db, BERA).revision());

        int other = live == 125 ? 150 : 125;
        try (Logs logs = Logs.settings()) {
            Response failed = refused(() -> features(sql -> {
                if (sql.startsWith("INSERT INTO " + WorldFeatureStore.LOG_TABLE)) {
                    throw new SQLException("Injected write failure");
                }
            }).save(values(Map.of(LIVE, other)), null, null, session.admin));
            assertEquals(503, failed.getStatus());
            logs.assertLogged(Level.ERROR, "Admin page: could not save the settings");
        }
        assertEquals("caught up under the lock, though that save failed", before.revision() + 1,
                service.state(BERA).profile().revision());
        assertEquals(live, ServerFeatures.forWorld(BERA).get(LIVE));

        List<List<Object>> historyBefore = worldHistory(db, BERA);
        Map<String, Object> saved = features().save(values(Map.of(LIVE, other)), null, null, session.admin);
        assertEquals(other, row(saved, LIVE).get("saved"));
        assertEquals(before.revision() + 2, stored(db, BERA).revision());
        assertEquals(before.revision() + 2, service.state(BERA).profile().revision());
        List<List<Object>> history = worldHistory(db, BERA);
        assertEquals("one step, from R+1 to R+2", historyBefore.size() + 1, history.size());
        assertEquals(List.of(LIVE.getKey(), text(LIVE, live), text(LIVE, other), "settings-Admin"),
                history.get(history.size() - 1));
    }

    @Test
    public void multipleConfiguredWorldsRejectUnscoped() throws Exception {
        start(BERA_FILE, AURORA_FILE);
        List<List<Object>> before = settingsRows(db);
        for (Response refusal : List.of(
                refused(() -> features().features(null, null, session.admin)),
                refused(() -> features().save(values(Map.of(LIVE, 150, AUTOSAVE_MINUTES, 9)), null, null,
                        session.admin)))) {
            assertEquals(409, refusal.getStatus());
            assertEquals(SettingsWrites.Problem.WORLD_AWARE_LAUNCHER_REQUIRED.name(), body(refusal).get("code"));
            assertEquals("the disabled world file counts", 2, body(refusal).get("configuredWorlds"));
            assertTrue(((String) body(refusal).get(SettingsWrites.ERROR_TEXT)).contains("world-aware launcher"));
        }
        assertEquals(before, settingsRows(db));

        Map<String, Object> rates = new AdminRoute().setRates(Map.of(FeaturesRoute.VALUES, Map.of("drop", 2)),
                session.admin);
        assertTrue("explicit shared rate calls still work", ((String) rates.get("message")).startsWith("Saved."));
        Profile bera = service.state(BERA).profile();
        assertEquals(BERA, features().save(worldSave(bera.revision(), Map.of(LIVE, otherLiveValue(bera))), "world",
                String.valueOf(BERA), session.admin).get("worldId"));
    }

    @Test
    public void aTestServerRefusesTheOldLaunchersSave() throws Exception {
        start(BERA_FILE);
        testServer.set(true);
        List<List<Object>> before = settingsRows(db);
        Response refusal = refused(() -> features().save(values(Map.of(LIVE, 150)), null, null, session.admin));
        assertEquals(403, refusal.getStatus());
        assertEquals(SettingsWrites.Problem.READ_ONLY_TEST_SERVER.name(), body(refusal).get("code"));
        assertEquals(before, settingsRows(db));
        assertEquals(Feature.values().length, rows(features().features(null, null, session.admin)).size());
    }

    @Test
    public void anOldLauncherCantChangeAHeroicOnlySettingOnAnInteractiveWorld() throws Exception {
        start(BERA_FILE);
        Profile bera = service.state(BERA).profile();
        boolean kept = bera.saved().on(HEROIC_ONLY);
        List<List<Object>> before = settingsRows(db);
        BadRequestException refused = assertThrows(BadRequestException.class, () -> features().save(
                values(Map.of(LIVE, otherLiveValue(bera), HEROIC_ONLY, !kept)), null, null, session.admin));
        assertTrue(refused.getMessage(), refused.getMessage().contains(HEROIC_ONLY.getLabel()));
        assertEquals(before, settingsRows(db));
        Map<String, Object> saved = features().save(values(Map.of(LIVE, otherLiveValue(bera), HEROIC_ONLY, kept)),
                null, null, session.admin);
        assertEquals(kept, row(saved, HEROIC_ONLY).get("saved"));
        assertEquals(otherLiveValue(bera), row(saved, LIVE).get("saved"));
    }
}
