package net.swordie.ms.client.character

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.util.FileTime

/**
 * Created on 12/20/2017.
 */
class FarmPotential {
    fun encode(outPacket: OutPacket) {
        val size = 33
        outPacket.encodeInt(size)
        for (i in 0 until size) {
            outPacket.encodeInt(-1) // dwMonsterID
            outPacket.encodeFT(FileTime.fromType(FileTime.Type.ZERO_TIME)) // potentialExpire
        }
    }
}
