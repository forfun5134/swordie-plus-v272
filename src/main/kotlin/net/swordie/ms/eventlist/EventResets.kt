package net.swordie.ms.eventlist

import net.swordie.ms.ServerConstants
import org.apache.logging.log4j.LogManager
import org.json.simple.JSONObject
import org.json.simple.parser.JSONParser
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.TreeMap

/**
 * When a GM restarted an event for everyone (`loadins/EventResets.json`: event name -> millis); offline players too.
 */
object EventResets {

    private val log = LogManager.getLogger()

    @JvmField
    val FILE: Path = Path.of(ServerConstants.LOADINS_DIR + "/EventResets.json")

    @Volatile
    private var resets: Map<String, Long>? = null

    /** @return when the event was restarted for everyone (millis), 0 if never */
    @JvmStatic
    fun of(event: String): Long = map().getOrDefault(event, 0L)

    @JvmStatic
    @Synchronized
    fun restartAll(event: String) {
        val m = TreeMap(map())
        m[event] = System.currentTimeMillis()
        resets = m
        try {
            Files.writeString(FILE, JSONObject.toJSONString(m) + "\n", StandardCharsets.UTF_8)
        } catch (e: Exception) {
            log.error("EventResets.json could not be written", e)
        }
    }

    private fun map(): Map<String, Long> {
        var loaded = resets
        if (loaded == null) {
            synchronized(EventResets::class.java) {
                loaded = resets
                if (loaded == null) {
                    val m = HashMap<String, Long>()
                    try {
                        if (Files.exists(FILE)) {
                            val root = JSONParser().parse(Files.readString(FILE, StandardCharsets.UTF_8)) as JSONObject
                            for (k in root.keys) {
                                val v = root[k]
                                if (v is Number) {
                                    m[k.toString()] = v.toLong()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        log.error("EventResets.json could not be read", e)
                    }
                    loaded = m
                    resets = m
                }
            }
        }
        return loaded!!
    }

    /** @return a record's millis key, 0 if it has none */
    @JvmStatic
    fun millis(value: String?): Long = try {
        if (value.isNullOrEmpty()) 0L else value.trim().toLong()
    } catch (e: NumberFormatException) {
        0L
    }
}
