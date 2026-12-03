package net.swordie.ms.jwzlib.util

/**
 * The three little-endian conversions the key generator needs.
 *
 * @author Brenterino
 */
object BitTool {

    /** Converts the first two bytes to a short. */
    @JvmStatic
    fun toInt16(input: ByteArray): Short =
        (((input[1].toInt() and 0xFF) shl 8) or (input[0].toInt() and 0xFF)).toShort()

    /** Converts the first four bytes to an int-32. */
    @JvmStatic
    fun toInt32(input: ByteArray): Int =
        ((input[3].toInt() and 0xFF) shl 24) or ((input[2].toInt() and 0xFF) shl 16) or
            ((input[1].toInt() and 0xFF) shl 8) or (input[0].toInt() and 0xFF)

    /** Converts the first eight bytes to a long. */
    @JvmStatic
    fun toInt64(input: ByteArray): Long =
        ((input[7].toLong() and 0xFF) shl 56) or ((input[6].toLong() and 0xFF) shl 48) or
            ((input[5].toLong() and 0xFF) shl 40) or ((input[4].toLong() and 0xFF) shl 32) or
            ((input[3].toLong() and 0xFF) shl 24) or ((input[2].toInt() and 0xFF).toLong() shl 16) or
            ((input[1].toInt() and 0xFF).toLong() shl 8) or (input[0].toInt() and 0xFF).toLong()
}
