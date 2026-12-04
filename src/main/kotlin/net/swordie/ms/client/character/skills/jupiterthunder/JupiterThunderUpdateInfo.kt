package net.swordie.ms.client.character.skills.jupiterthunder

import net.swordie.ms.connection.Encodable
import net.swordie.ms.connection.OutPacket

/**
 * Created on 25/01/2021.
 *
 * @author Asura
 */
class JupiterThunderUpdateInfo : Encodable {
    @JvmField var objectId: Int = 0
    @JvmField var unk2: Int = 0
    @JvmField var curTime: Int = 0
    @JvmField var w: Int = 0
    @JvmField var y: Int = 0
    @JvmField var z: Int = 0

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(objectId)
        outPacket.encodeInt(unk2)
        outPacket.encodeInt(curTime)
        outPacket.encodeInt(w)
        outPacket.encodeInt(y)
        outPacket.encodeInt(z)
    }
}
