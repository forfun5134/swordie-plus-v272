package net.swordie.ms.connection.netty

import io.netty.buffer.ByteBuf
import io.netty.channel.ChannelHandlerContext
import io.netty.handler.codec.MessageToByteEncoder
import net.swordie.ms.Server
import net.swordie.ms.client.Client
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.Packet
import net.swordie.ms.connection.crypto.MapleCrypto
import net.swordie.ms.handlers.header.OutHeader
import net.swordie.ms.util.Util
import org.apache.logging.log4j.LogManager
import java.util.Arrays

/**
 * The send side of the wire: encrypts an [OutPacket]'s bytes and puts the frame header in front of them.
 *
 * A logged-in client gets the AES in-place on the packet's own array (`MapleCrypto.encInit`); a client still at the
 * login screen gets the older round-trip (`MapleCrypto.crypt`). The send IV moves on either way.
 */
class PacketEncoder : MessageToByteEncoder<Packet>() {

    override fun encode(chc: ChannelHandlerContext, msg: Packet, bb: ByteBuf) {
        val data = msg.getData()
        val client = chc.channel().attr(NettyClient.CLIENT_KEY).get()
        // the crypto attribute is only read when there is a client to read it for
        val crypto = chc.channel().attr(NettyClient.CRYPTO_KEY).get()

        if (client != null) {
            TempSkillBarWatch.onOut(client, data)
            val sentHeader = OutHeader.getOutHeaderByOp(msg.getHeader())
            if (sentHeader != null) {
                PacketMetrics.INSTANCE.sent(sentHeader.name)
            }
            if (Server.DEBUG && !OutHeader.isSpamHeader(sentHeader)) {
                if (msg is OutPacket && data.size >= 2) {
                    val op = msg.getHeader()
                    log.debug(
                        "[Out]\t| {}, {}/0x{}, {}\t| {}",
                        OutHeader.getOutHeaderByOp(op), op, op, client.logWho,
                        Util.readableByteArray(Arrays.copyOfRange(data, 2, data.size)),
                    )
                } else {
                    log.debug("[Out]\t| $msg")
                }
            }
            val iv = client.sendIV
            val header = frameHeader(iv, data.size, msg.hasExtraSection())

            client.noteSentFrame(header, data, (client as Client).chr != null)
            client.acquireEncoderState()
            try {
                if ((client as Client).chr != null) {
                    MapleCrypto.encInit(Util.toInt(iv), data, false)
                } else if (crypto != null) {
                    crypto.crypt(data, iv)
                }
                client.sendIV = MapleCrypto.getNewIv(iv)
            } finally {
                client.releaseEncodeState()
            }

            bb.writeBytes(header)
            bb.writeBytes(data)
        } else {
            log.debug("[PacketEncoder] | Plain sending $msg")
            bb.writeBytes(data)
        }
        msg.release()
    }

    companion object {
        private val log = LogManager.getRootLogger()

        private const val EXTRA_SECTION_FLAG = 0x80000000.toInt()

        /**
         * The frame header: four bytes, or eight for a long packet and for one with an extra section (flagged in the
         * length). Public + `@JvmStatic` so the Java tests can check the layout on its own.
         */
        @JvmStatic
        fun frameHeader(iv: ByteArray, dataLength: Int, extraSection: Boolean): ByteArray {
            val header = MapleCrypto.getHeader(
                if (extraSection) Packet.MAX_SHORT_PACKET_SIZE.toInt() else dataLength, iv,
            )
            if (dataLength >= Packet.MAX_SHORT_PACKET_SIZE || extraSection) {
                val wide = header.copyOf(header.size + 4)
                val rawSeq = (wide[0].toInt() and 0xFF) + ((wide[1].toInt() and 0xFF) shl 8)
                encodeIntLength(wide, if (extraSection) dataLength or EXTRA_SECTION_FLAG else dataLength, rawSeq)
                return wide
            }
            return header
        }

        private fun encodeIntLength(data: ByteArray, length: Int, rawSeq: Int) {
            val xored = rawSeq xor length
            data[4] = (xored and 0xFF).toByte()
            data[5] = ((xored ushr 8) and 0xFF).toByte()
            data[6] = ((xored ushr 16) and 0xFF).toByte()
            data[7] = ((xored ushr 24) and 0xFF).toByte()
        }
    }
}
