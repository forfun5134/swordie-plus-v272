package net.swordie.ms.client;

import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class CharacterSwitchPacketTest {
    private static final int TARGET = 0x0012D687;

    @Test
    public void anAcceptedSwitchNamesTheTargetAndItsTagAsTheClientReadsIt() {
        byte[] expected = {0x7A, 0x02, 0x00, (byte) 0x87, (byte) 0xD6, 0x12, 0x00, 0x01, 0x01, 0x00, 0x2E};
        assertArrayEquals(expected, CharacterSwitch.accepted(TARGET).getData());
    }

    @Test
    public void theCookieIsFollowedByTheTargetAndItsTag() {
        String cookie = "Ab-_0123456789";
        ByteBuffer body = body(CharacterSwitch.reloginCookie(cookie, TARGET));
        assertEquals(360, Short.toUnsignedInt(body.getShort()));
        assertEquals(cookie, string(body));
        assertEquals(TARGET, body.getInt());
        assertEquals(".", string(body));
        assertEquals(0, body.remaining());
    }

    @Test
    public void aCookieWithoutTargetEndsAfterTheZero() {
        ByteBuffer body = body(CharacterSwitch.reloginCookie("xyz", 0));
        body.getShort();
        assertEquals("xyz", string(body));
        assertEquals(0, body.getInt());
        assertEquals(0, body.remaining());
    }

    private static ByteBuffer body(OutPacket packet) {
        return ByteBuffer.wrap(packet.getData()).order(ByteOrder.LITTLE_ENDIAN);
    }

    private static String string(ByteBuffer buffer) {
        byte[] bytes = new byte[buffer.getShort()];
        buffer.get(bytes);
        return new String(bytes, StandardCharsets.US_ASCII);
    }
}
