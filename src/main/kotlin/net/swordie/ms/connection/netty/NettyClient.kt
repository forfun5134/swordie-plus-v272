package net.swordie.ms.connection.netty

import io.netty.channel.Channel
import io.netty.util.AttributeKey
import net.swordie.ms.ServerConstants
import net.swordie.ms.ServerSettings
import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.Packet
import net.swordie.ms.connection.crypto.MapleCrypto
import net.swordie.ms.handlers.header.OutHeader
import org.apache.logging.log4j.LogManager
import java.nio.file.Files
import java.nio.file.Path
import java.util.ArrayDeque
import java.util.HashSet
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock
import java.util.stream.Collectors
import kotlin.math.min

/**
 * One connection: the Netty [Channel] it runs on, the two cipher seeds, and everything that the send path needs to
 * decide whether a packet may go out at all.
 *
 * [net.swordie.ms.client.Client] is the login/game connection and subclasses this; everything a subclass has to see is
 * `open`, everything else is final by default. The accessors keep their Java names (`getSendIV()`, `getIP()`,
 * `getReader()`): the tests mock or stub a handful of them by name.
 *
 * Two gates run on every send, before anything reaches the encoder:
 *
 * * [isUnverifiedHeader] drops a packet whose opcode has no v272 value (it would mean something else to the client) and
 *   the opcodes listed in `debug.holdOpcodes`;
 * * [isHeldByFieldTest] implements the v271 field test: with the gate on, only the headers on `test.fieldAllow*` may go
 *   out, and each header is logged a few times so a missing packet shows up in the console.
 */
open class NettyClient {

    /** Send seed or IV of the cryptography stages. */
    @get:JvmName("getSendIV")
    @set:JvmName("setSendIV")
    @Volatile
    var sendIV: ByteArray = ByteArray(0)

    /** Receive seed or IV of the cryptography stages. */
    @get:JvmName("getRecvIV")
    @set:JvmName("setRecvIV")
    @Volatile
    var recvIV: ByteArray = ByteArray(0)

    /**
     * The length of the frame being read, kept between [PacketDecoder] calls (a frame can arrive in pieces). -1 means
     * "no frame started yet".
     *
     * The accessor pair is spelled out because a property would generate `getStoredLength()` as well, and two of those
     * on one class is a different method set for Java callers.
     */
    @Volatile
    private var storedLength: Int = -1

    fun getStoredLength(): Int = storedLength

    fun setStoredLength(value: Int) {
        storedLength = value
    }

    /** The channel of this connection. */
    protected val ch: Channel

    private val lock: ReentrantLock

    /** A packet reader kept per connection, for code that needs a scratch reader. */
    val reader: InPacket = InPacket()

    constructor(channel: Channel, sendIV: ByteArray, recvIV: ByteArray) {
        ch = channel
        this.sendIV = sendIV
        this.recvIV = recvIV
        lock = ReentrantLock(true) // fair, so the server's packets leave in the order it made them
    }

    /** Writes one packet; the pipeline encodes and encrypts it. */
    open fun write(msg: Packet) {
        if (isUnverifiedHeader(msg) || isHeldByFieldTest(msg)) {
            return
        }
        OutShapeLog.record(msg)
        val sentPacket = overridden(msg)
        sent(sentPacket)
        if (sentPacket.size() > MAX_PACKET_SIZE) {
            log.error(
                "Packet is too big! ([{}] {} size = {})",
                if (sentPacket is InPacket) "In" else "Out", sentPacket.getHeader(), sentPacket.size(),
            )
        } else {
            ch.writeAndFlush(sentPacket)
        }
    }

    /** Called for every packet that passed the gates and is about to go out. */
    protected open fun sent(msg: Packet) {}

    /** Writes several packets and flushes once. */
    open fun write(messages: List<Packet>) {
        for (msg in messages) {
            if (isUnverifiedHeader(msg) || isHeldByFieldTest(msg)) {
                continue
            }
            OutShapeLog.record(msg)
            val sentPacket = overridden(msg)
            sent(sentPacket)
            if (sentPacket.size() > MAX_PACKET_SIZE) {
                log.error(
                    "Packet is too big! ([{}] {} size = {})",
                    if (sentPacket is InPacket) "In" else "Out", sentPacket.getHeader(), sentPacket.size(),
                )
            } else {
                ch.write(sentPacket)
            }
        }
        ch.flush()
    }

