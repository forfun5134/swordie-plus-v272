package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/**
 * Pet pool packets (user pool prefix: owner id, pet index).
 */
object PetPacket {

    // 1030: 1 type, 1 action, S chat
    @JvmStatic
    fun action(charId: Int, petIdx: Int, type: Byte, action: Byte, msg: String?): OutPacket {
        val outPacket = OutPacket(OutHeader.PET_ACTION)

        outPacket.encodeInt(charId)
        outPacket.encodeInt(petIdx)
        outPacket.encodeByte(type)
        outPacket.encodeByte(action)
        outPacket.encodeString(msg)

        return outPacket
    }

    // 1037 type 1: interact/<command>, success picks the success or fail lines
    @JvmStatic
    fun interactResult(charId: Int, petIdx: Int, command: Int, success: Boolean): OutPacket {
        val outPacket = OutPacket(OutHeader.PET_ACTION_COMMAND)

        outPacket.encodeInt(charId)
        outPacket.encodeInt(petIdx)
        outPacket.encodeByte(1)
        outPacket.encodeByte(command)
        outPacket.encodeByte(success)
        outPacket.encodeByte(0)

        return outPacket
    }

    // 1037 type 2: food/<level band>, item id 2120000..2129999 or 0
    @JvmStatic
    fun foodResult(charId: Int, petIdx: Int, success: Boolean, foodItemId: Int): OutPacket {
        val outPacket = OutPacket(OutHeader.PET_ACTION_COMMAND)

        outPacket.encodeInt(charId)
        outPacket.encodeInt(petIdx)
        outPacket.encodeByte(2)
        outPacket.encodeByte(success)
        outPacket.encodeInt(foodItemId)

        return outPacket
    }

    // 1032: int char, int pet index, S name
    @JvmStatic
    fun nameChanged(charId: Int, petIdx: Int, name: String?): OutPacket {
        val outPacket = OutPacket(OutHeader.PET_NAME_CHANGED)

        outPacket.encodeInt(charId)
        outPacket.encodeInt(petIdx)
        outPacket.encodeString(name)

        return outPacket
    }
}
