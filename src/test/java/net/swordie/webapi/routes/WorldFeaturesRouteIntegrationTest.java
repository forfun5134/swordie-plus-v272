package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.constants.DefinitionsExport;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.mockutil.SettingsRouteFixture.Logs;
import net.swordie.ms.mockutil.SettingsRouteFixture.Session;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureService.ApplyStatus;
import net.swordie.ms.world.settings.WorldFeatureService.State;
import net.swordie.ms.world.settings.WorldFeatureStore;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import net.swordie.webapi.WebApi;
import org.apache.logging.log4j.Level;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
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
 * One world's settings through the admin API: read with its identity, saved against a revision, reloaded, and nothing
 * written by a request that fails. The routes run in this JVM on the disposable database; no port is opened.
 */
public class WorldFeaturesRouteIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private Session session;
    private File worlds;
    private WorldFeatureService service;
    private boolean testServer;

    @Before
    public void runningServer() throws Exception {
        worlds = standardWorlds(db, folder);
        session = Session.open(db, BERA, KRONOS);
        service = install(db, worlds, db::open);
    }

    @After
    public void restore() throws Exception {
        session.close();
        clearWorldSettings(db);
    }

    private FeaturesRoute features() {
        return SettingsRouteFixture.features(new AtomicBoolean(testServer), db::open);
    }

    private SettingsRoute settings() {
        return SettingsRouteFixture.settings(new AtomicBoolean(testServer), db::open);
    }

    private WorldsRoute worldsRoute() {
        return SettingsRouteFixture.worlds(new AtomicBoolean(testServer), db::open, null);
    }

    /** @return the fixture's worlds as launcher 0.4.12 reads the list: its six fields of each, by id */
    private List<Map<String, Object>> worldChoices() {
        List<Map<String, Object>> choices = new ArrayList<>();
        for (Object listed : (List<?>) worldsRoute().list(session.admin).get("worlds")) {
            Map<?, ?> row = (Map<?, ?>) listed;
            // the shared test database keeps other tests' account-only worlds with characters, which are listed
            if (Set.of(BERA, AURORA, KRONOS, RETAINED).contains(row.get("id"))) {
                choices.add(choice((Integer) row.get("id"), (String) row.get("name"), (String) row.get("type"),
                        (Boolean) row.get("enabled"), (Boolean) row.get("active"),
                        (Boolean) row.get("profileAvailable")));
            }
        }
        return choices;
    }

    // ------------------------------------------------------------------------------------------------ tests

    @Test
    public void everySettingsCallNeedsAnAdmin() throws Exception {
        List<List<Object>> before = settingsRows(db);
        State bera = service.state(BERA);
        String save = worldSave(bera.profile().revision(), Map.of(LIVE, otherLiveValue(bera.profile())));
        for (String token : new String[]{null, "not-a-token", session.player}) {
            List<ThrowingRunnable> calls = List.of(
                    () -> settings().capabilities(token),
                    () -> worldsRoute().list(token),
                    () -> features().features("world", String.valueOf(BERA), token),
                    () -> features().features("world", "999", token),
                    () -> features().features("server", null, token),
                    () -> features().save(save, "world", String.valueOf(BERA), token),
                    () -> features().reload("world", String.valueOf(BERA), token));
            for (ThrowingRunnable call : calls) {
                Class<? extends Exception> expected = token == null ? BadRequestException.class
                        : ForbiddenException.class;
                Exception refused = assertThrows(expected, call);
                String message = token == null ? "Your session has expired. Please relog in order to continue."
                        : token.equals(session.player) ? "This page is for admin accounts only." : "Invalid token";
                assertEquals("refused before any inventory or setting is looked at", message, refused.getMessage());
            }
        }
        assertEquals(before, settingsRows(db));
        assertEquals(bera, service.state(BERA));
    }

    @Test
    public void capabilitiesAndWorldChoices() throws Exception {
        assertEquals(Map.ofEntries(
                Map.entry("worldSettings", true),
                Map.entry("sharedSettingsSave", true),
                Map.entry("settingsVersion", 2),
                Map.entry("worldManagement", true),
                Map.entry("eventRuns", EventRunsRoute.VERSION),
                Map.entry("eventSettings", EventRunSettingsRoute.VERSION),
                Map.entry("winterCountdown", WinterCountdownRoute.VERSION),
                Map.entry("eventRunPresets", 1),
                Map.entry("eventRunRewards", 1),
                Map.entry("eventRunPasses", 1),
                Map.entry("winterCountdownRewards", 1)), settings().capabilities(session.admin));
        List<Map<String, Object>> expected = List.of(
                choice(BERA, "Bera", "interactive", true, true),
                choice(AURORA, "Aurora", "interactive", false, false),
                choice(KRONOS, "Kronos", "heroic", true, true));
        assertEquals("every world of the registry, by id; the account-only world without characters isn't one",
                expected, worldChoices());
    }

    private static Map<String, Object> choice(int id, String name, String type, boolean enabled, boolean active) {
        return choice(id, name, type, enabled, active, true);
    }

    private static Map<String, Object> choice(int id, String name, String type, boolean enabled, boolean active,
                                              boolean profileAvailable) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("name", name);
        m.put("type", type);
        m.put("enabled", enabled);
        m.put("active", active);
        m.put("profileAvailable", profileAvailable);
        return m;
    }

    /** A world file the start found without a profile has nothing to show or save, and nothing is written. */
    @Test
    public void aConfiguredWorldWithoutAProfileHasNoSettingsYet() throws Exception {
        Map<Integer, Profile> profiles = new TreeMap<>();
        for (int worldId : List.of(BERA, KRONOS)) {
            profiles.put(worldId, stored(db, worldId));
        }
        install(profiles, inventory(db, worlds), db::open);
        List<List<Object>> before = settingsRows(db);
        assertEquals(choice(AURORA, "Aurora", "interactive", false, false, false),
                worldChoices().get(1));
        String aurora = String.valueOf(AURORA);
        List<ThrowingRunnable> calls = List.of(
                () -> features().features("world", aurora, session.admin),
                () -> features().save(worldSave(0, Map.of(LIVE, 150)), "world", aurora, session.admin),
                () -> features().reload("world", aurora, session.admin));
        for (ThrowingRunnable call : calls) {
            NotFoundException missing = assertThrows(NotFoundException.class, call);
            assertEquals("Aurora (world 17) has no game settings yet: start the server once to set them up.",
                    missing.getMessage());
        }
        assertEquals(before, settingsRows(db));
    }

    @Test
    public void aWorldsSettingsNameTheirWorld() throws Exception {
        Map<String, Object> worldResponse = features().features("world", String.valueOf(BERA), session.admin);
        State bera = service.state(BERA);
        assertEquals(1, worldResponse.get("worldId"));
        assertEquals("world", worldResponse.get("scope"));
        assertEquals(choice(BERA, "Bera", "interactive", true, true), worldResponse.get("world"));
        assertEquals(bera.profile().revision(), worldResponse.get("revision"));
        assertEquals(ApplyStatus.APPLIED.name(), worldResponse.get("applicationStatus"));
        for (Map<String, Object> r : rows(worldResponse)) {
            Feature f = Feature.getByKey((String) r.get("key"));
            assertEquals(f.getKey(), Scope.WORLD, f.getScope());
            assertEquals(f.getKey(), "world", r.get("scope"));
            assertEquals(f.getKey(), bera.profile().saved().get(f), r.get("saved"));
            assertEquals(f.getKey(), bera.runtime().get(f), r.get("active"));
            assertEquals("the world's initial default", bera.profile().defaults().get(f), r.get("default"));
            assertEquals(f.getKey(), f.getVanillaValue(), r.get("vanilla"));
            assertEquals(f.getKey(), f.isRestartRequired(), r.get("restartRequired"));
            assertEquals(f.getKey(), f.isApplicableTo(WorldType.Normal), r.get("applicable"));
        }
        assertEquals("every world setting, and only those", List.of(Feature.values()).stream()
                .filter(f -> f.getScope() == Scope.WORLD).count(), rows(worldResponse).size());
        assertEquals(false, row(worldResponse, HEROIC_ONLY).get("applicable"));
        assertEquals("a heroic_ key isn't Heroic-only by its name", true, row(worldResponse, HEROIC_NAMED)
                .get("applicable"));
        List<String> names = presets(worldResponse).stream().map(p -> (String) p.get("name")).toList();
        assertFalse("the Heroic preset is for Heroic worlds", names.contains(ServerFeatures.Preset.HEROIC.getName()));
        assertTrue(names.contains(ServerFeatures.Preset.GMS_LIKE.getName()));
        for (Map<String, Object> preset : presets(worldResponse)) {
            @SuppressWarnings("unchecked") Map<String, String> values = (Map<String, String>) preset.get("values");
            assertFalse("presets stage no shared setting", values.containsKey(AUTOSAVE_MINUTES.getKey()));
            assertFalse("presets don't change what the world keeps", values.containsKey(HEROIC_ONLY.getKey()));
            assertTrue(values.containsKey(LIVE.getKey()));
        }

        Map<String, Object> kronos = features().features("world", String.valueOf(KRONOS), session.admin);
        assertEquals(KRONOS, kronos.get("worldId"));
        assertEquals(true, row(kronos, HEROIC_ONLY).get("applicable"));
        Map<String, Object> heroic = presets(kronos).stream()
                .filter(p -> ServerFeatures.Preset.HEROIC.getName().equals(p.get("name"))).findFirst().orElseThrow();
        assertTrue(((Map<?, ?>) heroic.get("values")).containsKey(HEROIC_ONLY.getKey()));

        Map<String, Object> aurora = features().features("world", String.valueOf(AURORA), session.admin);
        Map<String, Object> disabledFeatureRow = row(aurora, LIVE);
        assertNull(disabledFeatureRow.get("active"));
        assertEquals(service.state(AURORA).profile().saved().get(LIVE), disabledFeatureRow.get("saved"));
        assertEquals(ApplyStatus.WAITING_FOR_START.name(), aurora.get("applicationStatus"));
        assertEquals(choice(AURORA, "Aurora", "interactive", false, false), aurora.get("world"));
    }

    @Test
    public void malformedRequestsWriteNothing() throws Exception {
        List<List<Object>> before = settingsRows(db);
        State bera = service.state(BERA);
        long revision = bera.profile().revision();
        String good = worldSave(revision, Map.of(LIVE, otherLiveValue(bera.profile())));
        String id = String.valueOf(BERA);
        String admin = session.admin;
        Map<String, ThrowingRunnable> badRequests = new LinkedHashMap<>();
        badRequests.put("world scope without a world", () -> features().features("world", null, admin));
        badRequests.put("a world id that isn't a number", () -> features().features("world", "Bera", admin));
        badRequests.put("a fraction", () -> features().save(good, "world", "1.5", admin));
        badRequests.put("an empty world id", () -> features().save(good, "world", "", admin));
        badRequests.put("an unknown scope", () -> features().features("galaxy", id, admin));
        badRequests.put("a world id in server scope", () -> features().features("server", id, admin));
        badRequests.put("a world id in server scope (save)", () -> features().save(values(Map.of(AUTOSAVE_MINUTES, 9)),
                "server", id, admin));
        badRequests.put("a world id without a scope", () -> features().features(null, id, admin));
        badRequests.put("reload of the server scope", () -> features().reload("server", null, admin));
        badRequests.put("not JSON", () -> features().save("{expectedRevision", "world", id, admin));
        badRequests.put("not an object", () -> features().save("[1]", "world", id, admin));
        badRequests.put("no revision", () -> features().save(values(Map.of(LIVE, 150)), "world", id, admin));
        badRequests.put("a revision as text", () -> features().save("{\"expectedRevision\":\"" + revision
                + "\",\"values\":{\"" + LIVE.getKey() + "\":150}}", "world", id, admin));
        badRequests.put("a fractional revision", () -> features().save("{\"expectedRevision\":1.5,\"values\":{\""
                + LIVE.getKey() + "\":150}}", "world", id, admin));
        badRequests.put("a negative revision", () -> features().save(worldSave(-1, Map.of(LIVE, 150)), "world", id,
                admin));
        badRequests.put("no values", () -> features().save("{\"expectedRevision\":" + revision + "}", "world", id,
                admin));
        badRequests.put("empty values", () -> features().save(worldSave(revision, Map.of()), "world", id, admin));
        badRequests.put("values not an object", () -> features().save("{\"expectedRevision\":" + revision
                + ",\"values\":5}", "world", id, admin));
        badRequests.put("rates in a world's save", () -> features().save(new JSONObject(good)
                .put(SettingsRoute.RATES, new JSONObject().put("exp", 2)).toString(), "world", id, admin));
        badRequests.put("an unknown setting", () -> features().save(worldSave(revision,
                Map.of(LIVE, 150)).replace(LIVE.getKey(), "no_such_setting"), "world", id, admin));
        badRequests.put("a shared setting in a world's save", () -> features().save(worldSave(revision,
                Map.of(LIVE, 150, AUTOSAVE_MINUTES, 9)), "world", id, admin));
        badRequests.put("an invalid value", () -> features().save(worldSave(revision, Map.of(LIVE, 9999)), "world",
                id, admin));
        badRequests.put("a world setting in the server scope", () -> features().save(values(Map.of(LIVE, 150)),
                "server", null, admin));
        for (Map.Entry<String, ThrowingRunnable> e : badRequests.entrySet()) {
            BadRequestException refused = assertThrows(e.getKey(), BadRequestException.class, e.getValue());
            assertNotNull(e.getKey(), refused.getMessage());
        }
        BadRequestException wrongScope = assertThrows(BadRequestException.class, badRequests
                .get("a shared setting in a world's save"));
        assertTrue(wrongScope.getMessage(), wrongScope.getMessage().contains("shared by every world"));
        for (String unknown : new String[]{"999", String.valueOf(RETAINED)}) {
            assertThrows("no world file names world " + unknown, NotFoundException.class,
                    () -> features().features("world", unknown, admin));
            assertThrows(NotFoundException.class, () -> features().save(good, "world", unknown, admin));
            assertThrows(NotFoundException.class, () -> features().reload("world", unknown, admin));
        }
        assertEquals(before, settingsRows(db));
        assertEquals(bera, service.state(BERA));
    }

    @Test
    public void inapplicableValuesAreKeptButCannotBeChanged() throws Exception {
        boolean kept = !service.state(BERA).profile().saved().on(HEROIC_ONLY);
        // an Interactive world that kept its own value from before, as an upgraded server can have
        db.sql("UPDATE " + WorldFeatureStore.VALUE_TABLE + " SET saved_value = '" + text(HEROIC_ONLY, kept)
                + "' WHERE world_id = " + BERA + " AND name = '" + HEROIC_ONLY.getKey() + "'");
        service.reload(BERA);
        Profile bera = service.state(BERA).profile();
        assertEquals(kept, bera.saved().get(HEROIC_ONLY));
        List<List<Object>> before = settingsRows(db);

        BadRequestException refused = assertThrows(BadRequestException.class, () -> features().save(
                worldSave(bera.revision(), Map.of(LIVE, otherLiveValue(bera), HEROIC_ONLY, !kept)), "world",
                String.valueOf(BERA), session.admin));
        assertTrue(refused.getMessage(), refused.getMessage().contains(HEROIC_ONLY.getLabel())
                && refused.getMessage().contains("world.type is interactive"));
        assertEquals(before, settingsRows(db));

        int live = otherLiveValue(bera);
        Map<String, Object> saved = features().save(worldSave(bera.revision(), Map.of(LIVE, live, HEROIC_ONLY, kept,
                HEROIC_NAMED, !bera.saved().on(HEROIC_NAMED))), "world", String.valueOf(BERA), session.admin);
        assertEquals("sending the kept value again is no change", kept, row(saved, HEROIC_ONLY).get("saved"));
        assertEquals(live, row(saved, LIVE).get("saved"));
        assertEquals("a heroic_ setting every world uses can change", !bera.saved().on(HEROIC_NAMED),
                row(saved, HEROIC_NAMED).get("saved"));
        assertEquals(kept, stored(db, BERA).saved().get(HEROIC_ONLY));
        assertEquals("history for the two changes only", Set.of(LIVE.getKey(), HEROIC_NAMED.getKey()),
                Set.copyOf(worldHistory(db, BERA).stream().map(r -> r.get(0)).toList()));
        assertEquals(2, worldHistory(db, BERA).size());

        Profile kronos = service.state(KRONOS).profile();
        Map<String, Object> heroic = features().save(worldSave(kronos.revision(),
                Map.of(HEROIC_ONLY, !kronos.saved().on(HEROIC_ONLY))), "world", String.valueOf(KRONOS), session.admin);
        assertEquals("a Heroic world changes it", !kronos.saved().on(HEROIC_ONLY), row(heroic, HEROIC_ONLY)
                .get("saved"));
    }

    @Test
    public void staleRevisionDoesNotWrite() throws Exception {
        Profile before = service.state(BERA).profile();
        Map<String, Object> first = features().save(worldSave(before.revision(), Map.of(LIVE, otherLiveValue(before))),
                "world", String.valueOf(BERA), session.admin);
        assertEquals(before.revision() + 1, first.get("revision"));
        List<List<Object>> afterFirst = settingsRows(db);
        State saved = service.state(BERA);

        Response staleResponse = refused(() -> features().save(worldSave(before.revision(),
                Map.of(LIVE, before.saved().get(LIVE))), "world", String.valueOf(BERA), session.admin));
        assertEquals(409, staleResponse.getStatus());
        assertEquals(SettingsWrites.Problem.STALE_REVISION.name(), body(staleResponse).get("code"));
        assertEquals(BERA, body(staleResponse).get("worldId"));
        assertEquals(before.revision(), body(staleResponse).get("expectedRevision"));
        assertEquals(before.revision() + 1, body(staleResponse).get("revision"));
        assertTrue((String) body(staleResponse).get(SettingsWrites.ERROR_TEXT), ((String) body(staleResponse)
                .get(SettingsWrites.ERROR_TEXT)).contains("load them again"));
        assertEquals(afterFirst, settingsRows(db));
        assertEquals(saved, service.state(BERA));
    }

    /** The revision is checked under the world's row lock: two saves of one revision can't both write. */
    @Test
    public void concurrentSavesOfOneRevisionWriteOnce() throws Exception {
        ThreadLocal<String> role = new ThreadLocal<>();
        CountDownLatch firstHoldsTheLock = new CountDownLatch(1);
        CountDownLatch secondConnected = new CountDownLatch(1);
        AtomicLong secondConnection = new AtomicLong();
        AtomicBoolean secondPassedTheLock = new AtomicBoolean();
        WorldFeatureService locking = install(db, worlds, () -> {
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
        Profile before = locking.state(BERA).profile();
        List<List<Object>> historyBefore = worldHistory(db, BERA);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Map<String, Object>> first = pool.submit(() -> {
                role.set("first");
                return features().save(worldSave(before.revision(), Map.of(LIVE, 150 == before.saved().getInt(LIVE)
                        ? 175 : 150)), "world", String.valueOf(BERA), session.admin);
            });
            Future<Response> second = pool.submit(() -> {
                role.set("second");
                assertTrue(firstHoldsTheLock.await(WAIT_SECONDS, TimeUnit.SECONDS));
                return refused(() -> features().save(worldSave(before.revision(), Map.of(LIVE, 125)), "world",
                        String.valueOf(BERA), session.admin));
            });
            assertEquals(before.revision() + 1, first.get(WAIT_SECONDS, TimeUnit.SECONDS).get("revision"));
            assertEquals(409, second.get(WAIT_SECONDS, TimeUnit.SECONDS).getStatus());
        } finally {
            pool.shutdownNow();
        }
        List<List<Object>> history = worldHistory(db, BERA);
        assertEquals("one save wrote one history row", historyBefore.size() + 1, history.size());
        assertEquals(before.revision() + 1, stored(db, BERA).revision());
        assertNotEquals(125, stored(db, BERA).saved().get(LIVE));
    }

    @Test
    public void aWorldsSaveChangesOnlyThatWorld() throws Exception {
        Profile before = service.state(BERA).profile();
        List<List<Object>> beforeWorld45 = worldRows(db, KRONOS);
        State kronos = service.state(KRONOS);
        int live = otherLiveValue(before);
        boolean restart = !before.saved().on(RESTART);
        assertNotEquals("the fixture's world starts below the enum default", AUTO_LOOT.getDefaultValue(),
                before.saved().get(AUTO_LOOT));

        Map<String, Object> saved = features().save(worldSave(before.revision(), Map.of(LIVE, live, RESTART, restart,
                AUTO_LOOT, AUTO_LOOT.getDefaultValue())), "world", String.valueOf(BERA), session.admin);

        assertEquals(BERA, saved.get("worldId"));
        assertEquals(SettingsWrites.Outcome.SAVED.name(), saved.get("outcome"));
        assertEquals(before.revision() + 1, saved.get("revision"));
        assertEquals(ApplyStatus.PENDING_RESTART.name(), saved.get("applicationStatus"));
        assertEquals("a live setting is in effect at once", live, row(saved, LIVE).get("active"));
        assertEquals("a restart setting keeps its start value", before.saved().get(RESTART),
                row(saved, RESTART).get("active"));
        assertEquals(restart, row(saved, RESTART).get("saved"));
        assertTrue((String) saved.get("message"), ((String) saved.get("message"))
                .contains("Takes effect at the next start: " + RESTART.getLabel()));
        assertEquals(live, ServerFeatures.forWorld(BERA).get(LIVE));
        assertEquals("a value equal to the enum default is stored, not deleted", 1, db.scalar("SELECT COUNT(*) FROM "
                + WorldFeatureStore.VALUE_TABLE + " WHERE world_id = " + BERA + " AND name = '" + AUTO_LOOT.getKey()
                + "' AND saved_value = '" + text(AUTO_LOOT, AUTO_LOOT.getDefaultValue()) + "'"));
        List<List<Object>> world45AfterWorld1Save = worldRows(db, KRONOS);
        assertEquals(beforeWorld45, world45AfterWorld1Save);
        assertEquals(kronos, service.state(KRONOS));
        assertTrue(Files.readString(DefinitionsExport.ACTIVE).contains("\"revision\": " + (before.revision() + 1)));

        Profile now = service.state(BERA).profile();
        Map<String, Object> reset = features().save("{\"expectedRevision\":" + now.revision() + ",\"values\":{\""
                + AUTO_LOOT.getKey() + "\":null}}", "world", String.valueOf(BERA), session.admin);
        assertEquals("a reset writes the world's initial default", before.defaults().get(AUTO_LOOT),
                row(reset, AUTO_LOOT).get("saved"));
        assertEquals(before.defaults().get(AUTO_LOOT), stored(db, BERA).saved().get(AUTO_LOOT));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + WorldFeatureStore.VALUE_TABLE + " WHERE world_id = "
                + BERA + " AND name = '" + AUTO_LOOT.getKey() + "'"));

        Map<String, Object> again = features().save(worldSave(now.revision() + 1, Map.of(LIVE, live)), "world",
                String.valueOf(BERA), session.admin);
        assertEquals(SettingsWrites.Outcome.UNCHANGED.name(), again.get("outcome"));
        assertEquals("Nothing changed.", again.get("message"));
        assertEquals(now.revision() + 1, again.get("revision"));
    }

    @Test
    public void aDisabledWorldSavesWithoutClaimingItsValuesAreInEffect() throws Exception {
        Profile before = service.state(AURORA).profile();
        int live = otherLiveValue(before);
        Map<String, Object> saved = features().save(worldSave(before.revision(), Map.of(LIVE, live)), "world",
                String.valueOf(AURORA), session.admin);
        assertEquals(AURORA, saved.get("worldId"));
        assertEquals(live, row(saved, LIVE).get("saved"));
        assertNull(row(saved, LIVE).get("active"));
        assertEquals(ApplyStatus.WAITING_FOR_START.name(), saved.get("applicationStatus"));
        assertEquals(live, stored(db, AURORA).saved().get(LIVE));
    }

    @Test
    public void savedButNotAppliedIsNotAnUnsavedFailure() throws Exception {
        WorldFeatureService failing = install(db, worlds, firstThen(db,
                SettingsRouteFixture::failingAfterCommit, new AtomicBoolean()));
        State before = failing.state(BERA);
        int live = otherLiveValue(before.profile());

        Map<String, Object> saved;
        try (Logs logs = Logs.settings()) {
            saved = features().save(worldSave(before.profile().revision(), Map.of(LIVE, live)), "world",
                    String.valueOf(BERA), session.admin);
            logs.assertLogged(Level.ERROR, "[World settings] World 1's saved settings (revision "
                    + (before.profile().revision() + 1) + ") couldn't be read back");
        }

        assertEquals("saved, so not an error", SettingsWrites.Outcome.SAVED.name(), saved.get("outcome"));
        assertEquals(ApplyStatus.SAVED_NOT_APPLIED.name(), saved.get("applicationStatus"));
        assertEquals("the launcher can retry without reading the text", "RELOAD_WORLD", saved.get("retry"));
        assertEquals(before.profile().revision() + 1, saved.get("revision"));
        assertEquals(live, row(saved, LIVE).get("saved"));
        assertEquals("the values in effect were kept", before.runtime().get(LIVE), row(saved, LIVE).get("active"));
        assertTrue((String) saved.get("message"), ((String) saved.get("message")).contains("reload"));
        assertEquals(live, stored(db, BERA).saved().get(LIVE));

        Map<String, Object> retried = features().reload("world", String.valueOf(BERA), session.admin);
        assertEquals(ApplyStatus.APPLIED.name(), retried.get("applicationStatus"));
        assertNull(retried.get("retry"));
        assertEquals(live, row(retried, LIVE).get("active"));
        assertEquals(before.profile().revision() + 1, retried.get("revision"));
        assertEquals(live, ServerFeatures.forWorld(BERA).get(LIVE));
    }

    @Test
    public void aCommitThatThrowsIsReadBackBeforeAnswering() throws Exception {
        try (Logs logs = Logs.settings()) {
            WorldFeatureService lost = install(db, worlds, firstThen(db,
                    SettingsRouteFixture::lostCommitAcknowledgement, new AtomicBoolean()));
            Profile before = lost.state(BERA).profile();
            int live = otherLiveValue(before);
            Map<String, Object> saved = features().save(worldSave(before.revision(), Map.of(LIVE, live)), "world",
                    String.valueOf(BERA), session.admin);
            assertEquals("the save happened; the reply was lost", SettingsWrites.Outcome.SAVED.name(),
                    saved.get("outcome"));
            assertEquals(before.revision() + 1, saved.get("revision"));
            assertEquals(live, row(saved, LIVE).get("active"));

            WorldFeatureService refusing = install(db, worlds, firstThen(db,
                    SettingsRouteFixture::refusedCommit, new AtomicBoolean()));
            Profile now = refusing.state(BERA).profile();
            List<List<Object>> rows = settingsRows(db);
            Response notSaved = refused(() -> features().save(worldSave(now.revision(), Map.of(LIVE,
                    otherLiveValue(now))), "world", String.valueOf(BERA), session.admin));
            assertEquals(503, notSaved.getStatus());
            assertEquals(SettingsWrites.Problem.NOT_SAVED.name(), body(notSaved).get("code"));
            assertEquals(rows, settingsRows(db));

            AtomicBoolean broken = new AtomicBoolean(true);
            WorldFeatureService unknown = install(db, worlds, firstThen(db,
                    SettingsRouteFixture::lostCommitAcknowledgement, broken));
            Profile last = unknown.state(BERA).profile();
            int other = otherLiveValue(last);
            Response unsure = refused(() -> features().save(worldSave(last.revision(), Map.of(LIVE, other)), "world",
                    String.valueOf(BERA), session.admin));
            assertEquals(500, unsure.getStatus());
            assertEquals(SettingsWrites.Problem.OUTCOME_UNKNOWN.name(), body(unsure).get("code"));
            assertEquals("RELOAD_WORLD", body(unsure).get("retry"));
            assertEquals(BERA, body(unsure).get("worldId"));
            assertTrue((String) body(unsure).get(SettingsWrites.ERROR_TEXT), ((String) body(unsure)
                    .get(SettingsWrites.ERROR_TEXT)).contains("Reload"));
            assertEquals("it did commit: an unknown outcome isn't called a rollback", other,
                    stored(db, BERA).saved().get(LIVE));
            logs.assertLogged(Level.ERROR, "Admin page: saving world 1's settings failed; reading them back");
            logs.assertLogged(Level.ERROR, "Admin page: world 1's settings couldn't be read back");
        }
    }

    /** After an unknown outcome the world here is behind the database; an editor's load and save still get there. */
    @Test
    public void anEditorRecoversFromAnUnknownOutcomeWithOneConflict() throws Exception {
        AtomicBoolean broken = new AtomicBoolean(true);
        WorldFeatureService unknown = install(db, worlds, firstThen(db,
                SettingsRouteFixture::lostCommitAcknowledgement, broken));
        Profile last = unknown.state(BERA).profile();
        int other = otherLiveValue(last);
        try (Logs logs = Logs.settings()) {
            assertEquals(500, refused(() -> features().save(worldSave(last.revision(), Map.of(LIVE, other)),
                    "world", String.valueOf(BERA), session.admin)).getStatus());
            logs.assertLogged(Level.ERROR, "Admin page: world 1's settings couldn't be read back");
        }
        assertEquals(last.revision() + 1, stored(db, BERA).revision());

        broken.set(false);
        Recovery recovery = loadAndSave(features(), BERA, Map.of(LIVE, other == 125 ? 150 : 125), session.admin);
        assertEquals("the stale view meets one conflict, which catches the world up", 1, recovery.conflicts());
        assertEquals(List.of(last.revision(), last.revision() + 1), recovery.revisionsShown());
        assertEquals(last.revision() + 2, recovery.answer().get("revision"));
        assertEquals(last.revision() + 2, stored(db, BERA).revision());
    }

    /** A catch-up that can't read the world logs one warning and the 409 is still answered. */
    @Test
    public void aFailedCatchUpLogsOneWarningAndStillAnswers() throws Exception {
        WorldFeatureService behind = install(db, worlds, firstThen(db, con -> con, new AtomicBoolean(true)));
        Profile before = behind.state(BERA).profile();
        int live = otherLiveValue(before);
        try (Connection con = transaction(db.open())) {
            WorldFeatureStore.save(con, BERA, before.revision(), Map.of(LIVE, live), "elsewhere");
            con.commit();
        }
        Response stale;
        try (Logs logs = Logs.settings()) {
            stale = refused(() -> features().save(worldSave(before.revision(), Map.of(LIVE, live == 125 ? 150 : 125)),
                    "world", String.valueOf(BERA), session.admin));
            assertEquals(List.of("Admin page: world 1 is at revision " + (before.revision() + 1) + " in the database "
                    + "but " + before.revision() + " here, and reading it again failed: java.sql.SQLException: "
                    + "Injected: the database can't be reached"), logs.messages(Level.WARN));
            assertEquals(List.of(), logs.messages(Level.ERROR));
        }
        assertEquals(409, stale.getStatus());
        assertEquals(before.revision() + 1, body(stale).get("revision"));
        assertEquals("still behind: the reload failed", before.revision(), behind.state(BERA).profile().revision());
    }

    @Test
    public void reloadReadsWithoutWriting() throws Exception {
        State before = service.state(BERA);
        List<List<Object>> rows = settingsRows(db);
        for (String token : new String[]{"not-a-token", session.player}) {
            assertThrows(ForbiddenException.class, () -> features().reload("world", String.valueOf(BERA), token));
        }
        assertEquals(rows, settingsRows(db));
        assertEquals(before, service.state(BERA));

        // another server process saved the world: a reload puts it in effect here, writing nothing
        int live = otherLiveValue(before.profile());
        try (Connection con = transaction(db.open())) {
            WorldFeatureStore.save(con, BERA, before.profile().revision(), Map.of(LIVE, live), "elsewhere");
            con.commit();
        }
        List<List<Object>> saved = settingsRows(db);
        Map<String, Object> reloaded = features().reload("world", String.valueOf(BERA), session.admin);
        assertEquals(saved, settingsRows(db));
        assertEquals(before.profile().revision() + 1, reloaded.get("revision"));
        assertEquals(live, row(reloaded, LIVE).get("active"));
        assertTrue((String) reloaded.get("message"), ((String) reloaded.get("message")).startsWith("Reloaded"));
        Map<String, Object> again = features().reload("world", String.valueOf(BERA), session.admin);
        assertEquals(saved, settingsRows(db));
        assertEquals(reloaded.get("revision"), again.get("revision"));
    }

    @Test
    public void aTestServerSharingTheLiveDatabaseNeverSaves() throws Exception {
        testServer = true;
        assertEquals("same keys, nothing to save with", Map.ofEntries(
                Map.entry("worldSettings", false),
                Map.entry("sharedSettingsSave", false),
                Map.entry("settingsVersion", 2),
                Map.entry("worldManagement", false),
                Map.entry("eventRuns", EventRunsRoute.VERSION),
                Map.entry("eventSettings", EventRunSettingsRoute.VERSION),
                Map.entry("winterCountdown", WinterCountdownRoute.VERSION),
                Map.entry("eventRunPresets", 1),
                Map.entry("eventRunRewards", 1),
                Map.entry("eventRunPasses", 1),
                Map.entry("winterCountdownRewards", 1)),
                settings().capabilities(session.admin));
        Profile before = service.state(BERA).profile();
        List<List<Object>> rows = settingsRows(db);
        List<ThrowingRunnable> writes = List.of(
                () -> features().save(worldSave(before.revision(), Map.of(LIVE, otherLiveValue(before))), "world",
                        String.valueOf(BERA), session.admin),
                () -> features().save(values(Map.of(AUTOSAVE_MINUTES, 9)), "server", null, session.admin),
                () -> features().save("not even JSON", "world", String.valueOf(BERA), session.admin),
                () -> settings().saveShared(new JSONObject().put(SettingsRoute.RATES, new JSONObject().put("exp", 2))
                        .toString(), session.admin));
        for (ThrowingRunnable write : writes) {
            Response refusal = refused(write);
            assertEquals(403, refusal.getStatus());
            assertEquals(SettingsWrites.Problem.READ_ONLY_TEST_SERVER.name(), body(refusal).get("code"));
            assertTrue(((String) body(refusal).get(SettingsWrites.ERROR_TEXT))
                    .contains("save them on the live server"));
        }
        assertEquals(rows, settingsRows(db));
        assertEquals(before.revision(), features().features("world", String.valueOf(BERA), session.admin)
                .get("revision"));
        assertEquals("a reload only reads", before.revision(), features().reload("world", String.valueOf(BERA),
                session.admin).get("revision"));
        assertEquals(rows, settingsRows(db));
    }

    /** The launcher-only web API of a test server serves the settings routes, so their refusals are what it gets. */
    @Test
    public void aTestServersLauncherApiServesTheSettingsRoutes() throws Exception {
        Field paths = WebApi.class.getDeclaredField("LAUNCHER_PATHS");
        paths.setAccessible(true);
        Set<?> served = (Set<?>) paths.get(null);
        for (Class<?> route : List.of(FeaturesRoute.class, SettingsRoute.class, WorldsRoute.class)) {
            String path = route.getAnnotation(Path.class).value().replaceAll("^/+|/+$", "");
            assertTrue(path, served.contains(path));
        }
    }

    @Test
    public void aCommittedServerScopeSaveIsAnsweredWithItsOutcome() throws Exception {
        int minutes = ServerFeatures.getInt(AUTOSAVE_MINUTES) == 9 ? 10 : 9;
        FeaturesRoute route = SettingsRouteFixture.features(new AtomicBoolean(), firstThen(db, con -> con,
                new AtomicBoolean(true)));
        Map<String, Object> saved = route.save(values(Map.of(AUTOSAVE_MINUTES, minutes)), "server", null,
                session.admin);
        assertEquals(SettingsWrites.Outcome.SAVED.name(), saved.get("outcome"));
        assertEquals(minutes, row(saved, AUTOSAVE_MINUTES).get("saved"));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + ServerFeatures.TABLE + " WHERE name = '"
                + AUTOSAVE_MINUTES.getKey() + "' AND value = '" + minutes + "'"));
    }

    @Test
    public void officialLikeFamiliarsHideTheSummonGaugeOnAHeroicWorld() throws Exception {
        String kronos = String.valueOf(KRONOS);
        assertEquals(true, row(features().features("world", kronos, session.admin), FAMILIAR_SUMMON_GAUGE)
                .get("applicable"));

        features().save(worldSave(service.state(KRONOS).profile().revision(),
                Map.of(HEROIC_FAMILIAR_OFFICIAL_LIKE, true)), "world", kronos, session.admin);

        Map<String, Object> after = features().features("world", kronos, session.admin);
        assertEquals(false, row(after, FAMILIAR_SUMMON_GAUGE).get("applicable"));
        assertEquals(true, row(after, HEROIC_FAMILIAR_OFFICIAL_LIKE).get("applicable"));
    }

    @Test
    public void theServerScopeHasOnlyTheSharedSettings() throws Exception {

        // a new database saves its reset zone since 70802bf48: keep it as this start read it
        db.sql("DELETE FROM " + ServerFeatures.TABLE, "INSERT INTO " + ServerFeatures.TABLE
                + " (name, value) VALUES ('unknown_legacy_key', 'keep'), ('" + LIVE.getKey() + "', '125'), ('"
                + RESET_TIME_ZONE.getKey() + "', '" + ServerFeatures.getAtBoot(RESET_TIME_ZONE) + "')");
        Map<String, Object> shared = features().features("server", null, session.admin);
        assertEquals("server", shared.get("scope"));
        assertEquals(List.of(RESET_TIME_ZONE.getKey(), AUTOSAVE_MINUTES.getKey(), CONNECTION_IDLE_SECONDS.getKey(),
                ATOMIC_CHAR_SAVE.getKey()), rows(shared).stream().map(r -> r.get("key")).toList());
        for (Map<String, Object> r : rows(shared)) {
            assertEquals("server", r.get("scope"));
            assertEquals(ServerFeatures.get(Feature.getByKey((String) r.get("key"))), r.get("active"));
        }
        assertEquals(List.of(), shared.get("presets"));
        assertEquals("rows nothing uses: unknown keys and the world settings from before the upgrade",
                Map.of("unknown_legacy_key", "keep", LIVE.getKey(), "125"), shared.get("unused"));

        List<List<Object>> beraRows = worldRows(db, BERA);
        int minutes = ServerFeatures.getInt(AUTOSAVE_MINUTES) == 9 ? 10 : 9;
        Map<String, Object> saved = features().save(values(Map.of(AUTOSAVE_MINUTES, minutes)), "server", null,
                session.admin);
        assertEquals(SettingsWrites.Outcome.SAVED.name(), saved.get("outcome"));
        assertEquals(minutes, row(saved, AUTOSAVE_MINUTES).get("saved"));
        assertEquals("needs a restart", ServerFeatures.getAtBoot(AUTOSAVE_MINUTES), row(saved, AUTOSAVE_MINUTES)
                .get("active"));
        assertEquals(ApplyStatus.PENDING_RESTART.name(), saved.get("applicationStatus"));
        assertEquals("Saved: " + AUTOSAVE_MINUTES.getLabel() + ": " + minutes + ". Takes effect at the next start: "
                + AUTOSAVE_MINUTES.getLabel() + ".", saved.get("message"));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + ServerFeatures.LOG_TABLE + " WHERE name = '"
                + AUTOSAVE_MINUTES.getKey() + "' AND new_value = '" + minutes + "' AND changed_by = 'settings-Admin'"));
        assertEquals(beraRows, worldRows(db, BERA));
    }
}
