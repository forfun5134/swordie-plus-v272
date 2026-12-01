package net.swordie.ms.world.events;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

/** A run's phase over time and the rules a draft must meet, without a database. */
public class BurningEventScheduleTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int BERA = 1;
    private static final int KRONOS = 45;
    private static final int NOT_A_WORLD = 999;
    private static final Instant NOW = Instant.parse("2026-11-12T00:00:00Z");
    private static final Instant START = NOW.plus(Duration.ofDays(1));
    private static final Instant END = START.plus(Duration.ofDays(14));
    private static final Instant CLAIMS = END.plus(Duration.ofDays(7));
    private static final IntPredicate KNOWN = id -> id == BERA || id == KRONOS;

    private BurningEventData profile;

    @Before
    public void writeProfile() throws Exception {
        profile = BurningEventTestProfile.write(folder.getRoot().toPath());
    }

    private static RunDraft draft(Set<Integer> worlds, Set<Track> tracks, Instant start, Instant end) {
        return new RunDraft("Burning", worlds, tracks, start, end, end, end, BurningEventData.PROFILE_ID);
    }

    private static RunDraft hyper(Set<Integer> worlds, Instant start, Instant end) {
        return draft(worlds, Set.of(Track.HYPER_MAX), start, end);
    }

    private static BurningEventRun run(long id, RunDraft config) {
        return new BurningEventRun(id, config, null, null, RunPhase.SCHEDULED, 0, "admin", NOW);
    }

    private static BurningEventRun withClaims() {
        return run(1, new RunDraft("Burning", Set.of(BERA), Set.of(Track.HYPER_MAX), START, END, CLAIMS, CLAIMS,
                BurningEventData.PROFILE_ID));
    }

    private void validate(RunDraft draft, Collection<BurningEventRun> others) throws BurningEventRefusal {
        BurningEventService.validate(draft, profile, others, KNOWN, NOW);
    }

    private Reason refused(RunDraft draft, Collection<BurningEventRun> others) {
        try {
            validate(draft, others);
        } catch (BurningEventRefusal e) {
            return e.reason();
        }
        throw new AssertionError("accepted " + draft);
    }

    @Test
    public void scheduledBeforeStart() {
        assertEquals(RunPhase.SCHEDULED, withClaims().phase(START.minusMillis(1)));
    }

    @Test
    public void activeAtStart() {
        assertEquals(RunPhase.ACTIVE, withClaims().phase(START));
        assertTrue(withClaims().phase(END.minusMillis(1)).progressionOpen());
    }

    @Test
    public void progressionClosesAtEndAndClaimsStayOpen() {
        RunPhase phase = withClaims().phase(END);

        assertEquals(RunPhase.CLAIM_ONLY, phase);
        assertFalse(phase.progressionOpen());
        assertTrue(phase.claimsOpen());
    }

    @Test
    public void claimsCloseAtTheDeadline() {
        assertTrue(withClaims().phase(CLAIMS.minusMillis(1)).claimsOpen());
        assertEquals(RunPhase.ENDED, withClaims().phase(CLAIMS));
        assertFalse(RunPhase.ENDED.claimsOpen());
    }

    @Test
    public void claimDeadlineAtTheEndGoesStraightToEnded() {
        assertEquals(RunPhase.ENDED, run(1, hyper(Set.of(BERA), START, END)).phase(END));
    }

    @Test
    public void aCancelledRunStaysCancelled() {
        BurningEventRun cancelled = withClaims().cancelled(NOW);

        for (Instant at : List.of(NOW, START, END, CLAIMS)) {
            assertEquals(RunPhase.CANCELLED, cancelled.phase(at));
        }
    }

    @Test
    public void anEarlyEndClosesProgressionButKeepsTheClaimDeadline() {
        Instant early = START.plus(Duration.ofDays(2));
        BurningEventRun ended = withClaims().endedEarly(early);

        assertEquals(RunPhase.ACTIVE, ended.phase(early.minusMillis(1)));
        assertEquals(RunPhase.CLAIM_ONLY, ended.phase(early));
        assertEquals(early, ended.progressionEnd());
        assertEquals(CLAIMS, ended.config().claimDeadline());
        assertEquals(RunPhase.ENDED, ended.phase(CLAIMS));
    }

    @Test
    public void onlyAScheduledRunCanBeCancelledAndOnlyAnActiveOneEnded() throws Exception {
        BurningEventRun run = withClaims();

        BurningEventService.checkCancel(run, NOW);
        assertCode(Reason.NOT_CANCELLABLE, () -> BurningEventService.checkCancel(run, START));
        assertCode(Reason.NOT_ACTIVE, () -> BurningEventService.checkEnd(run, NOW));
        BurningEventService.checkEnd(run, START);
        assertCode(Reason.NOT_ACTIVE, () -> BurningEventService.checkEnd(run, END));
        assertCode(Reason.NOT_ACTIVE, () -> BurningEventService.checkEnd(run.cancelled(NOW), START));
    }

    private static void assertCode(Reason reason, Refusable action) {
        try {
            action.run();
        } catch (BurningEventRefusal e) {
            assertEquals(reason, e.reason());
            return;
        }
        throw new AssertionError("not refused: expected " + reason);
    }

    @FunctionalInterface
    private interface Refusable {
        void run() throws BurningEventRefusal;
    }

    @Test
    public void aValidDraftIsAccepted() throws Exception {
        validate(draft(Set.of(BERA, KRONOS), Set.of(Track.HYPER_MAX, Track.TERA_BLINK, Track.BEYOND), START, END),
                List.of());
    }

    @Test
    public void invalidChronologyIsRefused() {
        assertEquals(Reason.BAD_CHRONOLOGY, refused(hyper(Set.of(BERA), START, START), List.of()));
        assertEquals(Reason.BAD_CHRONOLOGY, refused(hyper(Set.of(BERA), END, START), List.of()));
        assertEquals(Reason.BAD_CHRONOLOGY, refused(new RunDraft("Burning", Set.of(BERA), Set.of(Track.HYPER_MAX),
                START, END, END.minusMillis(1), END, BurningEventData.PROFILE_ID), List.of()));
        assertEquals(Reason.BAD_CHRONOLOGY, refused(new RunDraft("Burning", Set.of(BERA), Set.of(Track.HYPER_MAX),
                START, END, END, END.minusMillis(1), BurningEventData.PROFILE_ID), List.of()));
        assertEquals(Reason.START_IN_PAST, refused(hyper(Set.of(BERA), NOW.minus(Duration.ofMinutes(1)), END),
                List.of()));
    }

    @Test
    public void aStartInTheCurrentMinuteIsNotInThePast() throws Exception {
        validate(hyper(Set.of(BERA), NOW, END), List.of());
    }

    @Test
    public void nameWorldsAndTracksAreRequired() {
        assertEquals(Reason.INVALID_NAME, refused(new RunDraft(" ", Set.of(BERA), Set.of(Track.HYPER_MAX), START, END,
                END, END, BurningEventData.PROFILE_ID), List.of()));
        assertEquals(Reason.INVALID_NAME, refused(new RunDraft("x".repeat(BurningEventService.MAX_NAME + 1),
                Set.of(BERA), Set.of(Track.HYPER_MAX), START, END, END, END, BurningEventData.PROFILE_ID), List.of()));
        assertEquals(Reason.NO_WORLDS, refused(hyper(Set.of(), START, END), List.of()));
        assertEquals(Reason.NO_TRACKS, refused(draft(Set.of(BERA), Set.of(), START, END), List.of()));
    }

    @Test
    public void aClosedWorldIsRefusedByItsNameAndReason() {
        try {
            BurningEventService.validate(hyper(Set.of(BERA, KRONOS), START, END), profile, List.of(), KNOWN,
                    id -> id == KRONOS ? "NOT_LAUNCHED" : null, NOW);
            fail("accepted a closed world");
        } catch (BurningEventRefusal e) {
            assertEquals(Reason.WORLD_NOT_OPEN, e.reason());
            assertEquals("Only open worlds can take part in a run; Kronos (world 45, not launched) isn't open now.",
                    e.getMessage());
        }
    }

    @Test
    public void teraBlinkNeedsHyperInTheSameRun() {
        assertEquals(Reason.TERA_NEEDS_HYPER, refused(draft(Set.of(BERA), Set.of(Track.TERA_BLINK), START, END),
                List.of()));
        assertEquals(Reason.TERA_NEEDS_HYPER, refused(draft(Set.of(BERA), Set.of(Track.TERA_BLINK, Track.BEYOND),
                START, END), List.of()));
    }

    @Test
    public void theSameTrackInTheSameWorldCannotOverlap() throws Exception {
        List<BurningEventRun> others = List.of(run(1, hyper(Set.of(BERA), START, END)));

        assertEquals(Reason.OVERLAP, refused(hyper(Set.of(KRONOS, BERA), END.minusMillis(1),
                END.plus(Duration.ofDays(1))), others));
        assertEquals(Reason.OVERLAP, refused(hyper(Set.of(BERA), NOW, START.plusMillis(1)), others));
        validate(hyper(Set.of(KRONOS), START, END), others);
        validate(draft(Set.of(BERA), Set.of(Track.BEYOND), START, END), others);
        validate(hyper(Set.of(BERA), END, END.plus(Duration.ofDays(1))), others);
        validate(hyper(Set.of(BERA), NOW, START), others);
    }

    @Test
    public void cancelledAndEarlyEndedRunsFreeTheirTime() throws Exception {
        Instant early = START.plus(Duration.ofDays(2));

        validate(hyper(Set.of(BERA), START, END), List.of(run(1, hyper(Set.of(BERA), START, END)).cancelled(NOW)));
        validate(hyper(Set.of(BERA), early, END), List.of(run(1, hyper(Set.of(BERA), START, END)).endedEarly(early)));
    }

    @Test
    public void aWorldThatIsNotInTheRegistryIsRefused() {
        assertEquals(Reason.UNKNOWN_WORLD, refused(hyper(Set.of(BERA, NOT_A_WORLD), START, END), List.of()));
    }

    @Test
    public void anotherRuleProfileIsRefused() {
        assertEquals(Reason.UNKNOWN_PROFILE, refused(new RunDraft("Burning", Set.of(BERA), Set.of(Track.HYPER_MAX),
                START, END, END, END, "v272_burning_events"), List.of()));
    }

    @Test
    public void burningOffIsNoLongerARefusal() throws Exception {
        FeatureOverrides.setWorld(KRONOS, Map.of(Feature.BURNING, false));
        try {
            for (Track track : List.of(Track.HYPER_MAX, Track.BEYOND)) {
                validate(draft(Set.of(BERA, KRONOS), Set.of(track), START, END), List.of());
            }
            assertFalse("the world's setting is left alone", ServerFeatures.forWorld(KRONOS).on(Feature.BURNING));
            assertTrue(Arrays.stream(Reason.values()).noneMatch(r -> r.name().equals("BURNING_OFF")));
        } finally {
            FeatureOverrides.clear();
        }
    }

    @Test
    public void aTrackWithUnresolvedRowsIsRefusedWithTheRows() {
        try {
            validate(draft(Set.of(BERA), Set.of(Track.ITEM_BURNING_PLUS), START, END), List.of());
            fail("accepted");
        } catch (BurningEventRefusal e) {
            assertEquals(Reason.TRACK_UNAVAILABLE, e.reason());
            assertTrue(e.getMessage(), e.getMessage().contains("I-20"));
            assertTrue(e.getMessage(), e.getMessage().contains("crests"));
        }
    }

    @Test
    public void theShippedProfileKeepsUnresolvedTracksUnavailable() {
        BurningEventData shipped = BurningEventData.load();

        assertEquals(BurningEventData.PROFILE_ID, shipped.id());
        assertTrue(String.join("; ", shipped.blockers(Track.TERA_BLINK)), shipped.available(Track.TERA_BLINK));
        assertTrue(String.join("; ", shipped.blockers(Track.ITEM_BURNING_PLUS)),
                shipped.available(Track.ITEM_BURNING_PLUS));
        for (Track track : Track.values()) {
            assertEquals(shipped.blockers(track).isEmpty(), shipped.available(track));
        }
        assertEquals(Set.of(Track.HYPER_MAX, Track.BEYOND, Track.TERA_BLINK, Track.ITEM_BURNING_PLUS,
                        Track.TERA_BURNING, Track.CHALLENGER_PASS, Track.BURNING_EXPRESS, Track.SHINE_PASS),
                Arrays.stream(Track.values())
                .filter(shipped::available).collect(Collectors.toSet()));
        assertEquals("HYPER_MAX: its step rewards are the game's own, nothing is withheld.",
                shipped.summary(Track.HYPER_MAX));
        assertEquals("BEYOND: its step rewards are the game's own, nothing is withheld.",
                shipped.summary(Track.BEYOND));
        assertTrue(shipped.blockers(Track.TERA_BLINK).isEmpty());
        assertTrue(shipped.blockers(Track.ITEM_BURNING_PLUS).isEmpty());
        assertEquals("40", shipped.rule("tera.entry_minutes"));
    }

    @Test
    public void unresolvedRowsNeverReachRuntime() {
        assertFalse(profile.available(Track.ITEM_BURNING_PLUS));
        assertThrows(IllegalStateException.class, () -> profile.rule("item.min_level"));
        assertThrows(IllegalStateException.class,
                () -> profile.rows(BurningEventData.Table.STAGES, Track.ITEM_BURNING_PLUS));
        assertEquals(1, profile.rows(BurningEventData.Table.TERA, Track.TERA_BLINK).size());
        assertEquals("4", profile.rule("hyper.bonus_levels"));
    }

    @Test
    public void contract4PassTracksAreAvailableAndAllowedOnBeraByDefault() throws Exception {
        BurningEventData shipped = BurningEventData.load();
        for (Track track : List.of(Track.CHALLENGER_PASS, Track.BURNING_EXPRESS, Track.SHINE_PASS)) {
            assertTrue(track.name(), shipped.available(track));
            assertTrue(track.name(), shipped.blockers(track).isEmpty());
            assertFalse(RunBurns.title(track).isEmpty());
        }
        assertCode(Reason.NEEDS_CHALLENGER_WORLD, () -> BurningEventService.checkChallengerWorlds(
                Set.of(BERA), Set.of(Track.CHALLENGER_PASS), shipped, List.of()));
        BurningEventService.checkChallengerWorlds(Set.of(BERA), Set.of(Track.CHALLENGER_PASS), shipped,
                List.of(new RunOverrideStore.Stored(1, RunOverrideStore.Scope.RULE, EventSettings.CHALLENGER_WORLD_SCOPE,
                        EventSettings.WorldScope.ANY.name())));
        BurningEventService.checkChallengerWorlds(Set.of(BERA),
                Set.of(Track.BURNING_EXPRESS, Track.SHINE_PASS), shipped, List.of());
        BurningEventService.validate(draft(Set.of(BERA), Set.of(Track.ITEM_BURNING_PLUS), START, END), profile,
                List.of(), KNOWN, worldId -> null, id -> "Bera", NOW,
                List.of(new RunOverrideStore.Stored(0, RunOverrideStore.Scope.RULE, EventSettings.STAGE_PROFILE,
                        EventSettings.StageProfile.ELEVEN.name())));
    }
}
