package net.swordie.ms.connection

import net.swordie.ms.connection.api.ApiOutHeader
import net.swordie.ms.connection.netty.OutShapeLog
import net.swordie.ms.connection.packet.ActorNote
import net.swordie.ms.handlers.header.OutHeader
import net.swordie.ms.util.FileTime
import net.swordie.ms.util.Position
import net.swordie.ms.util.Rect
import net.swordie.ms.util.Util
import org.apache.logging.log4j.LogManager
import java.time.LocalDateTime
import java.util.Arrays
import java.util.function.Consumer

/**
 * A frame the server sends, written field by field.
 *
 * The bytes go into a growable buffer; [getData] returns just what was written. Every encode is little endian, because
 * that is what the client reads, except for the few `...BE` variants the client expects in network order.
 *
 * While [OutShapeLog] is on, the buffer also records the *shape* of the packet (the width of each field, `1` byte,
 * `4` int, `S` string, ...) so a packet whose layout drifted from the client's can be spotted in the logs.
 *
 * Java call sites rely on this exact surface (`encodeInt`, `encodeString`, and the `int` overloads of the methods
 * that also take a `short`), so these stay methods with the same names.
 */
open class OutPacket : Packet {

    private var baos: ByteArray = ByteArray(16)
    private var baosPtr: Int = 0

    private var op: Short = 0
    private var actorNote: ActorNote? = null

    /** The [OutHeader] this packet was made with, for log lines (null when made from a number). */
    var headerName: String? = null
        private set

    private var shape: StringBuilder? = null
    private var quiet: Int = 0

    private var loopback: Boolean = false
    private var encryptedByShanda: Boolean = false

    /** A packet with the opcode [op], which is written straight away. */
    constructor(op: Short) : super(ByteArray(0)) {
        encodeShort(op)
        this.op = op
        if (OutShapeLog.ON) {
            shape = StringBuilder(32)
        }
    }

    constructor(op: Int) : this(op.toShort())

    /** An empty packet, without an opcode. */
    constructor() : super(ByteArray(16))

    /** A packet over [data], as it was already written. */
    constructor(data: ByteArray) : super(data) {
        baos = data
        baosPtr = data.size
    }

    /** A packet with [header]'s opcode, which is written straight away. */
    constructor(header: OutHeader) : this(header.value) {
        headerName = header.name
    }

    constructor(apiHeader: ApiOutHeader) : this(apiHeader.`val`)

    override fun getHeader(): Int = op.toInt()

    fun getActorNote(): ActorNote? = actorNote

    fun isLoopback(): Boolean = loopback

    fun setLoopback(loopback: Boolean) {
        this.loopback = loopback
    }

    fun isEncryptedByShanda(): Boolean = encryptedByShanda

    /** Attaches the note that says what this packet does to the actors in a field (see [ActorNote]). */
    fun setActorNote(actorNote: ActorNote?): OutPacket {
        this.actorNote = actorNote
        return this
    }

    /** Starts recording field widths for this packet (see [OutShapeLog]). */
    fun recordShape(): OutPacket {
        if (shape == null) {
            shape = StringBuilder(32)
        }
        return this
    }

    /** The field widths written so far, once: later calls return null. */
    @Synchronized
    fun takeShape(): String? {
        val current = shape ?: return null
        val recorded = current.toString()
        shape = null
        return recorded
    }

    private fun tok(token: String) {
        if (quiet == 0) {
            shape?.append(token)
        }
    }

    /** Writes one byte (an [Int] is downcast). */
    fun encodeByte(b: Int) {
        encodeByte(b.toByte())
    }

    fun encodeByte(b: Byte) {
        tok("1")
        if (baosPtr >= baos.size) {
            baos = baos.copyOf(baos.size * 2)
        }
        baos[baosPtr++] = b
    }

    /** Writes [bytes] as they are. */
    fun encodeArr(bytes: ByteArray) {
        tok("A${bytes.size};")
        quiet++
        for (b in bytes) {
            encodeByte(b)
        }
        quiet--
    }

    /** Writes a byte array given as text (bytes in hex or decimal, separated by `|` or whitespace). */
    fun encodeArr(bytes: String) {
        encodeArr(Util.getByteArrayByString(bytes))
    }

    /** Writes one character in the client's code page. */
    fun encodeChar(c: Char) {
        encodeArr(ClientText.bytes(c.toString()))
    }

