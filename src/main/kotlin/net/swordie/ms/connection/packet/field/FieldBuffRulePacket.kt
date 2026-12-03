package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

object FieldBuffRulePacket {

    private const val KEEP_SKILL_SETS: Int = 1

    @JvmStatic
    fun rule(on: Boolean): OutPacket {
        val outPacket = OutPacket(OutHeader.FIELD_BUFF_RULE)
        outPacket.encodeInt(0)
        outPacket.encodeInt(if (on) 1 else 0)
        outPacket.encodeInt(KEEP_SKILL_SETS)
        outPacket.encodeInt(0)
        return outPacket
    }

    @JvmStatic
    fun ackResult(): OutPacket {
        return OutPacket(OutHeader.FIELD_BUFF_RULE_ACK_RESULT)
    }
}
