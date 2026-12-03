package net.swordie.ms.client.character.events

import net.swordie.ms.world.events.BurningEventRun
import java.time.Instant

/**
 * What the server's own creation record says about a character at enrollment. Only a record the server wrote when it
 * made the character counts: never a client's clock, never a low level.
 */
enum class CreationEvidence {
    /** made inside the run's enrollment window */
    NEW,

    /** made before the run */
    EXISTING,

    /** no creation record (made before the server kept one), or one the server's clock can't vouch for */
    UNKNOWN;

    /** @return whether the existing-character rules apply */
    fun existing(): Boolean = this != NEW

    companion object {
        /**
         * @param createdAt the character's creation record; null when the server kept none
         * @param run       the run the enrollment is for
         * @param now       the server's instant of the enrollment
         */
        @JvmStatic
        fun of(createdAt: Instant?, run: BurningEventRun, now: Instant): CreationEvidence {
            if (createdAt == null || createdAt.isAfter(now)) {
                return UNKNOWN
            }
            val start = run.config.start
            return if (!createdAt.isBefore(start) && createdAt.isBefore(run.progressionEnd())) NEW else EXISTING
        }
    }
}
