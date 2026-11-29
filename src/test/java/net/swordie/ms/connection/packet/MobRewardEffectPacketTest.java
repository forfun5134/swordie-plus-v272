package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** MOB_REWARD_EFFECT as the 272 client reads it (0x1438ef270: 4 template, 1 by template, 4 x, 4 y). */
public class MobRewardEffectPacketTest {
    private static final int MOB = 8880000;

    @Test
    public void theBurstNamesTheTemplateAndWhereItDied() {
        assertBytes("D903 807F8700 01 F4FFFFFF 2E010000", FieldPacket.mobRewardEffect(MOB, new Position(-12, 302)));
    }
}
