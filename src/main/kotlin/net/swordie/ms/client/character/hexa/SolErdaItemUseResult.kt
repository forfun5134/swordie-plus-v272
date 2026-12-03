package net.swordie.ms.client.character.hexa

import net.swordie.ms.connection.OutPacket

/**
 * HEXA_MATRIX_ITEM_USE_RESULT (272 0x142d6b960): the answer to a Sol Erda energy item use. The client clears its
 * request lock on every result and shows its own line: the energy gained on success, an error string otherwise.
 */
enum class SolErdaItemUseResult(private val v: Int) {
    SUCCESS(0),
    CANNOT_USE_HERE(1),
    DEAD(2),
    NOT_NOW(3),
    NO_SIXTH_JOB(4),
    SOL_ERDA_FULL(5),

    // the client's switch has no case 6: it shows "An error occurred."
    FAILED(6),
    INVALID_CASH_ITEM(7),
    ;

    fun getVal(): Int = v

    /** int result, then the energy gained only on success */
    fun encode(outPacket: OutPacket, energy: Int) {
        outPacket.encodeInt(v)
        if (this == SUCCESS) {
            outPacket.encodeInt(energy)
        }
    }
}
