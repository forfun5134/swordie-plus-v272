package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class NpcResetSpecialActionGoldenTest {
    @Test
    public void reset() {
        assertBytes("6C07 6D2BD213", NpcPool.npcResetSpecialAction(0x13D22B6D));
    }
}
