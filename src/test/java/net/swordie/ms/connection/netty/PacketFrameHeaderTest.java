package net.swordie.ms.connection.netty;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.packet.PacketBytes;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The frame header the client reads in its receive function (0x140e398c8 to 0x140e39920). */
public class PacketFrameHeaderTest {
    private static final byte[] IV = {1, 2, 3, 4};
    private static final int EXTRA_SECTION_FLAG = 0x80000000;

    private static int le16(byte[] b, int at) {
        return (b[at] & 0xFF) | ((b[at + 1] & 0xFF) << 8);
    }

    private static int le32(byte[] b, int at) {
        return le16(b, at) | (le16(b, at + 2) << 16);
    }

    @Test
    public void shortPacketHasFourByteHeader() {
        byte[] header = PacketEncoder.frameHeader(IV, 51, false);
        assertEquals(4, header.length);
        assertEquals(51, le16(header, 0) ^ le16(header, 2));
    }

    @Test
    public void packetWithExtraSectionIsWideAndFlagged() {
        byte[] header = PacketEncoder.frameHeader(IV, 51, true);
        int seq = le16(header, 0);
        assertEquals(8, header.length);
        assertEquals(Packet.MAX_SHORT_PACKET_SIZE, seq ^ le16(header, 2));
        assertEquals(51 | EXTRA_SECTION_FLAG, le32(header, 4) ^ seq);
    }

    @Test
    public void longPacketIsWideWithoutTheFlag() {
        byte[] header = PacketEncoder.frameHeader(IV, 70000, false);
        assertEquals(8, header.length);
        assertEquals(70000, le32(header, 4) ^ le16(header, 0));
    }

    @Test
    public void extraSectionEndsWithItsLength() {
        OutPacket packet = new OutPacket(1);
        packet.encodeInt(7);
        packet.encodeExtraSection(extra -> {
            extra.encodeByte(0);
            extra.encodeShort(0);
        });
        assertTrue(packet.hasExtraSection());
        assertTrue(((Packet) packet.clone()).hasExtraSection());
        assertEquals("01 00 07 00 00 00 00 00 00 03 00 00 00", PacketBytes.hex(packet));
        assertFalse(new OutPacket(1).hasExtraSection());
    }
}
