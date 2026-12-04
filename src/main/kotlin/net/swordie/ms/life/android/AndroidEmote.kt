package net.swordie.ms.life.android

import net.swordie.ms.enums.AndroidEmoteType

/** Reads an emote out of what a player says to an android; the first keyword found in the message wins. */
object AndroidEmote {

    private val KEYWORD_MAP: MutableMap<String, AndroidEmoteType> = HashMap()

    init {
        // Official GMS Android's Emotes
        add(AndroidEmoteType.SMILE, "haha", "hoho")
        add(AndroidEmoteType.CRY, "boohoo")
        add(AndroidEmoteType.BEWILDERED, "whoa")
        add(AndroidEmoteType.BLAZE, "grr")
        add(AndroidEmoteType.VOMIT, "gross", "yuck")
        add(AndroidEmoteType.CHU, "smooch", "smoochie", "smoochies", "kiss", "kissy")
        add(AndroidEmoteType.LOVE, "i love you")
        add(AndroidEmoteType.GLITTER, "wow", "totally", "awesome", "yay")
    }

    private fun add(emote: AndroidEmoteType, vararg keywords: String) {
        for (k in keywords) {
            KEYWORD_MAP[k] = emote
        }
    }

    /** @return the emote the message asks for, or null when it names none */
    @JvmStatic
    fun getEmotionFromMessage(msg: String): AndroidEmoteType? {
        val message = msg.lowercase()

        for ((keyword, emote) in KEYWORD_MAP) {
            if (message.contains(keyword)) {
                return emote
            }
        }
        return null
    }
}
