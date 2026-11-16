package net.swordie.ms.world.field.instance.instancehelper.boss;

import org.junit.Assert;
import org.junit.Test;

/** Bellona's helper without a running instance: it takes the first difficulty (Easy) of boss-bellona.tsv. */
public class BellonaInstanceHelperTest {

    private static final int EASY = 0, NORMAL = 1;

    @Test
    public void theStagesAreTheTwoFightMapsThenTheRewardMap() {
        BellonaData.Mode easy = BellonaData.modes().get(EASY);
        BellonaInstanceHelper helper = new BellonaInstanceHelper();
        StagedBossHelper.Stage[] stages = helper.stages();
        Assert.assertEquals(2, stages.length);
        Assert.assertEquals(easy.fight1(), stages[0].fieldId());
        Assert.assertEquals(easy.fight2(), stages[1].fieldId());
        Assert.assertEquals(BellonaData.fieldSet().mob(BellonaData.MOB_PHASE1, EASY), stages[0].holderId());
        Assert.assertEquals(BellonaData.fieldSet().mob(BellonaData.MOB_PHASE2, EASY), stages[1].holderId());
        Assert.assertEquals(easy.reward(), helper.rewardFieldId());
        Assert.assertTrue(helper.isRewardField(easy.reward()));
        Assert.assertEquals(BellonaData.fieldSet().mob(BellonaData.MOB_REWARD, EASY), helper.chestId());
    }

    @Test
    public void itUsesItsOwnDifficultysMapsOnly() {
        BellonaData.Mode easy = BellonaData.modes().get(EASY);
        BellonaInstanceHelper helper = new BellonaInstanceHelper();
        for (int field : new int[]{easy.waitingRoom(), easy.intro1(), easy.fight1(), easy.intro2(), easy.fight2(),
                easy.reward()}) {
            Assert.assertTrue(helper.usesField(field));
        }
        Assert.assertFalse(helper.usesField(BellonaData.modes().get(NORMAL).fight1()));
    }

    @Test
    public void aDeathCostsOneOfTheDatasDeathCount() {
        BellonaInstanceHelper helper = new BellonaInstanceHelper();
        Assert.assertEquals(StagedBossHelper.Gauge.PER_PLAYER, helper.gauge());
        Assert.assertArrayEquals(new int[]{1}, helper.gaugeCost());
        Assert.assertEquals(BellonaData.fieldSet().deathCount(EASY), helper.gaugeMax());
    }
}
