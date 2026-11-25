package net.swordie.ms.world;

import org.junit.Test;
import static org.junit.Assert.*;

/** Etc.wz SpecialServerInfo.img reboot/sellItemPrice and blockMakingRecipe (v272). */
public class HeroicDataRulesTest {
    @Test public void heroicSellsAtItsOwnPriceInteractiveAtTheNormalOne() {
        assertEquals(116000L, HeroicRules.sellPrice(WorldType.Reboot, 1212098, 5L));
        assertEquals(5L, HeroicRules.sellPrice(WorldType.Normal, 1212098, 5L));
        assertEquals(5L, HeroicRules.sellPrice(WorldType.Reboot, 2000000, 5L));
    }
    @Test public void blockedRecipesAreRefusedOnHeroicOnly() {
        for (int id : new int[] {92020842, 92020843, 92030271, 92030272, 92030282, 92049002, 92049005,
                92040341, 92040343, 92040386, 92040387}) {
            assertTrue(id + "", HeroicRules.blocksRecipe(WorldType.Reboot, id));
            assertFalse(id + "", HeroicRules.blocksRecipe(WorldType.Normal, id));
        }
        assertFalse(HeroicRules.blocksRecipe(WorldType.Reboot, 92010000));
    }
}
