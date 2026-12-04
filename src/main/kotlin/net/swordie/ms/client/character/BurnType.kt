package net.swordie.ms.client.character

import net.swordie.ms.constants.ServerFeatures

/** The two kinds of burn an account can have left, counted apart (see [BurnAllowance]). */
enum class BurnType(
    private val keyName: String,
    private val oneName: String,
    private val manyName: String,
    private val setting: ServerFeatures.Feature,
) {
    HYPER("hyper", "Hyper Burn", "Hyper Burns", ServerFeatures.Feature.BURNING_FREE_HYPER),
    BEYOND("beyond", "Burning Beyond", "Burning Beyonds", ServerFeatures.Feature.BURNING_FREE_BEYOND);

    @get:JvmName("key")
    val key: String get() = keyName

    /** the type's singular name ("Hyper Burn") */
    @get:JvmName("one")
    val one: String get() = oneName

    /** the type's plural name ("Hyper Burns") */
    @get:JvmName("many")
    val many: String get() = manyName

    /** the feature that frees this kind of burn */
    @get:JvmName("freeSetting")
    val freeSetting: ServerFeatures.Feature get() = setting

    companion object {
        /** @return the type with this key, or null */
        @JvmStatic
        fun byKey(key: String?): BurnType? = entries.firstOrNull { it.keyName == key }
    }
}
