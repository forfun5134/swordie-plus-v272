package net.swordie.ms.connection.netty

import net.swordie.ms.ServerConstants
import net.swordie.ms.connection.Packet
import net.swordie.ms.handlers.header.OutHeader
import org.apache.logging.log4j.LogManager
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

/**
 * Puts a login's packets in the order GMS sends them (resources/data/login-order.tsv). A packet whose name is listed
 * takes the place of that name's nth send; one that is not listed stays right behind the packet before it.
 */
object LoginOrder {

    private val log = LogManager.getLogger(LoginOrder::class.java)

    private const val ORDER_FILE = "login-order.tsv"

    @Volatile
    private var places: Map<String, List<Int>>? = null

    private fun places(): Map<String, List<Int>> {
        places?.let { return it }
        val loaded = load(Path.of(ServerConstants.RESOURCES_DIR, "data", ORDER_FILE))
        places = loaded
        return loaded
    }

    /**
     * The places a list of header names gives the packets: the first occurrence of a name is place 0, the next 1, ...
     * Named Public so the Java tests and tools keep calling it.
     */
    @JvmStatic
    fun load(file: Path): Map<String, List<Int>> {
        val result = HashMap<String, MutableList<Int>>()
        try {
            var place = 0
            for (line in Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue
                }
                result.computeIfAbsent(line.trim()) { ArrayList() }.add(place++)
            }
        } catch (e: IOException) {
            log.error("Could not read the login order $file", e)
        }
        return result
    }

    @JvmStatic
    fun sort(packets: List<Packet>): List<Packet> = sort(packets, places())

    @JvmStatic
    fun sort(packets: List<Packet>, order: Map<String, List<Int>>): List<Packet> {
        val sentCount = HashMap<String, Int>()
        val place = IntArray(packets.size)
        var previous = 0
        for (i in packets.indices) {
            val header = OutHeader.getOutHeaderByOp(packets[i].getHeader())
            val slots = if (header == null) null else order[header.name]
            if (slots == null || slots.isEmpty()) {
                place[i] = previous
            } else {
                val nth = sentCount.merge(header.name, 1, Int::plus)!! - 1
                place[i] = slots[minOf(nth, slots.size - 1)]
            }
            previous = place[i]
        }
        return packets.indices.sortedWith(compareBy({ place[it] }, { it })).map { packets[it] }
    }
}
