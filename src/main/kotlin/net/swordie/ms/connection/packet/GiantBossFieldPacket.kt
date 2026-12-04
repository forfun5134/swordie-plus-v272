package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader
import net.swordie.ms.world.field.bosses.gollux.GolluxMiniMapFieldClearType

/**
 * Created on 22-9-2019.
 *
 * @author Asura
 */
object GiantBossFieldPacket {

    @JvmStatic
    fun golluxMiniMap(gFieldMap: Map<String, GolluxMiniMapFieldClearType>): OutPacket {
        val outPacket = OutPacket(OutHeader.GOLLUX_MINI_MAP)

        outPacket.encodeInt(gFieldMap.size)

        for ((fieldIdString, clearType) in gFieldMap) {
            outPacket.encodeString(fieldIdString)
            outPacket.encodeString(clearType.getVal())
        }

        return outPacket
    }

    @JvmStatic
    fun golluxPortalOpen(happeningName: String?): OutPacket {
        val outPacket = OutPacket(OutHeader.GOLLUX_PORTAL_OPEN)

        outPacket.encodeString(happeningName)
        outPacket.encodeInt(1) // show

        return outPacket
    }
}
