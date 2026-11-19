package net.swordie.ms.world.mesomarket;

import java.util.Arrays;

/** GLOBAL_MESO_MARKET_REQUEST / _RESULT types (client 272 0x14241fd40 / 0x14242e8f0). */
public enum MesoMarketType {
    BUY(1), SELL(2), CANCEL(3), RECEIVE(4), MARKET(5), QUERY(6), REFRESH(7), CHECK(8), AUTH(9);

    private final int val;

    MesoMarketType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    /** @return the type, or null for a number the window doesn't send */
    public static MesoMarketType getByVal(int val) {
        return Arrays.stream(values()).filter(t -> t.val == val).findFirst().orElse(null);
    }
}
