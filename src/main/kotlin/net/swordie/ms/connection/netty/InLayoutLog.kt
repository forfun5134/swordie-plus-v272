package net.swordie.ms.connection.netty

import net.swordie.ms.connection.InPacket
import net.swordie.ms.handlers.header.InHeader
import org.apache.logging.log4j.LogManager
import java.io.FileWriter
import java.io.IOException
import java.io.PrintWriter
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Client packets whose handler read past the end or left bytes unread: a layout that differs from the v271 client's.
 *
 * `logs/in-layout.tsv`: time, kind (past-end / leftover), opcode, name, packet length, unread bytes, packet hex. At most
 * [MAX_PER_KEY] lines per opcode, kind and length per server run.
 */
object InLayoutLog {

    private val log = LogManager.getLogger(InLayoutLog::class.java)

    private const val FILE = "logs/in-layout.tsv"
    private const val MAX_PER_KEY = 3
    private const val SHORT_HEX = 160

    // attack and shoot-object requests run past 160 bytes and their tail is what differs
    private const val FULL_HEX = 2048

    private val seen: MutableMap<String, AtomicInteger> = ConcurrentHashMap()

    @JvmStatic
    fun leftover(header: InHeader, op: Int, packet: InPacket) {
        record("leftover", header, op, packet, packet.getUnreadAmount())
    }

    @JvmStatic
    fun pastEnd(header: InHeader, op: Int, packet: InPacket) {
        record("past-end", header, op, packet, -1)
    }

    private fun record(kind: String, header: InHeader, op: Int, packet: InPacket, unread: Int) {
        // the whole frame is what getData() returns; the unread part is getLength()
        val data = packet.getData()
        val len = data.size
        val key = "$kind$op/$len"
        if (seen.computeIfAbsent(key) { AtomicInteger() }.incrementAndGet() > MAX_PER_KEY) {
            return
        }
        val max = if (fullHex(header)) FULL_HEX else SHORT_HEX
        val line = String.format(
            "%s\t%s\t%d\t%s\t%d\t%d\t%s", LocalDateTime.now(), kind, op, header, len, unread, hex(data, max),
        )
        synchronized(InLayoutLog::class.java) {
            try {
                Files.createDirectories(Path.of(FILE).parent)
                PrintWriter(FileWriter(FILE, true)).use { it.println(line) }
            } catch (e: IOException) {
                log.debug("Could not write to $FILE", e)
            }
        }
    }

    /** Attack and shoot-object requests run past the short hex and their tail is what differs. */
    private fun fullHex(header: InHeader): Boolean =
        header.name.contains("ATTACK") || header.name.contains("SHOOT_OBJECT")

    private fun hex(bytes: ByteArray?, max: Int): String {
        val sb = StringBuilder()
        var i = 0
        while (bytes != null && i < bytes.size && i < max) {
            sb.append(String.format("%02X ", bytes[i]))
            i++
        }
        return sb.toString().trim()
    }

    /** True for the exceptions a read past the end of a packet throws. */
    @JvmStatic
    fun isPastEnd(t: Throwable?): Boolean {
        var cause = t
        var depth = 0
        while (cause != null && depth < 5) {
            if (cause is IndexOutOfBoundsException) {
                return true
            }
            cause = cause.cause
            depth++
        }
        return false
    }
}
