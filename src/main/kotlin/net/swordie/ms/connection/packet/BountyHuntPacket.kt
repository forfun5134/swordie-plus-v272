package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/** The bounty hunt's wave update. */
object BountyHuntPacket {
    @JvmStatic
    fun setCurrentWave(wave: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.BOUNTY_HUNT_SET_CURRENT_WAVE)
        outPacket.encodeInt(wave)
        return outPacket
    }
}
