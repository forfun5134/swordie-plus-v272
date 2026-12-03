package net.swordie.ms.jwzlib.util

/**
 * Decodes one DXT line at a time: DXT3 (format 3) and DXT5 (format 5) blocks from a .wz canvas, as
 * [net.swordie.ms.jwzlib.common.PNG] inflates them.
 *
 * FILE TAKEN AND ADAPTED FROM GITHUB. ORIGIN REPO:
 * -> https://github.com/GoldenGnu/java-dds
 *
 * The Java class is reproduced with its arithmetic untouched (the `int` reads are unsigned bytes, the shifts are
 * the origin's); [decodeDXT] advances one line per call and re-decodes a block of four lines when it wraps.
 */
class DDSLineReader {

    private var linesColor: Array<Array<ByteArray>>? = null
    private var lineNumber = 0

    /**
     * Fix size to be compatible with "bad size" ex.: 25x25 (instead of 24x24)
     *
     * @param size width or height
     * @return fixed width or height
     */
    fun fixSize(size: Int): Int {
        var s = size
        while (s % 4 != 0) {
            s++
        }
        return s
    }

    fun decodeDXT(bytes: ByteArray, format: Int, banks: Array<ByteArray>, width: Int, y: Int) {
        if (lineNumber >= LINES_PER_READ) {
            lineNumber = 0
        }
        if (lineNumber == 0) {
            val fixedWidth = fixSize(width) // Fix "Bad size"
            val lines = Array(LINES_PER_READ) { Array(maxOf(fixedWidth, 8)) { ByteArray(COLORS_PER_READ) } }
            linesColor = lines
            if (format == 3) {
                var x = 0
                while (x < fixedWidth) {
                    decodeDXT3AlphaBlock(bytes, 16, 0, x, 16 * fixedWidth / 4 * y / 4)
                    decodeColorBlock(bytes, 16, 8, x, 16 * fixedWidth / 4 * y / 4, false)
                    x += 4
                }
            } else if (format == 5) {
                var x = 0
                while (x < fixedWidth) {
                    decodeAtiAndDxt5AlphaBlock(bytes, 16, 0, x, 16 * fixedWidth / 4 * y / 4, BANK_ALPHA)
                    decodeColorBlock(bytes, 16, 8, x, 16 * fixedWidth / 4 * y / 4, false)
                    x += 4
                }
            } else {
                var x = 0
                while (x < fixedWidth) {
                    decodeColorBlock(bytes, 8, 0, x, 8 * fixedWidth / 4 * y / 4, true)
                    x += 4
                }
            }
        }
        val lines = linesColor!!
        for (x in 0 until width) {
            banks[BANK_RED][x] = lines[lineNumber][x][BANK_RED]
            banks[BANK_GREEN][x] = lines[lineNumber][x][BANK_GREEN]
            banks[BANK_BLUE][x] = lines[lineNumber][x][BANK_BLUE]
            banks[BANK_ALPHA][x] = lines[lineNumber][x][BANK_ALPHA]
        }
        lineNumber++
    }

    private fun decodeColorBlock(bytes: ByteArray, offset: Int, start: Int, x: Int, lineOffset: Int, dxt1: Boolean) {
        // Read 8 bytes
        val base = lineOffset + (x / 4 * offset)
        val c0lo = bytes[base + (0 + start)].toInt() and 0xff
        val c0hi = bytes[base + (1 + start)].toInt() and 0xff
        val c1lo = bytes[base + (2 + start)].toInt() and 0xff
        val c1hi = bytes[base + (3 + start)].toInt() and 0xff
        val bits0 = bytes[base + (4 + start)].toInt() and 0xff
        val bits1 = bytes[base + (5 + start)].toInt() and 0xff
        val bits2 = bytes[base + (6 + start)].toInt() and 0xff
        val bits3 = bytes[base + (7 + start)].toInt() and 0xff

        val bits = bits0 + 256 * (bits1 + 256 * (bits2 + 256 * bits3))
        val color0 = c0lo + c0hi * 256
        val color1 = c1lo + c1hi * 256

        val colorsRGBA = Array(4) { IntArray(4) }
        colorsRGBA[0] = unpackRBG565(color0)
        colorsRGBA[1] = unpackRBG565(color1)

        if (color0 > color1) {
            // RGB
            for (i in 0 until 3) {
                colorsRGBA[2][i] = (2 * colorsRGBA[0][i] + colorsRGBA[1][i]) / 3
                colorsRGBA[3][i] = (colorsRGBA[0][i] + 2 * colorsRGBA[1][i]) / 3
            }
            // Transparency
            colorsRGBA[2][3] = 255
            colorsRGBA[3][3] = 255
        } else {
            // RGB
            for (i in 0 until 3) {
                colorsRGBA[2][i] = (colorsRGBA[0][i] + colorsRGBA[1][i]) / 2
                colorsRGBA[3][i] = 0 // Black or transparent
            }
            // Transparency
            colorsRGBA[2][3] = 255
            colorsRGBA[3][3] = if (dxt1) 0 else 255
        }
        var i = 0
        for (yi in 0 until 4) {
            for (xi in 0 until 4) {
                val code = (bits ushr (i * 2)) and 3
                val line = linesColor!![yi]
                line[x + xi][BANK_RED] = colorsRGBA[code][0].toByte()
                line[x + xi][BANK_GREEN] = colorsRGBA[code][1].toByte()
                line[x + xi][BANK_BLUE] = colorsRGBA[code][2].toByte()
                if (dxt1) {
                    line[x + xi][BANK_ALPHA] = colorsRGBA[code][3].toByte()
                }
                i++
            }
        }
    }

