package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.potential.PotentialRpcResult;
import net.swordie.ms.handlers.header.OutHeader;

/** Replies to the Enhance window's cube calls (In POTENTIAL_RPC_REQUEST); any reply clears the request lock. */
public final class PotentialRpc {

    private PotentialRpc() {
    }

    public static OutPacket result(PotentialRpcResult result) {
        OutPacket outPacket = new OutPacket(OutHeader.POTENTIAL_RPC_RESULT);
        result.encode(outPacket);
        return outPacket;
    }
}
