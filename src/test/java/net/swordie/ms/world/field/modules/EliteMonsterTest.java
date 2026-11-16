package net.swordie.ms.world.field.modules;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Elites against GMS v272 and 271.5: 72 elites in the logs, every grade of a level band with the same HP, EXP and
 * attack multipliers.
 */
public class EliteMonsterTest {

    private static final double EPSILON = 1e-9;

    @Test
    public void theBandsAreTheLogged() {
        assertBand(13, 15, 10, 1.0);
        assertBand(59, 18, 12, 1.0);
        assertBand(71, 21, 14.5, 1.1);
        assertBand(110, 25, 17.5, 1.2);
        assertBand(160, 30, 22.5, 1.3);
        assertBand(207, 50, 26.25, 1.4);
        assertBand(278, 50, 26.25, 1.4);
    }

    private static void assertBand(int level, double hp, double exp, double attack) {
        EliteFieldModule.Multipliers m = EliteFieldModule.multipliers(level);
        assertEquals(hp, m.hp(), EPSILON);
        assertEquals(exp, m.exp(), EPSILON);
        assertEquals(attack, m.attack(), EPSILON);
    }
}
