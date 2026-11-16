package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.mob.boss.verushilla.VerusHillaFieldResult;
import net.swordie.ms.handlers.header.OutHeader;

/** Verus Hilla's field (VERUS_HILLA_FIELD_OBJECT_CHANGED, VerusHillaFieldResult); her Red Threads are MobPool's. */
public class VerusHillaFieldPacket {

    public static OutPacket fieldObjectChanged(VerusHillaFieldResult result) {
        OutPacket outPacket = new OutPacket(OutHeader.VERUS_HILLA_FIELD_OBJECT_CHANGED);
        result.encode(outPacket);
        return outPacket;
    }
}
