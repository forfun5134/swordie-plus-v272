package net.swordie.ms.world.events

/** Where a run is, decided by the time and its cancellation or early end. */
enum class RunPhase {
    SCHEDULED,
    ACTIVE,
    CLAIM_ONLY,
    ENDED,
    CANCELLED;

    /** @return whether enrollment and progression are open */
    fun progressionOpen(): Boolean = this == ACTIVE

    /** @return whether earned rewards can still be claimed */
    fun claimsOpen(): Boolean = this == ACTIVE || this == CLAIM_ONLY
}
