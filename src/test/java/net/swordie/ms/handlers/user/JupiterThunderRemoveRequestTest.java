package net.swordie.ms.handlers.user;

import net.swordie.ms.connection.InPacket;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Bytes from console-20261117-130646.log line 38051 (v272 client, 24 bytes with the trailing -1). */
public class JupiterThunderRemoveRequestTest {

    private static final int JUPITER_THUNDER_OBJECT_ID = 1000;
    private static final int OWNER_ID = 0x120;
    private static final int JUPITER_THUNDER_SKILL = 400021094;

    private static InPacket fromHex(String hex) {
        var parts = hex.split(" ");
        var data = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            data[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return new InPacket(data);
    }

    @Test
    public void goldenRequestReadsObjectOwnerAndSkill() {
        var in = fromHex("01 00 00 00 E8 03 00 00 20 01 00 00 66 D6 D7 17 71 48 0F 00 FF FF FF FF");
        var request = JupiterThunderRemoveRequest.decode(in);
        assertEquals(1, request.index);
        assertEquals(JUPITER_THUNDER_OBJECT_ID, request.objectId);
        assertEquals(OWNER_ID, request.ownerId);
        assertEquals(JUPITER_THUNDER_SKILL, request.skillId);
        assertEquals(0xF4871, request.mobObjectId);
        assertEquals(4, in.getUnreadAmount());
    }
}
