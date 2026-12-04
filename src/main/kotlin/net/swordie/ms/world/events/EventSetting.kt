package net.swordie.ms.world.events

import java.util.EnumSet

/**
 * One burning-event setting an admin can override per run.
 *
 * @param pairKey    the key whose value must not be lower than this one; null when there is none
 * @param unit       what the number counts ("" when it counts nothing in particular)
 * @param gmsHint    the value the game itself uses when it differs from the default; "" when it doesn't
 * @param choices    the values a [Kind.CHOICE] setting can take; empty for every other kind
 * @param sharedWith the other events whose run holds the same one rule, shown with the first of them the run holds
 *                   (track first); empty when only its track has it
 */
@JvmRecord
data class EventSetting(
    val key: String,
    val track: Track,
    val group: String,
    val kind: Kind,
    val label: String,
    val help: String,
    val unit: String,
    val min: Double,
    val max: Double,
    val pairKey: String?,
    val editableIn: Set<RunPhase>,
    val gmsHint: String,
    val choices: List<String>,
    val sharedWith: List<Track>,
) {

    init {
        // copied, as the Java compact constructor did: the caller may keep its own lists
        @Suppress("NAME_SHADOWING")
        val choices = java.util.List.copyOf(choices)
        @Suppress("NAME_SHADOWING")
        val sharedWith = java.util.List.copyOf(sharedWith)
    }

    constructor(
        key: String, track: Track, group: String, kind: Kind, label: String, help: String, unit: String,
        min: Double, max: Double, pairKey: String?, editableIn: Set<RunPhase>, gmsHint: String,
        choices: List<String>,
    ) : this(key, track, group, kind, label, help, unit, min, max, pairKey, editableIn, gmsHint, choices, emptyList())

    constructor(
        key: String, track: Track, group: String, kind: Kind, label: String, help: String, unit: String,
        min: Double, max: Double, pairKey: String?, editableIn: Set<RunPhase>, gmsHint: String,
    ) : this(key, track, group, kind, label, help, unit, min, max, pairKey, editableIn, gmsHint, emptyList(), emptyList())

    /** @return the event of a run holding these events that the setting is shown and saved with; null for none */
    fun trackIn(held: Set<Track>): Track? {
        if (held.contains(track)) {
            return track
        }
        return sharedWith.firstOrNull { held.contains(it) }
    }

    /** @return every event that can hold the setting */
    fun tracks(): Set<Track> {
        val res: MutableSet<Track> = EnumSet.of(track)
        res.addAll(sharedWith)
        return res
    }

    /** @return whether a launcher speaking this settings contract can show and change the setting */
    fun shownAt(contract: Int): Boolean = kind.sinceContract() <= contract

    enum class Kind(private val sinceContract: Int) {
        WHOLE(EventRunContract.LAUNCHER_090),
        DECIMAL(EventRunContract.LAUNCHER_090),
        FIELD(EventRunContract.LAUNCHER_090),
        QUEST(EventRunContract.LAUNCHER_090),
        TEXT(EventRunContract.LAUNCHER_090),
        WEEK_START(EventRunContract.LAUNCHER_090),
        SWITCH(EventRunContract.PRESETS),
        CHOICE(EventRunContract.PRESETS);

        /** @return the settings contract from which a launcher can show this kind */
        fun sinceContract(): Int = this.sinceContract
    }

    companion object {
        /** the values of a [Kind.SWITCH] */
        const val ON: String = "on"

        const val OFF: String = "off"
    }
}
