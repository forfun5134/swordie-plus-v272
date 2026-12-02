package net.swordie.ms.connection.netty

import net.swordie.ms.ServerConstants
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.Packet
import net.swordie.ms.handlers.header.OutHeader
import org.apache.logging.log4j.LogManager
import java.io.IOException
import java.io.PrintWriter
import java.nio.charset.StandardCharsets
import java.nio.file.AccessDeniedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.TreeMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * The field widths of the packets the server sends, for checking them against what the client reads: one token per
 * encode call (`1`, `2`, `4`, `8`, `d` double, `S` string, `c` compact int, `A{n};` bytes).
 *
 * On only while `debug/out-shapes.on` exists at start. `logs/out-shapes.tsv` (opcode, name, count, shape) is rewritten
 * every two minutes, at most [MAX_SHAPES] shapes per opcode.
 */
object OutShapeLog {

    private val log = LogManager.getLogger(OutShapeLog::class.java)

    @JvmField
    val ON: Boolean = Files.isRegularFile(Path.of(ServerConstants.DIR, "debug", "out-shapes.on"))

    private val FILE: Path = Path.of(ServerConstants.DIR, "logs", "out-shapes.tsv")
    private const val MAX_SHAPES = 12
    private const val MAX_SHAPE_LENGTH = 200_000
    private const val DUMP_MS = 120_000L
    private const val REPLACE_RETRY_MS = 250L
    private const val REPLACE_TRIES = 5
    private val UNMAPPED = Short.toUnsignedInt(ServerConstants.UNVERIFIED_OP)

    private val shapes: MutableMap<Key, MutableMap<String, AtomicLong>> = ConcurrentHashMap()
    private val overflow: MutableMap<Key, AtomicLong> = ConcurrentHashMap()

    @Volatile
    private var started = false

    /**
     * Headers with no v272 opcode all go out as 65535: those are kept apart by the header's name. Sorted by opcode,
     * then by name; `toString` is the reading of the two, because Kotlin holds a nullable name where Java held one.
     *
     * From Kotlin: `Key(op, name)`; from Java, where nested classes of Kotlin `object`s are reached through the
     * instance, `OutShapeLog.INSTANCE.new Key(op, name)` - the Java tests do exactly that.
     */
    data class Key(val op: Int, val name: String?) : Comparable<Key> {
        override fun compareTo(other: Key): Int {
            val byOp = op.compareTo(other.op)
            return if (byOp != 0) byOp else name.toString().compareTo(other.name.toString())
        }

        override fun toString(): String = "($op, $name)"
    }

    @JvmStatic
    fun record(packet: Packet) {
        if (!ON) {
            return
        }
        val out = packet as? OutPacket ?: return
        var shape = out.takeShape() ?: return
        if (shape.length > MAX_SHAPE_LENGTH) {
            shape = shape.substring(0, MAX_SHAPE_LENGTH) + "+"
        }
        val op = Short.toUnsignedInt(out.getHeader().toShort())
        val key = Key(op, if (op == UNMAPPED) out.headerName else null)
        val byShape = shapes.computeIfAbsent(key) { ConcurrentHashMap() }
        var count = byShape[shape]
        if (count == null) {
            if (byShape.size >= MAX_SHAPES) {
                overflow.computeIfAbsent(key) { AtomicLong() }.incrementAndGet()
                return
            }
            count = byShape.computeIfAbsent(shape) { AtomicLong() }
        }
        count.incrementAndGet()
        startDumper()
    }

    private fun startDumper() {
        if (started) {
            return
        }
        synchronized(OutShapeLog::class.java) {
            if (started) {
                return
            }
            started = true
            val dumper = Thread({
                while (true) {
                    try {
                        Thread.sleep(DUMP_MS)
                        dump()
                    } catch (e: InterruptedException) {
                        return@Thread
                    } catch (e: RuntimeException) {
                        log.debug("out-shapes dump failed", e)
                    }
                }
            }, "out-shapes")
            dumper.isDaemon = true
            dumper.start()
        }
    }

    /** Windows refuses the move while a reader has the file open: try again a few times before giving up this dump. */
    private fun replace(tmp: Path) {
        var attempt = 0
        while (true) {
            try {
                Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
                return
            } catch (e: AccessDeniedException) {
                if (attempt >= REPLACE_TRIES - 1) {
                    throw e
                }
                try {
                    Thread.sleep(REPLACE_RETRY_MS)
                } catch (interrupted: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw e
                }
            }
            attempt++
        }
    }

    @JvmStatic
    fun dump() {
        val tmp = FILE.resolveSibling("out-shapes.tsv.tmp")
        try {
            Files.createDirectories(FILE.parent)
            PrintWriter(Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)).use { pw ->
                pw.println("opcode\tname\tcount\tshape")
                for ((key, byShape) in TreeMap(shapes)) {
                    var name = key.name
                    if (name == null) {
                        name = OutHeader.getOutHeaderByOp(key.op)?.name ?: "?"
                    }
                    for ((shape, count) in byShape) {
                        pw.println("${key.op}\t$name\t${count.get()}\t$shape")
                    }
                    overflow[key]?.let { more ->
                        pw.println("${key.op}\t$name\t${more.get()}\t(more shapes)")
                    }
                }
            }
            replace(tmp)
        } catch (e: IOException) {
            log.debug("Could not write $FILE", e)
        }
    }
}
