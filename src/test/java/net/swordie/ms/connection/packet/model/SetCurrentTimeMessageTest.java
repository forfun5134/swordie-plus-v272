package net.swordie.ms.connection.packet.model;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.util.FileTime;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

/**
 * MESSAGE type 50, which the Surprise Mission sends when it starts. The 272.3 client (0x145fde480 case 0x32 ->
 * 0x145ffae00) reads a byte (0 one string, 1 two strings, 2 one string) and then the string(s). Without the byte it
 * read the string's length from one byte and disconnected (error 38: CLIENT_ERROR "32 00 00", Ranheim Defense).
 */
public class SetCurrentTimeMessageTest {

    @Test
    public void itCarriesTheKindByteBeforeTheString() {
        OutPacket out = WvsContext.message(MessagePacket.setCurrentTime(FileTime.currentTime()));
        String hex = PacketBytes.hex(out);
        // after the opcode: type 50, kind 0, an empty string (length 0)
        assertTrue(hex, hex.endsWith("32 00 00 00"));
    }
}
