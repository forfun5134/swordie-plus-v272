package net.swordie.ms.client.character.union;

import net.swordie.ms.util.ResetClock;
import org.junit.*;
import java.time.*;
import static org.junit.Assert.*;

public class AccountArtifactStateTest {
    @Test public void renewalMatchesNativeHourlyAndTenPointRounding() {
        long now=1_800_000_000_000L, day=86_400_000L;
        assertEquals(1000,AccountArtifactService.extensionCost(now-day,now));
        assertEquals(770,AccountArtifactService.extensionCost(now+7*day,now));
        assertEquals(10,AccountArtifactService.extensionCost(now+30*day-3_660_000,now));
        assertEquals(0,AccountArtifactService.extensionCost(now+30*day-3_600_000,now));
        assertEquals(0,AccountArtifactService.extensionCost(now+31*day,now));
    }
    @Test public void extendAllPricesACrystalExtendedWithinTheHour() {
        long now=1_800_000_000_000L, day=86_400_000L;
        assertEquals(10,AccountArtifactService.extensionPrice(now+30*day-1_800_000,now));
        assertEquals(10,AccountArtifactService.extensionPrice(now+30*day-60_000,now));
        assertEquals(0,AccountArtifactService.extensionPrice(now+30*day,now));
        assertEquals(770,AccountArtifactService.extensionPrice(now+7*day,now));
    }
    @Test public void weekStartsThursdayInConfiguredZoneAcrossDst() {
        try {
            ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.parse("2026-11-05T07:59:59Z"),ZoneOffset.UTC));
            assertEquals("2026-10-29",AccountArtifactService.weekKey());
            ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.parse("2026-11-05T08:00:00Z"),ZoneOffset.UTC));
            assertEquals("2026-11-05",AccountArtifactService.weekKey());
        } finally {ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());}
    }
}
