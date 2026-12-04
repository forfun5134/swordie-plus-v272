package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader
import net.swordie.ms.life.mob.boss.papulatus.PapulatusClock
import net.swordie.ms.life.mob.boss.papulatus.PapulatusFieldObject

object PapulatusFieldPacket {

    @JvmStatic
    fun papulatusFieldObjectChanged(pfo: PapulatusFieldObject): OutPacket {
        val outPacket = OutPacket(OutHeader.PAPULATUS_FIELD_OBJECT_CHANGED)

        outPacket.encode(pfo)

        return outPacket
    }

    @JvmStatic
    fun papulatusTeleport(portalId: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.PAPULATUS_TELEPORT)

        outPacket.encodeInt(portalId)

        return outPacket
    }

    /** Papulatus's clock face during the seal time (GMS v272): opens, moves, changes its pieces, or closes. */
    @JvmStatic
    fun papulatusClock(clock: PapulatusClock): OutPacket {
        val outPacket = OutPacket(OutHeader.PAPULATUS_CLOCK)
        outPacket.encode(clock)
        return outPacket
    }

    /**
     * A monster drawn into Papulatus's clock, sent before it leaves (GMS v272 op 919: an index counting up, then the
     * monster). The client answers with the index, the monster, its template and where it was.
     */
    @JvmStatic
    fun mobAbsorbed(index: Int, mobObjectId: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.PAPULATUS_MOB_ABSORBED)
        outPacket.encodeInt(index)
        outPacket.encodeInt(mobObjectId)
        return outPacket
    }

    @JvmStatic
    fun papulatusUnk3(idk: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.PAPULATUS_UNK3)

        outPacket.encodeInt(idk)

        return outPacket
    }
}
