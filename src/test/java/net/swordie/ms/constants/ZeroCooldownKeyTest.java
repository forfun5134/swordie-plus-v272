package net.swordie.ms.constants;

import net.swordie.ms.client.jobs.Zero;
import org.junit.Assert;
import org.junit.Test;

/** A Zero HEXA stage skill pays the cooldown of the stage skill it replaces. */
public class ZeroCooldownKeyTest {

    @Test
    public void hexaStageSkillsUseTheirBaseSkill() {
        Assert.assertEquals(Zero.GIGA_CRASH, SkillConstants.getCorrectCooltimeSkillID(Zero.HEXA_GIGA_CRASH));
        Assert.assertEquals(Zero.WIND_CUTTER, SkillConstants.getCorrectCooltimeSkillID(Zero.HEXA_WIND_CUTTER));
        Assert.assertEquals(Zero.SPIN_DRIVER_STAGE, SkillConstants.getCorrectCooltimeSkillID(Zero.HEXA_SPIN_DRIVER_STAGE));
        Assert.assertEquals(Zero.ROLLING_CROSS, SkillConstants.getCorrectCooltimeSkillID(Zero.HEXA_ROLLING_CROSS));
        Assert.assertEquals(Zero.FLASH_CUT, SkillConstants.getCorrectCooltimeSkillID(Zero.HEXA_FLASH_CUT));
        Assert.assertEquals(Zero.FLASH_ASSAULT, SkillConstants.getCorrectCooltimeSkillID(Zero.HEXA_FLASH_ASSAULT));
    }

    @Test
    public void followUpsKeepTheirOwnKey() {
        Assert.assertEquals(101141001, SkillConstants.getCorrectCooltimeSkillID(101141001));
    }

    @Test
    public void everyMappedHexaKeyIsAStageCooldownKey() {
        int[] hexa = {Zero.HEXA_GIGA_CRASH, Zero.HEXA_WIND_CUTTER, Zero.HEXA_SPIN_DRIVER_STAGE,
                Zero.HEXA_ROLLING_CROSS, Zero.HEXA_FLASH_CUT, Zero.HEXA_FLASH_ASSAULT};
        for (int id : hexa) {
            Assert.assertTrue(Zero.isHexaStageCooldownKey(SkillConstants.getCorrectCooltimeSkillID(id)));
        }
        Assert.assertFalse(Zero.isHexaStageCooldownKey(101141001));
    }
}
