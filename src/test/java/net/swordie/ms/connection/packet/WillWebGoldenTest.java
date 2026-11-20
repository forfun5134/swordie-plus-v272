package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.WillFieldPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.boss.will.NarrowWebType;
import net.swordie.ms.life.mob.boss.will.WillModule;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Will's phase 3 webs and Moonlight meter, as GMS sends them. */
public class WillWebGoldenTest {

    @Test
    public void webAdded() {
        assertBytes("9E08 03000000 23000000 00000000 89020000 F0000000 64000000 64000000",
                WillFieldPacket.web(WillModule.newNarrowWeb(35), NarrowWebType.Add));
        assertBytes("9E08 03000000 01000000 01000000 43FDFFFF B6000000 A0000000 A0000000",
                WillFieldPacket.web(WillModule.newNarrowWeb(1), NarrowWebType.Add));
        assertBytes("9E08 03000000 00000000 02000000 55FDFFFF 8B010000 0E010000 0E010000",
                WillFieldPacket.web(WillModule.newNarrowWeb(0), NarrowWebType.Add));
    }

    @Test
    public void webRemoved() {
        assertBytes("9E08 04000000 23000000", WillFieldPacket.web(WillModule.newNarrowWeb(35), NarrowWebType.Remove));
        assertBytes("9E08 04000000 0A000000", WillFieldPacket.web(WillModule.newNarrowWeb(10), NarrowWebType.Remove));
    }

    @Test
    public void webTableHoldsEveryGmsWeb() {
        Assert.assertEquals(57, WillModule.narrowWebCount());
        Assert.assertEquals(35, BossConstants.WILL_WEB_START_COUNT);
    }

    @Test
    public void moonlightMeterAndCost() {
        assertBytes("9B08 4B000000", WillFieldPacket.moonlightStatus(75));
        assertBytes("9C08 88130000", WillFieldPacket.moonlightCooldown(5000));
        Assert.assertEquals(45, BossConstants.willMoonlightCost(1));
        Assert.assertEquals(40, BossConstants.willMoonlightCost(2));
        Assert.assertEquals(25, BossConstants.willMoonlightCost(3));
        Assert.assertEquals(0, BossConstants.willMoonlightCooldownMs(1));
        Assert.assertEquals(7000, BossConstants.willMoonlightCooldownMs(2));
        Assert.assertEquals(5000, BossConstants.willMoonlightCooldownMs(3));
    }
}
