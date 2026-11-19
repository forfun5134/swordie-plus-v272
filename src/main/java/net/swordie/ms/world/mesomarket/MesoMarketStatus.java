package net.swordie.ms.world.mesomarket;

/** The status GLOBAL_MESO_MARKET_RESULT answers a request with (client 272 0x14242e8f0). */
public enum MesoMarketStatus {
    OK(1), LISTED(3), CANCELLED(5), CHECKED(10), FAILED(15), DAILY_LIMIT(502), BAD_PRICE(503), BAD_AMOUNT(504);

    private final int val;

    MesoMarketStatus(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}
