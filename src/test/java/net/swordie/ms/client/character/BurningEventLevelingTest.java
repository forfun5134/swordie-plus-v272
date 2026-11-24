package net.swordie.ms.client.character;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.BurningEventTestProfile;
import net.swordie.ms.world.events.RunBurns;
import net.swordie.ms.world.events.Track;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * A run's burn as level ups see it: the run's own Hyper and Beyond rules from where the character joined, and the v272
 * burn types the run writes. The legacy (world switch) rules are v272's, pinned in BurningWindowsTest.
 */
public class BurningEventLevelingTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int HERO = 112;
    private static final int ZERO = 10112;
    private static final int CHALLENGER_WORLD = 52;
    private static final int BERA = 1;

    private BurningEventData profile;

    @Before
    public void setUp() throws Exception {
        profile = BurningEventTestProfile.write(folder.getRoot().toPath());
    }

    @After
    public void tearDown() {
        FeatureOverrides.clear();
    }

    private static CharacterStat burn(int job, int type, int startLevel) {
        CharacterStat cs = new CharacterStat(false);
        cs.setJob(job);
        cs.setBurningType(type);
        cs.setBurningStartLevel(startLevel);
        return cs;
    }

    private int extra(CharacterStat cs, Track track, int reached) {
        return RunBurns.extraLevels(cs, profile, track, reached);
    }

    /** @return the level each natural level up from {@code from} leads to, until {@code until} */
    private List<Integer> climb(CharacterStat cs, Track track, int from, int until) {
        List<Integer> res = new ArrayList<>();
        int level = from;
        while (level < until) {
            level++;
            level += extra(cs, track, level);
            res.add(level);
        }
        return res;
    }

    @Test
    public void runHyperAddsFourFromTenUpTo260AndNothingAbove() {
        CharacterStat hyper = burn(HERO, BurningModule.TYPE_HYPER_MAX, 1);

        for (int reached = 2; reached <= 10; reached++) {
            assertEquals("a level up to " + reached, 0, extra(hyper, Track.HYPER_MAX, reached));
        }
        assertEquals("10 -> 15", 4, extra(hyper, Track.HYPER_MAX, 11));
        assertEquals("255 -> 260", 4, extra(hyper, Track.HYPER_MAX, 256));
        assertEquals("257 -> 260", 2, extra(hyper, Track.HYPER_MAX, 258));
        assertEquals("259 -> 260", 0, extra(hyper, Track.HYPER_MAX, 260));
        assertEquals("no Hyper bonus above 260", 0, extra(hyper, Track.HYPER_MAX, 261));
    }

    @Test
    public void runHyperFromAnUnevenLevelLandsOn260() {
        CharacterStat hyper = burn(HERO, BurningModule.TYPE_HYPER_MAX, 203);

        assertEquals("no bonus below the join level", 0, extra(hyper, Track.HYPER_MAX, 203));
        List<Integer> levels = climb(hyper, Track.HYPER_MAX, 203, 260);
        assertEquals(208, (int) levels.get(0));
        assertEquals(258, (int) levels.get(levels.size() - 2));
        assertEquals("258 -> 260, capped", 260, (int) levels.get(levels.size() - 1));
    }

    @Test
    public void zeroBurnsFrom100() {
        CharacterStat zero = burn(ZERO, BurningModule.TYPE_HYPER_MAX, 1);

        assertEquals(0, extra(zero, Track.HYPER_MAX, 11));
        assertEquals("99 -> 100", 0, extra(zero, Track.HYPER_MAX, 100));
        assertEquals("100 -> 105", 4, extra(zero, Track.HYPER_MAX, 101));
    }

    @Test
    public void runBeyondAddsOneUpToItsCap() {
        CharacterStat beyond = burn(HERO, BurningModule.TYPE_BEYOND, 260);

        assertEquals("259 -> 260", 0, extra(beyond, Track.BEYOND, 260));
        assertEquals("260 -> 262", 1, extra(beyond, Track.BEYOND, 261));
        assertEquals("268 -> 270", 1, extra(beyond, Track.BEYOND, 269));
        assertEquals("269 -> 270", 0, extra(beyond, Track.BEYOND, 270));
        assertEquals("no bonus past the profile's 270", 0, extra(beyond, Track.BEYOND, 271));

        BurningEventData shipped = BurningEventData.load();
        assertEquals("both presets burn Beyond to 280", 1, RunBurns.extraLevels(beyond, shipped, Track.BEYOND, 279));
        assertEquals(0, RunBurns.extraLevels(beyond, shipped, Track.BEYOND, 280));
    }

    @Test
    public void runBeyondFromAnOddLevelStartsAboveIt() {
        CharacterStat beyond = burn(HERO, BurningModule.TYPE_BEYOND, 263);

        assertEquals("262 -> 263", 0, extra(beyond, Track.BEYOND, 263));
        assertEquals(List.of(265, 267, 269, 270), climb(beyond, Track.BEYOND, 263, 270));
    }

    @Test
    public void excludedJobsAndEndedBurnsGetNothing() {
        for (int job : new int[]{12005, 12100, 13000, 13100, 13500}) {
            assertEquals("job " + job, 0, extra(burn(job, BurningModule.TYPE_HYPER_MAX, 1), Track.HYPER_MAX, 11));
        }
        CharacterStat ended = burn(HERO, BurningModule.TYPE_HYPER_MAX, 1);
        ended.setBurningEnded(true);
        assertEquals(0, extra(ended, Track.HYPER_MAX, 11));
    }

    @Test
    public void tracksMapToV272BurnTypes() {
        FeatureOverrides.setWorld(CHALLENGER_WORLD, Map.of(Feature.CHALLENGER_WORLD, true));

        assertEquals(BurningModule.TYPE_HYPER_MAX, RunBurns.type(Track.HYPER_MAX, BERA));
        assertEquals("a Challenger World's Hyper Burning MAX", BurningModule.TYPE_HYPER_CHALLENGER,
                RunBurns.type(Track.HYPER_MAX, CHALLENGER_WORLD));
        assertEquals(BurningModule.TYPE_BEYOND, RunBurns.type(Track.BEYOND, BERA));
        assertEquals(BurningModule.TYPE_BEYOND, RunBurns.type(Track.BEYOND, CHALLENGER_WORLD));
        assertEquals(Track.HYPER_MAX, RunBurns.track(BurningModule.TYPE_HYPER_CHALLENGER).orElseThrow());
        assertEquals(Track.BEYOND, RunBurns.track(BurningModule.TYPE_BEYOND).orElseThrow());
        assertEquals("Tera Burning is a run's burn too", Track.TERA_BURNING,
                RunBurns.track(BurningModule.TYPE_TERA).orElseThrow());
        assertEquals(BurningModule.TYPE_TERA, RunBurns.type(Track.TERA_BURNING, CHALLENGER_WORLD));
        assertTrue(RunBurns.track(BurningModule.TYPE_NONE).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> RunBurns.type(Track.TERA_BLINK, BERA));
    }
}
