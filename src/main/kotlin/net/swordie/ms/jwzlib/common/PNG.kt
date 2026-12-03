package net.swordie.ms.jwzlib.common

import net.swordie.ms.jwzlib.util.DDSLineReader
import org.apache.logging.log4j.LogManager
import java.awt.Point
import java.awt.image.BufferedImage
import java.awt.image.DataBuffer
import java.awt.image.DataBufferByte
import java.awt.image.PixelInterleavedSampleModel
import java.awt.image.Raster
import java.util.zip.Inflater
import java.awt.Image

/**
 * A bitmap from a .wz canvas: its size, its pixel format and the bytes, inflated on first use.
 *
 * Formats: 1 (4-bit ARGB), 2 (ARGB4444/8888 as stored), 513 (RGB565), 517 (1-bit monochrome), 1026 (DXT3) and
 * 2050 (DXT5). The inflated bytes are kept, so a second [getImage] only rebuilds the [Image] when asked to store it.
 *
 * @author Brenterino
 */
// private properties are plain fields on the JVM; the getters below are the Java API
class PNG(
    private val width: Int,
    private val height: Int,
    private val format: Int,
    private var data: ByteArray?,
) {

    private var img: Image? = null
    private var inflated: Boolean = false

    fun getImage(store: Boolean): Image {
        val existing = img
        if (existing != null) {
            return existing
        }
        if (!inflated) {
            inflateData()
        }
        val ret = createImage()
        if (store) {
            img = ret
        }
        return ret
    }

    fun inflateData() {
        var len = 0
        var index: Int
        var size = width * height

        when (format) {
            1 -> size *= 4
            2 -> size *= 2
            513 -> size *= 2
            517 -> size /= 128
            1026 -> size *= 4
            2050 -> size *= 4
            else -> log.info("New image format: $format")
        }

        val unc = ByteArray(size)
        var decBuff = ByteArray(size)

        val decompress = Inflater(true)
        val src = data!!
        decompress.setInput(src, 2, src.size - 2)

        try {
            len = decompress.inflate(unc)
        } catch (e: Exception) {
            log.error("PNG.inflateData", e)
        }

        decompress.end()

        when (format) {
            1 -> {
                for (i in 0 until len) {
                    val lo = unc[i].toInt() and 0x0F
                    val hi = unc[i].toInt() and 0xF0
                    decBuff[i * 2] = (lo or (lo shl 4)).toByte()
                    decBuff[i * 2 + 1] = (hi or (hi ushr 4)).toByte()
                }
            }

            2 -> decBuff = unc

            513 -> {
                var i = 0
                while (i < len) {
                    val r = unc[i + 1].toInt() and 0xF8
                    val g = ((unc[i + 1].toInt() and 0x07) shl 5) or ((unc[i].toInt() and 0xE0) ushr 3)
                    val b = (unc[i].toInt() * 0x1F) shl 3
                    index = i shl 1
                    decBuff[index] = (b or (b ushr 5)).toByte()
                    decBuff[index + 1] = (g or (g ushr 6)).toByte()
                    decBuff[index + 2] = (r or (r ushr 5)).toByte()
                    decBuff[index + 3] = 0xFF.toByte()
                    i += 2
                }
            }

            517 -> {
                for (i in 0 until len) {
                    for (j in 0 until 8) {
                        val a = ((unc[i].toInt() and (0x01 shl (7 - j))) ushr (7 - j)) * 0xFF
                        for (k in 0 until 16) {
                            index = (i shl 9) + (j shl 6) + k * 2
                            decBuff[index] = a.toByte()
                            decBuff[index + 1] = a.toByte()
                            decBuff[index + 2] = a.toByte()
                            decBuff[index + 3] = 0xFF.toByte()
                        }
                    }
                }
            }

            1026, 2050 -> {
                val reader = DDSLineReader()
                val line = Array(4) { ByteArray(width) }
                for (y in 0 until height) {
                    reader.decodeDXT(unc, if (format == 1026) 3 else 5, line, width, y)
                    for (x in 0 until width) {
                        setPixel(
                            decBuff, x, y, width,
                            line[0][x].toInt() and 0xFF,
                            line[1][x].toInt() and 0xFF,
                            line[2][x].toInt() and 0xFF,
                            line[3][x].toInt() and 0xFF,
                        )
                    }
                }
            }

            else -> log.info("New image format: $format")
        }
        data = decBuff
        inflated = true
    }

    private fun setPixel(data: ByteArray, offset: Int, color: Color, alpha: Int) {
        data[offset + 2] = color.R.toByte() // R
        data[offset + 1] = color.G.toByte() // G
        data[offset + 0] = color.B.toByte() // B
        data[offset + 3] = alpha.toByte() // A
    }

    private fun setPixel(data: ByteArray, x: Int, y: Int, width: Int, color: Color, alpha: Int) {
        val offset = (y * width + x) * 4
        setPixel(data, offset, color, alpha)
    }

    private fun setPixel(data: ByteArray, x: Int, y: Int, width: Int, r: Int, g: Int, b: Int, alpha: Int) {
        setPixel(data, x, y, width, Color(r, g, b), alpha)
    }

    private class Color(r: Int, g: Int, b: Int) {
        val R: Int = r and 0xFF
        val G: Int = g and 0xFF
        val B: Int = b and 0xFF
    }

    private fun createImage(): Image {
        val bytes = data!!
        val imgData = DataBufferByte(bytes, bytes.size)
        val model = PixelInterleavedSampleModel(DataBuffer.TYPE_BYTE, width, height, 4, width * 4, ZAHLEN)
        val raster = Raster.createWritableRaster(model, imgData, Point(0, 0))
        val ret = BufferedImage(width, height, BufferedImage.TYPE_4BYTE_ABGR)
        ret.setData(raster)
        return ret
    }

    fun isInflated(): Boolean = inflated

    fun rawData(): ByteArray? = data

    fun getWidth(): Int = width

    fun getHeight(): Int = height

    fun getFormat(): Int = format

    override fun hashCode(): Int {
        var hash = 7
        hash = 97 * hash + width
        hash = 97 * hash + height
        return hash
    }

    /** Identity comparison, as in the Java (`other.data == data`). */
    override fun equals(o: Any?): Boolean {
        if (o is PNG) {
            return o.height == height && o.width == width && o.data === data
        }
        return false
    }

    companion object {

        private val log = LogManager.getLogger(PNG::class.java)

        /** The band order of the 4-byte ABGR raster: A, B, G, R on disk. */
        private val ZAHLEN = intArrayOf(0x02, 0x01, 0x00, 0x03)
    }
}
