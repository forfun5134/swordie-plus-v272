package net.swordie.ms.world

/** Factors for their named reward sources only; fixed gifts and NPC item sales never use these. */
object HeroicEconomy {

    private const val PERCENT = 100

    @JvmStatic
    fun monsterMesoRate(type: WorldType, existingRate: Double, multiplier: Int): Double =
        if (type == WorldType.Reboot) existingRate * multiplier else existingRate

    @JvmStatic
    fun crystalPrice(type: WorldType, interactivePrice: Long, multiplier: Int): Long {
        if (type != WorldType.Reboot || interactivePrice <= 0) {
            return interactivePrice
        }
        // Saturate rather than wrapping into a cheap/negative crystal. Wallet checks still apply.
        return if (interactivePrice > Long.MAX_VALUE / multiplier) Long.MAX_VALUE else interactivePrice * multiplier
    }

    /**
     * The same factor as the percentage the Soul Crystal window adds to its listed prices (the client shows
     * price * (1 + percent / 100), 0x140cea140): 400 for 5x, as GMS v272 sends on its Heroic worlds.
     */
    @JvmStatic
    fun crystalPricePercent(type: WorldType, multiplier: Int): Int =
        if (type == WorldType.Reboot && multiplier > 1) (multiplier - 1) * PERCENT else 0

    @JvmStatic
    fun dropMesoAmount(base: Int, rate: Double): Int =
        Math.max(0.0, Math.min(Int.MAX_VALUE.toDouble(), base * (rate / 100.0))).toInt()
}
