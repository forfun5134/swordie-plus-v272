package net.swordie.ms.client.character;

import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import org.junit.Assert;
import org.junit.Test;

/** Zero is reborn as Zero at its own start level, and its Lazuli and Lapis stay on. */
public class ZeroRebirthTest {

    private static final int ZERO = JobEnum.ZERO_4.getJobId();
    private static final int HERO = JobEnum.HERO.getJobId();
    private static final int LAZULI = 1572000;
    private static final int LAPIS = 1562000;
    private static final int GENESIS_LAPIS = 1562010;
    private static final int SWORD = 1302000;

    @Test
    public void zeroStartsAgainAtItsCreationLevel() {
        Assert.assertEquals(Zero.START_LEVEL, RebirthModule.getRebirthLevel(ZERO));
        Assert.assertEquals(GameConstants.JOB_PATH_MIN_LEVEL, RebirthModule.getRebirthLevel(HERO));
    }

    @Test
    public void zeroWeaponsStayOn() {
        Assert.assertTrue(RebirthModule.staysOnThroughRebirth(ZERO, LAZULI));
        Assert.assertTrue(RebirthModule.staysOnThroughRebirth(ZERO, LAPIS));
        Assert.assertTrue(RebirthModule.staysOnThroughRebirth(ZERO, GENESIS_LAPIS));
        Assert.assertFalse(RebirthModule.staysOnThroughRebirth(ZERO, SWORD));
        Assert.assertFalse(RebirthModule.staysOnThroughRebirth(HERO, LAZULI));
    }

    @Test
    public void otherClassesCantChooseZero() {
        Assert.assertTrue(JobPathModule.getAllChoices().stream()
                .noneMatch(c -> net.swordie.ms.constants.JobConstants.isZero(c.getFinalJob())));
    }
}