    private fun decodeDXT3AlphaBlock(bytes: ByteArray, offset: Int, start: Int, x: Int, lineOffset: Int) {
        // Read 8 Bytes
        val base = lineOffset + (x / 4 * offset)
        val a0 = bytes[base + (0 + start)].toInt() and 0xff
        val a1 = bytes[base + (1 + start)].toInt() and 0xff
        val a2 = bytes[base + (2 + start)].toInt() and 0xff
        val a3 = bytes[base + (3 + start)].toInt() and 0xff
        val a4 = bytes[base + (4 + start)].toInt() and 0xff
        val a5 = bytes[base + (5 + start)].toInt() and 0xff
        val a6 = bytes[base + (6 + start)].toInt() and 0xff
        val a7 = bytes[base + (7 + start)].toInt() and 0xff

        // Decompress the Alpha (in two longs, as the value is a 64bit UNSIGNED LONG)
        val alpha0 = (a0 + 256 * (a1 + 256 * (a2 + 256 * a3))).toLong()
        val alpha1 = (a4 + 256 * (a5 + 256 * (a6 + 256 * a7))).toLong()

        // Loop through each 4x4 block
        for (yi in 0 until 4) {
            for (xi in 0 until 4) {
                // Calculate the bit posistion in the alpha0, alpha1 (long)
                var code = (4 * (4 * yi + xi)).toByte()
                val a: Int
                if (code >= 32) {
                    // Minus 32, as the long is only 32bit positive...
                    code = (code - 32).toByte()
                    // Extract the 4 bits
                    a = (((alpha1 ushr code.toInt()) and 0x0f) * 17).toInt()
                } else {
                    // Extract the 4 bits
                    a = (((alpha0 ushr code.toInt()) and 0x0f) * 17).toInt()
                }
                // Add the values to the alpha map
                linesColor!![yi][x + xi][BANK_ALPHA] = a.toByte()
            }
        }
    }

    private fun decodeAtiAndDxt5AlphaBlock(
        bytes: ByteArray,
        offset: Int,
        start: Int,
        x: Int,
        lineOffset: Int,
        bank: Int,
    ) {
        val color = IntArray(8)
        val bits = IntArray(6)

        // Read 8 Bytes
        val base = lineOffset + (x / 4 * offset)
        val color0 = bytes[base + (0 + start)].toInt() and 0xff
        val color1 = bytes[base + (1 + start)].toInt() and 0xff
        val bits0 = bytes[base + (2 + start)].toInt() and 0xff
        val bits1 = bytes[base + (3 + start)].toInt() and 0xff
        val bits2 = bytes[base + (4 + start)].toInt() and 0xff
        val bits3 = bytes[base + (5 + start)].toInt() and 0xff
        val bits4 = bytes[base + (6 + start)].toInt() and 0xff
        val bits5 = bytes[base + (7 + start)].toInt() and 0xff

        // 64bit UNSIGNED LONG - broke up into 6 ints
        bits[0] = bits0 + 256 * (bits1 + 256)
        bits[1] = bits1 + 256 * (bits2 + 256)
        bits[2] = bits2 + 256 * (bits3 + 256)
        bits[3] = bits3 + 256 * (bits4 + 256)
        bits[4] = bits4 + 256 * bits5
        bits[5] = bits5

        color[0] = color0
        color[1] = color1

        if (color0 > color1) {
            color[2] = (6 * color[0] + 1 * color[1]) / 7
            color[3] = (5 * color[0] + 2 * color[1]) / 7
            color[4] = (4 * color[0] + 3 * color[1]) / 7
            color[5] = (3 * color[0] + 4 * color[1]) / 7
            color[6] = (2 * color[0] + 5 * color[1]) / 7
            color[7] = (1 * color[0] + 6 * color[1]) / 7
        } else {
            color[2] = (4 * color[0] + 1 * color[1]) / 5
            color[3] = (3 * color[0] + 2 * color[1]) / 5
            color[4] = (2 * color[0] + 3 * color[1]) / 5
            color[5] = (1 * color[0] + 4 * color[1]) / 5
            color[6] = 0
            color[7] = 255
        }
        for (yi in 0 until 4) {
            for (xi in 0 until 4) {
                var i = 3 * (4 * yi + xi) // 64bit UNSIGNED LONG: bit position
                val bit = Math.floor(i / 8.0).toInt() // where in the bits array to find the bit position
                i -= bit * 8 // offset from the 64bit position to the bits array

                // Extract 2bits, from the bits array
                val code = ((bits[bit] ushr i) and 7)

                // Add the value to the alpha map
                linesColor!![yi][x + xi][bank] = color[code].toByte()
            }
        }
    }

    private fun unpackRBG565(rbg565: Int): IntArray {
        val r = (rbg565 ushr 11) and 0x1f
        val g = (rbg565 ushr 5) and 0x3f
        val b = rbg565 and 0x1f

        val color = IntArray(4)
        color[0] = (r shl 3) or (r ushr 2)
        color[1] = (g shl 2) or (g ushr 4)
        color[2] = (b shl 3) or (b ushr 2)
        color[3] = 255

        return color
    }

    companion object {
        private const val BANK_RED = 0
        private const val BANK_GREEN = 1
        private const val BANK_BLUE = 2
        private const val BANK_ALPHA = 3

        private const val LINES_PER_READ = 4
        private const val COLORS_PER_READ = 4
    }
}
