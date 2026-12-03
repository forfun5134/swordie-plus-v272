package net.swordie.ms.client.character.hexa

import net.swordie.ms.connection.OutPacket

/** A HEXA_MESSAGE: the result of a HEXA_MATRIX_OPERATION, int operation, int message (0 done), then its fields (a stat enhance has none). */
class HexaMessage private constructor(private val type: Int, private val coreId: Int, private val level: Int) {

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(type)
        outPacket.encodeInt(DONE)
        val op = HexaOperation.getByVal(type) ?: return
        when (op) {
            HexaOperation.ActivateNode, HexaOperation.ActivateStat -> outPacket.encodeInt(coreId)
            HexaOperation.EnhanceNode -> {
                outPacket.encodeInt(coreId)
                outPacket.encodeInt(level)
            }
            else -> {}
        }
    }

    companion object {
        private const val DONE = 0

        /** A node or stat core activated. */
        @JvmStatic
        fun activated(op: HexaOperation, coreId: Int): HexaMessage = HexaMessage(op.getVal(), coreId, 0)

        /** A node core enhanced to this level. */
        @JvmStatic
        fun enhanced(op: HexaOperation, coreId: Int, level: Int): HexaMessage = HexaMessage(op.getVal(), coreId, level)

        /** An operation without fields; type is the request's own number, also one HexaOperation doesn't name. */
        @JvmStatic
        fun done(type: Int): HexaMessage = HexaMessage(type, 0, 0)
    }
}
