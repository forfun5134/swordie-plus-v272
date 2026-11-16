package net.swordie.ms.connection.packet;

import net.swordie.ms.util.FileTime;
import org.junit.Assert;
import org.junit.Test;

public class ActorPacketTest {

    @Test
    public void clockSyncIsTheTwentyTwoBytesTheClientGetsEveryFewSeconds() {
        String hex = PacketBytes.hex(ActorPacket.clockSync(Double.longBitsToDouble(0x412A76A74BDBC8E9L),
                FileTime.currentTime())).replace(" ", "");
        Assert.assertEquals(2 * (2 + 22), hex.length());
        Assert.assertTrue(hex, hex.startsWith("2F02B3247D3F0100E9C8DB4BA7762A41"));
    }
}