    fun encodeByte(b: Boolean) {
        encodeByte(if (b) 1 else 0)
    }

    /** Writes a little-endian short. */
    fun encodeShort(s: Short) {
        tok("2")
        quiet++
        encodeByte((s.toInt() and 0xFF).toByte())
        encodeByte(((s.toInt() ushr 8) and 0xFF).toByte())
        quiet--
    }

    /** The same as [encodeShort], for the (many) call sites that hand over an int. */
    fun encodeShort(s: Int) {
        encodeShort(s.toShort())
    }

    fun encodeShortBE(s: Short) {
        tok("2")
        quiet++
        encodeByte(((s.toInt() ushr 8) and 0xFF).toByte())
        encodeByte((s.toInt() and 0xFF).toByte())
        quiet--
    }

    fun encodeIntBE(i: Int) {
        tok("4")
        quiet++
        encodeShort(((i ushr 16) and 0xFFFF).toShort())
        encodeShort((i and 0xFFFF).toShort())
        quiet--
    }

    /** Writes a little-endian int. */
    fun encodeInt(i: Int) {
        tok("4")
        quiet++
        encodeShort((i and 0xFFFF).toShort())
        encodeShort(((i ushr 16) and 0xFFFF).toShort())
        quiet--
    }

    /** Writes a little-endian long. */
    fun encodeLong(l: Long) {
        tok("8")
        quiet++
        encodeInt((l and 0xFFFFFFFFL).toInt())
        encodeInt(((l ushr 32) and 0xFFFFFFFFL).toInt())
        quiet--
    }

    fun encodeLongBE(l: Long) {
        tok("8")
        quiet++
        encodeIntBE(((l ushr 32) and 0xFFFFFFFFL).toInt())
        encodeIntBE((l and 0xFFFFFFFFL).toInt())
        quiet--
    }

    fun encodeDouble(d: Double) {
        tok("d")
        quiet++
        encodeLong(java.lang.Double.doubleToRawLongBits(d))
        quiet--
    }

    /** Writes a short length and then [s] in the client's code page. */
    fun encodeString(s: String?) {
        val text = s ?: ""
        val bytes = ClientText.bytes(text)
        if (bytes.size > Short.MAX_VALUE) {
            log.error("Tried to encode a string that is too big.")
            return
        }
        tok("S")
        quiet++
        encodeShort(bytes.size.toShort())
        encodeArr(bytes)
        quiet--
    }

    /** Writes [s] into a field of exactly [length] bytes: cut at a whole character, zero padded. */
    fun encodeString(s: String, length: Short) {
        tok("A$length;")
        quiet++
        val bytes = ClientText.bytes(s, length.toInt())
        encodeArr(bytes)
        for (i in bytes.size until length.toInt()) {
            encodeByte(0)
        }
        quiet--
    }

    /** The same as the [Short] version, for call sites that pass an int length. */
    fun encodeString(s: String, length: Int) {
        encodeString(s, length.toShort())
    }

    /** Writes [s] into a field of exactly [size] bytes whose last byte is always a terminating zero. */
    fun encodeFixedString(s: String, size: Int) {
        tok("A$size;")
        quiet++
        val bytes = ClientText.bytes(s, size - 1)
        encodeArr(bytes)
        encodeArr(ByteArray(size - bytes.size))
        quiet--
    }

    /** The same as the [Short] version, for call sites that pass an int size. */
    fun encodeFixedString(s: String, size: Short) {
        encodeFixedString(s, size.toInt())
    }

    override fun setData(newData: ByteArray) {
        super.setData(newData)
        baos = newData
        baosPtr = newData.size
    }

    override fun getData(): ByteArray = baos.copyOf(baosPtr)

    override fun clone(): OutPacket = OutPacket(getData()).also { it.setExtraSection(hasExtraSection()) }

    override fun getLength(): Int = baosPtr

    override fun size(): Int = baosPtr

    override fun toString(): String = String.format(
        "%s, %s/0x%s\t| %s",
        OutHeader.getOutHeaderByOp(op.toInt()), op, Integer.toHexString(op.toInt()).uppercase(),
        Util.readableByteArray(Arrays.copyOfRange(getData(), 2, getData().size)),
    )

