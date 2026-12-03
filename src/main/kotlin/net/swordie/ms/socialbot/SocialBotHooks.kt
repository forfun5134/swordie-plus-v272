package net.swordie.ms.socialbot

/** The bot extension isn't part of this source; the admin bot controls report that. */
object SocialBotHooks {

    @JvmStatic
    fun status(): Map<String?, Any?> {
        val res = LinkedHashMap<String?, Any?>()
        res["installed"] = false
        return res
    }

    @JvmStatic
    fun controlAction(action: String): String = "Bots aren't part of this server."
}
