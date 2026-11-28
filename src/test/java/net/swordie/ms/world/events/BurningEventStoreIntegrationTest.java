package net.swordie.ms.world.events;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
import net.swordie.ms.world.registry.WorldRegistryStore;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.sql.Connection;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Runs on the disposable database: scheduling, edits against a revision, restarts, reconciliation and the login-wide
 * participation key. Fixture: two registry worlds with burning on, nothing else of this feature in the database.
 */
public class BurningEventStoreIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int SOLIS = WorldId.Euboot.getVal();
    private static final int YETI = WorldId.ArcaneKR.getVal();
    private static final int NOT_A_WORLD = 999;
    private static final int USER = 2_000_000_901;
    private static final int SOLIS_CHARACTER = 2_000_000_902;
    private static final int YETI_CHARACTER = 2_000_000_903;
    private static final String ADMIN = "admin";
    private static final Instant NOW = Instant.parse("2026-11-12T00:00:00Z");
    private static final Instant START = NOW.plus(Duration.ofDays(1));
    private static final Instant END = START.plus(Duration.ofDays(14));
    private static final Instant CLAIMS = END.plus(Duration.ofDays(7));

    private BurningEventData profile;
    private BurningEventService service;

    @Before
    public void setUp() throws Exception {
        profile = BurningEventTestProfile.write(folder.getRoot().toPath());
        clearRuns();
        try (Connection con = db.open()) {
            for (int worldId : List.of(SOLIS, YETI, NOT_A_WORLD)) {
                assertNull("another test left world " + worldId + " in the registry",
                        WorldRegistryStore.read(con, worldId));
            }
        }
        for (int worldId : List.of(SOLIS, YETI)) {
            // a row another class left behind would make the insert fail
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + worldId);
            db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) "
                    + "VALUES (" + worldId + ", 'W" + worldId + "', 'interactive', 1, TRUE)");
            FeatureOverrides.setWorld(worldId, Map.of(Feature.BURNING, true));
        }
        service = new BurningEventService(profile);
    }

    @After
    public void tearDown() throws Exception {
        FeatureOverrides.clear();
        clearRuns();
        db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id IN (" + SOLIS + ", " + YETI + ")");
    }

    private void clearRuns() throws Exception {
        db.sql("DELETE FROM " + BurningEventStore.CLAIMS_TABLE,
                "DELETE FROM " + BurningEventStore.ENROLLMENTS_TABLE,
                "DELETE FROM " + BurningEventStore.TRACKS_TABLE,
                "DELETE FROM " + BurningEventStore.WORLDS_TABLE,
                "DELETE FROM " + BurningEventStore.RUNS_TABLE);
    }

    private static RunDraft draft(Set<Integer> worlds, Instant start, Instant end) {
        return new RunDraft("Burning", worlds, Set.of(Track.HYPER_MAX, Track.BEYOND), start, end, CLAIMS, CLAIMS,
                BurningEventData.PROFILE_ID);
    }

    private BurningEventRun read(long id) throws Exception {
        try (Connection con = db.open()) {
            return BurningEventStore.read(con, id);
        }
    }

    private long runRows() throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.RUNS_TABLE);
    }

    private void enroll(long runId, int characterId, int worldId) throws Exception {
        db.sql("INSERT INTO " + BurningEventStore.ENROLLMENTS_TABLE + " (run_id, user_id, track, character_id, "
                + "world_id, enrolled_level, enrolled_at_ms, creation_evidence, state, state_changed_at_ms) VALUES ("
                + runId + ", " + USER + ", '" + Track.HYPER_MAX.name() + "', " + characterId + ", " + worldId
                + ", 200, " + START.toEpochMilli() + ", 'EXISTING', 'ENROLLED', " + START.toEpochMilli() + ")");
    }

    private static Reason refusal(Refusable action) throws Exception {
        try {
            action.run();
        } catch (BurningEventRefusal e) {
            return e.reason();
        }
        throw new AssertionError("not refused");
    }

    @FunctionalInterface
    private interface Refusable {
        void run() throws Exception;
    }

    @Test
    public void aScheduledRunIsStoredAsDrafted() throws Exception {
        RunDraft draft = draft(Set.of(SOLIS, YETI), START, END);

        BurningEventRun run = service.schedule(draft, NOW, ADMIN);

        assertEquals(draft, run.config());
        assertEquals(run, read(run.id()));
        assertEquals(RunPhase.SCHEDULED, run.recordedPhase());
        assertEquals(List.of(run), service.runs());
    }

    @Test
    public void aRestartCatchesUpOnBoundariesThatPassedWhileOff() throws Exception {
        long id = service.schedule(draft(Set.of(SOLIS), START, END), NOW, ADMIN).id();
        Instant afterEnd = END.plus(Duration.ofHours(1));

        BurningEventService restarted = new BurningEventService(profile);
        assertTrue(restarted.runs().isEmpty());
        restarted.reconcile(afterEnd);

        assertEquals(RunPhase.CLAIM_ONLY, read(id).recordedPhase());
        assertEquals(List.of(read(id)), restarted.runs());
        Optional<EventContext> context = restarted.context(USER, SOLIS_CHARACTER, SOLIS, Track.HYPER_MAX, afterEnd);
        assertTrue(context.isPresent());
        assertEquals(RunPhase.CLAIM_ONLY, context.get().phase());
        assertFalse(context.get().progressionOpen());
        assertTrue(context.get().claimsOpen());
    }

    @Test
    public void repeatedReconciliationChangesNothing() throws Exception {
        long id = service.schedule(draft(Set.of(SOLIS), START, END), NOW, ADMIN).id();
        service.reconcile(START);
        List<List<Object>> once;
        try (Connection con = db.open()) {
            once = HeroicTestDatabase.rows(con, "SELECT * FROM " + BurningEventStore.RUNS_TABLE);
        }

        service.reconcile(START.plusSeconds(60));
        new BurningEventService(profile).reconcile(START.plusSeconds(120));

        try (Connection con = db.open()) {
            assertEquals(once, HeroicTestDatabase.rows(con, "SELECT * FROM " + BurningEventStore.RUNS_TABLE));
        }
        assertEquals(RunPhase.ACTIVE, read(id).recordedPhase());
    }

    @Test
    public void anEditAgainstAnOldRevisionIsRefusedAndWritesNothing() throws Exception {
        BurningEventRun run = service.schedule(draft(Set.of(SOLIS), START, END), NOW, ADMIN);
        BurningEventRun edited = service.edit(run.id(), run.revision(), draft(Set.of(SOLIS, YETI), START, END), NOW,
                ADMIN);
        assertTrue(edited.revision() > run.revision());

        assertEquals(Reason.STALE_REVISION, refusal(() -> service.edit(run.id(), run.revision(),
                draft(Set.of(YETI), START, END), NOW, ADMIN)));
        assertEquals(Reason.STALE_REVISION, refusal(() -> service.cancel(run.id(), run.revision(), NOW, ADMIN)));
        assertEquals(Reason.STALE_REVISION, refusal(() -> service.end(run.id(), run.revision(), START, ADMIN)));
        assertEquals(edited, read(run.id()));

        BurningEventRun cancelled = service.cancel(run.id(), edited.revision(), NOW, ADMIN);
        assertEquals(RunPhase.CANCELLED, cancelled.phase(START));
        assertEquals(cancelled, read(run.id()));
    }

    @Test
    public void anActiveRunIsEndedNotCancelledAndOnlyItsDeadlinesMayMoveLater() throws Exception {
        BurningEventRun run = service.schedule(draft(Set.of(SOLIS), START, END), NOW, ADMIN);
        Instant during = START.plus(Duration.ofDays(2));
        RunDraft later = new RunDraft("Burning", Set.of(SOLIS), Set.of(Track.HYPER_MAX, Track.BEYOND), START, END,
                CLAIMS.plus(Duration.ofDays(1)), CLAIMS.plus(Duration.ofDays(2)), BurningEventData.PROFILE_ID);

        assertEquals(Reason.NOT_CANCELLABLE, refusal(() -> service.cancel(run.id(), run.revision(), during, ADMIN)));
        assertEquals(Reason.NOT_EDITABLE, refusal(() -> service.edit(run.id(), run.revision(),
                draft(Set.of(SOLIS, YETI), START, END), during, ADMIN)));
        BurningEventRun extended = service.edit(run.id(), run.revision(), later, during, ADMIN);
        assertEquals(later, extended.config());

        BurningEventRun ended = service.end(run.id(), extended.revision(), during, ADMIN);

        assertEquals(during, ended.endedEarlyAt());
        assertEquals(RunPhase.CLAIM_ONLY, read(run.id()).phase(during));
        assertEquals(RunPhase.CLAIM_ONLY, read(run.id()).recordedPhase());
        assertEquals(Reason.NOT_ACTIVE, refusal(() -> service.end(run.id(), ended.revision(), during, ADMIN)));
    }

    @Test
    public void deadlinesOfARunWithParticipantsCanBeExtended() throws Exception {
        BurningEventRun run = service.schedule(draft(Set.of(SOLIS), START, END), NOW, ADMIN);
        Instant during = START.plus(Duration.ofDays(2));
        enroll(run.id(), SOLIS_CHARACTER, SOLIS);
        db.sql("INSERT INTO " + BurningEventStore.CLAIMS_TABLE + " (run_id, user_id, track, claim_key, character_id, "
                + "world_id, state, created_at_ms) VALUES (" + run.id() + ", " + USER + ", '" + Track.HYPER_MAX.name()
                + "', 'level:220', " + SOLIS_CHARACTER + ", " + SOLIS + ", 'APPLIED', " + during.toEpochMilli() + ")");
        RunDraft later = new RunDraft("Burning", Set.of(SOLIS), Set.of(Track.HYPER_MAX, Track.BEYOND), START, END,
                CLAIMS.plus(Duration.ofDays(1)), CLAIMS.plus(Duration.ofDays(1)), BurningEventData.PROFILE_ID);

        BurningEventRun extended = service.edit(run.id(), run.revision(), later, during, ADMIN);

        assertEquals(later, extended.config());
        assertEquals(later, read(run.id()).config());
        assertEquals(Map.of(Track.HYPER_MAX, 1), service.participants().get(run.id()));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.CLAIMS_TABLE + " WHERE run_id = "
                + run.id()));
    }

    @Test
    public void aScheduledRunKeepsItsUnchangedMembersWhenEdited() throws Exception {
        BurningEventRun run = service.schedule(draft(Set.of(SOLIS), START, END), NOW, ADMIN);

        RunDraft changed = new RunDraft("Burning", Set.of(YETI), Set.of(Track.HYPER_MAX, Track.TERA_BLINK), START, END,
                CLAIMS, CLAIMS, BurningEventData.PROFILE_ID);
        BurningEventRun edited = service.edit(run.id(), run.revision(), changed, NOW, ADMIN);

        assertEquals(changed, edited.config());
        assertEquals(changed, read(run.id()).config());
    }

    @Test
    public void aNewRunHasItsOwnHistory() throws Exception {
        BurningEventRun first = service.schedule(draft(Set.of(SOLIS), START, END), NOW, ADMIN);
        enroll(first.id(), SOLIS_CHARACTER, SOLIS);
        Instant later = END.plus(Duration.ofDays(30));

        BurningEventRun second = service.schedule(new RunDraft("Burning again", Set.of(SOLIS), Set.of(Track.HYPER_MAX),
                later, later.plus(Duration.ofDays(14)), later.plus(Duration.ofDays(14)),
                later.plus(Duration.ofDays(14)), BurningEventData.PROFILE_ID), END, ADMIN);
        enroll(second.id(), SOLIS_CHARACTER, SOLIS);

        assertNotEquals(first.id(), second.id());
        Map<Long, Map<Track, Integer>> counts = service.participants();
        assertEquals(Map.of(Track.HYPER_MAX, 1), counts.get(first.id()));
        assertEquals(Map.of(Track.HYPER_MAX, 1), counts.get(second.id()));
        assertEquals(second.id(), service.context(USER, SOLIS_CHARACTER, SOLIS, Track.HYPER_MAX, later).get().run().id());
    }

    @Test
    public void oneLoginSharesItsParticipationAcrossTheRunsWorlds() throws Exception {
        BurningEventRun run = service.schedule(draft(Set.of(SOLIS, YETI), START, END), NOW, ADMIN);
        service.reconcile(START);

        EventContext inSolis = service.context(USER, SOLIS_CHARACTER, SOLIS, Track.HYPER_MAX, START).orElseThrow();
        EventContext inYeti = service.context(USER, YETI_CHARACTER, YETI, Track.HYPER_MAX, START).orElseThrow();
        assertEquals(inSolis.quotaKey(), inYeti.quotaKey());
        assertEquals(run.id(), inSolis.run().id());
        assertEquals(YETI, inYeti.worldId());

        enroll(run.id(), SOLIS_CHARACTER, SOLIS);
        // a character has one place per run and event; how many characters a login has is the run's burn limit
        assertThrows(SQLIntegrityConstraintViolationException.class, () -> enroll(run.id(), SOLIS_CHARACTER, SOLIS));
        assertEquals(Map.of(Track.HYPER_MAX, 1), service.participants().get(run.id()));
        assertTrue(service.context(USER, SOLIS_CHARACTER, SOLIS, Track.ITEM_BURNING_PLUS, START).isEmpty());
        assertTrue(service.context(USER, SOLIS_CHARACTER, NOT_A_WORLD, Track.HYPER_MAX, START).isEmpty());
    }

    @Test
    public void participationOutlivesTheCharacter() throws Exception {
        BurningEventRun run = service.schedule(draft(Set.of(SOLIS), START, END), NOW, ADMIN);
        db.player(SOLIS_CHARACTER, SOLIS_CHARACTER, USER, WorldType.Normal);
        enroll(run.id(), SOLIS_CHARACTER, SOLIS);

        db.clearCharacters(SOLIS_CHARACTER, SOLIS_CHARACTER);

        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.ENROLLMENTS_TABLE
                + " WHERE character_id = " + SOLIS_CHARACTER));
    }

    @Test
    public void aMissingWorldIsRefusedAndNothingIsWritten() throws Exception {
        assertEquals(Reason.UNKNOWN_WORLD, refusal(() -> service.schedule(draft(Set.of(SOLIS, NOT_A_WORLD), START, END),
                NOW, ADMIN)));
        db.sql("UPDATE " + WorldRegistryStore.TABLE + " SET deleted = TRUE WHERE world_id = " + YETI);
        assertEquals(Reason.UNKNOWN_WORLD, refusal(() -> service.schedule(draft(Set.of(YETI), START, END), NOW,
                ADMIN)));
        assertEquals(0, runRows());
    }

    @Test
    public void aWorldWithBurningOffTakesARunAndKeepsItsSetting() throws Exception {
        FeatureOverrides.setWorld(YETI, Map.of(Feature.BURNING, false));

        BurningEventRun run = service.schedule(draft(Set.of(SOLIS, YETI), START, END), NOW, ADMIN);

        assertEquals(Set.of(SOLIS, YETI), read(run.id()).config().worlds());
        assertFalse(ServerFeatures.forWorld(YETI).on(Feature.BURNING));
        assertEquals(1, runRows());
    }

    @Test
    public void anOverlapWithAStoredRunIsRefused() throws Exception {
        service.schedule(draft(Set.of(SOLIS), START, END), NOW, ADMIN);

        assertEquals(Reason.OVERLAP, refusal(() -> service.schedule(draft(Set.of(YETI, SOLIS), START.plusSeconds(60),
                END), NOW, ADMIN)));
        assertEquals(1, runRows());
    }

    @Test
    public void anUpgradeStartsNoRun() throws Exception {
        db.migrate(BurningEventStore.MIGRATION);
        db.migrate(BurningEventStore.MIGRATION);

        service.reconcile(START);

        assertEquals(0, runRows());
        assertTrue(service.runs().isEmpty());
        for (Track track : Track.values()) {
            assertTrue(service.context(USER, SOLIS_CHARACTER, SOLIS, track, START).isEmpty());
        }
    }
}
