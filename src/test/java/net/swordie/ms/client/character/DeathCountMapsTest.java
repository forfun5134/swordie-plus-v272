package net.swordie.ms.client.character;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class DeathCountMapsTest {

    private static final int VERUS_HILLA_ENTRANCE = 450020800;
    private static final int VERUS_HILLA_ALTAR = 450010900;
    private static final int ZAKUM_ALTAR = 280030000;

    @Test
    public void verusHillaShowsTheCountOnce() {
        assertEquals(1, DeathCountMaps.entryCounts(VERUS_HILLA_ENTRANCE));
        assertEquals(1, DeathCountMaps.entryCounts(VERUS_HILLA_ALTAR));
    }

    @Test
    public void otherMapsShowItTwice() {
        assertEquals(2, DeathCountMaps.entryCounts(ZAKUM_ALTAR));
    }
}
