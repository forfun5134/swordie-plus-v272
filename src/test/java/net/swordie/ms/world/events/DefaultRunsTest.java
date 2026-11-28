package net.swordie.ms.world.events;

import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.world.events.DefaultRuns.DefaultRun;
import org.junit.Test;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The shipped default runs: Hyper Burning MAX, Burning Beyond and Tera Blink in worlds 1 and 45 in place of the old
 * default, and Tera Burning with Item Burning Plus in every Challenger world once there is one.
 */
public class DefaultRunsTest {

    private static DefaultRun run(String key) {
        return DefaultRuns.all().stream().filter(r -> r.key().equals(key)).findFirst().orElseThrow();
    }

    @Test
    public void theShippedDefaultsAreV272sTwoRuns() {
        List<DefaultRun> runs = DefaultRuns.all();
        assertEquals(List.of(DefaultRuns.V272, "v272-challenger-2026-11"), runs.stream().map(DefaultRun::key).toList());
    }

    @Test
    public void theFirstReplacesTheOldDefaultInWorldsOneAndFortyFive() {
        DefaultRun run = run(DefaultRuns.V272);
        assertEquals(Set.of(1, 45), run.worlds());
        assertEquals(EnumSet.of(Track.HYPER_MAX, Track.BEYOND, Track.TERA_BLINK), run.tracks());
        assertEquals(Instant.parse("2026-11-11T14:00:00Z"), run.start());
        assertEquals(Instant.parse("2027-02-09T23:59:00Z"), run.end());
        assertEquals(EventPresets.SHIPPED, run.preset());
        assertNull(run.requires());
        assertEquals(DefaultRuns.OLD_DEFAULT, run.replaces());
    }

    @Test
    public void theSecondWaitsForAChallengerWorld() {
        DefaultRun run = run("v272-challenger-2026-11");
        assertTrue("every registry world that has the requirement on", run.worlds().isEmpty());
        assertEquals(Feature.CHALLENGER_WORLD, run.requires());
        assertEquals(EnumSet.of(Track.TERA_BURNING, Track.ITEM_BURNING_PLUS), run.tracks());
        assertEquals(Instant.parse("2026-11-11T00:00:00Z"), run.start());
        assertEquals(Instant.parse("2027-02-09T23:59:00Z"), run.end());
        assertEquals(EventPresets.SHIPPED, run.preset());
        assertNull(run.replaces());
    }
}
