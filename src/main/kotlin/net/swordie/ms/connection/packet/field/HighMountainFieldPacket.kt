package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/** High Mountain fields (client 0x142349ab0): EPIC_DUNGEON_FIELD, int type then its body. */
object HighMountainFieldPacket {

    enum class HighMountainType(private val v: Int) {
        AltarShow(0),
        AltarProgress(1),
        AltarEnd(2),
        FieldTimer(3),
        ;

        fun getVal(): Int = v
    }

    @JvmStatic
    fun field(type: HighMountainType): OutPacket {
        val out = OutPacket(OutHeader.EPIC_DUNGEON_FIELD)
        out.encodeInt(type.getVal())
        return out
    }

    @JvmStatic
    fun altarShow(x: Int, y: Int, max: Int): OutPacket {
        val out = field(HighMountainType.AltarShow)
        out.encodeInt(x)
        out.encodeInt(y)
        out.encodeInt(max)
        return out
    }

    @JvmStatic
    fun altarProgress(value: Int): OutPacket {
        val out = field(HighMountainType.AltarProgress)
        out.encodeInt(value)
        return out
    }

    @JvmStatic
    fun altarEnd(success: Boolean): OutPacket {
        val out = field(HighMountainType.AltarEnd)
        out.encodeByte(if (success) 1 else 0)
        return out
    }

    @JvmStatic
    fun fieldTimer(id: Int, delayMs: Int): OutPacket {
        val out = field(HighMountainType.FieldTimer)
        out.encodeInt(id)
        out.encodeInt(delayMs)
        return out
    }
}
