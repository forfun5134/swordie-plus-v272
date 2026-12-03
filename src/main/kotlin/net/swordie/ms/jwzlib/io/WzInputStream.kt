package net.swordie.ms.jwzlib.io

import net.swordie.ms.jwzlib.common.WzHeader
import net.swordie.ms.jwzlib.common.WzTool
import org.apache.logging.log4j.LogManager
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicInteger

/**
 * Reads a .wz byte stream: the little-endian primitives the format uses, the encrypted strings and the offset
 * hashing. The position is per thread (a `ThreadLocal<AtomicInteger>`), as in the Java: images of a heap-mapped file
 * are parsed on whichever thread first asks for them, each with its own read position.
 *
 * The decryption is byte-for-byte the Java's — one changed XOR here means every string in every .wz comes out wrong.
 *
 * @author Brenterino
 */
abstract class WzInputStream {

    // private properties get no accessor on the JVM, so these are plain fields; the getters/setters below are the API.
    // Nothing ever set the key on a stream (the string key is passed in by the caller), and the string decrypt
    // methods keep the Java's "no key means key bytes of 0".
    private var hash: Int = 0
    private var key: ByteArray? = null
    private var header: WzHeader? = null
    private var positions: ThreadLocal<AtomicInteger> = object : ThreadLocal<AtomicInteger>() {
        override fun initialValue(): AtomicInteger = AtomicInteger(0)
    }

    fun setHash(h: Int) {
        hash = h
    }

    fun getHash(): Int = hash

    fun setHeader(head: WzHeader?) {
        header = head
    }

    fun getHeader(): WzHeader? = header

    fun setKey(data: ByteArray?) {
        key = data
    }

    fun getKey(): ByteArray? = key

    fun getPosition(): Int = positions.get().get()

    /** @return the position before the skip, as the Java's `getAndAdd` did */
    fun skip(inc: Int): Int = positions.get().getAndAdd(inc)

    fun seek(off: Int) {
        positions.get().set(off)
    }

    fun removePosition() {
        positions.remove()
    }

    abstract fun read(off: Int): Int

    abstract fun readByte(off: Int): Byte

    fun read(): Int = read(skip(1))

    fun readByte(): Byte = readByte(skip(1))

    fun readShort(): Short = (read() + (read() shl 8)).toShort()

    fun readInteger(): Int = read() + (read() shl 8) + (read() shl 16) + (read() shl 24)

    fun readLong(): Long =
        read().toLong() +
            (read().toLong() shl 8) +
            (read().toLong() shl 16) +
            (read().toLong() shl 24) +
            (read().toLong() shl 32) +
            (read().toLong() shl 40) +
            (read().toLong() shl 48) +
            (read().toLong() shl 56)

    fun readChar(): Char = readShort().toInt().toChar()

    fun readFloat(): Float = java.lang.Float.intBitsToFloat(readInteger())

    fun readDouble(): Double = java.lang.Double.longBitsToDouble(readLong())

    fun readCompressedInteger(): Int {
        val b = readByte()
        if (b == (-128).toByte()) {
            return readInteger()
        }
        return b.toInt()
    }

    fun readCompressedLong(): Long {
        val b = readByte()
        if (b == (-128).toByte()) {
            return readLong()
        }
        return b.toLong()
    }

    fun readCompressedDouble(): Double {
        val b = readByte()
        if (b == (-128).toByte()) {
            return readDouble()
        }
        return b.toDouble()
    }

    fun readBytes(len: Int): ByteArray {
        val ret = ByteArray(len)
        for (i in 0 until len) {
            ret[i] = readByte()
        }
        return ret
    }

    fun readStringByLen(len: Int): String = String(readBytes(len))

    fun readNullTerminatedString(): String {
        val ret = StringBuilder()
        var cur = readByte()
        while (cur != 0.toByte()) {
            ret.append(cur.toInt().toChar())
            cur = readByte()
        }
        return ret.toString()
    }

