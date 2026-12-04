package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.packet.potential.PotentialRpcResult
import net.swordie.ms.handlers.header.OutHeader

/** Replies to the Enhance window's cube calls (In POTENTIAL_RPC_REQUEST); any reply clears the request lock. */
object PotentialRpc {

    @JvmStatic
    fun result(result: PotentialRpcResult): OutPacket {
        val outPacket = OutPacket(OutHeader.POTENTIAL_RPC_RESULT)
        result.encode(outPacket)
        return outPacket
    }
}
