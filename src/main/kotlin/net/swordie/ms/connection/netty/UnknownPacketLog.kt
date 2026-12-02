package net.swordie.ms.connection.netty

import net.swordie.ms.client.character.Char
import org.apache.logging.log4j.LogManager
import java.io.File
import java.io.FileWriter
import java.io.IOException
import java.io.PrintWriter
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Samples of the packets the server cannot name or does not handle, to help work out what the unknown opcodes (the
 * UNK... entries of InHeader/OutHeader) are. Each sample records the opcode, the raw packet and where the player was,
 * so a packet can be matched to what the player was doing at that moment.
 *
 * Samples go to `logs/unknown_packets.log`, at most [MAX_SAMPLES_PER_OPCODE] per opcode per server run.
 */
object UnknownPacketLog {

    private val log = LogManager.getLogger(UnknownPacketLog::class.java)
    private const val FILE = "logs/unknown_packets.log"
    private const val MAX_SAMPLES_PER_OPCODE = 20

    private val samples: MutableMap<Int, AtomicInteger> = ConcurrentHashMap()

    @JvmStatic
    fun record(direction: String, opcode: Int, name: Any?, packet: Any?, chr: Char?) {
        val count = samples.computeIfAbsent(opcode) { AtomicInteger() }.incrementAndGet()
        if (count > MAX_SAMPLES_PER_OPCODE) {
            return
        }
        val where = if (chr == null) {
            "not in game"
        } else {
            String.format(
                "char %s, field %d, job %d, level %d", chr.name, chr.fieldID, chr.job, chr.level,
            )
        }
        val line = String.format(
            "%s\t%s\t%d/0x%s\t%s\t%s\t%s", LocalDateTime.now(), direction, opcode,
            Integer.toHexString(opcode).uppercase(), name ?: "unnamed", where, packet,
        )
        synchronized(UnknownPacketLog::class.java) {
            val file = File(FILE)
            file.parentFile?.mkdirs()
            try {
                PrintWriter(FileWriter(file, true)).use { it.println(line) }
            } catch (e: IOException) {
                log.debug("Could not write to $FILE", e)
            }
        }
    }
}