    /** Closes the channel; the pipeline's close handlers save and clean up. */
    open fun close() {
        ch.close()
    }

    /** The remote address, without the port. */
    open fun getIP(): String = ch.remoteAddress().toString().split(":")[0].substring(1)

    /**
     * Takes the send lock. The send IV is not thread-safe, so a packet is encrypted start to finish under it; if two
     * threads shared an IV the session would be dropped by the client.
     */
    fun acquireEncoderState() {
        lock.lock()
    }

    fun releaseEncodeState() {
        lock.unlock()
    }

    /**
     * Remembers a sent frame (wire header and the start of the plain data), so a client error report - which carries the
     * wire header of the packet the client choked on - can be matched to the server packet behind it.
     */
    fun noteSentFrame(header: ByteArray, plain: ByteArray, simpleCipher: Boolean) {
        val sb = StringBuilder(if (simpleCipher) "" else "aes ")
        for (i in 0 until min(4, header.size)) {
            sb.append(String.format("%02X ", header[i]))
        }
        sb.append("| len ").append(plain.size).append(" |")
        for (i in 0 until min(16, plain.size)) {
            sb.append(String.format(" %02X", plain[i]))
        }
        synchronized(recentFrames) {
            if (recentFrames.size >= RECENT_FRAMES) {
                recentFrames.pollFirst()
            }
            recentFrames.addLast(sb.toString())
        }
    }

    /** The frames remembered for a client error report, oldest first. */
    fun getRecentFrames(): List<String> = synchronized(recentFrames) { ArrayList(recentFrames) }

    // --- the field test gate -------------------------------------------------------------------------------------

    /** Counts an In packet the field test handled; true for the first five of each opcode (logged with their bytes). */
    fun noteHandledByFieldTest(op: Int): Boolean = handledByFieldTest.merge(op, 1, Int::plus)!! <= 5

    /** Who this connection is in packet log lines: the character's name once in game, else "-". */
    open fun logWho(): String = "-"

    /** Whether the v271 field test gate is on for this connection (`isFieldTestGate()` from Java, a property here). */
    @get:JvmName("isFieldTestGate")
    @set:JvmName("setFieldTestGate")
    var fieldTestGate: Boolean = false

    /** Counts an In packet the field test did not handle; true the first time its opcode shows up. */
    fun noteUnhandledByFieldTest(op: Int): Boolean = unhandledByFieldTest.merge(op, 1, Int::plus)!! == 1

    /** Out packets sent although not on the allow list (log mode), with counts. */
    fun fieldTestNotListedSummary(): String = notListedByFieldTest.toString()

    /** The headers held back so far on this connection, with counts. */
    fun fieldTestHeldSummary(): String = heldByFieldTest.toString()

    /** The In opcodes not handled so far on this connection, with counts. */
    fun fieldTestUnhandledSummary(): String = unhandledByFieldTest.toString()

    private val heldByFieldTest: MutableMap<String, Int> = ConcurrentHashMap()
    private val sentByFieldTest: MutableMap<String, Int> = ConcurrentHashMap()
    private val handledByFieldTest: MutableMap<Int, Int> = ConcurrentHashMap()
    private val unhandledByFieldTest: MutableMap<Int, Int> = ConcurrentHashMap()
    private val notListedByFieldTest: MutableMap<String, Int> = ConcurrentHashMap()
    private val recentFrames = ArrayDeque<String>()

