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

    public static int dropMesoAmount(int base, double rate) {
        return (int) Math.max(0D, Math.min(Integer.MAX_VALUE, base * (rate / 100D)));
    }
}
