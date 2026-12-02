package net.swordie.ms.connection

import net.swordie.ms.handlers.header.OutHeader
import net.swordie.ms.util.FileTime
import net.swordie.ms.util.Position
import net.swordie.ms.util.Rect
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The encode/decode pairs of [OutPacket] and [InPacket], the two classes every handler and every packet builder
 * goes through.
 */
class PacketCodecTest {

    @Test
    fun `primitives round trip`() {
        val out = OutPacket()
        out.encodeByte(-7)
        out.encodeShort(-30000)
        out.encodeInt(-123456789)
        out.encodeLong(-1234567890123456789L)
        out.encodeDouble(-1.5)
        out.encodeByte(true)

        val input = InPacket(out.getData())
        assertEquals((-7).toByte(), input.decodeByte())
        assertEquals((-30000).toShort(), input.decodeShort())
        assertEquals(-123456789, input.decodeInt())
        assertEquals(-1234567890123456789L, input.decodeLong())
        assertEquals(-1.5, input.decodeDouble())
        assertEquals(1, input.decodeByte().toInt())
        assertEquals(0, input.getUnreadAmount())
    }

    @Test
    fun `integers are little endian and the BE variants are not`() {
        val out = OutPacket()
        out.encodeInt(0x01020304)
        out.encodeIntBE(0x01020304)
        out.encodeShort(0x0102.toShort())
        out.encodeShortBE(0x0102.toShort())
        assertContentEquals(
            byteArrayOf(4, 3, 2, 1, 1, 2, 3, 4, 2, 1, 1, 2),
            out.getData(),
        )
    }

    @Test
    fun `strings carry a short length and the client code page`() {
        val out = OutPacket()
        out.encodeString("Maple")
        out.encodeString(null)
        out.encodeFixedString("abc", 5)

        val input = InPacket(out.getData())
        assertEquals("Maple", input.decodeString())
        assertEquals("", input.decodeString())
        assertEquals("abc", input.decodeString(3))
        assertEquals(0, input.decodeByte().toInt())
        assertEquals(0, input.decodeByte().toInt())
        assertEquals(0, input.getUnreadAmount())
    }

    @Test
    fun `padded strings fill their field`() {
        val out = OutPacket()
        out.encodeString("ab", 6)
        assertEquals(6, out.size)
        assertEquals("ab\u0000\u0000\u0000\u0000", InPacket(out.getData()).decodeString(6))
    }

    @Test
    fun `compact ints round trip at the edges`() {
        for (value in listOf(0, 1, -1, 63, 64, -64, -65, 300, Int.MAX_VALUE, Int.MIN_VALUE)) {
            val out = OutPacket()
            out.encodeCompactInt(value)
            val input = InPacket(out.getData())
            assertEquals(value, input.decodeCompactInt(), "value $value")
            assertEquals(0, input.getUnreadAmount(), "value $value")
        }
    }

    @Test
    fun `compact int stops at the end and at five bytes`() {
        val open = InPacket(byteArrayOf(0xFF.toByte(), 0xFF.toByte()))
        open.decodeCompactInt()
        assertEquals(0, open.getUnreadAmount())

        val endless = InPacket(ByteArray(64) { 0xFF.toByte() })
        endless.decodeCompactInt()
        assertEquals(59, endless.getUnreadAmount())
        assertEquals(0, InPacket(ByteArray(0)).decodeCompactInt())
    }

    @Test
    fun `positions and rects round trip`() {
        val position = Position(-3, 12)
        val wide = Position(70000, -70000)
        val shortRect = Rect(-1, -2, 3, 4)
        val intRect = Rect(100000, -100000, 200000, -200000)

        val out = OutPacket()
        out.encodePosition(position)
        out.encodePosition(null)
        out.encodePositionInt(wide)
        out.encodeRectShort(shortRect)
        out.encodeRectInt(intRect)

        val input = InPacket(out.getData())
        assertEquals(position, input.decodePosition())
        assertEquals(Position(0, 0), input.decodePosition())
        assertEquals(wide, input.decodePositionInt())

        val readShort = input.decodeShortRect()
        assertEquals(listOf(-1, -2, 3, 4), listOf(readShort.left, readShort.top, readShort.right, readShort.bottom))

        val readInt = input.decodeIntRect()
        assertEquals(
            listOf(100000, -100000, 200000, -200000),
            listOf(readInt.left, readInt.top, readInt.right, readInt.bottom),
        )
    }

    @Test
    fun `file times round trip`() {
        val out = OutPacket()
        out.encodeFT(FileTime.fromEpochMillis(1_700_000_000_000L))
        out.encodeFT(null as FileTime?)
        assertEquals(16, out.size)
        val input = InPacket(out.getData())
        val read = input.decodeFT().toMillis()
        assertTrue(kotlin.math.abs(read - 1_700_000_000_000L) <= 3_600_000L, "read back as $read")
        assertEquals(0L, input.decodeFT().toLong())
    }

    @Test
    fun `the opcode is the first two bytes and the header lookup finds it`() {
        val header = OutHeader.MESSAGE
        val out = OutPacket(header)
        assertEquals(header.value.toInt(), out.getHeader())
        assertEquals(header.name, out.headerName)
        assertEquals(2, out.size)

        // made from a number, there is no header name to log
        assertNull(OutPacket(header.value).headerName)
        assertEquals(header.value.toInt(), InPacket(out.getData()).getHeader())
    }

    @Test
    fun `the header survives appending and setData`() {
        val out = OutPacket(7)
        out.encodeInt(0x11223344)
        assertEquals(7, out.getHeader())
        assertEquals(6, out.getLength())

        val written = out.getData()
        val copied = OutPacket(written)
        assertEquals(7, copied.getHeader())
        assertContentEquals(written, copied.data)

        val empty = OutPacket()
        empty.setData(written)
        assertContentEquals(written, empty.data)
    }

