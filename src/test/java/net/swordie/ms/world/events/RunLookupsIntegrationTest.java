package net.swordie.ms.world.events;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.eventlist.RunEntries;
import net.swordie.ms.world.registry.WorldRegistryStore;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mockStatic;

/**
 * The lookups the Event List rows rest on, per run phase, and the Event List refresh a run edit asks for: against the
 * disposable database, as the service reads runs.
 */
public class RunLookupsIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int SOLIS = WorldId.Euboot.getVal();
    private static final int YETI = WorldId.ArcaneKR.getVal();
    private static final Instant NOW = Instant.parse("2026-11-12T00:00:00Z");
    private static final Instant START = NOW.plus(Duration.ofDays(1));
    private static final Instant END = START.plus(Duration.ofDays(14));
    private static final Instant CLAIMS = END.plus(Duration.ofDays(7));

    private BurningEventService service;

    @Before
    public void setUp() throws Exception {
        clearRuns();
        for (int worldId : List.of(SOLIS, YETI)) {
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + worldId);
            db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) "
                    + "VALUES (" + worldId + ", 'W" + worldId + "', 'interactive', 1, TRUE)");
            FeatureOverrides.setWorld(worldId, Map.of(Feature.BURNING, true, Feature.CHALLENGER_WORLD, true));
        }
        service = new BurningEventService(BurningEventData.load());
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

    private static RunDraft draft(Set<Integer> worlds) {
        return new RunDraft("Burning", worlds, Set.of(Track.HYPER_MAX, Track.ITEM_BURNING_PLUS), START, END, CLAIMS,
                CLAIMS, BurningEventData.PROFILE_ID);
    }

    private void assertListed(boolean listed, Instant at) {
        assertEquals(listed, service.openIn(SOLIS, Track.HYPER_MAX, at).isPresent());
        assertEquals(listed, service.itemRunIn(SOLIS, at).isPresent());
    }

    @Test
    public void aRunIsListedOnlyWhileItsClaimsAreOpen() throws Exception {
        BurningEventRun run = service.schedule(draft(Set.of(SOLIS)), NOW, "admin");
        assertListed(false, NOW);
        assertListed(true, START.plusSeconds(60));
        assertListed(true, END.plusSeconds(60));
        assertListed(false, CLAIMS.plusSeconds(60));
        assertFalse(service.openIn(YETI, Track.HYPER_MAX, START.plusSeconds(60)).isPresent());
        service.cancel(run.id(), run.revision(), NOW, "admin");
        assertListed(false, START.plusSeconds(60));
    }

    @Test
    public void aRunEditAsksTheOldAndNewWorldsForTheListAgain() throws Exception {
        BurningEventRun run = service.schedule(draft(Set.of(SOLIS)), NOW, "admin");
        try (var entries = mockStatic(RunEntries.class)) {
            service.edit(run.id(), run.revision(), draft(Set.of(YETI)), NOW, "admin");
            entries.verify(() -> RunEntries.refresh(Set.of(SOLIS, YETI)));
        }
        assertTrue(service.run(run.id()).isPresent());
    }
}
