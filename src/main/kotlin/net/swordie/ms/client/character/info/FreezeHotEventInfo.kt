package net.swordie.ms.client.character.info

import net.swordie.ms.connection.OutPacket

/** The freeze-hot event's account: its type and id, as the event window reads them. */
class FreezeHotEventInfo {

    var accountType: Int = 0

    var accountID: Int = 0

    fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(accountType)
        outPacket.encodeInt(accountID)
    }
}
