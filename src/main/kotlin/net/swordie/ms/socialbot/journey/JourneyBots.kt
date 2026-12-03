package net.swordie.ms.socialbot.journey

import net.swordie.ms.client.character.Char
import net.swordie.ms.life.mob.Mob

/** The bot extension isn't part of this source; without it there are no bots to hit or move. */
object JourneyBots {

    /** @return false: this character isn't a bot */
    @JvmStatic
    fun mobHit(chr: Char, m: Mob, attackIdx: Int): Boolean = false

    /** @return false: this character isn't a bot */
    @JvmStatic
    fun placeAt(chr: Char, x: Int, y: Int): Boolean = false
}
