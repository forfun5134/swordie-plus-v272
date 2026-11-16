package net.swordie.ms.constants;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RetiredCrystalBossTest {
    @Test
    public void yakuzaKeepsItsPriceButDropsNoNewCrystal() {
        assertFalse(BossLootConstants.dropsNewCrystal(9400300));
        assertTrue(BossLootConstants.isDropPowerCrystal(9400300));
        assertTrue(BossLootConstants.dropsNewCrystal(8800002));
    }
}
