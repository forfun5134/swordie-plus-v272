package net.swordie.ms.client.character.skills.vmatrix;

import org.junit.Test;

import static org.junit.Assert.*;

public class SpecialNodeWindowTest {

    @Test
    public void metAsSoonAsEnoughEventsCameInsideTheWindow() {
        SpecialNodeWindow w = new SpecialNodeWindow();
        assertFalse(w.add(0, 50, 120, 30_000));
        assertFalse(w.add(10_000, 50, 120, 30_000));
        assertTrue(w.add(29_000, 20, 120, 30_000));
        assertEquals(0, w.getCount());
    }

    @Test
    public void eventsAfterTheWindowClosedOpenANewOne() {
        SpecialNodeWindow w = new SpecialNodeWindow();
        assertFalse(w.add(0, 100, 120, 30_000));
        assertFalse(w.add(31_000, 100, 120, 30_000));
        assertEquals(100, w.getCount());
        assertTrue(w.add(32_000, 20, 120, 30_000));
    }

    @Test
    public void conditionsAreReadFromTheDataNames() {
        assertEquals(SpecialNodeCondition.KILL_COUNT, SpecialNodeCondition.fromData("killCount"));
        assertEquals(SpecialNodeCondition.COMBO_KILL, SpecialNodeCondition.fromData("combokill"));
        assertEquals(SpecialNodeCondition.HIT_COUNT, SpecialNodeCondition.fromData("hitCount"));
        assertNull(SpecialNodeCondition.fromData("unknown"));
    }
}
