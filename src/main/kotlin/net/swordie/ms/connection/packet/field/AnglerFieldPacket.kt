package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/** Angler Company fields (base 0x14234a950): EPIC_DUNGEON2_OBJECTS, int type then its body. */
object AnglerFieldPacket {

    enum class AnglerObjectsType(private val v: Int) {
        Objects(4),
        Reset(6),
        ;

        fun getVal(): Int = v
    }

    @JvmStatic
    fun objects(objects: Array<IntArray>): OutPacket {
        val out = OutPacket(OutHeader.EPIC_DUNGEON2_OBJECTS)
        out.encodeInt(AnglerObjectsType.Objects.getVal())
        out.encodeInt(objects.size)
        for (o in objects) {
            out.encodeInt(o[0])
            out.encodeInt(o[1])
            out.encodeInt(o[2])
            out.encodeByte(o[3])
        }
        return out
    }

    @JvmStatic
    fun objectsReset(): OutPacket {
        val out = OutPacket(OutHeader.EPIC_DUNGEON2_OBJECTS)
        out.encodeInt(AnglerObjectsType.Reset.getVal())
        return out
    }
}
