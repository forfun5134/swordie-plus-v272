package net.swordie.ms.connection.netty

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * The logouts of closed connections still saving. A client sent back to the title (a World Leap) logs in again on a new
 * connection while its old one saves the character; that login waits for the save instead of finding the login still in.
 */
object LogoutsInProgress {

    private val LOGOUTS: MutableMap<Int, CountDownLatch> = ConcurrentHashMap()

    @JvmStatic
    fun run(userId: Int, logout: Runnable) {
        val done = CountDownLatch(1)
        LOGOUTS[userId] = done
        try {
            logout.run()
        } finally {
            LOGOUTS.remove(userId, done)
            done.countDown()
        }
    }

    /** @return the milliseconds waited, or -1 when the logout was still running after [maxMillis] */
    @JvmStatic
    fun await(userId: Int, maxMillis: Long): Long {
        val done = LOGOUTS[userId] ?: return 0
        val start = System.nanoTime()
        try {
            if (!done.await(maxMillis, TimeUnit.MILLISECONDS)) {
                return -1
            }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            return -1
        }
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)
    }
}
