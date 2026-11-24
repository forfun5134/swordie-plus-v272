package net.swordie.ms.world.shop.cashshop;

import org.junit.Test;

import static org.junit.Assert.*;

public class StyleBoxRatesTest {

    @Test
    public void theBlackFridayBoxCoversEveryRoll() {
        int box = 5222145;
        assertTrue(StyleBoxRates.has(box));
        assertEquals(27, StyleBoxRates.previews().get(box).size());
        assertEquals(1007238, StyleBoxRates.itemForRoll(box, 0));
        assertEquals(1703123, StyleBoxRates.itemForRoll(box, 9_999));
        for (int roll = 0; roll < 10_000; roll += 37) {
            assertNotEquals(0, StyleBoxRates.itemForRoll(box, roll));
        }
        assertEquals(0, StyleBoxRates.itemForRoll(1, 0));
    }
}
