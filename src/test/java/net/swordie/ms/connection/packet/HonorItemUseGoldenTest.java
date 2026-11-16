package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class HonorItemUseGoldenTest {
    @Test
    public void honorItemResultReportsTheGain() {
        // 2022 Channel 1.txt 20:26:06.081
        assertBytes("7902 00000000 10270000", WvsContext.honorItemUseResult(10000));
    }
}
