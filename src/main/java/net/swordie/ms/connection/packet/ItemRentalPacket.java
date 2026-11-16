package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

/** Arthur's Equipment Rental window packets (GMS v272). */
public final class ItemRentalPacket {

    /** The short GMS answers every rental request with (Event Rental Gear.txt 20:23:25.321, 20:24:19.630, 20:24:40.856). */
    private static final short RESULT_DONE = 0;

    private ItemRentalPacket() {
    }

    /** Frees the window for its next request (client 0x1460434a0 reads the short and clears its busy flag). */
    public static OutPacket result() {
        OutPacket out = new OutPacket(OutHeader.ITEM_RENTAL_RESULT);
        out.encodeShort(RESULT_DONE);
        return out;
    }
}
