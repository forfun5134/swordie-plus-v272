package net.swordie.ms.socialbot

import net.swordie.ms.client.character.Char

/** The bot extension isn't part of this source; this keeps its call sites compiling. */
object SocialBotFilter {

    @JvmStatic
    fun isBot(chr: Char): Boolean = SocialBots.isBot(chr)
}
