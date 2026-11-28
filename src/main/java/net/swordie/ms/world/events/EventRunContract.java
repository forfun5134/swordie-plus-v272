package net.swordie.ms.world.events;

/** The versions of the launcher's event-run contract: what each one can show and change. */
public final class EventRunContract {
    /** launcher 0.9.0: the four tracks and the number, field, quest, text and week-start settings */
    public static final int LAUNCHER_090 = 1;
    /** run presets: switches and choices among the settings, and the tracks added with them */
    public static final int PRESETS = 2;
    /** contract 2 and the step rewards of Hyper and Beyond, listed and changed one slot at a time */
    public static final int REWARDS = 3;

    private EventRunContract() {
    }

    /** @return whether a launcher speaking this contract knows the track */
    public static boolean shows(Track track, int contract) {
        return track.sinceContract() <= Math.min(contract, PRESETS);
    }

    /** @return whether a launcher can speak this contract version */
    public static boolean known(int contract) {
        return contract >= LAUNCHER_090 && contract <= REWARDS;
    }

    /** @return whether a launcher speaking this contract lists and changes the step rewards */
    public static boolean editsRewards(int contract) {
        return contract >= REWARDS;
    }
}
