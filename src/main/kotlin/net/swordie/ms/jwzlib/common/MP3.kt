package net.swordie.ms.jwzlib.common

import java.util.Arrays

/**
 * A sound from a .wz canvas: its header and data bytes.
 *
 * @author Brenterino
 */
// private properties are plain fields on the JVM; the getters below are the Java API
class MP3(private val length: Int, private val header: ByteArray?, private val data: ByteArray?) {

    fun getLength(): Int = length

    fun getData(): ByteArray? = data

    fun getHeader(): ByteArray? = header

    override fun hashCode(): Int {
        var hash = 7
        hash = 71 * hash + length
        hash = 71 * hash + Arrays.hashCode(data)
        hash = 71 * hash + Arrays.hashCode(header)
        return hash
    }

    /** Identity comparison, as in the Java (`other.data == data`): two MP3s are equal only when they share bytes. */
    override fun equals(o: Any?): Boolean {
        if (o is MP3) {
            return o.data === data && o.length == length && o.header === header
        }
        return false
    }
}
