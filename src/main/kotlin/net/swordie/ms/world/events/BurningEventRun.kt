package net.swordie.ms.world.events

import java.time.Instant

/**
 * One saved run. Its phase follows from the time and its cancellation or early end; `recordedPhase` is the phase the
 * last reconciliation saw, kept so a restart can tell which boundaries passed while the server was off.
 *
 * @property endedEarlyAt when a host ended it while active; null when it runs to its end
 * @property cancelledAt  when a host cancelled it before its start; null when it wasn't
 * @property revision     raised by each host change, for refusing a stale edit
 */
@JvmRecord
data class BurningEventRun(
    val id: Long,
    val config: RunDraft,
    val endedEarlyAt: Instant?,
    val cancelledAt: Instant?,
    val recordedPhase: RunPhase,
    val revision: Long,
    val createdBy: String,
    val createdAt: Instant,
) {

    /** @return whether the run's worlds include the given one */
    fun includes(worldId: Int): Boolean = config.worlds.contains(worldId)

    /** @return whether the run offers the track */
    fun offers(track: Track): Boolean = config.tracks.contains(track)

    /** @return when enrollment and progression close: the end, or the early end */
    fun progressionEnd(): Instant =
        if (endedEarlyAt != null && endedEarlyAt.isBefore(config.end)) endedEarlyAt else config.end

    fun phase(now: Instant): RunPhase = when {
        cancelledAt != null -> RunPhase.CANCELLED
        now.isBefore(config.start) -> RunPhase.SCHEDULED
        now.isBefore(progressionEnd()) -> RunPhase.ACTIVE
        now.isBefore(config.claimDeadline) -> RunPhase.CLAIM_ONLY
        else -> RunPhase.ENDED
    }

    /** @return whether both offer the track in a common world while both are open for progression */
    fun overlaps(other: RunDraft, track: Track): Boolean {
        if (cancelledAt != null || !offers(track) || !other.tracks.contains(track)) {
            return false
        }
        val sharedWorld = other.worlds.any { includes(it) }
        return sharedWorld && other.start.isBefore(progressionEnd()) && config.start.isBefore(other.end)
    }

    fun cancelled(at: Instant): BurningEventRun =
        BurningEventRun(id, config, endedEarlyAt, at, recordedPhase, revision, createdBy, createdAt)

    fun endedEarly(at: Instant): BurningEventRun =
        BurningEventRun(id, config, at, cancelledAt, recordedPhase, revision, createdBy, createdAt)
}
