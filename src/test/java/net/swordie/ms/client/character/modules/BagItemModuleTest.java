package net.swordie.ms.client.character.modules;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Which bag an item is stored in. */
public class BagItemModuleTest {
    @Test
    public void soulsGoIntoSoulBagsAlthoughTheyHaveNoBagType() {
        assertEquals(BagItemModule.SOUL_BAG_TYPE, BagItemModule.itemBagType(2591126, 0));
    }

    @Test
    public void anItemsOwnBagTypeWins() {
        assertEquals(4, BagItemModule.itemBagType(2022740, 4));
        assertEquals(2, BagItemModule.itemBagType(2431655, 2));
    }

    @Test
    public void otherItemsWithoutBagTypeStayOutOfBags() {
        assertEquals(0, BagItemModule.itemBagType(2000000, 0));
    }
}
