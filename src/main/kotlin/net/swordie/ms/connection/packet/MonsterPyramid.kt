package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/**
 * Created on 30/06/2021.
 *
 * @author Asura
 */
object MonsterPyramid {

    /**
     * Sends the header and nothing else: the loop below starts at type 0 and therefore never runs, exactly as the
     * Java did. Kept verbatim rather than "fixed", since the client has only ever seen this shape from this server.
     */
    @JvmStatic
    fun monsterPyramidUpdate(): OutPacket {
        val outPacket = OutPacket(OutHeader.MONSTER_PYRAMID_UPDATE)

        var type = 0
        while (type != 0) {
            outPacket.encodeByte(type)

            when (type) {
                1 -> { // Game Info
                    outPacket.encodeInt(0)
                    outPacket.encodeInt(0)
                    outPacket.encodeInt(0)
                    outPacket.encodeInt(0)
                }

                2 -> { // Player Info
                    outPacket.encodeInt(0) // player position in UI
                    outPacket.encodeByte(0)
                    outPacket.encodeByte(0)
                    outPacket.encodeByte(0)
                    outPacket.encodeByte(0)
                    outPacket.encodeInt(0) // player position in UI
                    outPacket.encodeInt(0) // player chrId
                    outPacket.encodeInt(0)
                    outPacket.encodeInt(0)

                    outPacket.encodeInt(0)
                    outPacket.encodeInt(0)
                    outPacket.encodeInt(0)
                    outPacket.encodeInt(0)
                    outPacket.encodeInt(0)
                    outPacket.encodeInt(0)
                }

                3 -> { // Pyramid Info
                    outPacket.encodeInt(0) // pyramid row
                    outPacket.encodeInt(0) // pyramid column

                    outPacket.encodeInt(0) // monster pyramid block (-1 = empty)
                    outPacket.encodeInt(0)
                    outPacket.encodeInt(0)
                }

                4 -> { // Game Info
                    outPacket.encodeInt(0)
                    outPacket.encodeInt(0)
                    outPacket.encodeInt(0)
                }

                0 -> return outPacket // end Mark
            }
        }

        return outPacket
    }
}
