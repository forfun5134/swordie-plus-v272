package net.swordie.ms.loaders

import org.apache.logging.log4j.LogManager
import java.io.IOException
import java.io.RandomAccessFile

/** Reads and writes the offset tables the data files start with. */
object IOHelper {

    private val log = LogManager.getLogger()

    const val READ_MODE: String = "r"
    const val READ_WRITE_MODE: String = "rw"

    @JvmStatic
    @Throws(IOException::class)
    fun writeOffsetTable(table: Map<Int, Int>, raf: RandomAccessFile) {
        raf.seek(0)
        raf.writeInt(table.size)
        for ((key, value) in table) {
            raf.writeInt(key)
            raf.writeInt(value)
        }
    }

    @JvmStatic
    fun loadOffsets(offsetTable: MutableMap<Int, Int>, offsetFile: String) {
        try {
            RandomAccessFile(offsetFile, READ_MODE).use { raf ->
                val size = raf.readInt()
                for (i in 0 until size) {
                    offsetTable[raf.readInt()] = raf.readInt()
                }
            }
        } catch (e: IOException) {
            log.error("IOHelper.loadOffsets", e)
        }
    }
}
