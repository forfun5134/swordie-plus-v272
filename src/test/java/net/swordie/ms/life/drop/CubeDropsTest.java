package net.swordie.ms.life.drop;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CubeDropsTest {
    private static final int ORDINARY_MOB = 100100;
    private static final int CHAOS_ZAKUM = 8800102;

    @Test
    public void ordinaryMonstersRoll() {
        assertTrue(CubeDrops.rolls(ORDINARY_MOB, false, false));
    }

    @Test
    public void bossesClearsAndAddsTakeTheirCubesFromDropRows() {
        assertFalse(CubeDrops.rolls(CHAOS_ZAKUM, true, false));
        assertFalse(CubeDrops.rolls(ORDINARY_MOB, true, false));
        assertFalse(CubeDrops.rolls(ORDINARY_MOB, false, true));
    }

    @Test
    public void cubeTierFollowsLevel() {
        assertEquals(0, CubeDrops.cubeFor(29));
        assertEquals(CubeDrops.MYSTICAL_CUBE, CubeDrops.cubeFor(119));
        assertEquals(CubeDrops.HARD_CUBE, CubeDrops.cubeFor(120));
        assertEquals(CubeDrops.SOLID_CUBE, CubeDrops.cubeFor(200));
    }
}
