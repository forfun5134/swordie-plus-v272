package net.swordie.ms.life.mob;

import org.junit.Assert;
import org.junit.Test;

public class V272MobStatBitsTest {

    /**
     * v272 reader 0x140e04a90 against 0x140d5f7e0: the n/r/t block runs over bits 11 to 105 (was 11 to 104), the new
     * stat is bit 94 (its struct slot 0x560; the old bits 94 to 104 keep their slots under 95 to 105).
     */
    @Test
    public void bitsFromNinetyFourOnMovedUpByOneInTheV272Client() {
        Assert.assertEquals(90, V271MobStat.bit(MobStat.Panic));
        Assert.assertEquals(93, V271MobStat.bit(MobStat.ChangeMobAction));
        Assert.assertEquals(98, V271MobStat.bit(MobStat.TimeBomb));
        Assert.assertEquals(100, V271MobStat.bit(MobStat.Invincible));
        Assert.assertEquals(101, V271MobStat.bit(MobStat.Explosion));
        Assert.assertEquals(106, V271MobStat.bit(MobStat.BurnedInfo));
        Assert.assertEquals(128, V271MobStat.bit(MobStat.NewBurnedInfo));
    }
}
