package net.swordie.ms.enums

/**
 * The short after the key in EXTRA_SYSTEM_RESULT.
 */
enum class ExtraSystemType(
    internal val v: Int
) {

    HousingStorage(14),
    HousingUnlock(15),
    HousingStorageAdd(16),
    HousingStorageRemove(17),
    HousingShoppingComplete(19),
    HousingSit(20),
    Init(35),
    GaugesCleared(48),
    Gauge(49);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(value: Int): ExtraSystemType? = values().firstOrNull { it.v == value }
    }
}
