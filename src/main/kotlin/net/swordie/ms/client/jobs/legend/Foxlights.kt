package net.swordie.ms.client.jobs.legend

/**
 * Fox God Flash's Foxlights: the client fires them by itself while its ElementalFocus stat has activation time left.
 * The server keeps that time: it starts at the cast, an attack that lands adds to it (at most once per gap, a
 * limited number of times), and it runs out.
 */
internal class Foxlights {

    private var activeUntil: Long = 0

    private var lastExtendAt: Long = NEVER

    private var extendsLeft: Int = 0

    /** A new cast: [activeMs] of Foxlights, extendable [extendCount] times. */
    @Synchronized
    fun start(now: Long, activeMs: Int, extendCount: Int) {
        activeUntil = now + maxOf(0, activeMs)
        lastExtendAt = NEVER
        extendsLeft = maxOf(0, extendCount)
    }

    @Synchronized
    fun stop() {
        activeUntil = 0
        extendsLeft = 0
    }

    /** An attack landed: adds [addMs] unless the last one was under [gapMs] ago. @return whether it did */
    @Synchronized
    fun extend(now: Long, addMs: Int, gapMs: Int): Boolean {
        if (extendsLeft <= 0 || now - lastExtendAt < gapMs) {
            return false
        }
        activeUntil = maxOf(activeUntil, now) + addMs
        lastExtendAt = now
        extendsLeft--
        return true
    }

    /** Activation time left, in ms (0 once it ran out). */
    @Synchronized
    fun remaining(now: Long): Int = maxOf(0L, minOf(Int.MAX_VALUE.toLong(), activeUntil - now)).toInt()

    @Synchronized
    fun extendsLeft(): Int = extendsLeft

    companion object {
        private const val NEVER: Long = Long.MIN_VALUE / 2
    }
}
