package net.swordie.ms.constants;

import org.junit.Assert;
import org.junit.Test;

public class AkechiRewardsTest {

    @Test
    public void swordCarriesAkechisRewards() {
        Assert.assertEquals(BossConstants.AKECHI, BossLootConstants.lootId(BossConstants.AKECHI_SWORD));
        Assert.assertTrue(BossLootConstants.dropsNewCrystal(BossConstants.AKECHI_SWORD));
        Assert.assertEquals(BossLootConstants.getLootPoolByTemplateId(BossConstants.AKECHI).size(),
                BossLootConstants.getLootPoolByTemplateId(BossConstants.AKECHI_SWORD).size());
    }
}
