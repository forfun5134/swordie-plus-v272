package net.swordie.ms.world.events

import java.util.Collections
import java.util.EnumSet

/** What a burning-event run can offer. */
enum class Track(
    private val manifestKey: String,
    private val levelingBurn: Boolean,
    private val sinceContract: Int,
) {
    HYPER_MAX("HYPER", true, EventRunContract.LAUNCHER_090),
    TERA_BLINK("TERA", true, EventRunContract.LAUNCHER_090),
    BEYOND("BEYOND", true, EventRunContract.LAUNCHER_090),
    ITEM_BURNING_PLUS("ITEM", false, EventRunContract.LAUNCHER_090),
    TERA_BURNING("TERA_BURNING", true, EventRunContract.PRESETS),
    CHALLENGER_PASS("CHALLENGER_PASS", false, EventRunContract.PASSES),
    BURNING_EXPRESS("BURNING_EXPRESS", false, EventRunContract.PASSES),
    SHINE_PASS("SHINE_PASS", false, EventRunContract.PASSES);

    /** @return the contract from which a launcher knows this track */
    fun sinceContract(): Int = sinceContract

    /** @return how the rule profile's tables name the track */
    fun manifestKey(): String = manifestKey

    /** @return whether a world's burning setting gates it (Item Burning Plus is an equipment event) */
    fun levelingBurn(): Boolean = levelingBurn

    /** @return the tracks a run offering this one must offer too: Tera Blink follows the run's Hyper character */
    fun requires(): Set<Track> =
        if (this == TERA_BLINK) Collections.unmodifiableSet(EnumSet.of(HYPER_MAX)) else Collections.emptySet()

    /** @return whether a run may hold the track only with a Challenger world among its worlds (v272's rule) */
    fun requiresChallengerWorld(): Boolean = this == TERA_BURNING

    companion object {
        /** @return the track the tables name so, or null */
        @JvmStatic
        fun byManifestKey(key: String?): Track? = entries.firstOrNull { it.manifestKey == key }
    }
}
