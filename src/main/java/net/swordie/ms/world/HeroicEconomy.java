package net.swordie.ms.world;

/** Factors for their named reward sources only; fixed gifts and NPC item sales never use these. */
public final class HeroicEconomy {
    private HeroicEconomy() {}

    public static double monsterMesoRate(WorldType type, double existingRate, int multiplier) {
        return type == WorldType.Reboot ? existingRate * multiplier : existingRate;
    }

    public static long crystalPrice(WorldType type, long interactivePrice, int multiplier) {
        if (type != WorldType.Reboot || interactivePrice <= 0) {
            return interactivePrice;
        }
        // Saturate rather than wrapping into a cheap/negative crystal. Wallet checks still apply.
        return interactivePrice > Long.MAX_VALUE / multiplier ? Long.MAX_VALUE : interactivePrice * multiplier;
    }

    /**
     * The same factor as the percentage the Soul Crystal window adds to its listed prices (the client shows
     * price * (1 + percent / 100), 0x140cea140): 400 for 5x, as GMS v272 sends on its Heroic worlds.
     */
    public static int crystalPricePercent(WorldType type, int multiplier) {
        return type == WorldType.Reboot && multiplier > 1 ? (multiplier - 1) * PERCENT : 0;
    }

    private static final int PERCENT = 100;

    public static int dropMesoAmount(int base, double rate) {
        return (int) Math.max(0D, Math.min(Integer.MAX_VALUE, base * (rate / 100D)));
    }
}
