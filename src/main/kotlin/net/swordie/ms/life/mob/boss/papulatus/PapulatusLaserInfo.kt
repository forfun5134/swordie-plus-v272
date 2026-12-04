package net.swordie.ms.life.mob.boss.papulatus

import net.swordie.ms.connection.Encodable
import net.swordie.ms.connection.OutPacket

/** One laser: index, on, then two doubles (start angle and turn, as GMS sends them). */
class PapulatusLaserInfo(
    private val idx: Int,
    private val enabled: Boolean,
    private val angle: Double,
    private val turn: Double,
) : Encodable {

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(idx)
        outPacket.encodeByte(enabled)
        outPacket.encodeLong(java.lang.Double.doubleToLongBits(angle))
        outPacket.encodeLong(java.lang.Double.doubleToLongBits(turn))
    }
}
