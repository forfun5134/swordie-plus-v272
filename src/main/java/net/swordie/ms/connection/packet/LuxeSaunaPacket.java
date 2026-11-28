package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

/** The Luxe Sauna Room's packet (field type 448, 993263300). */
public final class LuxeSaunaPacket {

    private LuxeSaunaPacket() {
    }

    /**
     * Out 2717, the room field's own (0x145DC8630): 8 EXP gained so far in this stay, 8 of it under the Red PC
     * penalty. The field keeps both and counts one tick per packet for its window, so it goes once per tick.
     */
    public static OutPacket exp(long incedExp, long incedExpRedPc) {
        OutPacket outPacket = new OutPacket(OutHeader.LUXE_SAUNA_EXP);
        outPacket.encodeLong(incedExp);
        outPacket.encodeLong(incedExpRedPc);
        return outPacket;
    }
}
