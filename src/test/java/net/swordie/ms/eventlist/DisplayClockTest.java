package net.swordie.ms.eventlist;

import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.Assert.assertEquals;

/** The numbers the display list sends are wall times on the client's clock. */
public class DisplayClockTest {
    private static final int PACIFIC_OFFSET_HOURS = -8;

    @After
    public void restoreZone() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    @Test
    public void anInstantIsItsWallTimeInTheClientZone() {
        ResetClock.useForTest(ZoneOffset.ofHours(PACIFIC_OFFSET_HOURS), Clock.systemUTC());
        assertEquals(202704301545L, DisplayClock.toClient(Instant.parse("2027-04-30T23:45:00Z")));
        assertEquals(202705010045L, DisplayClock.toClient(Instant.parse("2027-05-01T08:45:00Z")));
    }

    @Test
    public void theZoneChangesTheNumber() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.systemUTC());
        assertEquals(202704302345L, DisplayClock.toClient(Instant.parse("2027-04-30T23:45:00Z")));
    }

    @Test
    public void aResetZoneWallTimeIsFormattedUnchanged() {
        ResetClock.useForTest(ZoneOffset.ofHours(PACIFIC_OFFSET_HOURS), Clock.systemUTC());
        assertEquals(202612010000L, DisplayClock.toClient(LocalDateTime.of(2026, 12, 1, 0, 0)));
    }

    @Test
    public void aNumberReadsBackAsItsWallTime() {
        assertEquals(LocalDateTime.of(2026, 11, 10, 23, 59), DisplayClock.wall(202611102359L));
    }
}
