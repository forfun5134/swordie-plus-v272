package net.swordie.ms.world.settings;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.settings.WorldFeatureService.State;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static net.swordie.ms.mockutil.HeroicTestDatabase.rows;
import static net.swordie.ms.world.settings.WorldFeatureSaveIntegrationTest.*;
import static net.swordie.ms.world.settings.WorldFeatureService.ApplyStatus.*;
import static org.junit.Assert.*;

/** The settings in effect: live ones follow a save, restart ones the next start, and no world sees another's. */
public class WorldFeatureServiceTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private final Feature liveFeature = LIVE;
    private final Feature restartFeature = RESTART;
    private final List<Map.Entry<Integer, Set<Feature>>> heard = new CopyOnWriteArrayList<>();
    private File worlds;
    private Set<Integer> enabledIds;
    private WorldFeatureService service;

    @Before
    public void runningWorlds() throws Exception {
        worlds = prepareWorlds(db, folder);
        enabledIds = enabledIds(db, worlds);
        assertEquals(Set.of(BERA, KRONOS), enabledIds);
        service = started(db::open);
    }

    @After
    public void restore() throws Exception {
        FeatureOverrides.clear();
        clearWorlds(db);
    }

    /** A server start's service: every profile loaded, the enabled worlds running, its events recorded. */
    private WorldFeatureService started(WorldFeatureService.Connections connections) throws Exception {
        WorldFeatureService started = new WorldFeatureService(connections);
        started.load(startServer(db, worlds), enabledIds);
        started.addListener((worldId, changed) -> heard.add(Map.entry(worldId, changed)));
        return started;
    }

    private static Object invoke(Object target, Method method, Object[] args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    /** Every statement after the commit fails, as if the database went away between the save and its readback. */
    private static Connection failingAfterCommit(Connection con) {
        AtomicBoolean committed = new AtomicBoolean();
        return (Connection) Proxy.newProxyInstance(WorldFeatureServiceTest.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    if (committed.get() && method.getName().startsWith("prepare")) {
                        throw new SQLException("Injected readback failure");
                    }
                    Object result = invoke(con, method, args);
                    if (method.getName().equals("commit")) {
                        committed.set(true);
                    }
                    return result;
                });
    }

    @Test
    public void liveAndRestartChangesStayInTheirWorld() throws Exception {
        FeatureOverrides.installWorldFeatures(service);
        State beforeKronos = service.state(45);
        State beforeBera = service.state(1);
        assertEquals(APPLIED, beforeBera.status());
        assertNotEquals("the two worlds start from their own presets", beforeBera.runtime(), beforeKronos.runtime());
        Object oldBootValue = beforeBera.atBoot().get(restartFeature);
        int newLiveValue = otherLiveValue(beforeBera.profile());
        boolean newRestartValue = !beforeBera.profile().saved().on(restartFeature);

        State saved = service.save(1, beforeBera.profile().revision(),
                Map.of(liveFeature, newLiveValue, restartFeature, newRestartValue), ACTOR);

        assertEquals(newLiveValue, service.state(1).runtime().get(liveFeature));
        assertEquals(oldBootValue, service.state(1).runtime().get(restartFeature));
        assertEquals(newRestartValue, service.state(1).profile().saved().get(restartFeature));
        assertEquals(beforeKronos, service.state(45));
        assertEquals(PENDING_RESTART, saved.status());
        assertEquals(saved, service.state(1));
        assertEquals(beforeBera.atBoot(), saved.atBoot());
        assertEquals(read(db, BERA), saved.profile());
        assertEquals(saved.runtime(), ServerFeatures.forWorld(BERA));
        assertEquals(beforeKronos.runtime(), ServerFeatures.forWorld(KRONOS));

        State back = service.save(1, saved.profile().revision(), Map.of(restartFeature, oldBootValue), ACTOR);
        assertEquals("the saved value is the start value again", APPLIED, back.status());
        assertEquals(saved.runtime(), back.runtime());
        assertEquals(beforeKronos, service.state(45));
    }

    @Test
    public void disabledWorldHasNoAdvertisedActiveValues() throws Exception {
        for (int worldId : List.of(AURORA, RETAINED)) {
            State waiting = service.state(worldId);
            assertEquals(WAITING_FOR_START, waiting.status());
            assertFalse(waiting.enabled());
            assertEquals("the values it would start with, kept for offline processing", waiting.profile().saved(),
                    waiting.runtime());
        }
        assertTrue(service.state(BERA).enabled());
        State before = service.state(AURORA);
        int newLiveValue = otherLiveValue(before.profile());
        boolean newRestartValue = !before.profile().saved().on(restartFeature);

        State saved = service.save(AURORA, before.profile().revision(),
                Map.of(liveFeature, newLiveValue, restartFeature, newRestartValue), ACTOR);

        assertEquals(WAITING_FOR_START, saved.status());
        assertFalse(saved.enabled());
        assertEquals("saved only", before.runtime(), saved.runtime());
        assertEquals(before.atBoot(), saved.atBoot());
        assertEquals(newLiveValue, saved.profile().saved().get(liveFeature));
        assertEquals(newRestartValue, saved.profile().saved().get(restartFeature));
        assertEquals(read(db, AURORA), saved.profile());
        assertEquals("no event: nothing in play changed", List.of(), heard);

        State afterStart = started(db::open).state(AURORA);
        assertEquals("still disabled at the next start", WAITING_FOR_START, afterStart.status());
        assertEquals(saved.profile().saved(), afterStart.runtime());
    }

    @Test
    public void readbackFailureRetainsRuntime() throws Exception {
        WorldFeatureService failing = started(() -> failingAfterCommit(db.open()));
        State before = failing.state(1);
        FeatureValues beforeRuntime = before.runtime();
        int committedValue = otherLiveValue(before.profile());

        State failedReadback = failing.save(1, before.profile().revision(), Map.of(liveFeature, committedValue), ACTOR);

        assertEquals(SAVED_NOT_APPLIED, failedReadback.status());
        assertEquals(beforeRuntime, failedReadback.runtime());
        try (Connection connection = db.open()) {
            assertEquals(committedValue, WorldFeatureStore.read(connection, 1).saved().get(liveFeature));
        }
        assertEquals(failedReadback, failing.state(1));
        assertTrue(failedReadback.enabled());
        assertEquals("the committed revision, so a repeated save with the old one conflicts",
                before.profile().revision() + 1, failedReadback.profile().revision());
        assertEquals(List.of(), heard);
        assertThrows(WorldFeatureStore.StaleRevisionException.class, () -> failing.save(1,
                before.profile().revision(), Map.of(liveFeature, committedValue), ACTOR));
        List<List<Object>> historyBeforeRetry = historyRows(db);

        State retried = failing.reload(1);

        assertEquals(APPLIED, retried.status());
        assertEquals(committedValue, retried.runtime().get(liveFeature));
        assertEquals(retried, failing.state(1));
        assertEquals("a retry writes nothing", historyBeforeRetry, historyRows(db));
        assertEquals(List.of(Map.entry(BERA, Set.of(liveFeature))), heard);
    }

    @Test
    public void failedWriteLeavesSavedRuntimeAndHistory() throws Exception {
        WorldFeatureService failing = started(() -> HeroicTestDatabase.watched(db.open(), sql -> {
            if (sql.startsWith("INSERT INTO " + WorldFeatureStore.LOG_TABLE)) {
                throw new SQLException("Injected history failure");
            }
        }));
        State before = failing.state(1);
        List<List<Object>> beforeRows = worldRows(db);

        SQLException failure = assertThrows(SQLException.class, () -> failing.save(1, before.profile().revision(),
                Map.of(liveFeature, otherLiveValue(before.profile())), ACTOR));

        assertEquals("Injected history failure", failure.getMessage());
        assertEquals(before, failing.state(1));
        assertEquals(beforeRows, worldRows(db));
        assertEquals(List.of(), heard);
    }

    @Test
    public void listenersHearOnlyTheEditedWorld() throws Exception {
        State bera = service.state(BERA);
        State kronos = service.state(KRONOS);
        State aurora = service.state(AURORA);
        List<List<Object>> historyBefore = historyRows(db);

        State noOp = service.save(BERA, bera.profile().revision(), Map.of(liveFeature,
                bera.profile().saved().get(liveFeature)), ACTOR);
        assertEquals("a no-op batch changes nothing", bera, noOp);
        assertEquals(bera, service.state(BERA));
        assertEquals(historyBefore, historyRows(db));

        service.save(BERA, bera.profile().revision(), Map.of(liveFeature, otherLiveValue(bera.profile()),
                restartFeature, !bera.profile().saved().on(restartFeature)), ACTOR);
        service.save(KRONOS, kronos.profile().revision(), Map.of(restartFeature,
                !kronos.profile().saved().on(restartFeature)), ACTOR);
        service.save(AURORA, aurora.profile().revision(), Map.of(liveFeature, otherLiveValue(aurora.profile())),
                ACTOR);

        assertEquals("only Bera's live change reached gameplay", List.of(Map.entry(BERA, Set.of(liveFeature))), heard);
    }

    @Test
    public void restartAppliesSavedValueAndKeepsPlayerRecords() throws Exception {
        int account = FIXTURE_ACCOUNT + 1;
        db.sql("SET FOREIGN_KEY_CHECKS = 0",
                "INSERT INTO accounts (id, userid, worldid) VALUES (" + account + ", " + account + ", " + BERA + ")",
                "INSERT INTO characterstats (id, money, level, posMap) VALUES (" + FIXTURE_CHARACTER
                        + ", 5200000, 200, 100000000)",
                "INSERT INTO avatardata (id, characterstat) VALUES (" + FIXTURE_CHARACTER + ", " + FIXTURE_CHARACTER
                        + ")",
                "INSERT INTO characters (id, userid, accid, avatardata) VALUES (" + FIXTURE_CHARACTER + ", "
                        + account + ", " + account + ", " + FIXTURE_CHARACTER + ")",
                "SET FOREIGN_KEY_CHECKS = 1");
        List<List<Object>> playerRows = playerRows();
        State before = service.state(BERA);
        boolean newRestartValue = !before.profile().saved().on(restartFeature);
        State pending = service.save(BERA, before.profile().revision(), Map.of(restartFeature, newRestartValue),
                ACTOR);
        assertEquals(PENDING_RESTART, pending.status());
        assertEquals(before.runtime(), pending.runtime());

        State restarted = started(db::open).state(BERA);

        assertEquals(newRestartValue, restarted.runtime().get(restartFeature));
        assertEquals(newRestartValue, restarted.atBoot().get(restartFeature));
        assertEquals(APPLIED, restarted.status());
        assertEquals(pending.profile(), restarted.profile());
        assertEquals("the start keeps every account and character record", playerRows, playerRows());
    }

    private List<List<Object>> playerRows() throws SQLException {
        try (Connection con = db.open()) {
            List<List<Object>> all = new ArrayList<>(rows(con, "SELECT * FROM accounts WHERE id BETWEEN "
                    + FIXTURE_ACCOUNT + " AND " + (FIXTURE_ACCOUNT + 99) + " ORDER BY id"));
            all.addAll(rows(con, "SELECT * FROM characters WHERE id = " + FIXTURE_CHARACTER));
            all.addAll(rows(con, "SELECT * FROM characterstats WHERE id = " + FIXTURE_CHARACTER));
            all.addAll(rows(con, "SELECT * FROM avatardata WHERE id = " + FIXTURE_CHARACTER));
            assertEquals(5, all.size());
            return all;
        }
    }
}
