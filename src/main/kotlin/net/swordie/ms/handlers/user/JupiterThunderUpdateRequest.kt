package net.swordie.ms.handlers.user

import net.swordie.ms.connection.InPacket

/** JUPITER_THUNDER_UPDATE_REQUEST as the 272 client writes it (0x1432064b0): index, object id, owner id, skill id, state, then four ints of orb data (time, w, y, z). */
class JupiterThunderUpdateRequest private constructor() {

    @JvmField var index: Int = 0
    @JvmField var objectId: Int = 0
    @JvmField var ownerId: Int = 0
    @JvmField var skillId: Int = 0
    @JvmField var state: Int = 0
    @JvmField var curTime: Int = 0
    @JvmField var w: Int = 0
    @JvmField var y: Int = 0
    @JvmField var z: Int = 0

    companion object {
        @JvmStatic
        fun decode(inPacket: InPacket): JupiterThunderUpdateRequest {
            val request = JupiterThunderUpdateRequest()
            request.index = inPacket.decodeInt()
            request.objectId = inPacket.decodeInt()
            request.ownerId = inPacket.decodeInt()
            request.skillId = inPacket.decodeInt()
            request.state = inPacket.decodeInt()
            request.curTime = inPacket.decodeInt()
            request.w = inPacket.decodeInt()
            request.y = inPacket.decodeInt()
            request.z = inPacket.decodeInt()
            return request
        }
    }
}
