package net.swordie.ms.world.events

/**
 * One change an admin makes to a run's settings.
 *
 * @param key   a catalogue key (RULE), `<mission>:<moment>` (DIALOGUE) or [EventSettings.SUMMONS_KEY]
 * @param value the value in the catalogue's form; for DIALOGUE and SUMMONS, JSON; ignored on a reset
 * @param reset whether the run goes back to the default
 */
@JvmRecord
data class SettingChange(
    val scope: RunOverrideStore.Scope?,
    val key: String?,
    val value: String?,
    val reset: Boolean,
)
