package net.swordie.ms.connection

import io.netty.buffer.ByteBuf
import io.netty.buffer.Unpooled
import net.swordie.ms.connection.crypto.MapleCrypto
import net.swordie.ms.util.FileTime
import net.swordie.ms.util.Position
import net.swordie.ms.util.Rect
import net.swordie.ms.util.Util
import java.util.Arrays

/**
 * A frame the client sent, read field by field.
 *
 * Every `decodeX` moves the read position, every `peekX` does not. The reads are already little endian (the client's
 * byte order) and the strings are in the client's code page ([ClientText]), so the handlers never see either detail.
 *
 * The packet owns a copy of the bytes ([ByteBuf.copy]), so the reader can be cloned and re-read (the attack handlers
 * peek before they commit) and the original buffer can go back to Netty straight away.
 */
open class InPacket : Packet {

    private var byteBuf: ByteBuf = Unpooled.EMPTY_BUFFER

    private var loopback: Boolean = false

    /** What a long packet's tail can be re-decrypted with, kept by [keepCipher] until [useShortFirstBlock]. */
    private class Cipher(val bytes: ByteArray, val iv: ByteArray, val crypto: MapleCrypto)

    private var cipher: Cipher? = null

    /** A packet over [byteBuf]'s bytes (copied). */
    constructor(byteBuf: ByteBuf) : super(byteBuf.array()) {
        this.byteBuf = byteBuf.copy()
    }

    /** An empty packet. */
    constructor() : this(Unpooled.buffer())

    /** A packet over [data]. */
    constructor(data: ByteArray) : this(Unpooled.copiedBuffer(data))

    /**
     * Keeps the encrypted bytes of a long packet, so [useShortFirstBlock] can decrypt its tail again once the handler
     * knows which block size the client used.
     */
    fun keepCipher(bytes: ByteArray, iv: ByteArray, crypto: MapleCrypto) {
        cipher = Cipher(bytes, iv, crypto)
    }

    /**
     * Decrypts everything from byte [SHORT_FIRST_BLOCK] on again as sent with a 1452-byte first block (v271 "Skill
     * System" attacks); the bytes before that are the same either way.
     *
     * @return true when there was a tail to decrypt
     */
    fun useShortFirstBlock(): Boolean {
        val kept = cipher ?: return false
        if (kept.bytes.size <= SHORT_FIRST_BLOCK) {
            return false
        }
        val decrypted = kept.crypto.crypt(kept.bytes, kept.iv, SHORT_FIRST_BLOCK)
        byteBuf.setBytes(SHORT_FIRST_BLOCK, decrypted, SHORT_FIRST_BLOCK, decrypted.size - SHORT_FIRST_BLOCK)
        cipher = null
        return true
    }

    /** What is left unread: what the rest of the frame still holds (the whole frame is [getData]). */
    override fun getLength(): Int = byteBuf.readableBytes()

    /**
     * Every byte of the frame, read or not (callers re-read the packet from the start). The read position is left
     * where it is.
     */
    override fun getData(): ByteArray {
        val all = ByteArray(byteBuf.writerIndex())
        byteBuf.getBytes(0, all)
        return all
    }

    override fun size(): Int = byteBuf.readableBytes()

    /** A reader over the same bytes, at the same read position: what is left of the packet, read again. */
    override fun clone(): InPacket = InPacket(byteBuf)

    /** Reads one byte. */
    fun decodeByte(): Byte = byteBuf.readByte()

    /** Reads one unsigned byte (0-255). */
    fun decodeUByte(): Int = byteBuf.readUnsignedByte().toInt()

    /** Reads [amount] bytes. */
    open fun decodeArr(amount: Int): ByteArray {
        require(amount >= 0 && amount <= byteBuf.readableBytes()) {
            "length $amount with ${byteBuf.readableBytes()} bytes left"
        }
        val bytes = ByteArray(amount)
        byteBuf.readBytes(bytes)
        return bytes
    }

    /** Reads a little-endian int. */
    open fun decodeInt(): Int = byteBuf.readIntLE()

    /**
     * Reads the client's compact signed int (EncodeCSInt): zigzag, 7 bits a byte, low first, the high bit means more.
     * Stops at the end of the packet.
     */
    fun decodeCompactInt(): Int {
        var z = 0
        var i = 0
        while (i < COMPACT_INT_MAX_BYTES && byteBuf.isReadable) {
            val b = byteBuf.readUnsignedByte().toInt()
            z = z or ((b and 0x7F) shl (7 * i))
            if (b and 0x80 == 0) {
                break
            }
            i++
        }
        return (z ushr 1) xor -(z and 1)
    }

    /**
     * An unsigned short [offset] bytes ahead, without moving the read position; -1 when it is not there.
     */
    fun peekUShort(offset: Int): Int {
        val at = byteBuf.readerIndex() + offset
        return if (offset >= 0 && byteBuf.writerIndex() - at >= Short.SIZE_BYTES) {
            byteBuf.getUnsignedShortLE(at)
        } else {
            -1
        }
    }

    /** Skips [n] bytes, never past the end. */
    fun skip(n: Int) {
        byteBuf.skipBytes(maxOf(0, minOf(n, byteBuf.readableBytes())))
    }

