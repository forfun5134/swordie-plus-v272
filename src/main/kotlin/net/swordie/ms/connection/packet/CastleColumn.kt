package net.swordie.ms.connection.packet

import net.swordie.ms.client.minigames.castlecolumn.CastleColumnPhase
import net.swordie.ms.client.minigames.castlecolumn.CastleColumnUpdateType
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/**
 * Created on 01/07/2021.
 *
 * @author Asura
 */
object CastleColumn {

    @JvmStatic
    fun castleColumnStart(): OutPacket = castleColumnStart(CastleColumnPhase.neoCastleColumnPhases)

    @JvmStatic
    fun castleColumnStart(phases: List<CastleColumnPhase>): OutPacket {
        val outPacket = OutPacket(OutHeader.CASTLE_COLUMN_START)

        outPacket.encodeInt(300) // unk
        outPacket.encodeInt(5) // unk
        outPacket.encodeInt(0) // unk
        outPacket.encodeInt(1932694) // unk; hardcode-ok
        outPacket.encodeInt(phases.size)
        phases.forEach { it.encode(outPacket) }

        return outPacket
    }

    @JvmStatic
    fun castleColumnUpdate(type: CastleColumnUpdateType): OutPacket {
        val outPacket = OutPacket(OutHeader.CASTLE_COLUMN_UPDATE)

        outPacket.encodeInt(type.getVal())

        return outPacket
    }

    @JvmStatic
    fun castleColumnEnd(points: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.CASTLE_COLUMN_END)

        outPacket.encodeInt(points)

        return outPacket
    }
}
