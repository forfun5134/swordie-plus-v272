package net.swordie.ms.connection.netty

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** The send trails by login (user) id; a trail nothing was sent to for [KEEP_MILLIS] is dropped on the next lookup. */
class SendTrails {

    private val byUser: MutableMap<Int, SendTrail> = ConcurrentHashMap()

    @Volatile
    private var lastSweep: Long = 0

    fun get(userId: Int, now: Long): SendTrail {
        if (now - lastSweep >= SWEEP_MILLIS) {
            lastSweep = now
            byUser.values.removeIf { trail ->
                val stale = now - trail.getLastMillis() >= KEEP_MILLIS
                if (stale) {
                    trail.drop()
                }
                stale
            }
        }
        return byUser.computeIfAbsent(userId) { SendTrail() }
    }

    fun size(): Int = byUser.size

    companion object {
        /** Exposed as a field, so Java reads `SendTrails.KEEP_MILLIS` as it always did. */
        @JvmField
        val KEEP_MILLIS: Long = TimeUnit.MINUTES.toMillis(30)

        private val SWEEP_MILLIS: Long = TimeUnit.MINUTES.toMillis(1)
    }
}
