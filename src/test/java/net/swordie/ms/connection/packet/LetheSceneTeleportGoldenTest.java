package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class LetheSceneTeleportGoldenTest {
    private static final int GMS_CHARACTER_ID = 0x00C7BB89;

    @Test
    public void towerScenePositionsMatchGms() {
        // Nov 13 2022 Channel 1: 20:26:38.325, 20:27:52.535, 20:28:34.836.
        assertBytes("F104 0003 89BBC700 38FFAA00 0000000000",
                FieldPacket.sceneTeleport(GMS_CHARACTER_ID, new Position(-200, 170)));
        assertBytes("F104 0003 89BBC700 EDFE89FE 0000000000",
                FieldPacket.sceneTeleport(GMS_CHARACTER_ID, new Position(-275, -375)));
        assertBytes("F104 0003 89BBC700 56FF5A00 0000000000",
                FieldPacket.sceneTeleport(GMS_CHARACTER_ID, new Position(-170, 90)));
    }
}
