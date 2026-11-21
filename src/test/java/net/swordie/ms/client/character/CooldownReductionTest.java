package net.swordie.ms.client.character;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** The % cooldown cut counts on every cooldown; the flat cut stops at 5 sec. */
public class CooldownReductionTest {

    private static final int PERCENT_CUT = 6;
    private static final int NO_CUT = 0;
    private static final int FLAT_CUT_MS = 2000;

    @Test
    public void percentCutCountsOnAFiveSecondCooldown() {
        assertEquals(4700, Char.reducedCooldown(5000, PERCENT_CUT, NO_CUT));
    }

    @Test
    public void percentCutCountsOnAShortCooldown() {
        assertEquals(1410, Char.reducedCooldown(1500, PERCENT_CUT, NO_CUT));
    }

    @Test
    public void percentCutOnALongCooldown() {
        assertEquals(112_800, Char.reducedCooldown(120_000, PERCENT_CUT, NO_CUT));
    }

    @Test
    public void flatCutSkipsCooldownsOfFiveSecondsOrLess() {
        assertEquals(5000, Char.reducedCooldown(5000, NO_CUT, FLAT_CUT_MS));
    }

    @Test
    public void flatCutUnderTenSecondsTurnsIntoFivePercentASecond() {
        assertEquals(5400, Char.reducedCooldown(6000, NO_CUT, FLAT_CUT_MS));
    }

    @Test
    public void flatCutOnALongCooldown() {
        assertEquals(118_000, Char.reducedCooldown(120_000, NO_CUT, FLAT_CUT_MS));
    }
}
