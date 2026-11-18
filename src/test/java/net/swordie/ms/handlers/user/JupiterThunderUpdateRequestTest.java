package net.swordie.ms.handlers.user;

import net.swordie.ms.connection.InPacket;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Bytes from console-20261117-130646.log line 38008 (v272 client, 36 bytes plus the trailing -1). */
public class JupiterThunderUpdateRequestTest {

    private static InPacket fromHex(String hex) {
        var parts = hex.split(" ");
        var data = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            data[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return new InPacket(data);
    }

    @Test
    public void goldenRequestReadsAllNineInts() {
        var in = fromHex("01 00 00 00 E8 03 00 00 20 01 00 00 66 D6 D7 17 03 00 00 00 14 E7 3C 13 3C 00 00 00 3C 00 00 00 3C 00 00 00 FF FF FF FF");
        var request = JupiterThunderUpdateRequest.decode(in);
        assertEquals(1, request.index);
        assertEquals(1000, request.objectId);
        assertEquals(0x120, request.ownerId);
        assertEquals(400021094, request.skillId);
        assertEquals(3, request.state);
        assertEquals(0x133CE714, request.curTime);
        assertEquals(60, request.w);
        assertEquals(60, request.y);
        assertEquals(60, request.z);
        assertEquals(4, in.getUnreadAmount());
    }
}
