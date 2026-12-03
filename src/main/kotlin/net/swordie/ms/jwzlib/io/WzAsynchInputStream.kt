package net.swordie.ms.jwzlib.io

import java.nio.ByteBuffer
import java.nio.channels.AsynchronousFileChannel
import java.nio.file.Path

/**
 * Reads a .wz through an [AsynchronousFileChannel], one byte per call.
 *
 * Kept because the Java had it, deprecated there and here: a read per byte over an async channel is slower than
 * [WzMappedInputStream] by orders of magnitude, and nothing in the server uses it.
 *
 * @author Brenterino
 */
@Deprecated("Reads a byte per call; use WzMappedInputStream")
class WzAsynchInputStream(p: Path) : WzInputStream() {

    private val fc: AsynchronousFileChannel = AsynchronousFileChannel.open(p)

    override fun read(off: Int): Int {
        val buf = ByteBuffer.allocate(1)
        try {
            if (fc.read(buf, off.toLong()).get() != 1) {
                return -1
            }
        } catch (e: Exception) {
            return -1
        }
        return buf.get(0).toInt() and 0xFF
    }

    override fun readByte(off: Int): Byte {
        val buf = ByteBuffer.allocate(1)
        try {
            if (fc.read(buf, off.toLong()).get() != 1) {
                return -1
            }
        } catch (e: Exception) {
            return -1
        }
        return buf.get(0)
    }
}
