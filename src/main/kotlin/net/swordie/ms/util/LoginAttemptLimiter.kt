package net.swordie.ms.util

import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Slows down password guessing: after [MAX_FAILED_LOGINS] failed logins for one username from one address within
 * [WINDOW_MINUTES], that address has to wait until the window is over before trying that username again. Shared by the
 * web API login (`/api/login`) and the client API's token request.
 */
object LoginAttemptLimiter {

    @JvmField
    val MAX_FAILED_LOGINS: Int = 10

    @JvmField
    val WINDOW_MINUTES: Long = 10

    private const val WINDOW_MS: Long = WINDOW_MINUTES * 60_000L
    private const val MAX_TRACKED = 10_000

    /** key -> [count, first fail ms] */
    private val failures = ConcurrentHashMap<String, LongArray>()

    @JvmStatic
    fun key(address: String?, username: String?): String =
        (address ?: "?") + "|" + (username?.trim()?.lowercase(Locale.ROOT) ?: "")

    /** @return how many minutes the key still has to wait, or 0 if it may try to log in */
    @JvmStatic
    fun minutesBlocked(key: String): Long = minutesBlocked(key, MAX_FAILED_LOGINS)

    /** @param maxFailures failed logins allowed for this key within the window */
    @JvmStatic
    fun minutesBlocked(key: String, maxFailures: Int): Long {
        val now = System.currentTimeMillis()
        val f = failures[key]
        if (f != null && now - f[1] < WINDOW_MS && f[0] >= maxFailures) {
            return maxOf(1L, (WINDOW_MS - (now - f[1]) + 59_999) / 60_000)
        }
        return 0
    }

    @JvmStatic
    fun recordFailure(key: String) {
        val now = System.currentTimeMillis()
        if (failures.size > MAX_TRACKED) {
            failures.values.removeIf { v -> now - v[1] >= WINDOW_MS }
        }
        failures.compute(key) { _, v ->
            if (v == null || now - v[1] >= WINDOW_MS) longArrayOf(1, now) else longArrayOf(v[0] + 1, v[1])
        }
    }

    @JvmStatic
    fun recordSuccess(key: String) {
        failures.remove(key)
    }
}
