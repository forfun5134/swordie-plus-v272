package net.swordie.ms.world.events;

import net.swordie.ms.loaders.BurningEventData;

import java.time.Instant;
import java.util.Objects;

/**
 * One character's view of one run's track at a server-chosen instant: what enrollment, progress and claims check
 * against. The quota belongs to the login (User), not the world's account, so one login gets one allowance per run
 * and track across every world of the run.
 *
 * @param userId the login
 * @param at     the server's instant for the action; never a client's clock
 */
public record EventContext(BurningEventRun run, BurningEventData profile, Track track, int userId, int characterId,
                           int worldId, Instant at) {

    /** The participation scope: one enrollment and one claim ledger per run, login and track. */
    public record QuotaKey(long runId, int userId, Track track) {
    }

    public EventContext {
        Objects.requireNonNull(run, "run");
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(track, "track");
        Objects.requireNonNull(at, "at");
    }

    public RunPhase phase() {
        return run.phase(at);
    }

    public boolean progressionOpen() {
        return phase().progressionOpen();
    }

    public boolean claimsOpen() {
        return phase().claimsOpen();
    }

    public QuotaKey quotaKey() {
        return new QuotaKey(run.id(), userId, track);
    }
}
