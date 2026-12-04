package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader
import net.swordie.ms.life.Haku

/**
 * Created on 20-11-2019.
 *
 * @author Asura
 */
object SkillPetPacket {

    @JvmStatic
    fun skillPetCreated(haku: Haku): OutPacket {
        val outPacket = OutPacket(OutHeader.SKILL_PET_CREATED)

        outPacket.encodeInt(haku.owner.id)
        outPacket.encodeInt(haku.objectId)
        outPacket.encodeInt(haku.skillID)
        outPacket.encodeByte(true) // visible (wot)
        outPacket.encodePosition(haku.position)
        outPacket.encodeByte(false) // unk
        outPacket.encodeShort(0) // foothold

        return outPacket
    }

    @JvmStatic
    fun skillPetState(haku: Haku, state: Byte): OutPacket {
        val outPacket = OutPacket(OutHeader.SKILL_PET_STATE)

        outPacket.encodeInt(haku.owner.id)
        outPacket.encodeInt(haku.objectId)
        outPacket.encodeByte(state)

        return outPacket
    }

    @JvmStatic
    fun skillPetAction(haku: Haku): OutPacket {
        val outPacket = OutPacket(OutHeader.SKILL_PET_ACTION)

        outPacket.encodeInt(haku.owner.id)
        outPacket.encodeInt(haku.objectId)
        outPacket.encodeByte(0)
        outPacket.encodeByte(0)
        outPacket.encodeString("")

        return outPacket
    }
}
