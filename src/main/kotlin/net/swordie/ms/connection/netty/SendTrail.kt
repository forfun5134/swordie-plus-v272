package net.swordie.ms.connection.netty

import net.swordie.ms.handlers.header.OutHeader
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max

/** The last packets sent to one login, kept across its sessions, so a client report that arrives on the next login can
 * be read against them. The ring buffer is fixed ([CAPACITY] entries); recording never allocates. */
class SendTrail {

    private val times = LongArray(CAPACITY)
    private val fieldsAndHeaders = LongArray(CAPACITY)
    private val lengths = IntArray(CAPACITY)
    private val count = AtomicInteger()

    @Volatile
    private var newestMillis: Long = 0

    @Volatile
    private var dropped: Boolean = false

    fun record(header: Int, length: Int, fieldId: Int, millis: Long) {
        val slot = Math.floorMod(count.getAndIncrement(), CAPACITY)
        times[slot] = millis
        fieldsAndHeaders[slot] = (fieldId.toLong() shl HEADER_BITS) or (header.toLong() and HEADER_MASK)
        lengths[slot] = length
        newestMillis = millis
    }

    /** Marks where a new connection of the account starts, so the report shows which packets the old session ended on. */
    fun markConnection(millis: Long) {
        record(0, NEW_CONNECTION, 0, millis)
    }

    fun getLastMillis(): Long = newestMillis

    /** Marks this trail as gone: the logins holding it stop using it. */
    fun drop() {
        dropped = true
    }

    fun isDropped(): Boolean = dropped

    /** One line per packet, oldest first, with the time it went out and how long before [now]; empties the trail. */
    @Synchronized
    fun drain(now: Long): String {
        val end = count.getAndSet(0)
        val start = max(0, end - CAPACITY)
        val sb = StringBuilder()
        for (i in start until end) {
            val slot = i % CAPACITY
            val packed = fieldsAndHeaders[slot]
            val at = times[slot]
            sb.append("\n  ").append(CLOCK.format(Instant.ofEpochMilli(at)))
                .append(" (-").append(now - at).append(" ms) ")
            if (lengths[slot] == NEW_CONNECTION) {
                sb.append("-- new connection --")
                continue
            }
            val op = (packed and HEADER_MASK).toInt()
            val header = OutHeader.getOutHeaderByOp(op)
            sb.append(header?.name ?: "?").append(String.format(" %d/0x%X", op, op))
                .append(" len ").append(lengths[slot]).append(" field ").append(packed shr HEADER_BITS)
        }
        return sb.toString()
    }

    companion object {
        const val CAPACITY: Int = 40

        private const val HEADER_BITS = 16
        private const val HEADER_MASK = (1L shl HEADER_BITS) - 1
        private const val NEW_CONNECTION = -1
        private val CLOCK: DateTimeFormatter =
            DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault())
    }
}
