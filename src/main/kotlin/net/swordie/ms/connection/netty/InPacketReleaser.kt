package net.swordie.ms.connection.netty

import io.netty.channel.ChannelHandlerContext
import io.netty.channel.ChannelOutboundHandlerAdapter
import io.netty.channel.ChannelPromise
import net.swordie.ms.connection.InPacket

/**
 * Gives an [InPacket]'s buffer back when one reaches the end of the pipeline.
 *
 * The encoder only writes [net.swordie.ms.connection.Packet]s, so before this handler an `InPacket` that someone wrote
 * into the channel (a loopback, a test) kept the Netty buffer it had copied. Nothing else in the pipeline does anything
 * with a write-only InPacket, so it is released here. `@Sharable`, because the acceptors share one instance.
 */
@io.netty.channel.ChannelHandler.Sharable
class InPacketReleaser : ChannelOutboundHandlerAdapter() {

    override fun write(ctx: ChannelHandlerContext, msg: Any, promise: ChannelPromise) {
        if (msg is InPacket) {
            msg.release()
            promise.setSuccess()
            return
        }
        ctx.write(msg, promise)
    }
}
