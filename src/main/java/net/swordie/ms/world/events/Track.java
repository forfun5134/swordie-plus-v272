package net.swordie.ms.world.events;

import java.util.EnumSet;
import java.util.Set;

/** What a burning-event run can offer. */
public enum Track {
    HYPER_MAX("HYPER", true, EventRunContract.LAUNCHER_090),
    TERA_BLINK("TERA", true, EventRunContract.LAUNCHER_090),
    BEYOND("BEYOND", true, EventRunContract.LAUNCHER_090),
    ITEM_BURNING_PLUS("ITEM", false, EventRunContract.LAUNCHER_090),
    TERA_BURNING("TERA_BURNING", true, EventRunContract.PRESETS),
    CHALLENGER_PASS("CHALLENGER_PASS", false, EventRunContract.PASSES),
    BURNING_EXPRESS("BURNING_EXPRESS", false, EventRunContract.PASSES),
    SHINE_PASS("SHINE_PASS", false, EventRunContract.PASSES);

    private final String manifestKey;
    private final boolean levelingBurn;
    private final int sinceContract;

    Track(String manifestKey, boolean levelingBurn, int sinceContract) {
        this.manifestKey = manifestKey;
        this.levelingBurn = levelingBurn;
        this.sinceContract = sinceContract;
    }

    /** @return the contract from which a launcher knows this track */
    public int sinceContract() {
        return sinceContract;
    }

    /** @return how the rule profile's tables name the track */
    public String manifestKey() {
        return manifestKey;
    }

    /** @return whether a world's burning setting gates it (Item Burning Plus is an equipment event) */
    public boolean levelingBurn() {
        return levelingBurn;
    }

    /** @return the tracks a run offering this one must offer too: Tera Blink follows the run's Hyper character */
    public Set<Track> requires() {
        return this == TERA_BLINK ? EnumSet.of(HYPER_MAX) : EnumSet.noneOf(Track.class);
    }

    /** @return whether a run may hold the track only with a Challenger world among its worlds (v272's rule) */
    public boolean requiresChallengerWorld() {
        return this == TERA_BURNING;
    }

    /** @return the track the tables name so, or null */
    public static Track byManifestKey(String key) {
        for (Track track : values()) {
            if (track.manifestKey.equals(key)) {
                return track;
            }
        }
        return null;
    }
}
