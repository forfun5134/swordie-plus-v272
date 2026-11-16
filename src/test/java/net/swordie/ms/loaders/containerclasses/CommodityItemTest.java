package net.swordie.ms.loaders.containerclasses;

import org.junit.Test;

import java.time.Instant;

import static org.junit.Assert.*;

/** Which commodity rows a world sells: on sale, priced, listed for the world, and inside the sale dates. */
public class CommodityItemTest {
    private static final int KRONOS = 45;
    private static final long NOW = Instant.parse("2026-11-09T22:00:00Z").toEpochMilli();

    private static CommodityItem offer(int[] worlds, long start, long end) {
        var ci = new CommodityItem();
        ci.setSn(160300004);
        ci.setItemId(5190001);
        ci.setPrice(1000);
        ci.setOnSale(true);
        ci.setWorlds(worlds);
        ci.setSaleStart(start);
        ci.setSaleEnd(end);
        return ci;
    }

    @Test public void listedCurrentOfferIsSold() {
        assertTrue(offer(new int[]{1, 45}, 0, 0).isSoldIn(KRONOS, NOW));
    }

    @Test public void otherWorldsOfferIsNot() {
        assertFalse(offer(new int[]{1, 19, 30, 48, 49}, 0, 0).isSoldIn(KRONOS, NOW));
        assertFalse(offer(new int[0], 0, 0).isSoldIn(KRONOS, NOW));
    }

    @Test public void endedOfferIsNot() {
        assertFalse(offer(new int[]{45}, 0, Instant.parse("2023-10-04T14:00:00Z").toEpochMilli()).isSoldIn(KRONOS, NOW));
        assertFalse(offer(new int[]{45}, 0, NOW).isSoldIn(KRONOS, NOW));
    }

    @Test public void laterOfferIsNotYet() {
        assertFalse(offer(new int[]{45}, NOW + 1, 0).isSoldIn(KRONOS, NOW));
        assertTrue(offer(new int[]{45}, NOW, 0).isSoldIn(KRONOS, NOW));
    }

    @Test public void offSaleOrFreeOfferIsNot() {
        var off = offer(new int[]{45}, 0, 0);
        off.setOnSale(false);
        assertFalse(off.isSoldIn(KRONOS, NOW));
        var free = offer(new int[]{45}, 0, 0);
        free.setPrice(0);
        assertFalse(free.isSoldIn(KRONOS, NOW));
    }
}
