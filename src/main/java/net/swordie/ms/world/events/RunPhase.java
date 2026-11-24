package net.swordie.ms.world.events;

/** Where a run is, decided by the time and its cancellation or early end. */
public enum RunPhase {
    SCHEDULED,
    ACTIVE,
    CLAIM_ONLY,
    ENDED,
    CANCELLED;

    /** @return whether enrollment and progression are open */
    public boolean progressionOpen() {
        return this == ACTIVE;
    }

    /** @return whether earned rewards can still be claimed */
    public boolean claimsOpen() {
        return this == ACTIVE || this == CLAIM_ONLY;
    }
}
