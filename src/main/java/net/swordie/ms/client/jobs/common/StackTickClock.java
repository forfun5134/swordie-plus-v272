package net.swordie.ms.client.jobs.common;

/**
 * The ms GMS puts in a stack-over-time tick result (Out 595) to keep the client's ticks on the server's clock. The
 * client asks once its interval has passed since its last tick (272 0x1413e6ac0) and sets that tick to its own time
 * plus the answer (0x1460ea9c0), so the answer takes back how late the request came: the elapsed time past whole
 * intervals, as a negative number. A request inside one interval, the first one and one after a long pause get 0.
 * The rule is inferred from gms-1121 Aran.txt (203 ticks, all within a few ms of the log's clock).
 */
public final class StackTickClock {
    /** After this many intervals without a request the clock starts over. */
    static final int RESET_INTERVALS = 5;

    private final int intervalMs;
    private boolean started;
    private long lastTick;

    public StackTickClock(int intervalMs) {
        this.intervalMs = intervalMs;
    }

    /** The answer to a request at that moment; the next one counts from the tick it sets. */
    public synchronized int next(long now) {
        int correction = started ? correction(now - lastTick, intervalMs) : 0;
        started = true;
        lastTick = now + correction;
        return correction;
    }

    static int correction(long elapsed, int intervalMs) {
        if (intervalMs <= 0 || elapsed < intervalMs || elapsed > (long) RESET_INTERVALS * intervalMs) {
            return 0;
        }
        return (int) -(elapsed % intervalMs);
    }
}
