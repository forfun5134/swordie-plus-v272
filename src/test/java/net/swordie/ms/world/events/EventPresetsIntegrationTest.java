package net.swordie.ms.world.events;

import net.swordie.ms.client.character.events.TeraBlinkSummons;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
import net.swordie.ms.world.events.RunOverrideStore.Scope;
import net.swordie.ms.world.events.RunOverrideStore.Stored;
import net.swordie.ms.world.registry.WorldRegistryStore;
import org.json.JSONArray;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Runs on the disposable database: a run created or filled from a preset holds the preset's differences as its own
 * overrides, and an 11-stage Item Burning Plus run governs v272's own 11 stages in its Challenger worlds.
 */
public class EventPresetsIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int SOLIS = WorldId.Euboot.getVal();
    private static final String ADMIN = "admin";
    private static final String P2715 = "271.5";
    private static final String V272 = "v272";
    private static final Instant NOW = Instant.parse("2026-11-12T00:00:00Z");
    private static final Instant START = NOW.plus(Duration.ofDays(1));
    private static final Instant DURING = START.plus(Duration.ofDays(2));
    private static final Instant END = START.plus(Duration.ofDays(14));
    private static final String WAVE_SIZE = EventSettings.WAVE_PREFIX + "size";
    private static final String LEVEL_REWARDS = "hyper.level_rewards";
    private static final Set<Track> TERA = Set.of(Track.HYPER_MAX, Track.TERA_BLINK);

    private BurningEventService service;

    @Before
    public void setUp() throws Exception {
        db.sql("DROP TABLE IF EXISTS " + RunOverrideStore.TABLE);
        db.migrate(RunOverrideStore.MIGRATION);
        clearRuns();
        db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + SOLIS);
        db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) "
                + "VALUES (" + SOLIS + ", 'W" + SOLIS + "', 'interactive', 1, TRUE)");
        FeatureOverrides.setWorld(SOLIS, Map.of(Feature.BURNING, true));
        service = new BurningEventService(BurningEventTestProfile.writeWithItem(folder.getRoot().toPath()));
    }

    @After
    public void tearDown() throws Exception {
        FeatureOverrides.clear();
        clearRuns();
        db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + SOLIS);
    }

    private void clearRuns() throws Exception {
        db.sql("DELETE FROM " + DefaultRuns.TABLE + " WHERE default_key = '" + EventPresets.UPGRADE_KEY + "'",
                "DELETE FROM " + RunOverrideStore.TABLE,
                "DELETE FROM " + BurningEventStore.CLAIMS_TABLE,
                "DELETE FROM " + BurningEventStore.ENROLLMENTS_TABLE,
                "DELETE FROM " + BurningEventStore.TRACKS_TABLE,
                "DELETE FROM " + BurningEventStore.WORLDS_TABLE,
                "DELETE FROM " + BurningEventStore.RUNS_TABLE);
    }

    private static RunDraft draft(Set<Track> tracks) {
        return RunDraft.of("Burning", Set.of(SOLIS), tracks, START, END, BurningEventData.PROFILE_ID);
    }

    private List<Stored> rows(long runId) throws Exception {
        try (Connection con = db.open()) {
            return RunOverrideStore.read(con, runId);
        }
    }

    private long revision(long runId) {
        return service.run(runId).orElseThrow().revision();
    }

    private static Set<List<Object>> keyed(List<Stored> rows) {
        return Set.copyOf(rows.stream().map(r -> List.<Object>of(r.scope(), r.key(), r.value())).toList());
    }

    @Test
    public void aRunCreatedFromAPresetHoldsItsDifferences() throws Exception {
        BurningEventRun run = service.scheduleFrom(draft(TERA), NOW, ADMIN, null, P2715).run();

        List<Stored> expected = EventPresets.overrides(P2715, TERA, service.profile());
        assertFalse(expected.isEmpty());
        assertEquals(keyed(expected), keyed(rows(run.id())));
        assertEquals(10, TeraBlinkSummons.of(service.profile(run)).size());
        assertEquals(expected.size(), service.changedSettings(run.id()));
    }

    @Test
    public void anUnknownPresetSchedulesNothing() throws Exception {
        try {
            service.scheduleFrom(draft(TERA), NOW, ADMIN, null, "270");
            fail("refused");
        } catch (BurningEventRefusal e) {
            assertEquals(Reason.UNKNOWN_PRESET, e.reason());
            assertEquals(EventPresets.PRESET, e.key());
        }
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.RUNS_TABLE));
    }

    @Test
    public void aFillMakesTheRunThePresetsValuesAndItStaysEditable() throws Exception {
        long id = service.schedule(draft(TERA), NOW, ADMIN).id();
        service.saveSettings(id, revision(id), Track.TERA_BLINK, List.of(
                new SettingChange(Scope.RULE, WAVE_SIZE, "15", false),
                new SettingChange(Scope.DIALOGUE, "1:guide", new JSONArray(List.of("Mine.")).toString(), false)),
                NOW, ADMIN);

        BurningEventService.Filled filled = service.applyPreset(id, revision(id), P2715, NOW, ADMIN);
        assertTrue("the fill names what it reset", filled.changed().stream()
                .anyMatch(w -> w.scope() == Scope.DIALOGUE && w.key().equals("1:guide") && w.reset()));
        assertTrue(filled.changed().stream().anyMatch(w -> w.key().equals(WAVE_SIZE) && w.from().equals("15")
                && w.to().equals("10") && !w.reset()));
        assertEquals("the run is the preset's values, its own edits included",
                keyed(EventPresets.overrides(P2715, TERA, service.profile())), keyed(rows(id)));

        service.saveSettings(id, revision(id), Track.TERA_BLINK, List.of(
                new SettingChange(Scope.RULE, WAVE_SIZE, "12", false)), NOW, ADMIN);
        assertEquals("12", service.profile(id).overrides().rule(WAVE_SIZE).orElseThrow());

        service.applyPreset(id, revision(id), V272, NOW, ADMIN);
        assertEquals("v272 is the shipped values: no row left", List.of(), rows(id));
    }

    @Test
    public void p2715FillResetsARunsLevelRewardsOffRow() throws Exception {
        service = new BurningEventService(BurningEventData.load());
        long id = service.schedule(draft(TERA), NOW, ADMIN).id();
        service.saveSettings(id, revision(id), Track.HYPER_MAX, List.of(
                new SettingChange(Scope.RULE, LEVEL_REWARDS, EventSetting.OFF, false)), NOW, ADMIN);
        assertEquals(EventSetting.OFF, service.profile(id).overrides().rule(LEVEL_REWARDS).orElseThrow());

        BurningEventService.Filled filled = service.applyPreset(id, revision(id), P2715, NOW, ADMIN);

        assertTrue(filled.changed().stream().anyMatch(w -> w.key().equals(LEVEL_REWARDS) && w.reset()));
        assertTrue(service.profile(id).overrides().rule(LEVEL_REWARDS).isEmpty());
    }

    @Test
    public void aFillAgainstAnOldRevisionWritesNothing() throws Exception {
        long id = service.schedule(draft(TERA), NOW, ADMIN).id();
        long old = revision(id);
        service.saveSettings(id, old, Track.TERA_BLINK, List.of(new SettingChange(Scope.RULE, WAVE_SIZE, "15", false)),
                NOW, ADMIN);
        try {
            service.applyPreset(id, old, P2715, NOW, ADMIN);
            fail("refused");
        } catch (BurningEventRefusal e) {
            assertEquals(Reason.STALE_REVISION, e.reason());
        }
        assertEquals("15", service.profile(id).overrides().rule(WAVE_SIZE).orElseThrow());
    }

    @Test
    public void aFillOfAStartedRunCantChangeWhatShapesIt() throws Exception {
        service = new BurningEventService(BurningEventData.load());
        long id = service.schedule(draft(TERA), NOW, ADMIN).id();
        try {
            service.applyPreset(id, revision(id), P2715, DURING, ADMIN);
            fail("refused");
        } catch (BurningEventRefusal e) {
            assertEquals(Reason.NOT_EDITABLE, e.reason());
            assertTrue(e.key(), Set.of(EventSettings.MISSION_RULE, EventSettings.LIMIT_SCOPE).contains(e.key()));
        }
        assertEquals(List.of(), rows(id));
    }

    @Test
    public void aRunStartingThisMinuteTakesItsPresetsShapingSettings() throws Exception {
        service = new BurningEventService(BurningEventData.load());
        Instant now = NOW.plus(Duration.ofSeconds(30));
        RunDraft draft = RunDraft.of("Burning", Set.of(SOLIS), TERA, NOW, END, BurningEventData.PROFILE_ID);

        BurningEventRun run = service.scheduleFrom(draft, now, ADMIN, null, P2715).run();

        assertEquals("active as it is made", RunPhase.ACTIVE, run.phase(now));
        assertEquals(keyed(EventPresets.overrides(P2715, TERA, service.profile())), keyed(rows(run.id())));
        assertEquals(EventSettings.LimitScope.LOGIN.name(), service.profile(run).rule(EventSettings.LIMIT_SCOPE));
    }

    private static final int USER = 2_000_000_951;
    private static final int CHARACTER = 2_000_000_952;

    /** the test profile with v272's 11-stage Item Burning Plus shipped, as the shipped profile now has it */
    private BurningEventService elevenStageServer() throws Exception {
        Path dir = folder.getRoot().toPath();
        Path rules = dir.resolve(BurningEventData.PROFILE_ID + "-rules.tsv");
        Files.writeString(rules, Files.readString(rules, StandardCharsets.UTF_8).replace(
                EventSettings.STAGE_PROFILE + "	EIGHT", EventSettings.STAGE_PROFILE + "	ELEVEN"),
                StandardCharsets.UTF_8);
        BurningEventService server = new BurningEventService(BurningEventData.read(dir, BurningEventData.PROFILE_ID));
        assertEquals(EventSettings.StageProfile.ELEVEN, EventSettings.stageProfile(server.profile()));
        return server;
    }

    /** A run an older server stored: no validation, no settings rows. */
    private long oldRun(Set<Track> tracks, Instant start, Instant end) throws Exception {
        try (Connection con = db.open()) {
            con.setAutoCommit(false);
            long id = BurningEventStore.insert(con, RunDraft.of("Old", Set.of(SOLIS), tracks, start, end,
                    BurningEventData.PROFILE_ID), RunPhase.SCHEDULED, ADMIN, start.minus(Duration.ofDays(1)));
            con.commit();
            return id;
        }
    }

    @Test
    public void anOldActiveItemRunKeepsEightStagesAndItsParticipants() throws Exception {
        service = elevenStageServer();
        long id = oldRun(Set.of(Track.ITEM_BURNING_PLUS), NOW.minus(Duration.ofDays(1)), END);
        db.sql("INSERT INTO " + BurningEventStore.ENROLLMENTS_TABLE + " (run_id, user_id, track, character_id, "
                + "world_id, enrolled_level, enrolled_at_ms, creation_evidence, state, state_changed_at_ms) VALUES ("
                + id + ", " + USER + ", '" + Track.ITEM_BURNING_PLUS.name() + "', " + CHARACTER + ", " + SOLIS
                + ", 200, " + NOW.toEpochMilli() + ", 'EXISTING', 'ENROLLED', " + NOW.toEpochMilli() + ")");
        try (Connection con = db.open()) {
            con.setAutoCommit(false);
            RunOverrideStore.put(con, id, Scope.RULE, "item.min_level", "210", ADMIN, NOW);
            con.commit();
        }
        service.reconcile(NOW);
        assertTrue("without the upgrade the shipped ELEVEN would take it away",
                service.activeIn(SOLIS, Track.ITEM_BURNING_PLUS, NOW).isEmpty());

        assertEquals(List.of(id), service.keepOldRunsOn2715(NOW));

        assertEquals(EventSettings.StageProfile.EIGHT, EventSettings.stageProfile(service.profile(id)));
        assertEquals(id, service.context(USER, CHARACTER, SOLIS, Track.ITEM_BURNING_PLUS, NOW).orElseThrow()
                .run().id());
        assertEquals("the run's own setting stays", "210", service.profile(id).rule("item.min_level"));
    }

    @Test
    public void theUpgradeRunsOnceAndLeavesEndedAndNewerRunsAlone() throws Exception {
        service = elevenStageServer();
        long ended = oldRun(TERA, NOW.minus(Duration.ofDays(20)), NOW.minus(Duration.ofDays(10)));
        long scheduled = oldRun(TERA, START, END);
        service.reconcile(NOW);

        assertEquals(List.of(scheduled), service.keepOldRunsOn2715(NOW));
        assertEquals("an ended run is untouched", List.of(), rows(ended));
        int written = rows(scheduled).size();
        assertTrue(written > 0);

        // the shipped 11 stages hold Challenger worlds only
        FeatureOverrides.setWorld(SOLIS, Map.of(Feature.BURNING, true, Feature.CHALLENGER_WORLD, true));
        long later = service.schedule(RunDraft.of("New", Set.of(SOLIS), Set.of(Track.ITEM_BURNING_PLUS),
                START.plus(Duration.ofDays(30)), END.plus(Duration.ofDays(30)), BurningEventData.PROFILE_ID), NOW,
                ADMIN).id();
        BurningEventService restarted = elevenStageServer();
        assertEquals("a second start writes nothing", List.of(), restarted.keepOldRunsOn2715(NOW));
        assertEquals(written, rows(scheduled).size());
        assertEquals("a run made after the change keeps the shipped values", List.of(), rows(later));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + DefaultRuns.TABLE + " WHERE default_key = '"
                + EventPresets.UPGRADE_KEY + "'"));
    }

    @Test
    public void anElevenStageRunGovernsV272sItemBurningPlus() throws Exception {
        long id = service.schedule(draft(Set.of(Track.ITEM_BURNING_PLUS)), NOW, ADMIN).id();
        assertEquals("the test profile's EIGHT: the run's 8-stage event", id,
                service.activeIn(SOLIS, Track.ITEM_BURNING_PLUS, DURING).orElseThrow().id());
        List<SettingChange> eleven = List.of(new SettingChange(Scope.RULE, EventSettings.STAGE_PROFILE,
                EventSettings.StageProfile.ELEVEN.name(), false));
        try {
            service.saveSettings(id, revision(id), Track.ITEM_BURNING_PLUS, eleven, NOW, ADMIN);
            fail("11 stages hold Challenger worlds and the run has none");
        } catch (BurningEventRefusal e) {
            assertEquals(Reason.NEEDS_CHALLENGER_WORLD, e.reason());
        }

        FeatureOverrides.setWorld(SOLIS, Map.of(Feature.BURNING, true, Feature.CHALLENGER_WORLD, true));
        service.saveSettings(id, revision(id), Track.ITEM_BURNING_PLUS, eleven, NOW, ADMIN);

        assertTrue("ELEVEN: no 8-stage event in the run's world",
                service.activeIn(SOLIS, Track.ITEM_BURNING_PLUS, DURING).isEmpty());
        assertEquals("the run governs v272's 11 stages there", id,
                service.itemRunIn(SOLIS, DURING).orElseThrow().id());
    }
}
