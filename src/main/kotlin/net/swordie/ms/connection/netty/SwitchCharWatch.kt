package net.swordie.ms.connection.netty

import net.swordie.ms.handlers.executors.EventManager
import net.swordie.ms.handlers.header.InHeader
import org.apache.logging.log4j.LogManager
import java.util.concurrent.ConcurrentHashMap

/**
 * After Switch Characters sends a client back to the login server: logs every in packet from that address for fifteen
 * seconds (opcode and length only), on the old and the new connection.
 */
object SwitchCharWatch {

    private val log = LogManager.getRootLogger()
    private const val WATCH_MS = 15_000L

    private class Watch(val old: NettyClient, val sentAt: Long) {
        @Volatile
        var reconnected: Boolean = false
    }

    /** By IP. */
    private val watches: MutableMap<String, Watch> = ConcurrentHashMap()

    @JvmStatic
    fun onTitleSent(c: NettyClient) {
        val ip = c.ip
        val watch = Watch(c, System.currentTimeMillis())
        watches[ip] = watch
        log.info("[Switch] {}: back to the login server; watching in packets for 15 s", ip)
        EventManager.addEvent({
            if (watches.remove(ip, watch)) {
                log.info("[Switch] {}: watch over, reconnected {}", ip, watch.reconnected)
            }
        }, WATCH_MS)
    }

    fun onIn(c: NettyClient?, op: Short, length: Int) {
        if (watches.isEmpty() || c == null) {
            return
        }
        val watch = watches[c.ip] ?: return
        val since = System.currentTimeMillis() - watch.sentAt
        if (since > WATCH_MS) {
            return
        }
        val same = c === watch.old
        if (!same) {
            watch.reconnected = true
        }
        log.info(
            "[Switch] +{} ms in {} ({}), {} bytes, {} connection",
            since, op, InHeader.getInHeaderByOp(op), length, if (same) "old" else "new",
        )
    }
}
