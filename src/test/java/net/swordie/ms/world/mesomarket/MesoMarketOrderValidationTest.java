package net.swordie.ms.world.mesomarket;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The Meso Market's order checks that need no database or character. */
public class MesoMarketOrderValidationTest {
    @Test
    public void pricesOutsideTheRangeAreRefused() {
        assertEquals(MesoMarketStatus.BAD_PRICE, MesoMarket.refusal(MesoMarket.MIN_PRICE - 1, 1));
        assertEquals(MesoMarketStatus.BAD_PRICE, MesoMarket.refusal(MesoMarket.MAX_PRICE + 1, 1));
        assertEquals(MesoMarketStatus.BAD_PRICE, MesoMarket.refusal(Integer.MIN_VALUE, 1));
    }

    @Test
    public void unitsOutsideTheRangeAreRefused() {
        assertEquals(MesoMarketStatus.BAD_AMOUNT, MesoMarket.refusal(MesoMarket.MIN_PRICE, 0));
        assertEquals(MesoMarketStatus.BAD_AMOUNT, MesoMarket.refusal(MesoMarket.MIN_PRICE, -1));
        assertEquals(MesoMarketStatus.BAD_AMOUNT, MesoMarket.refusal(MesoMarket.MIN_PRICE, MesoMarket.MAX_UNITS + 1));
    }

    @Test
    public void theLimitsThemselvesAreAccepted() {
        assertNull(MesoMarket.refusal(MesoMarket.MIN_PRICE, 1));
        assertNull(MesoMarket.refusal(MesoMarket.MAX_PRICE, MesoMarket.MAX_UNITS));
    }

    @Test
    public void aBadPriceIsReportedBeforeABadAmount() {
        assertEquals(MesoMarketStatus.BAD_PRICE, MesoMarket.refusal(0, 0));
    }

    @Test
    public void theLevelFloorIsTheConfiguredMinimumLevel() {
        int floor = MesoMarket.minLevel();
        assertFalse(MesoMarket.levelAllowed(floor - 1));
        assertTrue(MesoMarket.levelAllowed(floor));
    }
}
