package net.swordie.ms.world.events;

import java.time.Instant;
import java.util.Objects;

/**
 * One saved run. Its phase follows from the time and its cancellation or early end; {@link #recordedPhase} is the
 * phase the last reconciliation saw, kept so a restart can tell which boundaries passed while the server was off.
 *
 * @param endedEarlyAt  when a host ended it while active; null when it runs to its end
 * @param cancelledAt   when a host cancelled it before its start; null when it wasn't
 * @param revision      raised by each host change, for refusing a stale edit
 */
public record BurningEventRun(long id, RunDraft config, Instant endedEarlyAt, Instant cancelledAt,
                              RunPhase recordedPhase, long revision, String createdBy, Instant createdAt) {

    public BurningEventRun {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(recordedPhase, "recordedPhase");
        Objects.requireNonNull(createdBy, "createdBy");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    /** @return when enrollment and progression close: the end, or the early end */
    public Instant progressionEnd() {
        return endedEarlyAt != null && endedEarlyAt.isBefore(config.end()) ? endedEarlyAt : config.end();
    }

    public RunPhase phase(Instant now) {
        if (cancelledAt != null) {
            return RunPhase.CANCELLED;
        }
        if (now.isBefore(config.start())) {
            return RunPhase.SCHEDULED;
        }
        if (now.isBefore(progressionEnd())) {
            return RunPhase.ACTIVE;
        }
        return now.isBefore(config.claimDeadline()) ? RunPhase.CLAIM_ONLY : RunPhase.ENDED;
    }

    public boolean includes(int worldId) {
        return config.worlds().contains(worldId);
    }

    public boolean offers(Track track) {
        return config.tracks().contains(track);
    }

    /** @return whether both offer the track in a common world while both are open for progression */
    public boolean overlaps(RunDraft other, Track track) {
        if (cancelledAt != null || !offers(track) || !other.tracks().contains(track)) {
            return false;
        }
        boolean sharedWorld = other.worlds().stream().anyMatch(this::includes);
        return sharedWorld && other.start().isBefore(progressionEnd()) && config.start().isBefore(other.end());
    }

    public BurningEventRun cancelled(Instant at) {
        return new BurningEventRun(id, config, endedEarlyAt, at, recordedPhase, revision, createdBy, createdAt);
    }

    public BurningEventRun endedEarly(Instant at) {
        return new BurningEventRun(id, config, at, cancelledAt, recordedPhase, revision, createdBy, createdAt);
    }
}
