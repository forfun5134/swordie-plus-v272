package net.swordie.ms.world.events;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * One burning-event setting an admin can override per run.
 *
 * @param pairKey the key whose value must not be lower than this one; null when there is none
 * @param unit what the number counts ("" when it counts nothing in particular)
 * @param gmsHint the value the game itself uses when it differs from the default; "" when it doesn't
 * @param choices the values a {@link Kind#CHOICE} setting can take; empty for every other kind
 * @param sharedWith the other events whose run holds the same one rule, shown with the first of them the run holds
 *                   (track first); empty when only its track has it
 */
public record EventSetting(String key, Track track, String group, Kind kind, String label, String help, String unit,
                           double min, double max, String pairKey, Set<RunPhase> editableIn, String gmsHint,
                           List<String> choices, List<Track> sharedWith) {

    /** the values of a {@link Kind#SWITCH} */
    public static final String ON = "on";
    public static final String OFF = "off";

    public EventSetting {
        choices = List.copyOf(choices);
        sharedWith = List.copyOf(sharedWith);
    }

    public EventSetting(String key, Track track, String group, Kind kind, String label, String help, String unit,
                        double min, double max, String pairKey, Set<RunPhase> editableIn, String gmsHint,
                        List<String> choices) {
        this(key, track, group, kind, label, help, unit, min, max, pairKey, editableIn, gmsHint, choices, List.of());
    }

    public EventSetting(String key, Track track, String group, Kind kind, String label, String help, String unit,
                        double min, double max, String pairKey, Set<RunPhase> editableIn, String gmsHint) {
        this(key, track, group, kind, label, help, unit, min, max, pairKey, editableIn, gmsHint, List.of());
    }

    public enum Kind {
        WHOLE(EventRunContract.LAUNCHER_090),
        DECIMAL(EventRunContract.LAUNCHER_090),
        FIELD(EventRunContract.LAUNCHER_090),
        QUEST(EventRunContract.LAUNCHER_090),
        TEXT(EventRunContract.LAUNCHER_090),
        WEEK_START(EventRunContract.LAUNCHER_090),
        SWITCH(EventRunContract.PRESETS),
        CHOICE(EventRunContract.PRESETS);

        private final int sinceContract;

        Kind(int sinceContract) {
            this.sinceContract = sinceContract;
        }

        /** @return the settings contract from which a launcher can show this kind */
        public int sinceContract() {
            return sinceContract;
        }
    }

    /** @return the event of a run holding these events that the setting is shown and saved with; null for none */
    public Track trackIn(Set<Track> held) {
        if (held.contains(track)) {
            return track;
        }
        return sharedWith.stream().filter(held::contains).findFirst().orElse(null);
    }

    /** @return every event that can hold the setting */
    public Set<Track> tracks() {
        Set<Track> res = EnumSet.of(track);
        res.addAll(sharedWith);
        return res;
    }

    /** @return whether a launcher speaking this settings contract can show and change the setting */
    public boolean shownAt(int contract) {
        return kind.sinceContract() <= contract;
    }
}
