package net.swordie.ms.jwzlib

import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.charset.StandardCharsets
import java.nio.file.Path

/**
 * A `Packs/<Cat>_<n>.ms` pack from the 64-bit client's Data folder: a directory of images in one file, each image
 * encrypted with a key of its own.
 *
 * Layout: a filler of `sum(lower-case file name) % 312 + 30` bytes, the format number (4) and the salt, both hidden
 * with the filler; an 8-byte header (hash, entry count) encrypted with ChaCha20; the entry table, encrypted with a
 * second key, at the next 1 KB page after the table; only the first 1 KB of each entry is encrypted. Keys are derived
 * from the lower-case file name, the salt and each entry's name and key. Unpacked images use no string key.
 *
 * This is the reader for the packs only — the server never writes one — so the port keeps the Java's arithmetic
 * (including the FNV and the seed scramble that produce each entry's key) as it stands.
 */
internal class WzMsPack private constructor(
    private val packPath: Path,
    private val data: ByteBuffer,
    private val salt: String,
) {

    internal class Entry(
        val name: String,
        val start: Long,
        val size: Int,
        val key: ByteArray,
    ) {

        /** @return the image name, without the pack's folder prefix (Mob/8930000.img -> 8930000.img) */
        fun imageName(): String = name.substring(name.lastIndexOf('/') + 1)
    }

    private val entries = ArrayList<Entry>()

    fun getPath(): Path = packPath

    fun getEntries(): List<Entry> = entries

    /** @return the entry's .img bytes, decrypted */
    fun read(entry: Entry): ByteArray {
        val out = bytes(entry.start, entry.size)
        var fnv = 0x811C9DC5L
        for (i in salt.indices) {
            fnv = ((fnv xor salt[i].code.toLong()) * 0x01000193L) and 0xFFFFFFFFL
        }
        val digits = java.lang.Long.toString(fnv)
        val dl = digits.length
        val key = ByteArray(32)
        for (j in 0 until 32) {
            val d0 = digits[j % dl] - '0'
            val d1 = digits[(j + 1) % dl] - '0'
            val idx = (digits[(j + 2) % dl] - '0' + j) % entry.key.size
            val c = entry.name[j % entry.name.length].code
            key[j] = ((j + c * (d0 % 2 + (entry.key[idx].toInt() and 0xFF) + (d1 + j) % 5)) xor KEY_MASK[j]).toByte()
        }
        val half = fnv ushr 1
        val seed = ByteArray(12)
        val sb = ByteBuffer.wrap(seed).order(ByteOrder.LITTLE_ENDIAN)
        sb.putInt(fnv.toInt()).putInt(half.toInt()).putInt((half xor 0x6CL).toInt())
        var a = 0
        var b = 0
        var c = 90
        var d = 0
        for (k in 0 until 12) {
            seed[k] = (seed[k].toInt() xor (d + 11 * (k / 11) + (c xor (k shr 2)) + (a xor b))).toByte()
            d--
            a += 8
            b += 17
            c += 43
        }
        val nonce = ByteArray(12)
        System.arraycopy(seed, 0, nonce, 4, 8)
        val counter = sb.getInt(8)
        ChaCha20(key, nonce, counter).apply(out, 0, minOf(out.size, PAGE))
        return out
    }

    private fun bytes(pos: Long, len: Int): ByteArray {
        val out = ByteArray(len)
        data.get(pos.toInt(), out, 0, len)
        return out
    }

    /** The entry table's stream: its counter restarts whenever a read ends on a block boundary. */
    private inner class TableReader(key: ByteArray, start: Long) {

        private val cipher = ChaCha20(key, ByteArray(12), 0)
        private val block = ByteArray(64)
        private var next: Long = start
        private var used = 64

        @Throws(IOException::class)
        fun read(len: Int): ByteArray {
            val out = ByteArray(len)
            var done = 0
            while (done < len) {
                if (used >= 64) {
                    if (next + 64 > data.capacity()) {
                        throw IOException("entry table runs past the end of the file")
                    }
                    data.get(next.toInt(), block, 0, 64)
                    next += 64
                    cipher.apply(block, 0, 64)
                    used = 0
                }
                val n = minOf(len - done, 64 - used)
                System.arraycopy(block, used, out, done, n)
                done += n
                used += n
            }
            if (used >= 64) {
                cipher.setCounter(0)
            }
            return out
        }

        @Throws(IOException::class)
        fun readInt(): Int = ByteBuffer.wrap(read(4)).order(ByteOrder.LITTLE_ENDIAN).getInt()

        fun end(): Long = next
    }

    /** Plain ChaCha20 (20 rounds, 32-bit counter, 96-bit nonce). */
    internal class ChaCha20(key: ByteArray, nonce: ByteArray, counter: Int) {

        private val state = IntArray(16)
        private val work = IntArray(16)
        private val stream = ByteArray(64)

        init {
            state[0] = 0x61707865
            state[1] = 0x3320646E
            state[2] = 0x79622D32
            state[3] = 0x6B206574
            val kb = ByteBuffer.wrap(key).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until 8) {
                state[4 + i] = kb.getInt(i * 4)
            }
            state[12] = counter
            val nb = ByteBuffer.wrap(nonce).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until 3) {
                state[13 + i] = nb.getInt(i * 4)
            }
        }

        fun setCounter(counter: Int) {
            state[12] = counter
        }

        /** XORs the key stream over buf[off, off + len), one fresh block per 64 bytes. */
        fun apply(buf: ByteArray, off: Int, len: Int) {
            var p = 0
            while (p < len) {
                nextBlock()
                val n = minOf(64, len - p)
                for (i in 0 until n) {
                    buf[off + p + i] = (buf[off + p + i].toInt() xor stream[i].toInt()).toByte()
                }
                p += 64
            }
        }

        private fun nextBlock() {
            System.arraycopy(state, 0, work, 0, 16)
            for (i in 0 until 10) {
                quarter(0, 4, 8, 12)
                quarter(1, 5, 9, 13)
                quarter(2, 6, 10, 14)
                quarter(3, 7, 11, 15)
                quarter(0, 5, 10, 15)
                quarter(1, 6, 11, 12)
                quarter(2, 7, 8, 13)
                quarter(3, 4, 9, 14)
            }
            for (i in 0 until 16) {
                val v = work[i] + state[i]
                stream[i * 4] = v.toByte()
                stream[i * 4 + 1] = (v ushr 8).toByte()
                stream[i * 4 + 2] = (v ushr 16).toByte()
                stream[i * 4 + 3] = (v ushr 24).toByte()
            }
            if (++state[12] == 0) {
                state[13]++
            }
        }

        private fun quarter(a: Int, b: Int, c: Int, d: Int) {
            val x = work
            x[a] = x[a] + x[b]
            x[d] = Integer.rotateLeft(x[d] xor x[a], 16)
            x[c] = x[c] + x[d]
            x[b] = Integer.rotateLeft(x[b] xor x[c], 12)
            x[a] = x[a] + x[b]
            x[d] = Integer.rotateLeft(x[d] xor x[a], 8)
            x[c] = x[c] + x[d]
            x[b] = Integer.rotateLeft(x[b] xor x[c], 7)
        }
    }

    companion object {

        private val KEY_MASK = intArrayOf(
            0x7B, 0x2F, 0x35, 0x48, 0x43, 0x95, 0x02, 0xB9, 0xAE, 0x91, 0xA6, 0xE1, 0xD8, 0xD6, 0x24, 0xB4,
            0x33, 0x10, 0x1D, 0x3D, 0xC1, 0xBB, 0xC6, 0xF4, 0xA5, 0xFE, 0xB3, 0x69, 0x6B, 0x56, 0xE4, 0x75,
        )

        private const val MAX_ENTRIES = 100_000
        private const val PAGE = 1024

        /**
         * @throws IOException if the file can't be read or isn't a pack this reader knows
         */
        @JvmStatic
        @Throws(IOException::class)
        fun open(path: Path): WzMsPack {
            val data: ByteBuffer = RandomAccessFile(path.toFile(), "r").use { f ->
                f.channel.map(FileChannel.MapMode.READ_ONLY, 0L, f.length()).order(ByteOrder.LITTLE_ENDIAN)
            }
            val fileName = path.fileName.toString().lowercase()
            var nameSum = 0
            for (i in fileName.indices) {
                nameSum += fileName[i].code
            }
            val fillLen = nameSum % 312 + 30
            if (data.capacity() < fillLen + 64) {
                throw IOException("too small for a .ms pack")
            }
            val fill = IntArray(fillLen)
            for (i in 0 until fillLen) {
                fill[i] = (data.get(i).toInt() shr 1) and 0xFF
            }
            var pos = fillLen
            val version = (data.get(pos++).toInt() and 0xFF) xor fill[0]
            if (version != 4) {
                throw IOException("pack format $version (only format 4, used since v2xx, is supported)")
            }
            val saltLen = (data.get(pos).toInt() and 0xFF) xor fill[0]
            pos += 4
            if (saltLen <= 0 || saltLen > fillLen) {
                throw IOException("bad salt length $saltLen")
            }
            val saltChars = CharArray(saltLen)
            for (i in 0 until saltLen) {
                val v = fill[i] xor (data.get(pos + i * 2).toInt() and 0xFF)
                saltChars[i] = (((v or 0x4B) shl 1) - v - 75).toChar()
            }
            pos += saltLen * 2
            val pack = WzMsPack(path, data, String(saltChars))
            val keyText = fileName + pack.salt

            val headerKey = ByteArray(32)
            for (i in 0 until 32) {
                headerKey[i] = ((keyText[i % keyText.length].code + i) xor KEY_MASK[i]).toByte()
            }
            val header = pack.bytes(pos.toLong(), 8)
            ChaCha20(headerKey, ByteArray(12), 0).apply(header, 0, header.size)
            val hb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
            hb.getInt() // hash
            val count = hb.getInt()
            if (count < 0 || count > MAX_ENTRIES || count > (data.capacity() - pos) / 56) {
                throw IOException("bad entry count $count")
            }
            val tableStart = pos + 8 + (nameSum * 3 % 212 + 64)

            val tableKey = ByteArray(32)
            for (i in 0 until 32) {
                val c = keyText[keyText.length - 1 - i % keyText.length].code
                tableKey[i] = ((i + (i % 3 + 2) * c) xor KEY_MASK[i]).toByte()
            }
            val table = pack.TableReader(tableKey, tableStart.toLong())
            val raw = ArrayList<Entry>(count)
            for (i in 0 until count) {
                val nameLen = table.readInt()
                if (nameLen < 0 || nameLen > 4096) {
                    throw IOException("bad entry name length $nameLen")
                }
                val name = String(table.read(nameLen * 2), StandardCharsets.UTF_16LE)
                table.readInt() // checksum
                table.readInt() // flags
                val startPage = table.readInt()
                val size = table.readInt()
                val sizeAligned = table.readInt()
                table.readInt()
                table.readInt()
                val entryKey = table.read(16)
                table.readInt()
                table.readInt()
                if (startPage < 0 || size < 0 || sizeAligned < size) {
                    throw IOException("bad entry $name")
                }
                raw.add(Entry(name, startPage.toLong(), size, entryKey))
            }
            val dataStart = (table.end() + PAGE - 1) and 0xFFFFFC00L
            for (e in raw) {
                val placed = Entry(e.name, dataStart + e.start * PAGE, e.size, e.key)
                if (placed.start + placed.size > data.capacity()) {
                    throw IOException("entry ${e.name} runs past the end of the file")
                }
                pack.entries.add(placed)
            }
            return pack
        }
    }
}
