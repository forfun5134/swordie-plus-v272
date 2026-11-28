package net.swordie.ms.world.events;

import net.swordie.ms.client.character.events.BurningEventEnrollment;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.world.events.DefaultRuns.DefaultRun;
import net.swordie.ms.world.registry.WorldRegistryStore;
import org.apache.logging.log4j.Level;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.sql.Connection;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Runs on the disposable database shaped like the live one: the old default run (recorded under its key, with no
 * participants) is cancelled and v272's default takes its place once; a run with participants is kept; the
 * Challenger-world default waits for a Challenger world.
 */
public class DefaultRunsIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final int BERA = WorldId.Bera.getVal();
    private static final int KRONOS = WorldId.Kronos.getVal();
    private static final int CHALLENGER = WorldId.Challenger.getVal();
    private static final String CHALLENGER_KEY = "v272-challenger-2026-11";
    private static final String ADMIN = "admin";
    /** the first start of this build on the live server */
    private static final Instant NOW = Instant.parse("2026-11-21T20:00:30Z");
    /** when the 271.5 server scheduled the old default: its start had passed, so it began the next minute */
    private static final Instant OLD_SEEDED = Instant.parse("2026-11-16T12:00:30Z");
    private static final int USER = 2_000_000_961;
    private static final int CHARACTER = 2_000_000_962;

    private BurningEventService service;

    @Before
    public void setUp() throws Exception {
        clear();
        for (int worldId : List.of(BERA, KRONOS)) {
            db.sql("INSERT IGNORE INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, "
                    + "is_open) VALUES (" + worldId + ", 'W" + worldId + "', 'interactive', 1, TRUE)");
        }
        db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + CHALLENGER);
        service = new BurningEventService(BurningEventData.load());
    }

    @After
    public void tearDown() throws Exception {
        FeatureOverrides.clear();
        clear();
        db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + CHALLENGER);
    }

    private void clear() throws Exception {
        db.sql("DELETE FROM " + DefaultRuns.TABLE,
                "DELETE FROM " + RunOverrideStore.TABLE,
                "DELETE FROM " + BurningEventStore.CLAIMS_TABLE,
                "DELETE FROM " + BurningEventEnrollment.RECIPIENTS_TABLE,
                "DELETE FROM " + BurningEventStore.ENROLLMENTS_TABLE,
                "DELETE FROM " + BurningEventStore.TRACKS_TABLE,
                "DELETE FROM " + BurningEventStore.WORLDS_TABLE,
                "DELETE FROM " + BurningEventStore.RUNS_TABLE);
    }

    private static DefaultRun shipped(String key) {
        return DefaultRuns.all().stream().filter(r -> r.key().equals(key)).findFirst().orElseThrow();
    }

    /** The old default as the 271.5 server stored it: run 1, recorded under its key, the upgrade not run yet. */
    private long oldDefault() throws Exception {
        return oldDefault(EnumSet.of(Track.HYPER_MAX, Track.BEYOND));
    }

    /** @param tracks the old default's events (a copied database may hold another shape) */
    private long oldDefault(Set<Track> tracks) throws Exception {
        try (Connection con = db.open()) {
            con.setAutoCommit(false);
            long id = BurningEventStore.insert(con, RunDraft.of("Hyper Burning MAX and Burning Beyond",
                    Set.of(BERA, KRONOS), tracks,
                    Instant.parse("2026-11-16T12:01:00Z"), Instant.parse("2027-02-09T23:59:00Z"),
                    BurningEventData.PROFILE_ID), RunPhase.SCHEDULED, BurningEventService.DEFAULT_ACTOR, OLD_SEEDED);
            DefaultRuns.record(con, DefaultRuns.OLD_DEFAULT, id, OLD_SEEDED);
            con.commit();
            return id;
        }
    }

    private RunPhase recorded(long runId) throws Exception {
        try (Connection con = db.open()) {
            return BurningEventStore.read(con, runId).phase(NOW.plus(Duration.ofMinutes(5)));
        }
    }

    private List<RunOverrideStore.Stored> rows(long runId) throws Exception {
        try (Connection con = db.open()) {
            return RunOverrideStore.read(con, runId);
        }
    }

    private List<BurningEventRun> live() throws Exception {
        try (Connection con = db.open()) {
            return BurningEventStore.readAll(con, false).stream().filter(r -> r.cancelledAt() == null).toList();
        }
    }

    /** The live first start's order: the upgrade gives run 1 271.5's values, then the defaults replace it. */
    private void firstStart(BurningEventService server, Instant at) throws Exception {
        server.keepOldRunsOn2715(at);
        server.seedDefaults(at);
        server.reconcile(at);
    }

    @Test
    public void liveShapeReplacesRun1() throws Exception {
        long run1 = oldDefault();
        service.reconcile(NOW);
        assertEquals(RunPhase.ACTIVE, service.run(run1).orElseThrow().phase(NOW));

        firstStart(service, NOW);

        assertFalse("the upgrade gave run 1 the 271.5 values first", rows(run1).isEmpty());
        assertEquals(RunPhase.CANCELLED, recorded(run1));
        List<BurningEventRun> runs = live();
        assertEquals("no Challenger world: only v272's default", 1, runs.size());
        BurningEventRun v272 = runs.get(0);
        assertEquals(Set.of(BERA, KRONOS), v272.config().worlds());
        assertEquals(EnumSet.of(Track.HYPER_MAX, Track.BEYOND, Track.TERA_BLINK), v272.config().tracks());
        assertEquals(Instant.parse("2026-11-21T20:01:00Z"), v272.config().start());
        assertEquals(Instant.parse("2027-02-09T23:59:00Z"), v272.config().end());
        assertEquals("the v272 preset is the shipped profile", List.of(), rows(v272.id()));
        assertEquals(v272.id(), db.scalar("SELECT run_id FROM " + DefaultRuns.TABLE + " WHERE default_key = '"
                + DefaultRuns.V272 + "'"));
        assertEquals("the Challenger default isn't recorded while it waits", 0L, db.scalar("SELECT COUNT(*) FROM "
                + DefaultRuns.TABLE + " WHERE default_key = '" + CHALLENGER_KEY + "'"));
    }

    @Test
    public void secondStartDoesNothing() throws Exception {
        long run1 = oldDefault();
        firstStart(service, NOW);
        long runs = db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.RUNS_TABLE);
        long overrides = db.scalar("SELECT COUNT(*) FROM " + RunOverrideStore.TABLE);

        BurningEventService restarted = new BurningEventService(BurningEventData.load());
        firstStart(restarted, NOW.plus(Duration.ofHours(1)));

        assertEquals(runs, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.RUNS_TABLE));
        assertEquals(overrides, db.scalar("SELECT COUNT(*) FROM " + RunOverrideStore.TABLE));
        assertEquals(RunPhase.CANCELLED, recorded(run1));
        assertEquals(1, live().size());
    }

    @Test
    public void run1WithEnrollmentIsKept() throws Exception {
        long run1 = oldDefault();
        db.sql("INSERT INTO " + BurningEventStore.ENROLLMENTS_TABLE + " (run_id, user_id, track, character_id, "
                + "world_id, enrolled_level, enrolled_at_ms, creation_evidence, state, state_changed_at_ms) VALUES ("
                + run1 + ", " + USER + ", '" + Track.HYPER_MAX.name() + "', " + CHARACTER + ", " + BERA + ", 30, "
                + NOW.toEpochMilli() + ", 'EXISTING', 'ENROLLED', " + NOW.toEpochMilli() + ")");

        firstStart(service, NOW);

        assertEquals(RunPhase.ACTIVE, recorded(run1));
        assertEquals("run 1 stays the only run", List.of(run1), live().stream().map(BurningEventRun::id).toList());
        firstStart(new BurningEventService(BurningEventData.load()), NOW.plus(Duration.ofMinutes(1)));
        assertEquals("and a later start leaves it alone", List.of(run1),
                live().stream().map(BurningEventRun::id).toList());
        assertEquals("the default waits, unrecorded", 0L, recordedCount(DefaultRuns.V272));
    }

    @Test
    public void run1WithAnElevenStageStartIsKept() throws Exception {
        long run1 = oldDefault(EnumSet.of(Track.HYPER_MAX, Track.BEYOND, Track.ITEM_BURNING_PLUS));
        try (Connection con = db.open()) {
            con.setAutoCommit(false);
            BurningEventStore.insertElevenStageStart(con, run1, USER, USER, CHARACTER, BERA, NOW, "receipt");
            con.commit();
        }

        firstStart(service, NOW);

        assertEquals(RunPhase.ACTIVE, recorded(run1));
        assertEquals(List.of(run1), live().stream().map(BurningEventRun::id).toList());
    }

    @Test
    public void challengerRunWaitsForWorld() throws Exception {
        service.seedDefaults(NOW);
        assertEquals(0L, db.scalar("SELECT COUNT(*) FROM " + DefaultRuns.TABLE + " WHERE default_key = '"
                + CHALLENGER_KEY + "'"));

        db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) "
                + "VALUES (" + CHALLENGER + ", 'Challenger', 'interactive', 1, TRUE)");
        FeatureOverrides.setWorld(CHALLENGER, Map.of(Feature.CHALLENGER_WORLD, true));
        Instant tick = NOW.plus(Duration.ofMinutes(1));
        service.seedDefaults(tick);

        BurningEventRun challenger = live().stream().filter(r -> r.offers(Track.TERA_BURNING)).findFirst()
                .orElseThrow();
        assertEquals(Set.of(CHALLENGER), challenger.config().worlds());
        assertEquals(EnumSet.of(Track.TERA_BURNING, Track.ITEM_BURNING_PLUS), challenger.config().tracks());
        assertEquals(Instant.parse("2026-11-21T20:02:00Z"), challenger.config().start());
        assertEquals(challenger.id(), db.scalar("SELECT run_id FROM " + DefaultRuns.TABLE + " WHERE default_key = '"
                + CHALLENGER_KEY + "'"));
        assertEquals("the first default never takes the Challenger world", Set.of(BERA, KRONOS), live().stream()
                .filter(r -> r.offers(Track.HYPER_MAX)).findFirst().orElseThrow().config().worlds());
    }

    @Test
    public void startInThePastStartsNextMinute() throws Exception {
        Optional<BurningEventRun> seeded = service.seedDefault(shipped(DefaultRuns.V272), NOW);

        BurningEventRun run = seeded.orElseThrow();
        assertEquals(Instant.parse("2026-11-21T20:01:00Z"), run.config().start());
        assertEquals(RunPhase.SCHEDULED, run.phase(NOW));
        assertEquals(BurningEventService.DEFAULT_ACTOR, run.createdBy());
    }

    @Test
    public void aListedWorldThatIsntOpenIsLeftOut() throws Exception {
        service = new BurningEventService(BurningEventData.load(),
                record -> record.worldId() == KRONOS ? RunWorlds.NO_PROFILE : null);

        BurningEventRun run = service.seedDefault(shipped(DefaultRuns.V272), NOW).orElseThrow();

        assertEquals(Set.of(BERA), run.config().worlds());
    }

    @Test
    public void theReplacementTakesNoNoteOfBurningOff() throws Exception {
        FeatureOverrides.setWorld(KRONOS, Map.of(Feature.BURNING, false));

        BurningEventRun run = service.seedDefault(shipped(DefaultRuns.V272), NOW).orElseThrow();

        assertEquals("the run governs the burn there", Set.of(BERA, KRONOS), run.config().worlds());
    }

    @Test
    public void aTestServerOnTheLiveDatabaseWritesNothing() throws Exception {
        long run1 = oldDefault();
        long records = db.scalar("SELECT COUNT(*) FROM " + DefaultRuns.TABLE);
        BurningEventService readOnly = new BurningEventService(BurningEventData.load(), RunWorlds.REGISTERED,
                () -> true);

        assertEquals(List.of(), readOnly.keepOldRunsOn2715(NOW));
        readOnly.seedDefaults(NOW);
        readOnly.reconcile(NOW);

        assertEquals(records, db.scalar("SELECT COUNT(*) FROM " + DefaultRuns.TABLE));
        assertEquals(List.of(), rows(run1));
        assertEquals(1L, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.RUNS_TABLE));
        try (Connection con = db.open()) {
            assertEquals("the recorded phase stays the old server's", RunPhase.SCHEDULED,
                    BurningEventStore.read(con, run1).recordedPhase());
        }
        assertEquals("it still reads the runs", 1, readOnly.runs().size());
    }

    @Test
    public void anOldDefaultAnAdminCancelledIsNotReplacedTwice() throws Exception {
        long run1 = oldDefault();
        service.reconcile(OLD_SEEDED);
        service.cancel(run1, service.run(run1).orElseThrow().revision(), OLD_SEEDED, ADMIN);

        firstStart(service, NOW);

        assertEquals(RunPhase.CANCELLED, recorded(run1));
        assertEquals("v272's default still comes", 1, live().size());
    }

    private long recordedCount(String key) throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + DefaultRuns.TABLE + " WHERE default_key = '" + key + "'");
    }

    private void enroll(long runId) throws Exception {
        db.sql("INSERT INTO " + BurningEventStore.ENROLLMENTS_TABLE + " (run_id, user_id, track, character_id, "
                + "world_id, enrolled_level, enrolled_at_ms, creation_evidence, state, state_changed_at_ms) VALUES ("
                + runId + ", " + USER + ", '" + Track.HYPER_MAX.name() + "', " + CHARACTER + ", " + BERA + ", 30, "
                + NOW.toEpochMilli() + ", 'EXISTING', 'ENROLLED', " + NOW.toEpochMilli() + ")");
    }

    @Test
    public void theChallengerDefaultComesAfterAnAdminsRuns() throws Exception {
        Instant later = NOW.plus(Duration.ofDays(200));
        RunDraft admins = RunDraft.of("Admin's", Set.of(BERA), Set.of(Track.HYPER_MAX), later,
                later.plus(Duration.ofDays(7)), BurningEventData.PROFILE_ID);
        service.schedule(admins, NOW, ADMIN);
        BurningEventRun cancelled = service.schedule(RunDraft.of("Admin's cancelled", Set.of(BERA),
                Set.of(Track.BEYOND), later, later.plus(Duration.ofDays(7)), BurningEventData.PROFILE_ID), NOW, ADMIN);
        service.cancel(cancelled.id(), cancelled.revision(), NOW, ADMIN);

        service.seedDefaults(NOW);
        assertEquals("it waits, unrecorded", 0L, recordedCount(CHALLENGER_KEY));
        assertEquals("v272's default came too", 1L, recordedCount(DefaultRuns.V272));

        db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) "
                + "VALUES (" + CHALLENGER + ", 'Challenger', 'interactive', 1, TRUE)");
        FeatureOverrides.setWorld(CHALLENGER, Map.of(Feature.CHALLENGER_WORLD, true));
        service.seedDefaults(NOW.plus(Duration.ofMinutes(1)));

        assertEquals(Set.of(CHALLENGER), live().stream().filter(r -> r.offers(Track.TERA_BURNING)).findFirst()
                .orElseThrow().config().worlds());
    }

    @Test
    public void aKeptRun1IsReplacedOnceAnAdminCancelsIt() throws Exception {
        long run1 = oldDefault();
        enroll(run1);
        try (SettingsRouteFixture.Logs logs = SettingsRouteFixture.Logs.of(BurningEventService.class.getName())) {
            firstStart(service, NOW);
            firstStart(service, NOW.plus(Duration.ofMinutes(1)));
            assertEquals("unrecorded", 0L, recordedCount(DefaultRuns.V272));
            assertEquals("logged once", 1, logs.messages(Level.ERROR).stream()
                    .filter(m -> m.contains("run " + run1)).count());
        }

        try (Connection con = db.open()) {
            con.setAutoCommit(false);
            BurningEventRun run = BurningEventStore.read(con, run1);
            assertTrue(BurningEventStore.settle(con, run1, run.revision(), true, RunPhase.CANCELLED, ADMIN,
                    NOW.plus(Duration.ofMinutes(2))));
            con.commit();
        }
        Instant tick = NOW.plus(Duration.ofMinutes(3));
        service.seedDefaults(tick);

        BurningEventRun v272 = live().stream().filter(r -> r.offers(Track.TERA_BLINK)).findFirst().orElseThrow();
        assertEquals(Set.of(BERA, KRONOS), v272.config().worlds());
        assertEquals(v272.id(), db.scalar("SELECT run_id FROM " + DefaultRuns.TABLE + " WHERE default_key = '"
                + DefaultRuns.V272 + "'"));
    }

    @Test
    public void aKeptRun1AnAdminEndedLetsTheDefaultInBesideIt() throws Exception {
        long run1 = oldDefault();
        enroll(run1);
        firstStart(service, NOW);

        Instant ended = NOW.plus(Duration.ofMinutes(2));
        service.reconcile(ended);
        service.end(run1, service.run(run1).orElseThrow().revision(), ended, ADMIN);
        service.seedDefaults(ended.plus(Duration.ofMinutes(1)));

        assertEquals("its claims stay open", RunPhase.CLAIM_ONLY, recorded(run1));
        assertEquals(2, live().size());
        assertTrue(live().stream().anyMatch(r -> r.offers(Track.TERA_BLINK)));
    }

    @Test
    public void run1WithARecipientRowAloneIsKept() throws Exception {
        long run1 = oldDefault();
        // a copied database may hold a recipient whose enrollment is gone; the foreign key forbids it otherwise
        db.sql("SET FOREIGN_KEY_CHECKS = 0",
                "INSERT INTO " + BurningEventEnrollment.RECIPIENTS_TABLE + " (run_id, user_id, track, seq, "
                        + "character_id, world_id, enrolled_level, enrolled_at_ms, creation_evidence) VALUES (" + run1
                        + ", " + USER + ", '" + Track.HYPER_MAX.name() + "', 1, " + CHARACTER + ", " + BERA + ", 30, "
                        + NOW.toEpochMilli() + ", 'EXISTING')",
                "SET FOREIGN_KEY_CHECKS = 1");

        firstStart(service, NOW);

        assertEquals(RunPhase.ACTIVE, recorded(run1));
        assertEquals(List.of(run1), live().stream().map(BurningEventRun::id).toList());
    }

    @Test
    public void aRefusedDefaultIsLoggedOnce() throws Exception {
        service.schedule(RunDraft.of("Admin's", Set.of(BERA), Set.of(Track.HYPER_MAX),
                NOW.plus(Duration.ofDays(1)), NOW.plus(Duration.ofDays(8)), BurningEventData.PROFILE_ID), NOW, ADMIN);
        try (SettingsRouteFixture.Logs logs = SettingsRouteFixture.Logs.of(BurningEventService.class.getName())) {
            service.seedDefault(shipped(DefaultRuns.V272), NOW);
            service.seedDefault(shipped(DefaultRuns.V272), NOW.plus(Duration.ofMinutes(1)));

            assertEquals(1, logs.messages(Level.ERROR).stream()
                    .filter(m -> m.contains(DefaultRuns.V272)).count());
        }
        assertEquals("tried again later", 0L, recordedCount(DefaultRuns.V272));
    }
}
