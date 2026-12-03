package net.swordie.ms.socialbot.journey

import net.swordie.ms.client.character.Char
import java.io.IOException

/** The bot extension isn't part of this source: no bots to list or control. */
object JourneyAdmin {

    @JvmStatic
    fun kindOf(chr: Char): String? = null

    @JvmStatic
    fun list(): Map<String?, Any?> {
        val res = LinkedHashMap<String?, Any?>()
        res["bots"] = java.util.Collections.emptyList<Any>()
        return res
    }

    @JvmStatic
    fun act(name: String, action: String, by: String): String = "Bots aren't part of this server."

    @JvmStatic
    @Throws(IOException::class)
    fun pauseAll(pause: Boolean) {
    }
}
