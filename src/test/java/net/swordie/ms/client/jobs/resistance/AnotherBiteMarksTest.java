package net.swordie.ms.client.jobs.resistance;

import net.swordie.ms.client.jobs.adventurer.archer.AdventurerMark;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class AnotherBiteMarksTest {

    private static final int MOB_A = 11;
    private static final int MOB_B = 12;
    private static final int MOB_C = 13;
    private static final long NOW = 100000;
    private static final int MAX_STACKS = 50;

    @Test
    public void aCrossbowHitSpendsOneStackOnEachMarkedMobItHits() {
        AnotherBiteMarks marks = new AnotherBiteMarks();
        marks.gain(List.of(MOB_A, MOB_B), 1, MAX_STACKS, NOW);
        marks.gain(List.of(MOB_B), 2, MAX_STACKS, NOW);
        List<AdventurerMark.Hit> hits = marks.spend(List.of(MOB_B, MOB_C, MOB_A));
        assertEquals(List.of(new AdventurerMark.Hit(MOB_B, 0), new AdventurerMark.Hit(MOB_A, 70)), hits);
        assertEquals(List.of(new AdventurerMark.Stacked(MOB_A, 0, 250), new AdventurerMark.Stacked(MOB_B, 2, 250)),
                marks.entries(NOW + 250));
    }

    @Test
    public void biteDelaysStopGrowingAtTheLastStep() {
        AnotherBiteMarks marks = new AnotherBiteMarks();
        List<Integer> mobs = List.of(1, 2, 3, 4, 5, 6, 7);
        marks.gain(mobs, 1, MAX_STACKS, NOW);
        List<Integer> delays = marks.spend(mobs).stream().map(AdventurerMark.Hit::delayMs).toList();
        assertEquals(List.of(0, 70, 140, 210, 280, 280, 280), delays);
    }

    @Test
    public void aMobWithNoStackLeftIsNotBitten() {
        AnotherBiteMarks marks = new AnotherBiteMarks();
        marks.gain(List.of(MOB_A), 1, MAX_STACKS, NOW);
        assertEquals(1, marks.spend(List.of(MOB_A)).size());
        assertTrue(marks.spend(List.of(MOB_A)).isEmpty());
    }

    @Test
    public void goneAndExpiredMarksAreDropped() {
        AnotherBiteMarks marks = new AnotherBiteMarks();
        marks.gain(List.of(MOB_A), 1, MAX_STACKS, NOW);
        marks.gain(List.of(MOB_B), 1, MAX_STACKS, NOW + 80000);
        marks.gain(List.of(MOB_C), 1, MAX_STACKS, NOW + 80000);
        marks.prune(id -> id == MOB_C, NOW + 95000, 90000);
        assertEquals(List.of(new AdventurerMark.Stacked(MOB_B, 1, 15000)), marks.entries(NOW + 95000));
    }

    @Test
    public void stacksStopAtTheMaximum() {
        AnotherBiteMarks marks = new AnotherBiteMarks();
        marks.gain(List.of(MOB_A), 46, MAX_STACKS, NOW);
        marks.gain(List.of(MOB_A), 30, MAX_STACKS, NOW);
        assertEquals(List.of(new AdventurerMark.Stacked(MOB_A, MAX_STACKS, 0)), marks.entries(NOW));
    }

    @Test
    public void eachRoundOfBitesSpendsOneMoreStack() {
        AnotherBiteMarks marks = new AnotherBiteMarks();
        marks.gain(List.of(MOB_A, MOB_B), 30, MAX_STACKS, NOW);
        marks.gain(List.of(MOB_C), 1, MAX_STACKS, NOW);
        List<Integer> hit = List.of(MOB_A, MOB_B, MOB_C);
        assertEquals(3, marks.spend(hit).size());
        assertEquals(List.of(new AdventurerMark.Hit(MOB_A, 0), new AdventurerMark.Hit(MOB_B, 70)), marks.spend(hit));
        assertEquals(List.of(new AdventurerMark.Stacked(MOB_A, 28, 0), new AdventurerMark.Stacked(MOB_B, 28, 0),
                new AdventurerMark.Stacked(MOB_C, 0, 0)), marks.entries(NOW));
    }
}
