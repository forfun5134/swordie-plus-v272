package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader
import net.swordie.ms.life.mob.boss.verushilla.VerusHillaFieldResult

/** Verus Hilla's field (VERUS_HILLA_FIELD_OBJECT_CHANGED, VerusHillaFieldResult); her Red Threads are MobPool's. */
object VerusHillaFieldPacket {

    @JvmStatic
    fun fieldObjectChanged(result: VerusHillaFieldResult): OutPacket {
        val outPacket = OutPacket(OutHeader.VERUS_HILLA_FIELD_OBJECT_CHANGED)
        result.encode(outPacket)
        return outPacket
    }
}
