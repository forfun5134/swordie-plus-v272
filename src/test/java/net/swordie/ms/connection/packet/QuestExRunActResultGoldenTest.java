package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.netty.NettyClient;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/**
 * QUEST_EX_RUN_ACT_RESULT (Out 375): GMS sends the quest id alone in the field (gms-1111 night 2234 Channel 1.txt
 * 22:42:03.583, quest 16027, 4 bytes, 363 in the 272 logs), and the 272 client reads one int (0x145f5d320), so the
 * field gate lets it through.
 */
public class QuestExRunActResultGoldenTest {

    @Test
    public void matchesGms() {
        assertBytes("7701 9B3E0000", UserLocal.questExRunActResult(16027));
    }

    @Test
    public void fieldGateLetsItThrough() {
        Assert.assertTrue(NettyClient.FIELD_TEST_OUT_ALLOW.contains("QUEST_EX_RUN_ACT_RESULT"));
    }
}
