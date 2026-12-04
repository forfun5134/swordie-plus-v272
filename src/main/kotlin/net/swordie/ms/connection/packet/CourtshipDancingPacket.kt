package net.swordie.ms.connection.packet

import net.swordie.ms.client.quicktimeevent.QuickTimeEvent
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/**
 * Created on 02/02/2022.
 *
 * @author Asura
 */
object CourtshipDancingPacket {
    @JvmStatic
    fun courtshipDancingStage(stage: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.COURTSHIP_DANCING_STAGE)

        outPacket.encodeInt(stage)

        return outPacket
    }

    @JvmStatic
    fun courtshipDancingQuickTimeEvent(qteList: List<QuickTimeEvent>): OutPacket {
        val outPacket = OutPacket(OutHeader.COURTSHIP_DANCING_QUICK_TIME_EVENT)

        outPacket.encodeInt(qteList.size)
        for (qte in qteList) {
            outPacket.encodeInt(qte.getArrowInputs().size)
            for (arrowInput in qte.getArrowInputs()) {
                outPacket.encodeInt(arrowInput.ordinal)
            }
        }

        return outPacket
    }
}
