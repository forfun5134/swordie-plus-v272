package net.swordie.ms.connection.crypto

/**
 * Artifact brought over from Invictus.  Contains multiple tools
 * that are used for bit-wise logic. Will not be documented since the
 * logic is pretty straightforward.
 *
 * @author Zygon
 */
object BitTools {

    /**
     * Repeats [iv] until there are [i] * [i0] bytes. The Java indexed with `x % i`, so a zero [i] divides by zero as
     * it did there rather than silently returning an empty array.
     */
    @JvmStatic
    fun multiplyBytes(iv: ByteArray, i: Int, i0: Int): ByteArray {
        val ret = ByteArray(i * i0)
        for (x in ret.indices) {
            ret[x] = iv[x % i]
        }
        return ret
    }

    @JvmStatic
    fun rollLeft(`in`: Byte, count: Int): Byte =
        ((((`in`.toInt() and 0xFF) shl (count % 8)) and 0xFF) or
            (((`in`.toInt() and 0xFF) shl (count % 8)) ushr 8)).toByte()

    @JvmStatic
    fun rollRight(`in`: Byte, count: Int): Byte {
        var tmp = `in`.toInt() and 0xFF
        tmp = (tmp shl 8) ushr (count % 8)
        return ((tmp and 0xFF) or (tmp ushr 8)).toByte()
    }
}
