package net.swordie.ms.socialbot

import net.swordie.ms.client.character.Char
import net.swordie.ms.ext.ServerHooks

/** The bot extension isn't part of this source; this keeps its call sites compiling. */
object SocialBots {

    @JvmStatic
    fun isBot(chr: Char?): Boolean = chr != null && ServerHooks.isAutomated(chr)
}
