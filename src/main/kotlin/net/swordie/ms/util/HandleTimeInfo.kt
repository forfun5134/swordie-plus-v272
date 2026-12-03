package net.swordie.ms.util

import net.swordie.ms.handlers.header.InHeader

/**
 * How long one kind of inbound packet took to handle, on average: `InHeader;count;avgMs`, which is what the handle-time
 * dump writes per line.
 */
class HandleTimeInfo(private val inHeader: InHeader) {

    private var count: Long = 0
    private var avgMs: Long = 0

    @Synchronized
    fun addInfo(timeToHandle: Long) {
        avgMs = ((avgMs * count) + timeToHandle) / (count + 1)
        count++
    }

    override fun toString(): String = String.format("%s;%d;%d", inHeader, count, avgMs)
}
