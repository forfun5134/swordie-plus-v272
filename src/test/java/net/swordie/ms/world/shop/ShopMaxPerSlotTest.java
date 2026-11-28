package net.swordie.ms.world.shop;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** A shop row saved with a slot size of 0 (the Familiar shop) must reach the client as a buyable row. */
public class ShopMaxPerSlotTest {
    @Test
    public void zeroSlotSizeFallsBackToDefault() {
        NpcShopItem nsi = new NpcShopItem();
        nsi.setMaxPerSlot(0);
        assertEquals(1000, nsi.getMaxPerSlot());
        nsi.setMaxPerSlot(-5);
        assertEquals(1000, nsi.getMaxPerSlot());
    }

    @Test
    public void realSlotSizeIsKept() {
        NpcShopItem nsi = new NpcShopItem();
        nsi.setMaxPerSlot(300);
        assertEquals(300, nsi.getMaxPerSlot());
        nsi.setMaxPerSlot(1);
        assertEquals(1, nsi.getMaxPerSlot());
    }
}
