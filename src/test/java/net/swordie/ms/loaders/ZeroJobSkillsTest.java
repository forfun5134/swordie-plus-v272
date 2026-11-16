package net.swordie.ms.loaders;

import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillConstants;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A Zero job's skill list holds every skill of its Skill.wz image, Alpha and Beta alike. */
public class ZeroJobSkillsTest {

    private static final int REINFORCE_BODY = 101100203;
    private static final int SOLID_BODY = 101100102;
    private static final int DIVINE_LEER = 101120207;
    private static final int ZERO_2 = 10110;
    private static final int ZERO_4 = 10112;
    private static final int HERO = 112;
    private static final int HERO_SKILL = 1121008;
    private static final int PALADIN_SKILL = 1221004;

    private static boolean loaded(int skillId, int job) {
        return SkillData.isLoadedWithJob(skillId, job, JobConstants.getJobLevel(job));
    }

    @Test
    public void alphaAndBetaSkillsBelongToTheirImage() {
        assertTrue(loaded(REINFORCE_BODY, ZERO_2));
        assertTrue(loaded(SOLID_BODY, ZERO_2));
        assertTrue(loaded(DIVINE_LEER, ZERO_4));
        assertFalse(loaded(REINFORCE_BODY, ZERO_4));
        assertFalse(loaded(DIVINE_LEER, ZERO_2));
    }

    @Test
    public void otherClassesKeepTheJobLevelRule() {
        int level = JobConstants.getJobLevel(HERO);
        assertEquals(SkillConstants.isValidSkillForJobAndJobLevel(HERO_SKILL, HERO, level), loaded(HERO_SKILL, HERO));
        assertTrue(loaded(HERO_SKILL, HERO));
        assertFalse(loaded(PALADIN_SKILL, HERO));
    }
}
