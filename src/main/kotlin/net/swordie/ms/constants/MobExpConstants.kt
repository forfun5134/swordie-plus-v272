package net.swordie.ms.constants

/** The monster EXP rates of a world by character level. */
object MobExpConstants {

    data class MobExpRate(val minLevel: Int, val rate: Int)

    /**
     * The monster EXP rate of a character level in a world: the shared low level rate below 10, the shared server rate
     * from 10, and the world's gentler EXP-to-level curve from [GameConstants.CUSTOM_EXP_FROM_LEVEL] (setting
     * custom_exp_curve, which needs a restart: characters keep their rate until their level changes).
     */
    private fun computeRate(level: Int, settings: FeatureValues): Int {
        if (level < 10) {
            return ServerRates.getLowLevelExpRate()
        }
        val base = ServerRates.getExpRate().toLong()
        val idx = level - GameConstants.CUSTOM_EXP_FROM_LEVEL
        if (settings.on(ServerFeatures.Feature.CUSTOM_EXP_CURVE) &&
            idx >= 0 && idx < GameConstants.CUSTOM_EXP_TO_LEVEL.size &&
            level < GameConstants.charExp.size && GameConstants.CUSTOM_EXP_TO_LEVEL[idx] > 0
        ) {
            // the custom EXP-to-level curve: EXP scaled by official / custom EXP needed for this level
            val scale = GameConstants.charExp[level].toDouble() /
                (GameConstants.CUSTOM_EXP_TO_LEVEL[idx] * GameConstants.CUSTOM_EXP_TIME_FACTOR)
            return Math.round(base * Math.max(1.0, scale)).coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
        }
        return base.toInt()
    }

    /**
     * @return a world's EXP rates by minimum level (a new entry wherever the rate changes), sorted from the lowest
     * minLevel to the highest. The rates come from the shared server rates (see [ServerRates]: the server_rates
     * table, used from the next start) and the world's EXP curve setting with the curve in GameConstants.
     */
    @JvmStatic
    fun getExpRatesPerMinLevel(settings: FeatureValues): MutableList<MobExpRate> {
        val list = ArrayList<MobExpRate>()
        var last = -1
        for (level in 1..GameConstants.MAX_CHAR_LEVEL) {
            val rate = computeRate(level, settings)
            if (rate != last) {
                list.add(MobExpRate(level, rate))
                last = rate
            }
        }
        return list
    }

    /**
     * @return a world's EXP rates by level in a few words, for the startup banner and the web API, e.g. "x1 (Lv. 1-9),
     * x100 (Lv. 10-199), x100-x51,119 by level from Lv. 200 (gentler EXP curve)"
     */
    @JvmStatic
    fun describe(settings: FeatureValues): String {
        if (!settings.on(ServerFeatures.Feature.CUSTOM_EXP_CURVE)) {
            return describeWithoutCurve()
        }
        val parts = ArrayList<String>()
        val low = computeRate(1, settings)
        val base = computeRate(10, settings)
        parts.add(String.format("x%,d (Lv. 1-9)", low))
        val from = GameConstants.CUSTOM_EXP_FROM_LEVEL
        val to = Math.min(GameConstants.MAX_CHAR_LEVEL - 1, from + GameConstants.CUSTOM_EXP_TO_LEVEL.size - 1)
        var min = Int.MAX_VALUE
        var max = 0
        for (level in from..to) {
            min = Math.min(min, computeRate(level, settings))
            max = Math.max(max, computeRate(level, settings))
        }
        parts.add(String.format("x%,d (Lv. 10-%d)", base, from - 1))
        parts.add(String.format("x%,d-x%,d by level from Lv. %d (gentler EXP curve)", min, max, from))
        return parts.joinToString(", ")
    }

    /**
     * @return the EXP rates of a world without the gentler curve, e.g. "x1 (Lv. 1-9), x100 (Lv. 10+)": the shared rates
     * alone, so the same in every world
     */
    @JvmStatic
    fun describeWithoutCurve(): String =
        String.format("x%,d (Lv. 1-9), x%,d (Lv. 10+)", ServerRates.getLowLevelExpRate(), ServerRates.getExpRate())

    /**
     * Searches for the [MobExpRate] with the highest minLevel for the given character level.
     *
     * @return exp rate found for the given level, with a minimum value of 1
     */
    @JvmStatic
    fun getRateForCharacterLevel(level: Int, settings: FeatureValues): Int =
        Math.max(computeRate(level, settings), 1)
}
