package net.swordie.ms.connection.netty

import io.netty.buffer.ByteBuf
import io.netty.channel.ChannelHandlerContext
import io.netty.handler.codec.ByteToMessageDecoder
import net.swordie.ms.Server
import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.Packet
import net.swordie.ms.connection.crypto.MapleCrypto
import org.apache.logging.log4j.LogManager

/**
 * The receive side of the wire: turns the client's encrypted frames into [InPacket]s.
 *
 * A frame starts with a four-byte header that carries (encrypted, together with the send IV) the length and a
 * sequence check. Frames of [Packet.MAX_SHORT_PACKET_SIZE] bytes or more are announced with a length of exactly that
 * and then send their real length as a little-endian int xored with the first header word, with the top bit used as a
 * flag (see [PacketEncoder.frameHeader] for the other side).
 *
 * Decryption follows the client's MapleAES (and the unused Shanda cipher); the receive IV moves on after every frame.
 */
class PacketDecoder : ByteToMessageDecoder() {

    override fun decode(chc: ChannelHandlerContext, input: ByteBuf, out: MutableList<Any>) {
        val client = chc.channel().attr(NettyClient.CLIENT_KEY).get() ?: return
        val crypto = chc.channel().attr(NettyClient.CRYPTO_KEY).get() ?: return
        val iv = client.recvIV

        if (client.getStoredLength() == -1) {
            if (input.readableBytes() < 4) {
                return
            }
            input.markReaderIndex()
            val header = input.readInt()
            if (!MapleCrypto.checkPacket(header, iv)) {
                if (Server.DEBUG) {
                    log.warn("[PacketDecoder] | Incorrect packet seq! Dropping client {}.", client.ip)
                }
                client.close()
                return
            }
            var length = MapleCrypto.getLength(header)
            if (length >= Packet.MAX_SHORT_PACKET_SIZE) {
                // extended header: an LE int length xored with the first header word, top bit is a flag
                if (input.readableBytes() < 4) {
                    input.resetReaderIndex()
                    return
                }
                val rawSeq = ((header ushr 24) and 0xFF) or (((header ushr 16) and 0xFF) shl 8)
                length = (input.readIntLE() xor rawSeq) and 0x7FFFFFFF
                if (length > 0x100000) {
                    log.warn("[PacketDecoder] | Oversized packet ({}) from {}, dropping.", length, client.ip)
                    client.close()
                    return
                }
            }
            client.setStoredLength(length)
        }

        val storedLength = client.getStoredLength()
        if (input.readableBytes() >= storedLength) {
            var data = ByteArray(storedLength)
            input.readBytes(data)
            client.setStoredLength(-1)

            // v271 sends some long packets with a 1452-byte first block; keep what a re-read needs
            val keep = data.size > InPacket.SHORT_FIRST_BLOCK && data.size < Packet.MAX_SHORT_PACKET_SIZE
            val cipher = if (keep) data.copyOf() else null
            val cipherIv = if (keep) iv.copyOf() else null
            data = crypto.crypt(data, iv)
            client.recvIV = MapleCrypto.getNewIv(iv)

            val inPacket = InPacket(data)
            if (cipher != null && cipherIv != null) {
                inPacket.keepCipher(cipher, cipherIv, crypto)
            }
            out.add(inPacket)
        }
    }

    companion object {
        private val log = LogManager.getRootLogger()
    }
}
