package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/** Quanah World's character list as GMS v272 sent it (friend v272 logs b, gms-1112-v272-friend1112b Login Quanah World.txt, SELECT_WORLD_RESULT 21:44:31.125). */
public class QuanahWorldGoldenTest {

    @Test
    public void worldTypes() {
        OutPacket out = new OutPacket();
        Login.worldSelectType(null, true).encode(out);
        assertBytes("09000000" + "09000000" + "08000000", out);
    }

    @Test
    public void oneCharacterSlot() {
        OutPacket out = new OutPacket();
        Login.encodeCharacterSlots(out, 1);
        assertBytes("00" + "01000000" + "00000000" + "01" + "01" + "01000000" + "00000000" + "FFFFFFFF", out);
    }

    @Test
    public void aLeapIntoAFullQuanahAddsASlot() {
        assertEquals(1, Login.leapWorldSlots(0));
        assertEquals(1, Login.leapWorldSlots(1));
        assertEquals(2, Login.leapWorldSlots(2));
    }
}
