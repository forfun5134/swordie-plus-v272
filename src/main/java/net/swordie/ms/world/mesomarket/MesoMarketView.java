package net.swordie.ms.world.mesomarket;

import java.time.LocalDateTime;

/**
 * What the market window shows: the average price, then per side (buying, selling) whether 1 / 10 / 100 units can
 * trade now and their price per 100M mesos.
 */
public record MesoMarketView(int average, boolean[] buyOpen, int[] buyPrice, boolean[] sellOpen, int[] sellPrice,
                             LocalDateTime time) {
    /** the unit counts the window quotes */
    public static final int[] QUOTES = {1, 10, 100};
}
