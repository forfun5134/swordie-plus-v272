package net.swordie.ms.life.mob.boss.papulatus

import net.swordie.ms.connection.Encodable
import net.swordie.ms.connection.OutPacket

class PapulatusTweezerInfo(
    private val idx: Int,
    private val state: Int,
    private val x: Int,
    private val charId: Int,
) : Encodable {

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(idx)
        outPacket.encodeInt(state)
        outPacket.encodeInt(x)
        outPacket.encodeInt(charId)
        outPacket.encodeByte(false) // 272 0x143a82260 reads one more byte per tweezer; GMS: 0 at the start and the end of the fight
    }
}
