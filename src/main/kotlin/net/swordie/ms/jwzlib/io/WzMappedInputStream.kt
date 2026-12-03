package net.swordie.ms.jwzlib.io

import org.apache.logging.log4j.LogManager
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.file.Path

/**
 * Reads a .wz that is one file on disk, through a read-only memory map.
 *
 * The [RandomAccessFile] is kept open for [subMap]: an image is copied out of the map without reading it byte by
 * byte, and the map is little-endian while [subMap] returns the file channel's own order.
 *
 * @author Brenterino
 */
class WzMappedInputStream(p: Path) : WzInputStream() {

    private val f: RandomAccessFile = try {
        RandomAccessFile(p.toFile(), "r")
    } catch (e: Exception) {
        throw RuntimeException(e)
    }

    // the map outlives the channel, so it is taken inside the try and kept
    private val data: ByteBuffer = try {
        f.getChannel().map(FileChannel.MapMode.READ_ONLY, 0L, f.length()).order(ByteOrder.LITTLE_ENDIAN)
    } catch (e: Exception) {
        throw RuntimeException(e)
    }

    override fun read(off: Int): Int = try {
        data.get(off).toInt() and 0xFF
    } catch (e: Exception) {
        log.info("Tried seeking to invalid offset: $off")
        log.error("WzMappedInputStream.read", e)
        -1
    }

    override fun readByte(off: Int): Byte = data.get(off)

    @Throws(IOException::class)
    fun subMap(off: Int, length: Int): ByteBuffer =
        f.getChannel().map(FileChannel.MapMode.READ_ONLY, off.toLong(), length.toLong())

    companion object {
        private val log = LogManager.getLogger(WzMappedInputStream::class.java)
    }
}
