package net.swordie.ms.jwzlib.common

import net.swordie.ms.jwzlib.io.WzInputStream
import net.swordie.ms.jwzlib.util.AES
import net.swordie.ms.jwzlib.util.BitTool

/**
 * Key generation and bit helpers for the .wz readers.
 *
 * @author Brenterino
 */
object WzTool {

    private val c = AES()

    private val AES_KEY: ByteArray = byteArrayOf(
        0x13, 0x00, 0x00, 0x00,
        0x08, 0x00, 0x00, 0x00,
        0x06, 0x00, 0x00, 0x00,
        0xB4.toByte(), 0x00, 0x00, 0x00,
        0x1B, 0x00, 0x00, 0x00,
        0x0F, 0x00, 0x00, 0x00,
        0x33, 0x00, 0x00, 0x00,
        0x52, 0x00, 0x00, 0x00,
    )

    /** The IV for a client version; anything but GMS and EMS gets zeros, which [generateKey] turns into an empty key. */
    @JvmStatic
    fun getIvByVersion(v: WzVersion): ByteArray = when (v) {
        WzVersion.GMS -> byteArrayOf(
            0x4D, 0x23, 0xC7.toByte(), 0x2B,
            0x4D, 0x23, 0xC7.toByte(), 0x2B,
            0x4D, 0x23, 0xC7.toByte(), 0x2B,
            0x4D, 0x23, 0xC7.toByte(), 0x2B,
        )

        WzVersion.EMS -> byteArrayOf(
            0xB9.toByte(), 0x7D, 0x63, 0xE9.toByte(),
            0xB9.toByte(), 0x7D, 0x63, 0xE9.toByte(),
            0xB9.toByte(), 0x7D, 0x63, 0xE9.toByte(),
            0xB9.toByte(), 0x7D, 0x63, 0xE9.toByte(),
        )

        else -> ByteArray(16)
    }

    /** Rotates a uint (as a long) to the left. `n` is a byte, as in the Java: it is always `(off and 0x1F)`. */
    @JvmStatic
    fun rotateLeft(x: Long, n: Byte): Long = (x shl n.toInt()) or (x ushr (32 - n.toInt()))

    @JvmStatic
    fun rotateLeft(x: Int, n: Byte): Int = (x shl n.toInt()) or (x ushr (32 - n.toInt()))

    @JvmStatic
    fun rotateRight(x: Long, n: Byte): Long = (x ushr n.toInt()) or (x shl (32 - n.toInt()))

    /**
     * Whether the stream is a List.wz: its first four bytes are not the "PKG1" identifier.
     *
     * @return whether the file is a list
     */
    @JvmStatic
    fun isList(input: WzInputStream): Boolean {
        input.seek(0)
        return input.readInteger() != 0x31474B50
    }

    @JvmStatic
    fun generateKey(iv: ByteArray): ByteArray = generateKey(iv, AES_KEY)

    @JvmStatic
    fun generateKey(v: WzVersion): ByteArray = generateKey(getIvByVersion(v), AES_KEY)

    /**
     * Generates the 0x200000-byte string key by encrypting the IV over and over; the last block is 15 bytes.
     *
     * @return the key, or an all-zero key when the IV is zero (a client version without one)
     */
    @JvmStatic
    fun generateKey(iv: ByteArray, aeskey: ByteArray): ByteArray {
        val ret = ByteArray(0x200000)
        if (BitTool.toInt32(iv) == 0) {
            return ret
        }
        c.setKey(aeskey)
        var cur = iv
        for (i in 0 until (0xFFFF / 16)) {
            cur = c.encrypt(cur)
            System.arraycopy(cur, 0, ret, i * 16, 16)
        }
        cur = c.encrypt(cur)
        System.arraycopy(cur, 0, ret, 65520, 15)
        return ret
    }
}
