package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/** Arthur's Equipment Rental window packets (GMS v272). */
object ItemRentalPacket {

    /** The short GMS answers every rental request with. */
    private const val RESULT_DONE: Short = 0

    /** Frees the window for its next request (client 0x1460434a0 reads the short and clears its busy flag). */
    @JvmStatic
    fun result(): OutPacket {
        val out = OutPacket(OutHeader.ITEM_RENTAL_RESULT)
        out.encodeShort(RESULT_DONE.toInt())
        return out
    }
}
