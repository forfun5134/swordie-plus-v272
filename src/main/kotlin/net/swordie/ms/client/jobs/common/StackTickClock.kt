package net.swordie.ms.client.jobs.common

/**
 * The ms GMS puts in a stack-over-time tick result (Out 595) to keep the client's ticks on the server's clock. The
 * client asks once its interval has passed since its last tick (272 0x1413e6ac0) and sets that tick to its own time
 * plus the answer (0x1460ea9c0), so the answer takes back how late the request came: the elapsed time past whole
 * intervals, as a negative number. A request inside one interval, the first one and one after a long pause get 0.
 * The rule is inferred from GMS (203 ticks, all within a few ms of its clock).
 */
class StackTickClock(private val intervalMs: Int) {

    private var started: Boolean = false

    private var lastTick: Long = 0

    /** The answer to a request at that moment; the next one counts from the tick it sets. */
    @Synchronized
    fun next(now: Long): Int {
        val correction = if (started) correction(now - lastTick, intervalMs) else 0
        started = true
        lastTick = now + correction
        return correction
    }

    companion object {
        /** After this many intervals without a request the clock starts over. */
        internal const val RESET_INTERVALS = 5

        internal fun correction(elapsed: Long, intervalMs: Int): Int {
            if (intervalMs <= 0 || elapsed < intervalMs || elapsed > RESET_INTERVALS.toLong() * intervalMs) {
                return 0
            }
            return -(elapsed % intervalMs).toInt()
        }
    }
}
