package net.swordie.ms.connection.netty

import net.swordie.ms.connection.InPacket

/**
 * A handler for one kind of received packet.
 *
 * @param E the kind of [NettyClient] this handler works on
 */
interface PacketHandler<E : NettyClient> {

    /** Whether the connection is in a state where this packet may be handled at all. */
    fun validateState(c: E): Boolean

    fun handle(c: E, packet: InPacket)
}
