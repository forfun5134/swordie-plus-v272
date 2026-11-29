package net.swordie.ms.client.character;

import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;

/** TestClassRotation: the least-played class goes next in list order, and one pool member makes room per swap time. */
public class TestClassRotationTest {
    private static final long HOUR = 3_600_000L;
    private static final List<Integer> CLASSES = List.of(112, 122, 132, 212, 222);

    @Test
    public void firstClassesInListOrder() {
        assertEquals(112, TestClassRotation.nextClass(CLASSES, Map.of(), Set.of()));
        assertEquals(132, TestClassRotation.nextClass(CLASSES, Map.of(), Set.of(112, 122)));
    }

    @Test
    public void leastPlayedClassGoesNext() {
        Map<Integer, Integer> turns = Map.of(112, 1, 122, 1, 132, 1, 212, 0, 222, 1);
        assertEquals(212, TestClassRotation.nextClass(CLASSES, turns, Set.of()));
        assertEquals(112, TestClassRotation.nextClass(CLASSES, turns, Set.of(212)));
    }

    @Test
    public void noClassWhenAllPlay() {
        assertEquals(-1, TestClassRotation.nextClass(CLASSES, Map.of(), Set.copyOf(CLASSES)));
    }

    @Test
    public void oldestEndsOnceNewestIsSwapTimeOld() {
        long now = 10 * HOUR;
        List<Long> starts = List.of(now - 5 * HOUR, now - 9 * HOUR, now - 3 * HOUR);
        assertEquals(1, TestClassRotation.ending(starts, 3, now, 2 * HOUR));
        assertEquals(-1, TestClassRotation.ending(starts, 3, now, 4 * HOUR));
    }

    @Test
    public void noSwapWhilePoolFillsOrSwapOff() {
        long now = 10 * HOUR;
        List<Long> starts = List.of(0L, 0L);
        assertEquals(-1, TestClassRotation.ending(starts, 3, now, HOUR));
        assertEquals(-1, TestClassRotation.ending(starts, 2, now, 0));
        assertEquals(0, TestClassRotation.ending(starts, 2, now, HOUR));
    }

    @Test
    public void attacksInTurnWrapAround() {
        List<Integer> ids = List.of(400, 100, 300);
        assertEquals(100, TestClassRotation.nextInTurn(ids, -1));
        assertEquals(300, TestClassRotation.nextInTurn(ids, 100));
        assertEquals(400, TestClassRotation.nextInTurn(ids, 300));
        assertEquals(100, TestClassRotation.nextInTurn(ids, 400));
        assertEquals(300, TestClassRotation.nextInTurn(ids, 200));
        assertEquals(-1, TestClassRotation.nextInTurn(List.of(), 5));
    }
}
