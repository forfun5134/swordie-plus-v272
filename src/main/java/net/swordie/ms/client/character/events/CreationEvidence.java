package net.swordie.ms.client.character.events;

import net.swordie.ms.world.events.BurningEventRun;

import java.time.Instant;

/**
 * What the server's own creation record says about a character at enrollment. Only a record the server wrote when it
 * made the character counts: never a client's clock, never a low level.
 */
public enum CreationEvidence {
    /** made inside the run's enrollment window */
    NEW,
    /** made before the run */
    EXISTING,
    /** no creation record (made before the server kept one), or one the server's clock can't vouch for */
    UNKNOWN;

    /**
     * @param createdAt the character's creation record, or null
     * @param now       the server's instant of the enrollment
     */
    public static CreationEvidence of(Instant createdAt, BurningEventRun run, Instant now) {
        if (createdAt == null || createdAt.isAfter(now)) {
            return UNKNOWN;
        }
        Instant start = run.config().start();
        return !createdAt.isBefore(start) && createdAt.isBefore(run.progressionEnd()) ? NEW : EXISTING;
    }

    /** @return whether the existing-character rules apply */
    public boolean existing() {
        return this != NEW;
    }
}
