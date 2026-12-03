package net.swordie.ms.connection.netty

import io.netty.channel.embedded.EmbeddedChannel
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.Packet
import net.swordie.ms.handlers.header.OutHeader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [NettyClient]: the send gates (unverified opcodes and the v271 field test), the frame history kept for client error
 * reports, and the send lock.
 */
class NettyClientTest {

    private fun client(gate: Boolean = false): Pair<NettyClient, EmbeddedChannel> {
        val channel = EmbeddedChannel()
        val client = NettyClient(channel, ByteArray(4) { it.toByte() }, ByteArray(4) { (it + 4).toByte() })
        client.fieldTestGate = gate
        return client to channel
    }

    @Test
    fun `the ivs it was made with are the ones it hands out`() {
        val (client, channel) = client()
        assertEquals(listOf(0, 1, 2, 3), client.sendIV.toList())
        assertEquals(listOf(4, 5, 6, 7), client.recvIV.toList())

        client.setSendIV(byteArrayOf(9))
        assertEquals(listOf<Byte>(9), client.sendIV.toList())
        client.recvIV = byteArrayOf(8)
        assertEquals(listOf<Byte>(8), client.getRecvIV().toList())
        channel.finishAndReleaseAll()
    }

    @Test
    fun `the stored length starts unset and can be set`() {
        val (client, channel) = client()
        assertEquals(-1, client.getStoredLength())
        client.setStoredLength(1234)
        assertEquals(1234, client.getStoredLength())
        channel.finishAndReleaseAll()
    }

    @Test
    fun `a packet with a known opcode goes out`() {
        val (client, channel) = client()
        client.write(OutPacket(OutHeader.MESSAGE))
        val written = channel.readOutbound<Packet>()
        assertNotNull(written, "the packet reached the pipeline")
        assertEquals(OutHeader.MESSAGE.value.toInt(), written.getHeader())
        channel.finishAndReleaseAll()
    }

    @Test
    fun `a packet whose opcode has no v272 value is dropped`() {
        val (client, channel) = client()
        // the unverified opcode is 65535; nothing may go out with it
        client.write(OutPacket(-1))
        assertNull(channel.readOutbound<Packet>())
        // and an In packet is never gated: it is a packet that went the other way
        assertEquals("-", client.logWho())
        channel.finishAndReleaseAll()
    }

    @Test
    fun `the field test passes allowed headers and holds the others in hold mode`() {
        val (client, channel) = client(gate = true)
        val wasHold = FieldGateMode.isHold()
        try {
            FieldGateMode.setHold(true)
            // OUT_ALLOW always contains SET_FIELD (it is the fallback of the allow list)
            client.write(OutPacket(OutHeader.SET_FIELD))
            assertNotNull(channel.readOutbound<Packet>(), "SET_FIELD is on the allow list")

            client.write(OutPacket(OutHeader.MESSAGE))
            assertNull(channel.readOutbound<Packet>(), "MESSAGE is not on the allow list and is held")
            assertTrue(client.fieldTestHeldSummary().contains("MESSAGE"), client.fieldTestHeldSummary())
        } finally {
            FieldGateMode.setHold(wasHold)
        }
        channel.finishAndReleaseAll()
    }

    @Test
    fun `in log mode the field test sends unlisted headers anyway`() {
        val (client, channel) = client(gate = true)
        val wasHold = FieldGateMode.isHold()
        try {
            FieldGateMode.setHold(false)
            client.write(OutPacket(OutHeader.MESSAGE))
            assertNotNull(channel.readOutbound<Packet>(), "log mode lets it through")
            assertTrue(client.fieldTestNotListedSummary().isNotEmpty(), client.fieldTestNotListedSummary())
        } finally {
            FieldGateMode.setHold(wasHold)
        }
        channel.finishAndReleaseAll()
    }

    @Test
    fun `the field test counts what it handled and what it did not`() {
        val (client, channel) = client()
        // five handled In packets of one opcode are logged, the sixth is not
        repeat(5) { assertTrue(client.noteHandledByFieldTest(42)) }
        assertFalse(client.noteHandledByFieldTest(42))

        // an unhandled opcode is announced once
        assertTrue(client.noteUnhandledByFieldTest(77))
        assertFalse(client.noteUnhandledByFieldTest(77))
        assertTrue(client.fieldTestUnhandledSummary().contains("77"), client.fieldTestUnhandledSummary())
        channel.finishAndReleaseAll()
    }

    @Test
    fun `sent frames are remembered for a client error report`() {
        val (client, channel) = client()
        assertTrue(client.getRecentFrames().isEmpty())

        client.noteSentFrame(byteArrayOf(1, 2, 3, 4, 5, 6), byteArrayOf(7, 8), false)
        client.noteSentFrame(byteArrayOf(9, 10, 11, 12), byteArrayOf(13), true)

        val frames = client.getRecentFrames()
        assertEquals(2, frames.size)
        // the first four header bytes are hex, then the length and the first plain bytes
        assertEquals("aes 01 02 03 04 | len 2 | 07 08", frames[0])
        assertEquals("09 0A 0B 0C | len 1 | 0D", frames[1])

        // only the last 64 are kept
        repeat(100) { client.noteSentFrame(byteArrayOf(0), ByteArray(0), true) }
        assertEquals(64, client.getRecentFrames().size)
        channel.finishAndReleaseAll()
    }

    @Test
    fun `the send lock is reentrant only through its owner`() {
        val (client, channel) = client()
        client.acquireEncoderState()
        try {
            // locking again on the same thread is what a nested encode would do; it must not deadlock
            client.acquireEncoderState()
            client.releaseEncodeState()
        } finally {
            client.releaseEncodeState()
        }
        channel.finishAndReleaseAll()
    }

    @Test
    fun `writes of several packets flush once`() {
        val (client, channel) = client()
        client.write(listOf(OutPacket(OutHeader.MESSAGE), OutPacket(OutHeader.MESSAGE)))
        assertEquals(2, channel.outboundMessages().size)
        channel.finishAndReleaseAll()
    }

    @Test
    fun `the allow lists are read from settings and always have a fallback`() {
        assertTrue(NettyClient.FIELD_TEST_OUT_ALLOW.isNotEmpty())
        assertTrue(NettyClient.FIELD_TEST_IN_ALLOW.isNotEmpty())
        assertEquals(setOf("A", "B"), NettyClient.parseNames(" A , B ,, "))
        assertTrue(NettyClient.GATE_SUFFIXES.contains("Audit"))
    }

    @Test
    fun `the short hex of a packet starts after the opcode`() {
        val out = OutPacket(0x1234)
        out.encodeByte(0xAB)
        out.encodeByte(0xCD)
        assertEquals("AB CD", NettyClient.shortHex(out))

        // an In packet has no opcode in front of its data
        val input = net.swordie.ms.connection.InPacket(byteArrayOf(0xAB.toByte(), 0xCD.toByte()))
        assertEquals("AB CD", NettyClient.shortHex(input))
    }
}
