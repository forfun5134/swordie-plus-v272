package net.swordie.ms.client.jobs.nova;

import net.swordie.ms.constants.JobConstants.JobEnum;
import org.junit.Assert;
import org.junit.Test;

/** Which Soul Ring the login repair wants for an Angelic Buster's job and worn secondary (quests 25825-25827). */
public class AngelicBusterSoulRingTest {

    private static final int OTHER_SECONDARY = 1352000;
    private static final int RING_2 = 1352602;
    private static final int RING_3 = 1352603;
    private static final int RING_4 = 1352604;

    private static int wanted(JobEnum job, int worn) {
        return AngelicBuster.soulRingToWear(job.getJobId(), worn);
    }

    @Test
    public void firstJobKeepsThePinkRing() {
        Assert.assertEquals(0, wanted(JobEnum.ANGELIC_BUSTER_1, AngelicBuster.PINK_SOUL_RING));
    }

    @Test
    public void pinkRingBecomesTheRingOfTheJobsTier() {
        Assert.assertEquals(RING_2, wanted(JobEnum.ANGELIC_BUSTER_2, AngelicBuster.PINK_SOUL_RING));
        Assert.assertEquals(RING_3, wanted(JobEnum.ANGELIC_BUSTER_3, AngelicBuster.PINK_SOUL_RING));
        Assert.assertEquals(RING_4, wanted(JobEnum.ANGELIC_BUSTER_4, AngelicBuster.PINK_SOUL_RING));
    }

    @Test
    public void aLowerTierRingCatchesUp() {
        Assert.assertEquals(RING_4, wanted(JobEnum.ANGELIC_BUSTER_4, RING_2));
        Assert.assertEquals(RING_4, wanted(JobEnum.ANGELIC_BUSTER_4, RING_3));
        Assert.assertEquals(RING_3, wanted(JobEnum.ANGELIC_BUSTER_3, RING_2));
    }

    @Test
    public void theRightOrAHigherRingStays() {
        Assert.assertEquals(0, wanted(JobEnum.ANGELIC_BUSTER_4, RING_4));
        Assert.assertEquals(0, wanted(JobEnum.ANGELIC_BUSTER_2, RING_2));
        Assert.assertEquals(0, wanted(JobEnum.ANGELIC_BUSTER_2, RING_4));
    }

    @Test
    public void anotherSecondaryIsNeverTouched() {
        Assert.assertEquals(0, wanted(JobEnum.ANGELIC_BUSTER_4, OTHER_SECONDARY));
        Assert.assertEquals(0, wanted(JobEnum.ANGELIC_BUSTER_4, 0));
    }

    @Test
    public void otherClassesAreNeverTouched() {
        Assert.assertEquals(0, AngelicBuster.soulRingToWear(JobEnum.HERO.getJobId(), AngelicBuster.PINK_SOUL_RING));
    }
}
