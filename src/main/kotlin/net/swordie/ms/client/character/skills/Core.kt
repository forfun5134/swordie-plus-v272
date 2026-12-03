package net.swordie.ms.client.character.skills

import net.swordie.ms.connection.OutPacket

/** Nexon's GW_Core struct: one v-matrix core and how many more times it may be used. */
class Core(coreId: Int, leftCount: Int) {

    var leftCount: Int = leftCount
    var coreId: Int = coreId

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(coreId)
        outPacket.encodeInt(leftCount)
    }
}
