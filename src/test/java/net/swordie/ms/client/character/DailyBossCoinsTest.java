package net.swordie.ms.client.character;

import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.enums.BossCooldown;
import org.junit.Assert;
import org.junit.Test;

/** Cygnus (Normal), Hilla (Hard) and Pink Bean (Chaos) are daily bosses but keep their weekly Swordie Coins. */
public class DailyBossCoinsTest {

    @Test
    public void theThreeDailyBossesStillPayTwoCoinsAWeek() {
        for (int mob : new int[]{8850011, 8870100, BossConstants.CHAOS_PINK_BEAN_P2}) {
            SwordieCoinRewards.BossPay pay = SwordieCoinRewards.bossPay(mob);
            Assert.assertNotNull(mob + "", pay);
            Assert.assertEquals(2, pay.coins());
            Assert.assertEquals(BossCooldown.Limit.WEEKLY, pay.limit());
        }
    }

    @Test
    public void otherDailyBossesPayNoCoinsAndWeeklyOnesKeepTheirTier() {
        Assert.assertNull(SwordieCoinRewards.bossPay(8880002));
        Assert.assertEquals(2, SwordieCoinRewards.bossPay(8800102).coins());
    }
}