    /**
     * With the field test gate on: true when this Out packet must not go out. Packets on the allow list pass (and the
     * first few are logged); in LOG mode the rest pass with one warning per header; in HOLD mode the rest are held.
     */
    private fun isHeldByFieldTest(msg: Packet): Boolean {
        if (!fieldTestGate || msg is InPacket) {
            return false
        }
        val header = OutHeader.getOutHeaderByOp(msg.getHeader())
        var name = header?.name ?: (msg.getHeader() and 0xFFFF).toString()
        val data = msg.getData()
        if (name !in FIELD_TEST_OUT_ALLOW && data.size > 2) {
            // "NAME:n" allows one sub-type (the byte after the opcode), e.g. MESSAGE:1
            val sub = "$name:${data[2]}"
            if (sub in FIELD_TEST_OUT_ALLOW || "MESSAGE" == name || "EFFECT" == name) {
                name = sub // held sub-typed packets are logged per sub-type
            }
        }
        if (name in FIELD_TEST_OUT_ALLOW) {
            val sentCount = sentByFieldTest.merge(name, 1, Int::plus)!!
            val buff = name.startsWith("TEMPORARY_STAT_")
            if (sentCount <= (if (buff) BUFF_LOG_LIMIT else 5) || "SET_FIELD" == name) {
                log.info(
                    "[Test] {} field test: sent {} ({}, {} bytes, #{}) at {} | {}",
                    logWho(), name, msg.getHeader() and 0xFFFF, msg.size(), sentCount,
                    System.currentTimeMillis() % LOG_CLOCK, shortHex(msg),
                )
            }
            return false
        }
        if (!FieldGateMode.isHold()) {
            // log mode: not on the allow list, sent anyway; one warning per opcode and connection, up to 100 names
            val n = notListedByFieldTest.merge(name, 1, Int::plus)!!
            if (n == 1) {
                val names = notListedByFieldTest.size
                if (names <= NOT_LISTED_LOG_LIMIT) {
                    log.warn(
                        "[Test] {} field test: {} (v265 number {}) is not on the allow list",
                        logWho(), name, msg.getHeader() and NOT_LISTED_OP_MASK,
                    )
                } else if (names == NOT_LISTED_LOG_LIMIT + 1) {
                    log.warn(
                        "[Test] {} field test: more than {} packets not on the allow list, no more logged",
                        logWho(), NOT_LISTED_LOG_LIMIT,
                    )
                }
            }
            return false
        }
        val n = heldByFieldTest.merge(name, 1, Int::plus)!!
        if (n == 1) {
            log.info(
                "[Test] {} field test: held back {} (v265 number {})", logWho(), name, msg.getHeader() and 0xFFFF,
            )
        }
        return true
    }