    /** The int [offset] bytes ahead, without moving the read position; 0 when fewer bytes are left. */
    fun peekInt(offset: Int): Int {
        val at = byteBuf.readerIndex() + offset
        return if (offset >= 0 && byteBuf.writerIndex() - at >= Int.SIZE_BYTES) {
            byteBuf.getIntLE(at)
        } else {
            0
        }
    }

    /** The packet's last int, without moving the read position; 0 when fewer than four bytes are left. */
    fun peekLastInt(): Int {
        val end = byteBuf.writerIndex()
        return if (end - byteBuf.readerIndex() >= Int.SIZE_BYTES) byteBuf.getIntLE(end - Int.SIZE_BYTES) else 0
    }

    /** Reads a little-endian short. */
    fun decodeShort(): Short = byteBuf.readShortLE()

    /** Reads an unsigned short (0-65535). */
    fun decodeUShort(): Int = byteBuf.readUnsignedShortLE()

    /** Reads [amount] bytes as text in the client's code page. */
    fun decodeString(amount: Int): String = ClientText.string(decodeArr(amount))

    /** Reads a short length, then that many bytes of text. */
    fun decodeString(): String = decodeString(decodeShort().toInt())

    override fun toString(): String {
        val all = getData()
        return Util.readableByteArray(Arrays.copyOfRange(all, all.size - getUnreadAmount(), all.size))
    }

    /** Reads a little-endian long. */
    fun decodeLong(): Long = byteBuf.readLongLE()

    fun decodeDouble(): Double = Double.longBitsToDouble(decodeLong())

    fun decodeFT(): FileTime = FileTime(FileTime.fromClientFileTime(byteBuf.readLongLE()))

    /** Reads a position as two shorts. */
    fun decodePosition(): Position = Position(decodeShort().toInt(), decodeShort().toInt())

    /** Reads a position as two ints. */
    fun decodePositionInt(): Position = Position(decodeInt(), decodeInt())

    /** Reads a rectangle as two short positions. */
    fun decodeShortRect(): Rect = Rect(decodePosition(), decodePosition())

    /** Reads a rectangle as two int positions. */
    fun decodeIntRect(): Rect = Rect(decodePositionInt(), decodePositionInt())

    /** How many bytes are still unread. */
    fun getUnreadAmount(): Int = byteBuf.readableBytes()

    /**
     * v271 puts a salt in front of a few requests (USER_RUN_SCRIPT 836, MOB_REQUEST 1351, 1105, 1355; client
     * 0x140e3bd30): an int seed, then `(mt19937(seed) % 10) + 1` random bytes. Those bytes are skipped when at least
     * [minBody] bytes follow and the short after the salt is at most [maxFirstShort]; otherwise the packet is left as
     * it was (bots and older clients send no salt).
     *
     * @return true when a salt was skipped
     */
    fun skipClientSalt(minBody: Int, maxFirstShort: Int): Boolean {
        val start = byteBuf.readerIndex()
        if (byteBuf.readableBytes() < 5 + minBody) {
            return false
        }
        val n = (java.lang.Integer.toUnsignedLong(mt19937First(byteBuf.getIntLE(start))) % 10).toInt() + 1
        val body = byteBuf.readableBytes() - 4 - n
        if (body < minBody || (body >= 2 && (byteBuf.getShortLE(start + 4 + n) and 0xFFFF) > maxFirstShort)) {
            return false
        }
        byteBuf.readerIndex(start + 4 + n)
        return true
    }

    override fun release() {
        byteBuf.release()
    }

    fun isLoopback(): Boolean = loopback

    fun setLoopback(loopback: Boolean) {
        this.loopback = loopback
    }

    /**
     * Reads a key, a length and that many bytes encrypted with [encryptSecureBuffer]'s counterpart, and decrypts them.
     */
    fun decodeEncryptedData(): ByteArray {
        val key = decodeInt()
        val size = decodeInt()
        val buffer = decodeArr(size)
        val result = ByteArray(buffer.size)

        var i = 0
        while (i < size - (size % 4)) {
            val word = Util.toInt(buffer.copyOfRange(i, i + 4))
            var value = word
            value = value xor key
            value += 0x369F144D // hardcode-ok
            value += key ushr 7
            value = value xor 0xAAAABBBB.toInt()

            result[i] = (value and 0xFF).toByte()
            result[i + 1] = ((value ushr 8) and 0xFF).toByte()
            result[i + 2] = ((value ushr 16) and 0xFF).toByte()
            result[i + 3] = ((value ushr 24) and 0xFF).toByte()
            i += 4
        }

        while (i < size) {
            var value = buffer[i].toInt() and 0xFF
            value = value xor (key ushr 1)
            value += 55
            value += key ushr 7
            value = value xor 0xAB
            result[i] = value.toByte()
            i++
        }

        return result
    }

    companion object {
        /** Where the second crypto block starts in a packet the client sent with a 1452-byte first block. */
        const val SHORT_FIRST_BLOCK: Int = 1452

        /** A compact int is 5 bytes at most (7 bits each). */
        private const val COMPACT_INT_MAX_BYTES: Int = 5
    }
}
