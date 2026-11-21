package net.swordie.ms.client.jobs.adventurer.pirate;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Double Down - Enhance raises the chance of a 4, 5 or 6, never the lucky 7 that only Addition adds. */
public class DoubleDownEnhanceTest {

    private static final int ROLLS = 2_000;
    private static final int LOWEST = 4;
    private static final int HIGHEST = 6;

    @Test
    public void enhancedRollsAreFourToSix() {
        int seenMask = 0;
        for (int i = 0; i < ROLLS; i++) {
            int face = Pirate.enhancedFace();
            if (face < LOWEST || face > HIGHEST) {
                throw new AssertionError("rolled " + face);
            }
            seenMask |= 1 << face;
        }
        assertEquals((1 << LOWEST) | (1 << (LOWEST + 1)) | (1 << HIGHEST), seenMask);
    }
}
