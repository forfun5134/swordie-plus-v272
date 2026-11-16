package net.swordie.ms.connection.netty;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * The logouts of closed connections still saving. A client sent back to the title (a World Leap) logs in again on a new
 * connection while its old one saves the character; that login waits for the save instead of finding the login still in.
 */
public final class LogoutsInProgress {

    private static final Map<Integer, CountDownLatch> LOGOUTS = new ConcurrentHashMap<>();

    private LogoutsInProgress() {
    }

    public static void run(int userId, Runnable logout) {
        CountDownLatch done = new CountDownLatch(1);
        LOGOUTS.put(userId, done);
        try {
            logout.run();
        } finally {
            LOGOUTS.remove(userId, done);
            done.countDown();
        }
    }

    /** @return the milliseconds waited, or -1 when the logout was still running after maxMillis */
    public static long await(int userId, long maxMillis) {
        CountDownLatch done = LOGOUTS.get(userId);
        if (done == null) {
            return 0;
        }
        long start = System.nanoTime();
        try {
            if (!done.await(maxMillis, TimeUnit.MILLISECONDS)) {
                return -1;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return -1;
        }
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
    }
}
