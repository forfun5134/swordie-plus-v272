package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.ReservedDeletion;
import net.swordie.ms.connection.OutPacket;
import org.junit.Assert;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Deferred character deletion, as GMS v272 sent it (night 2233 Login DELETE_CHARACTER at 22:33:25.028, a Challenger World). */
public class ReservedDeleteGoldenTest {
    private static final int CHAR_ID = 0x00C712AE;
    private static final long NOW_MS = 1794465205500L;
    private static final long RESERVED_MS = 1794465205503L;

    @Test
    public void reservedDeleteResult() {
        // 22:33:25.501 RESERVED_DELETE_CHARACTER_RESULT, 21 bytes
        assertBytes("1C00" + "AE12C700" + "00" + "C0B399B86F72DD01" + "F0289AB86F72DD01",
                Login.reservedDeleteCharacterResult(CHAR_ID, NOW_MS, RESERVED_MS));
    }

    @Test
    public void waitingListEntry() {
        // 0048 Login 00:48:36.295 SELECT_WORLD_RESULT: one waiting character, its reservation time
        OutPacket out = new OutPacket();
        Login.encodeWaitingForDeletion(out, Map.of(0x00C712AE, RESERVED_MS));
        assertBytes("01000000" + "AE12C700" + "F0289AB86F72DD01", out);
        OutPacket none = new OutPacket();
        Login.encodeWaitingForDeletion(none, Map.of());
        assertBytes("00000000", none);
    }

    @Test
    public void fileTimeIsUtc() {
        Assert.assertEquals(134389388055030000L, ReservedDeletion.toFileTime(RESERVED_MS));
    }
}