    companion object {
        private val log = LogManager.getLogger()

        private const val MAX_PACKET_SIZE = 16777215 // same as Netty

        /** The test log lines show the clock modulo this, and the opcode as an unsigned short. */
        private const val LOG_CLOCK = 100000
        private const val OP_MASK = 0xFFFF
        private const val NOT_LISTED_LOG_LIMIT = 100
        private const val NOT_LISTED_OP_MASK = 0xFFFF
        private const val RECENT_FRAMES = 64

        private val loggedUnverifiedSenders: MutableSet<String> = ConcurrentHashMap.newKeySet()

        /** Attribute key of the [MapleCrypto] of a connection. */
        @JvmField
        val CRYPTO_KEY: AttributeKey<MapleCrypto> = AttributeKey.valueOf("A")

        /** Attribute key of the [NettyClient] of a connection. */
        @JvmField
        val CLIENT_KEY: AttributeKey<NettyClient> = AttributeKey.valueOf("C")

        /** Suffixes of the test.fieldAllow* / test.fieldInAllow* lists; "Audit" holds numbers checked by the opcode audit. */
        @JvmField
        val GATE_SUFFIXES: Array<String> = arrayOf(
            "", "Endgame", "Boss", "Social", "Cash", "Life", "Multi", "Familiar", "Enhance", "Loop", "Jobs", "Login",
            "Audit", "Home",
        )

        /** Out headers sent while the field test gate is on (test.fieldAllow*, minus test.fieldDeny). */
        @JvmField
        val FIELD_TEST_OUT_ALLOW: Set<String> = gateList("test.fieldAllow", "test.fieldDeny", "SET_FIELD")

        /** In headers handled while the field test gate is on (test.fieldInAllow*, minus test.fieldInDeny). */
        @JvmField
        val FIELD_TEST_IN_ALLOW: Set<String> = gateList("test.fieldInAllow", "test.fieldInDeny", "CLIENT_ERROR")

        /** How many TEMPORARY_STAT_SET/RESET packets per connection the field test logs (test.logSpamLimit). */
        private val BUFF_LOG_LIMIT: Int = parseLimit(ServerSettings.getString("test.logSpamLimit", "50"), 50)

        /** Out opcodes never sent to clients, for finding which packet a client chokes on (server.properties). */
        private val HELD_OPCODES: Set<Int> = parseOpcodes(ServerSettings.getString("debug.holdOpcodes", ""))

        /**
         * For testing a client against hand-made packet bytes: when `debug/<opcode>.hex` exists (hex text, without the
         * opcode), that opcode's packets go out with its bytes instead. Read on every send.
         */
        private fun overridden(msg: Packet): Packet {
            if (msg is InPacket) {
                return msg
            }
            val op = msg.getHeader() and 0xFFFF
            val file = Path.of(ServerConstants.DIR, "debug", "$op.hex")
            if (!Files.isRegularFile(file)) {
                return msg
            }
            return try {
                val hex = Files.readString(file).replace(Regex("[^0-9A-Fa-f]"), "")
                val data = ByteArray(hex.length / 2)
                for (i in data.indices) {
                    data[i] = hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                }
                val out = OutPacket(op)
                out.encodeArr(data)
                log.warn("Sent {} from {} ({} bytes) instead of the server's packet", op, file, data.size)
                out
            } catch (e: Exception) {
                log.error("Could not use $file", e)
                msg
            }
        }

        private fun parseOpcodes(list: String): Set<Int> {
            val ops = HashSet<Int>()
            for (s in list.split(",")) {
                if (s.isNotBlank()) {
                    ops.add(s.trim().toInt())
                }
            }
            if (ops.isNotEmpty()) {
                log.warn("Holding back Out opcodes {} (debug.holdOpcodes)", ops)
            }
            return ops
        }

        private fun parseLimit(s: String, def: Int): Int = try {
            s.trim().toInt()
        } catch (e: NumberFormatException) {
            def
        }

        /**
         * Packets whose OutHeader has no known value for this client version are not sent: the old value could mean
         * something else to the client. Each sending method is logged once. Held opcodes are dropped silently.
         */
        private fun isUnverifiedHeader(msg: Packet): Boolean {
            if (msg is InPacket) {
                return false
            }
            if ((msg.getHeader() and 0xFFFF) in HELD_OPCODES) {
                return true
            }
            if ((msg.getHeader() and 0xFFFF) != (ServerConstants.UNVERIFIED_OP.toInt() and 0xFFFF)) {
                return false
            }
            val sender = StackWalker.getInstance().walk { frames ->
                frames.filter { !it.className.startsWith("net.swordie.ms.connection.netty") }
                    .limit(3)
                    .map { it.className.substring(it.className.lastIndexOf('.') + 1) + "." + it.methodName }
                    .collect(Collectors.joining(" < "))
            }
            if (loggedUnverifiedSenders.add(sender)) {
                val name = (msg as? OutPacket)?.headerName
                log.warn(
                    "Dropped a packet with an unverified opcode ({}, {} bytes), sent from {}",
                    name ?: "unnamed", msg.getLength(), sender,
                )
            }
            return true
        }

        /** The first 96 bytes of a packet (after the opcode) as hex, for the field test log. */
        @JvmStatic
        fun shortHex(msg: Packet): String {
            val data = msg.getData()
            val from = if (msg is InPacket) 0 else 2
            val sb = StringBuilder()
            var i = from
            while (i < data.size && i < from + 96) {
                sb.append(String.format("%02X ", data[i]))
                i++
            }
            if (data.size > from + 96) {
                sb.append("...")
            }
            return sb.toString().trim()
        }

        /** Every list under the prefix, from the defaults and server.properties together; the deny list takes names out. */
        private fun gateList(prefix: String, denyKey: String, fallback: String): Set<String> {
            val names = HashSet<String>()
            for (suffix in GATE_SUFFIXES) {
                names.addAll(parseNames(ServerSettings.getMergedList(prefix + suffix)))
            }
            if (names.isEmpty()) {
                names.add(fallback)
            }
            names.removeAll(parseNames(ServerSettings.getMergedList(denyKey)))
            return names
        }

        @JvmStatic
        fun parseNames(list: String): Set<String> {
            val names = HashSet<String>()
            for (s in list.split(",")) {
                if (s.isNotBlank()) {
                    names.add(s.trim())
                }
            }
            return names
        }
    }
}
