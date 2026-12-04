package net.swordie.ms.handlers.user

import net.swordie.ms.connection.InPacket

/** JUPITER_THUNDER_REMOVE_REQUEST as the 272 client writes it (0x143207850): index, object id, owner id, skill id, mob object id (0 for none). */
class JupiterThunderRemoveRequest private constructor() {

    @JvmField var index: Int = 0
    @JvmField var objectId: Int = 0
    @JvmField var ownerId: Int = 0
    @JvmField var skillId: Int = 0
    @JvmField var mobObjectId: Int = 0

    companion object {
        @JvmStatic
        fun decode(inPacket: InPacket): JupiterThunderRemoveRequest {
            val request = JupiterThunderRemoveRequest()
            request.index = inPacket.decodeInt()
            request.objectId = inPacket.decodeInt()
            request.ownerId = inPacket.decodeInt()
            request.skillId = inPacket.decodeInt()
            request.mobObjectId = inPacket.decodeInt()
            return request
        }
    }
}
