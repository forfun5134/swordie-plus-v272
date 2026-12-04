package net.swordie.ms.connection.packet

import net.swordie.ms.client.character.commerce.voyage.VoyageFieldInfo
import net.swordie.ms.client.character.commerce.voyage.voyagefield.VoyageFieldType
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/**
 * Created on 20/05/2021.
 *
 * @author Asura
 */
object VoyageFieldPool {

    @JvmStatic
    fun voyageFieldInfo(info: VoyageFieldInfo): OutPacket {
        val outPacket = OutPacket(OutHeader.VOYAGE_FIELD_INFO)

        // The Java reads info.type straight into type.getVal(), so a null type is an NPE at the same point.
        val type = info.type!!

        outPacket.encodeByte(type.getVal())
        when (type) {
            VoyageFieldType.VoyageStarted -> {
                outPacket.encodeInt(0)
                outPacket.encodeInt(0)
                outPacket.encodeInt(0)
                outPacket.encodeByte(false) // 1 = a tutorial voyage: 10 s while Bon Voyage 3 is open
                outPacket.encodeInt(info.voyageId)
                outPacket.encodeByte(true) // a new voyage; 0 = resumed, then elapsed time, counters and open windows
            }

            VoyageFieldType.VoyageCompleted -> {
                outPacket.encodeByte(false)
                outPacket.encodeInt(info.shortenedDuration)
                outPacket.encodeInt(info.mobKills)
                outPacket.encodeInt(info.cost) // Cost
                outPacket.encodeInt(info.basicIncome) // Basic income
                outPacket.encodeInt(info.bonusIncome) // Bonus income
                outPacket.encodeByte(info.voyageId)
                outPacket.encodeInt(info.voyageCompletedAmount)
            }

            VoyageFieldType.MobsEliminated -> outPacket.encodeInt(info.mobKills) // nr Of mobs Eliminated

            VoyageFieldType.HordeTimer -> {
                outPacket.encodeInt(info.hordeTimerSec) // time to kill horde, in MS
                outPacket.encodeByte(info.hideHordeTimer) // bHide
            }

            VoyageFieldType.ShortenedVoyageDuration -> outPacket.encodeInt(info.shortenedDuration)

            VoyageFieldType.VoyageDuration -> {
                // Empty
            }
        }

        return outPacket
    }
}
