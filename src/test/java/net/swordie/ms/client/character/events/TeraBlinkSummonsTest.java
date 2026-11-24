package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.events.TeraBlinkSummons.Stats;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunOverrides;
import org.junit.Test;

import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

import static org.junit.Assert.*;

/**
 * Spiegelmann's summoned monsters: the shipped tables, and the stats a level between or outside their rows gets.
 */
public class TeraBlinkSummonsTest {
    private static final int LOW = 90;
    private static final int HIGH = 100;
    private static final long LOW_EXP = 1_000;
    private static final long HIGH_EXP = 4_000;
    private static final long LOW_HP = 500;
    private static final long HIGH_HP = 2_000;
    private static final int ORANGE_MUSHROOM = 9834329;
    private static final int SLIME = 9834328;
    /** the levels the second hunt runs through (video -Olv0b9plkA 06:05 to 06:29) */
    private static final int HUNT_FROM = 80;
    private static final int HUNT_TO = 100;

    private final BurningEventData shipped = BurningEventData.load();
    private final TeraBlinkSummons summons = TeraBlinkSummons.of(shipped);

    private static NavigableMap<Integer, Stats> rows() {
        NavigableMap<Integer, Stats> rows = new TreeMap<>();
        rows.put(LOW, new Stats(LOW_EXP, LOW_HP));
        rows.put(HIGH, new Stats(HIGH_EXP, HIGH_HP));
        return rows;
    }

    @Test
    public void aStatedLevelGetsItsRow() {
        assertEquals(new Stats(LOW_EXP, LOW_HP), TeraBlinkSummons.at(rows(), LOW));
        assertEquals(new Stats(HIGH_EXP, HIGH_HP), TeraBlinkSummons.at(rows(), HIGH));
    }

    @Test
    public void aLevelBetweenTwoRowsGrowsByASteadyPercentage() {
        // half way between rows four times apart is twice the lower one
        assertEquals(new Stats(LOW_EXP * 2, LOW_HP * 2), TeraBlinkSummons.at(rows(), (LOW + HIGH) / 2));
    }

    @Test
    public void aLevelOutsideTheTableKeepsTheNearestRowsPercentage() {
        assertEquals(new Stats(LOW_EXP / 4, LOW_HP / 4), TeraBlinkSummons.at(rows(), LOW - (HIGH - LOW)));
        assertEquals(new Stats(HIGH_EXP * 4, HIGH_HP * 4), TeraBlinkSummons.at(rows(), HIGH + (HIGH - LOW)));
    }

    @Test
    public void aSteepTableStopsAtTheMostARowMayHold() {
        NavigableMap<Integer, Stats> steep = new TreeMap<>();
        steep.put(10, new Stats(100, 100));
        steep.put(50, new Stats(1_000_000, 1_000_000));

        assertEquals(new Stats(EventSettings.MAX_SUMMON_EXP, EventSettings.MAX_SUMMON_HP),
                TeraBlinkSummons.at(steep, 250));
    }

    @Test
    public void aFallingTableStopsAtOneHpAndNoNegativeExp() {
        NavigableMap<Integer, Stats> falling = new TreeMap<>();
        falling.put(10, new Stats(1_000_000, 1_000_000));
        falling.put(50, new Stats(1, 1));

        Stats far = TeraBlinkSummons.at(falling, 250);
        assertEquals(EventSettings.MIN_SUMMON_HP, far.hp());
        assertTrue(far.exp() >= EventSettings.MIN_SUMMON_EXP);
        assertEquals(far, TeraBlinkSummons.at(falling, 300));
    }

    @Test
    public void theShippedTableStaysWithinTheBoundsAtEveryLevel() {
        for (int level = EventSettings.MIN_SUMMON_LEVEL; level <= EventSettings.MAX_SUMMON_LEVEL; level++) {
            Stats stats = summons.at(level);
            assertTrue(level + ": " + stats, stats.exp() >= EventSettings.MIN_SUMMON_EXP
                    && stats.exp() < EventSettings.MAX_SUMMON_EXP);
            assertTrue(level + ": " + stats, stats.hp() >= EventSettings.MIN_SUMMON_HP
                    && stats.hp() < EventSettings.MAX_SUMMON_HP);
        }
    }

    @Test
    public void oneRowIsNoRule() {
        NavigableMap<Integer, Stats> one = new TreeMap<>();
        one.put(LOW, new Stats(LOW_EXP, LOW_HP));
        assertNull(TeraBlinkSummons.at(one, LOW));
    }

    @Test
    public void theShippedTablesSummonTheVideosMonstersWithGrowingStats() {
        assertArrayEquals(new int[]{ORANGE_MUSHROOM, SLIME}, summons.mobs());
        assertTrue(summons.size() > 0);
        assertTrue(summons.eliteAfter() > 0);
        assertTrue(summons.respawnMs() > 0);
        Stats before = summons.at(1);
        assertNotNull(before);
        for (int level = 2; level <= HUNT_TO * 2; level++) {
            Stats at = summons.at(level);
            assertTrue("EXP at level " + level, at.exp() >= before.exp());
            assertTrue("HP at level " + level, at.hp() >= before.hp());
            before = at;
        }
        assertTrue(summons.at(HUNT_FROM).exp() < summons.at(HUNT_TO).exp());
    }

    @Test
    public void aRunsDoorHpIsItsOwn() {
        BurningEventData view = shipped.with(RunOverrides.of(Map.of("tera.wave.door_hp", "25"), Map.of(), null));
        assertEquals(25, TeraBlinkSummons.of(view).doorHp());
        assertEquals("v272's door: its game data's HP", 70_000_000, TeraBlinkSummons.of(shipped).doorHp());
    }

    @Test
    public void aRunsLevelTableReplacesTheShippedOne() {
        NavigableMap<Integer, Stats> table = new TreeMap<>(Map.of(LOW, new Stats(1000, 5), HIGH, new Stats(2000, 5)));
        TeraBlinkSummons s = TeraBlinkSummons.of(shipped.with(RunOverrides.of(Map.of(), Map.of(), table)));
        assertEquals(new Stats(1000, 5), s.at(LOW));
    }
}