    /** The client's compact signed int (DecodeCSInt): zigzag, 7 bits a byte, low first, the high bit means more. */
    fun encodeCompactInt(value: Int) {
        tok("c")
        quiet++
        var z = (value shl 1) xor (value shr 31)
        while (z and 0x7F.inv() != 0) {
            encodeByte((z and 0x7F) or 0x80)
            z = z ushr 7
        }
        encodeByte(z)
        quiet--
    }

    fun encodeFT(fileTime: FileTime?) {
        if (fileTime == null) {
            encodeLong(0)
        } else {
            fileTime.encode(this)
        }
    }

    fun encodeFT(currentTime: Long) {
        encodeFT(FileTime(currentTime))
    }

    fun encodeFT(localDateTime: LocalDateTime) {
        encodeFT(FileTime.fromDate(localDateTime))
    }

    /** Writes a position as two shorts; a null position is written as the origin. */
    fun encodePosition(position: Position?) {
        if (position != null) {
            encodeShort(position.x)
            encodeShort(position.y)
        } else {
            encodeShort(0)
            encodeShort(0)
        }
    }

    /** Writes a position as two ints; a null position is written as the origin. */
    fun encodePositionInt(position: Position?) {
        if (position != null) {
            encodeInt(position.x)
            encodeInt(position.y)
        } else {
            encodeInt(0)
            encodeInt(0)
        }
    }

    fun encodeRectInt(rect: Rect) {
        encodeInt(rect.left)
        encodeInt(rect.top)
        encodeInt(rect.right)
        encodeInt(rect.bottom)
    }

    fun encodeRectShort(rect: Rect) {
        encodeShort(rect.left)
        encodeShort(rect.top)
        encodeShort(rect.right)
        encodeShort(rect.bottom)
    }

    fun encodeTime(dynamicTerm: Boolean, time: Int) {
        encodeByte(dynamicTerm)
        encodeInt(time)
    }

    fun encodeTime(time: Int) {
        encodeByte(false)
        encodeInt(time)
    }

    fun encode(encodable: Encodable) {
        encodable.encode(this)
    }

    /**
     * Writes the extra section this packet ends with: the bytes [body] writes, then their length as an int. The frame
     * header flags the packet, and the client reads those bytes from a window of their own.
     */
    fun encodeExtraSection(body: Consumer<OutPacket>) {
        val start = baosPtr
        body.accept(this)
        encodeInt(baosPtr - start)
        setExtraSection(true)
    }

    /** Writes a random key and an encrypted [buffer] (see [encodeEncryptedBuffer]); returns the key. */
    fun encodeEncryptedBuffer(buffer: ByteArray): Int {
        val randomKey = Util.getRandom(Int.MAX_VALUE - 1)
        encodeSecureBuffer(randomKey, buffer)
        return randomKey
    }

    /** Writes [key], the length of [buffer] and the buffer encrypted with it (the client's secure buffer reader). */
    fun encodeSecureBuffer(key: Int, buffer: ByteArray) {
        encodeInt(key)
        encodeInt(buffer.size)
        encodeEncryptedBuffer(key, buffer)
    }

    /**
     * Writes [buffer] the way the v272 client decrypts it (0x143de80c0): per 4 bytes xor 0xAAAABBBB, minus `key >>> 7`,
     * minus 0x369F144D, xor key, after adding `offset * key`; the leftover bytes the same way with byte constants.
     */
    fun encodeEncryptedBuffer(key: Int, buffer: ByteArray) {
        val size = buffer.size
        val result = ByteArray(buffer.size)

        var i = 0
        while (i < size - (size % 4)) {
            var value = Util.toInt(buffer.copyOfRange(i, i + 4))
            value += i * key
            value = value xor 0xAAAABBBB.toInt()
            value -= key ushr 7
            value -= 916395085 // hardcode-ok
            value = value xor key

            result[i] = (value and 0xFF).toByte()
            result[i + 1] = ((value ushr 8) and 0xFF).toByte()
            result[i + 2] = ((value ushr 16) and 0xFF).toByte()
            result[i + 3] = ((value ushr 24) and 0xFF).toByte()
            i += 4
        }

        while (i < size) {
            var value = buffer[i].toInt() and 0xFF
            value += i * key
            value = value xor 0xAB
            value -= key ushr 7
            value -= 55
            value = value xor (key ushr 1)
            result[i] = (value and 0xFF).toByte()
            i++
        }

        encodeArr(result)
    }

    override fun release() {}

    companion object {
        private val log = LogManager.getRootLogger()
    }
}
