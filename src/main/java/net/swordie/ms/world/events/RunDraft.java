package net.swordie.ms.world.events;

import java.time.Instant;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * A run's configuration, as a host enters it: {@link BurningEventService#validate} decides whether it may be saved.
 *
 * @param start           enrollment and progression open
 * @param end             enrollment and progression close
 * @param claimDeadline   claims close; at or after the end
 * @param equipmentExpiry event equipment expires; at or after the end
 * @param profileId       the rule profile; a run keeps it for good
 */
public record RunDraft(String name, Set<Integer> worlds, Set<Track> tracks, Instant start, Instant end,
                       Instant claimDeadline, Instant equipmentExpiry, String profileId) {

    /** A draft's fields, by the names a host's form uses for them. */
    public enum Field {
        NAME("name"),
        PROFILE_ID("profileId"),
        WORLDS("worlds"),
        TRACKS("tracks"),
        START("start"),
        END("end"),
        CLAIM_DEADLINE("claimDeadline"),
        EQUIPMENT_EXPIRY("equipmentExpiry");

        private final String key;

        Field(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    public RunDraft {
        Objects.requireNonNull(name, "name");
        worlds = Collections.unmodifiableSet(new TreeSet<>(Objects.requireNonNull(worlds, "worlds")));
        tracks = Collections.unmodifiableSet(tracks.isEmpty() ? EnumSet.noneOf(Track.class) : EnumSet.copyOf(tracks));
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        Objects.requireNonNull(claimDeadline, "claimDeadline");
        Objects.requireNonNull(equipmentExpiry, "equipmentExpiry");
        Objects.requireNonNull(profileId, "profileId");
    }

    /** @return a draft whose claims and equipment end with the run, the default */
    public static RunDraft of(String name, Set<Integer> worlds, Set<Track> tracks, Instant start, Instant end,
                              String profileId) {
        return new RunDraft(name, worlds, tracks, start, end, end, end, profileId);
    }

    /** @return whether the other draft differs from this one only by later or equal claim and equipment deadlines */
    public boolean onlyExtends(RunDraft other) {
        return name.equals(other.name) && worlds.equals(other.worlds) && tracks.equals(other.tracks)
                && start.equals(other.start) && end.equals(other.end) && profileId.equals(other.profileId)
                && !other.claimDeadline.isBefore(claimDeadline) && !other.equipmentExpiry.isBefore(equipmentExpiry);
    }
}
