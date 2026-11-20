package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class GuidedArrowCreateGoldenTest {
    private static final int OWNER = 0x0028B7B3;
    private static final int KEY = 2;

    @Test
    public void arrowAtMapEntry() {
        ForceAtomInfo info = new ForceAtomInfo(KEY, 1, 42, 3, 90, 840, 0, 0, 0, new Position());
        assertBytes("5D03 B3B72800 02000000 01 00000000 01000000 2A000000 03000000 2F000000 82FFFFFF 00000000"
                + " 00000000 00000000 00000000 00000000",
                FieldPacket.guidedArrowCreate(OWNER, KEY, info, new Position(47, -126)));
    }
}
