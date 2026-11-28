package net.swordie.ms.world.events;

/**
 * One change an admin makes to a run's settings.
 *
 * @param key   a catalogue key (RULE), {@code <mission>:<moment>} (DIALOGUE) or {@link EventSettings#SUMMONS_KEY}
 * @param value the value in the catalogue's form; for DIALOGUE and SUMMONS, JSON; ignored on a reset
 * @param reset whether the run goes back to the default
 */
public record SettingChange(RunOverrideStore.Scope scope, String key, String value, boolean reset) {
}