    @Test
    fun `the buffer grows past its initial size`() {
        val out = OutPacket(1)
        val payload = ByteArray(1000) { (it and 0xFF).toByte() }
        out.encodeArr(payload)
        assertEquals(1002, out.size)
        assertContentEquals(byteArrayOf(1, 0), out.getData().copyOf(2))
        assertContentEquals(payload, out.getData().copyOfRange(2, 1002))
    }

    @Test
    fun `reads past the end throw`() {
        assertThrowsIndexOutOfBounds {
            val input = InPacket(byteArrayOf(1))
            input.decodeInt()
        }
        assertThrowsIndexOutOfBounds {
            InPacket(ByteArray(0)).decodeArr(-1)
        }
        assertThrowsIndexOutOfBounds {
            InPacket(ByteArray(0)).decodeArr(1_000_000)
        }
        assertThrowsIndexOutOfBounds {
            // the length says more than the packet holds
            InPacket(byteArrayOf(0xFF.toByte(), 0x7F)).decodeString()
        }
    }

    @Test
    fun `peeks do not move the read position`() {
        val out = OutPacket()
        out.encodeInt(11)
        out.encodeShort(22)
        out.encodeInt(33)
        val input = InPacket(out.getData())

        assertEquals(22, input.peekUShort(4))
        assertEquals(11, input.peekInt(0))
        assertEquals(33, input.peekLastInt())
        assertEquals(-1, input.peekUShort(-1))
        assertEquals(-1, input.peekUShort(1000))
        assertEquals(0, input.peekInt(1000))
        assertEquals(10, input.getUnreadAmount())

        input.skip(10)
        assertEquals(0, input.peekLastInt())
    }

    @Test
    fun `a clone reads the same bytes again`() {
        val out = OutPacket()
        out.encodeInt(5)
        out.encodeInt(6)
        val input = InPacket(out.getData())
        input.decodeInt()

        val copy = input.clone()
        assertEquals(6, copy.decodeInt())
        // the copy has what was left when it was made, and reading it does not touch the original
        assertEquals(0, copy.getUnreadAmount())
        assertEquals(4, input.getUnreadAmount())
        assertEquals(6, input.decodeInt())
    }

    @Test
    fun `the data of a packet is a copy and the length is the whole frame`() {
        val out = OutPacket()
        out.encodeInt(1)
        val before = out.getData()
        val bytes = out.getData()
        bytes[0] = 99
        assertContentEquals(before, out.getData(), "getData must not hand out the live buffer")
        assertEquals(4, out.getLength())
        assertEquals(4, out.size())

        val input = InPacket(out.getData())
        assertEquals(4, input.getLength())
        assertEquals(4, input.getData().size)
        input.decodeInt()
        assertEquals(4, input.getData().size, "getData is the whole frame, not what is left")
        assertEquals(0, input.getUnreadAmount())
    }

    @Test
    fun `the shape records one token per field`() {
        val out = OutPacket(5).recordShape()
        out.encodeByte(1)
        out.encodeInt(2)
        out.encodeString("ab")
        out.encodePosition(Position(3, 4))
        out.encodeLong(5L)
        out.encodeArr(ByteArray(3))
        out.encodeDouble(1.5)
        out.encodeString("xy", 13)
        out.encodeCompactInt(300)
        out.encodeByte(true)
        assertEquals("14S228A3;dA13;c1", out.takeShape())
        assertNull(out.takeShape())

        // nothing is recorded unless it was asked for
        val plain = OutPacket(5)
        plain.encodeInt(1)
        assertNull(plain.takeShape())
    }

    @Test
    fun `the extra section is written with its length and flagged`() {
        val out = OutPacket(9)
        assertFalse(out.hasExtraSection())
        out.encodeExtraSection { extra ->
            assertEquals(out, extra, "the body writes into the packet itself")
            extra.encodeByte(0)
        }
        assertTrue(out.hasExtraSection())
        // opcode, the one byte body, then the length of that body as an int
        assertEquals(7, out.size)
        assertContentEquals(byteArrayOf(9, 0, 0, 0, 1, 0, 0), out.getData())

        val copy = out.clone()
        assertTrue(copy.hasExtraSection(), "a clone keeps the frame flag")
    }

    @Test
    fun `an encrypted buffer comes back out`() {
        val payload = byteArrayOf(1, 2, 3, 4, 5, 6, 7)
        val out = OutPacket()
        val key = 0x12345678
        out.encodeSecureBuffer(key, payload)

        val input = InPacket(out.getData())
        assertContentEquals(payload, input.decodeEncryptedData())
        assertEquals(0, input.getUnreadAmount())
    }

    @Test
    fun `random keys and buffers still decode`() {
        repeat(200) {
            val payload = ByteArray(it % 13) { index -> (it * 31 + index).toByte() }
            val out = OutPacket()
            out.encodeEncryptedBuffer(payload)
            assertContentEquals(payload, InPacket(out.getData()).decodeEncryptedData())
        }
    }

    @Test
    fun `loopback and actor notes are carried, not encoded`() {
        val out = OutPacket(3)
        assertFalse(out.isLoopback())
        out.setLoopback(true)
        assertTrue(out.isLoopback())

        val input = InPacket()
        assertFalse(input.isLoopback())
        input.setLoopback(true)
        assertTrue(input.isLoopback())
        assertEquals(3, out.getHeader())
    }

    private fun assertThrowsIndexOutOfBounds(body: () -> Unit) {
        try {
            body()
        } catch (expected: IndexOutOfBoundsException) {
            return
        }
        throw AssertionError("expected an IndexOutOfBoundsException")
    }
}
