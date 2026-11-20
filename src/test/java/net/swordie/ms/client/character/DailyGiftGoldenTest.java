package net.swordie.ms.client.character;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class DailyGiftGoldenTest {

    @Test
    public void aReceivedGiftShowsTheGivenMessage() {
        assertBytes("F30A" + "02" + "00000000" + "E9622500", DailyGiftModule.init(null, 2, 2450153));
    }
}
