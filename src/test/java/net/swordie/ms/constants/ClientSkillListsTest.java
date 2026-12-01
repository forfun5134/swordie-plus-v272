package net.swordie.ms.constants;

import org.junit.Assert;
import org.junit.Test;

/** Skill lists that gate extra attack fields, as the 272.3 client has them (its attack writers). */
public class ClientSkillListsTest {

    @Test
    public void gloryOfBelitCarriesTheCloneInt() {
        for (int id = 23141507; id <= 23141509; id++) {
            Assert.assertTrue(String.valueOf(id), SkillConstants.isUsercloneSummonedAbleSkill(id));
        }
        Assert.assertFalse(SkillConstants.isUsercloneSummonedAbleSkill(23141500));
    }

    @Test
    public void evanMagicExtraByte() {
        for (int id : new int[]{22200506, 22200507, 22201505, 500061041, 400021046}) {
            Assert.assertTrue(String.valueOf(id), SkillConstants.isEvanForceSkill(id));
        }
        Assert.assertFalse(SkillConstants.isEvanForceSkill(400020046));
    }

    @Test
    public void followUpsSendNoGrenadeId() {
        Assert.assertTrue(SkillConstants.isRushBombSkill(11101029));
        Assert.assertTrue(SkillConstants.isRushBombSkill(14101028));
        Assert.assertFalse(SkillConstants.isRushBombSkill(11101030));
        Assert.assertFalse(SkillConstants.isRushBombSkill(14101029));
        Assert.assertTrue(SkillConstants.isGrenadeSkill(11101030));
        Assert.assertTrue(SkillConstants.isGrenadeSkill(14101029));
    }

    @Test
    public void processElevenSkillsSendTheKeyDownTime() {
        for (int id : new int[]{5341504, 31241506, 61141503, 61141504, 80004341, 80013011, 151141503, 3321035}) {
            Assert.assertTrue(String.valueOf(id), SkillConstants.isAttackKeyDownSkill(id));
        }
    }
}
