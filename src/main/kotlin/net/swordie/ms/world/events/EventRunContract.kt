package net.swordie.ms.world.events

/** The versions of the launcher's event-run contract: what each one can show and change. */
object EventRunContract {
    /** launcher 0.9.0: the four tracks and the number, field, quest, text and week-start settings */
    const val LAUNCHER_090 = 1

    /** run presets: switches and choices among the settings, and the tracks added with them */
    const val PRESETS = 2

    /** contract 2 and the step rewards of Hyper and Beyond, listed and changed one slot at a time */
    const val REWARDS = 3

    /** contract 3 and pass tracks, initial run settings on create, and generalized reward slots */
    const val PASSES = 4

    /** @return whether a launcher speaking this contract knows the track */
    @JvmStatic
    fun shows(track: Track, contract: Int): Boolean = track.sinceContract() <= contract

    /** @return whether a launcher can speak this contract version */
    @JvmStatic
    fun known(contract: Int): Boolean = contract in LAUNCHER_090..PASSES

    /** @return whether a launcher speaking this contract lists and changes the step rewards */
    @JvmStatic
    fun editsRewards(contract: Int): Boolean = contract >= REWARDS

    /** @return whether a launcher speaking this contract supports pass tracks, initialSettings, and pass reward slots */
    @JvmStatic
    fun hasPasses(contract: Int): Boolean = contract >= PASSES
}
