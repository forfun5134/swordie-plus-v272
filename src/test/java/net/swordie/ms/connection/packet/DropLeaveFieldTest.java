package net.swordie.ms.connection.packet;

import net.swordie.ms.enums.DropLeaveType;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class DropLeaveFieldTest {
    private static final int GMS_V272_CHARACTER = 13038413;

    /** v272 client 0x1437b37d0: byte type, int drop; type 2 then reads int, short, short (0x1437b39e5 - 0x1437b3a22). */
    @Test
    public void pickUpByCharacterFollowsTheV272ClientOrder() {
        assertBytes("7D07 02 39300000 15CD5B07 6901 C4FF",
                DropPool.dropLeaveField(12345, 123456789, new Position(361, -60)));
    }

    /** Types 3 and 5 read one int (0x1437b39b9), type 4 one int (0x1437b3978); type 5's case reads the pet (0x1437b5a68). */
    @Test
    public void otherLeaveTypesKeepTheirV271Order() {
        assertBytes("7D07 05 39300000 15CD5B07 01000000",
                DropPool.dropLeaveField(DropLeaveType.PetPickup, 123456789, 12345, (short) 0, 1, 0));
        assertBytes("7D07 04 39300000 00000000", DropPool.dropExplodeField(12345));
        assertBytes("7D07 00 39300000",
                DropPool.dropLeaveField(DropLeaveType.Fade, 0, 12345, (short) 0, 0, 0));
    }

    /** GMS v272: the two shorts are where the server has the picking character (a point of its last sent moves). */
    @Test
    public void pickUpByCharacterMatchesGmsV272() {
        assertBytes("7D07 02 66FB0000 4DF3C600 4401 92FF",
                DropPool.dropLeaveField(64358, GMS_V272_CHARACTER, new Position(324, -110)));
    }

    @Test
    public void petPickUpAndFadeMatchGmsV272() {
        assertBytes("7D07 05 00430000 4DF3C600 00000000",
                DropPool.dropLeaveField(DropLeaveType.PetPickup, GMS_V272_CHARACTER, 17152, (short) 0, 0, 0));
        assertBytes("7D07 00 75520000", DropPool.dropLeaveField(DropLeaveType.Fade, 0, 21109, (short) 0, 0, 0));
    }
}