    /**
     * Reads an encrypted string: the first byte says whether it is ASCII or UTF-16 and how long it is, with 0x7F
     * (ASCII: -128) meaning the length follows as an int.
     */
    fun readString(): String {
        val b = readByte()
        if (b == 0.toByte()) {
            return ""
        }
        val strLength: Int
        if (b > 0) {
            strLength = if (b == 0x7F.toByte()) readInteger() else b.toInt()
            if (strLength < 0) {
                return ""
            }
            return decryptUnicodeStr(readBytes(strLength * 2))
        } else {
            strLength = if (b == (-128).toByte()) readInteger() else -b.toInt()
            if (strLength < 0) {
                return ""
            }
            return decryptAsciiStr(readBytes(strLength))
        }
    }

    /** Decrypts an ASCII string: XOR with the key and a counter starting at 0xAA. */
    fun decryptAsciiStr(str: ByteArray): String {
        var a = 0xAA.toByte()
        val k = key
        for (i in str.indices) {
            val keyNum = if (k == null) 0 else k[i].toInt()
            str[i] = (str[i].toInt() xor a.toInt() xor keyNum).toByte()
            a++
        }
        return String(str, StandardCharsets.ISO_8859_1)
    }

    /** Decrypts a UTF-16 string: XOR with the key, then with a counter starting at 0xAAAA. */
    fun decryptUnicodeStr(str: ByteArray): String {
        var invFlip = 0xAAAA
        val charRet = CharArray(str.size / 2)
        val k = key
        for (i in str.indices) {
            val keyNum = if (k == null) 0 else k[i].toInt()
            str[i] = (str[i].toInt() xor keyNum).toByte()
        }
        for (i in 0 until (str.size / 2)) {
            // characters are stored as little-endian UTF-16 code units; `.code` because Kotlin has no char xor
            val toXor = ((str[i * 2].toInt() and 0xFF) or ((str[i * 2 + 1].toInt() and 0xFF) shl 8)).toChar()
            charRet[i] = (toXor.code xor invFlip).toChar()
            invFlip++ // changes the bits that get flipped
        }
        return String(charRet)
    }

    /** The hashed file offset of the int at the current position. */
    fun readOffset(): Int {
        val h = header!!
        var off = getPosition() // current position
        off -= h.FILE_START // offset relative to the file start
        off = off.inv() // 1s compliment of the relative offset
        off *= hash // multiplies 1s compliment by the hash
        off -= 0x581C3F6D // subtract offset constant from the offset
        off = WzTool.rotateLeft(off, (off and 0x1F).toByte())
        off = off xor readInteger() // XOR with the integer value at the current position
        off += h.FILE_START * 2 // add the file's starting offset twice
        return off
    }

    fun readStringBlock(offset: Int): String {
        val s = read()
        return when (s) {
            0x00, 0x73 -> readString()
            0x01, 0x1B -> readString(offset + readInteger())
            else -> Integer.toHexString(s)
        }
    }

    fun readString(off: Int): String = readString(off, false)

    fun readString(off: Int, rb: Boolean): String {
        val coff = getPosition()
        seek(off)
        if (rb) {
            readByte()
        }
        val ret = readString()
        seek(coff)
        return ret
    }

    fun readBool(): Boolean = readByte() != 0.toByte()

    /**
     * Reads a buffer of XOR-encrypted blocks: each block is a little-endian int size followed by that many bytes,
     * XORed with the start of the key.
     */
    fun decodeBuffer(len: Int): ByteArray {
        val input = readBytes(len)
        val buffer = ByteBuffer.wrap(input).order(ByteOrder.LITTLE_ENDIAN)
        val out = ByteBuffer.allocate(len)
        val k = key
        while (buffer.remaining() > 0) {
            val blockSize = buffer.getInt()
            if (blockSize > buffer.remaining() || blockSize < 0) {
                log.info("Critical Error - Block Size for Reading Buffer is Wrong: $blockSize")
                break
            }
            for (i in 0 until blockSize) {
                val keyNum = if (k == null) 0 else k[i].toInt()
                out.put((buffer.get().toInt() xor keyNum).toByte())
            }
        }
        val ret = ByteArray(out.position())
        out.rewind()
        out.get(ret)
        return ret
    }

    companion object {
        private val log = LogManager.getLogger(WzInputStream::class.java)
    }
}
