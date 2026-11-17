package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.jobs.sengoku.Kanna;
import org.junit.Assert;
import org.junit.Test;

/** Final Blow's invincibility lasts its 4 s (Skill.wz ndTime 4000 ms) and Double Down halves its cooldown only on a rolled 1. */
public class KannaFinalBlowDoubleDownTest {
    private static final int FINAL_BLOW_SECONDS = 4;

    @Test
    public void finalBlowInvincibilityIsFourSeconds() {
        Option o = Kanna.finalBlowInvincibility(Kanna.HAKUMENKONMOU_FINAL_BLOW);
        Assert.assertEquals(FINAL_BLOW_SECONDS, o.tOption);
        Assert.assertEquals(Kanna.HAKUMENKONMOU_FINAL_BLOW, o.rOption);
    }

    @Test
    public void noLoadedDiceKeepsFullCooldownOnOtherFaces() {
        Assert.assertFalse(Job.doubleDownHalvesCooldown(5, 3, Job.NO_THIRD_DIE));
        Assert.assertFalse(Job.doubleDownHalvesCooldown(5, 0, Job.NO_THIRD_DIE));
    }

    @Test
    public void noLoadedDiceHalvesOnARolledOne() {
        Assert.assertTrue(Job.doubleDownHalvesCooldown(1, 4, Job.NO_THIRD_DIE));
        Assert.assertTrue(Job.doubleDownHalvesCooldown(4, 1, Job.NO_THIRD_DIE));
    }

    @Test
    public void loadedDiceThirdDieCountsOnlyWhenItIsAOne() {
        Assert.assertTrue(Job.doubleDownHalvesCooldown(5, 6, 1));
        Assert.assertFalse(Job.doubleDownHalvesCooldown(5, 6, 3));
    }

    @Test
    public void allOnesNeedsEveryRolledDie() {
        Assert.assertTrue(Job.doubleDownAllOnes(1, 1, Job.NO_THIRD_DIE));
        Assert.assertTrue(Job.doubleDownAllOnes(1, 1, 1));
        Assert.assertFalse(Job.doubleDownAllOnes(1, 1, 3));
        Assert.assertFalse(Job.doubleDownAllOnes(1, 0, Job.NO_THIRD_DIE));
    }
}
