package net.swordie.ms.world.events;

import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.events.RunOverrideStore.Scope;
import net.swordie.ms.world.events.RunOverrideStore.Stored;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.sql.Connection;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/** Runs on the disposable database: the per-run setting overrides and their run foreign key. */
public class RunOverrideStoreIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final String ADMIN = "admin";
    private static final Instant NOW = Instant.parse("2026-11-12T00:00:00Z");
    private static final String KEY = "levelCap";
    private static final String DIALOGUE_KEY = "intro";
    private static final String DIALOGUE_VALUE = "[\"Hello\"]";

    private long first;
    private long second;

    @Before
    public void setUp() throws Exception {
        db.sql("DROP TABLE IF EXISTS " + RunOverrideStore.TABLE);
        db.migrate(RunOverrideStore.MIGRATION);
        clear();
        first = insertRun("First");
        second = insertRun("Second");
    }

    @After
    public void tearDown() throws Exception {
        clear();
    }

    private void clear() throws Exception {
        db.sql("DELETE FROM " + RunOverrideStore.TABLE,
                "DELETE FROM " + BurningEventStore.CLAIMS_TABLE,
                "DELETE FROM " + BurningEventStore.ENROLLMENTS_TABLE,
                "DELETE FROM " + BurningEventStore.TRACKS_TABLE,
                "DELETE FROM " + BurningEventStore.WORLDS_TABLE,
                "DELETE FROM " + BurningEventStore.RUNS_TABLE);
    }

    private long insertRun(String name) throws Exception {
        Instant start = NOW.plus(Duration.ofDays(1));
        Instant end = start.plus(Duration.ofDays(14));
        RunDraft draft = new RunDraft(name, Set.of(), Set.of(), start, end, end, end, BurningEventData.PROFILE_ID);
        try (Connection con = db.open()) {
            return BurningEventStore.insert(con, draft, RunPhase.SCHEDULED, ADMIN, NOW);
        }
    }

    private List<Stored> read(long runId) throws Exception {
        try (Connection con = db.open()) {
            return RunOverrideStore.read(con, runId);
        }
    }

    private void put(long runId, Scope scope, String key, String value) throws Exception {
        try (Connection con = db.open()) {
            RunOverrideStore.put(con, runId, scope, key, value, ADMIN, NOW);
        }
    }

    @Test
    public void putThenReadGivesTheRow() throws Exception {
        put(first, Scope.RULE, KEY, "250");

        assertEquals(List.of(new Stored(first, Scope.RULE, KEY, "250")), read(first));
        assertTrue(read(second).isEmpty());
    }

    @Test
    public void putTwiceKeepsOneRowWithTheLaterValue() throws Exception {
        put(first, Scope.RULE, KEY, "250");
        put(first, Scope.RULE, KEY, "260");

        assertEquals(List.of(new Stored(first, Scope.RULE, KEY, "260")), read(first));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + RunOverrideStore.TABLE));
    }

    @Test
    public void removeDeletesOnlyThatRow() throws Exception {
        put(first, Scope.RULE, KEY, "250");
        put(first, Scope.DIALOGUE, DIALOGUE_KEY, DIALOGUE_VALUE);
        put(second, Scope.RULE, KEY, "300");

        try (Connection con = db.open()) {
            assertTrue(RunOverrideStore.remove(con, first, Scope.RULE, KEY));
            assertFalse(RunOverrideStore.remove(con, first, Scope.RULE, KEY));
        }

        assertEquals(List.of(new Stored(first, Scope.DIALOGUE, DIALOGUE_KEY, DIALOGUE_VALUE)), read(first));
        assertEquals(List.of(new Stored(second, Scope.RULE, KEY, "300")), read(second));
    }

    @Test
    public void readAllGroupsByRun() throws Exception {
        put(first, Scope.RULE, KEY, "250");
        put(second, Scope.DIALOGUE, DIALOGUE_KEY, DIALOGUE_VALUE);
        put(second, Scope.RULE, KEY, "300");

        Map<Long, List<Stored>> all;
        try (Connection con = db.open()) {
            all = RunOverrideStore.readAll(con);
        }

        assertEquals(Set.of(first, second), all.keySet());
        assertEquals(List.of(new Stored(first, Scope.RULE, KEY, "250")), all.get(first));
        assertEquals(2, all.get(second).size());
    }
}
