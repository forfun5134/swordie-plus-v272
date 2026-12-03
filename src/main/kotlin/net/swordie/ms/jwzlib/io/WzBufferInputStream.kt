package net.swordie.ms.jwzlib.io

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Reads from bytes in memory, e.g. an image unpacked from a .ms pack.
 *
 * Little-endian buffer order on purpose: [read] and [readByte] take an absolute position, which that order does not
 * change, but the Java set it and the order is part of how this stream reads a buffer.
 */
class WzBufferInputStream(bytes: ByteArray) : WzInputStream() {

    private val data: ByteBuffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

    override fun read(off: Int): Int = data.get(off).toInt() and 0xFF

    override fun readByte(off: Int): Byte = data.get(off)

    fun length(): Int = data.capacity()
}
