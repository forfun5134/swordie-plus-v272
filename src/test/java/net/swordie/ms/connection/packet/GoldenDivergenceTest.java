package net.swordie.ms.connection.packet;

import org.junit.Assert;
import org.junit.Test;

/** The known-divergence column of the golden rows: still different passes, fixed or differently different fails. */
public class GoldenDivergenceTest {

    private static final String GMS = "D90344420F0000000000";
    private static final String OURS = "D90344420F000001000000";

    private static String[] row(String reason, String ours) {
        return new String[]{"row", "ref", "0x03D9", GMS, "builder", "", reason, ours};
    }

    @Test
    public void unmarkedRowNeedsTheGmsBytes() {
        Assert.assertNull(GoldenRowsTest.verdict("row", GMS, GMS, new String[]{"row", "ref", "0x03D9", GMS, "builder"}));
        Assert.assertNotNull(GoldenRowsTest.verdict("row", GMS, OURS, new String[]{"row", "ref", "0x03D9", GMS, "builder"}));
    }

    @Test
    public void markedRowPassesWhileOursStillDiffers() {
        Assert.assertNull(GoldenRowsTest.verdict("row", GMS, OURS, row("extra id", OURS)));
        Assert.assertNull(GoldenRowsTest.verdict("row", GMS, OURS, row("extra id", "")));
    }

    @Test
    public void markedRowFailsOnceFixed() {
        String problem = GoldenRowsTest.verdict("row", GMS, GMS, row("extra id", OURS));
        Assert.assertTrue(problem, problem.contains("divergence fixed: remove the marker"));
    }

    @Test
    public void markedRowFailsWhenOursChangesAnotherWay() {
        String problem = GoldenRowsTest.verdict("row", GMS, OURS + "00", row("extra id", OURS));
        Assert.assertTrue(problem, problem.contains("changed"));
    }
}
