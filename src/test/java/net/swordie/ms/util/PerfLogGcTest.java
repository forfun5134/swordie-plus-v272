package net.swordie.ms.util;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

/** A collection pause stops every thread, so the timing records it next to the packets and maps it slowed. */
public class PerfLogGcTest {

    @Test
    public void collectionPausesAreRecorded() throws InterruptedException {
        assertTrue(PerfLog.watchGcPauses() > 0);
        long before = PerfLog.runs("gc");
        System.gc();
        long until = System.currentTimeMillis() + 5_000;
        while (PerfLog.runs("gc") == before && System.currentTimeMillis() < until) {
            Thread.sleep(20);
        }
        assertTrue(PerfLog.runs("gc") > before);
    }
}
