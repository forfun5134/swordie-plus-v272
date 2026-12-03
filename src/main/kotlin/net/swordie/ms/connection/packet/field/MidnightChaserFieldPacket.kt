package net.swordie.ms.connection.packet.field

import java.util.List
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/**
* Midnight Chaser field packets (v271 client field class 0x142972030, dispatcher 0x142972040). Keep apart: the room
* (1-9, the client's area key), the furniture in it (0-8), the hint slot (the objective, 0-8) and the minimap index.
*/
object MidnightChaserFieldPacket {

    enum class MidnightChaserState(private val v: Int) {
        Start(1),
        Clear(2),
        Fail(3),
        ;

        fun getVal(): Int = v
    }

    @JvmStatic
    fun objects(rooms: List<Int>, furnitureOfRoom: IntArray): OutPacket {
        val out = OutPacket(OutHeader.MIDNIGHT_CHASER_OBJECTS)
        out.encodeByte(rooms.size)
        for (room in rooms) {
            out.encodeByte(room)
            out.encodeByte(furnitureOfRoom[room])
        }
        return out
    }

    @JvmStatic
    fun state(state: MidnightChaserState): OutPacket {
        val out = OutPacket(OutHeader.MIDNIGHT_CHASER_STATE)
        out.encodeInt(state.getVal())
        return out
    }

    @JvmStatic
    fun stepResult(minimapIndex: Int, success: Boolean): OutPacket {
        val out = OutPacket(OutHeader.MIDNIGHT_CHASER_STEP_RESULT)
        out.encodeByte(minimapIndex)
        out.encodeByte(if (success) 1 else 0)
        return out
    }

    @JvmStatic
    fun hint(hintSlot: Int, furnitureId: Int): OutPacket {
        val out = OutPacket(OutHeader.MIDNIGHT_CHASER_HINT)
        out.encodeByte(hintSlot)
        out.encodeByte(furnitureId)
        return out
    }
}
