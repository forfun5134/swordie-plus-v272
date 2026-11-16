package net.swordie.ms.client.jobs.resistance.demon;

import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.constants.JobConstants.LoginJob;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.WeaponType;
import net.swordie.ms.constants.GameConstants;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class LetheConstantsTest {

    private static final int RACE = 32;
    private static final int SCHEDA = 1216000;
    private static final int[] JOBS = {19000, 19200, 19210, 19211, 19212};

    @Test
    public void theFiveJobsAreLethe() {
        for (int job : JOBS) {
            assertTrue("job " + job, JobConstants.isLethe(job));
            assertTrue("magician gear for " + job, JobConstants.isMageEquipJob(job));
            assertFalse("not a Demon Slayer or Avenger: " + job, JobConstants.isDemon(job));
        }
        assertFalse(JobConstants.isLethe(18212));
        assertFalse(JobConstants.isLethe(19300));
        assertEquals(19000, JobEnum.LETHE.getJobId());
        assertEquals(19212, JobEnum.LETHE_4.getJobId());
        assertTrue(JobConstants.isMatchingForBeginnerjob(19212, 19000));
    }

    @Test
    public void theCreationScreenOffersItAsRace32() {
        LoginJob job = LoginJob.getLoginJobById(RACE);
        assertSame(LoginJob.LETHE, job);
        assertSame(JobEnum.LETHE, job.getBeginJob());
        assertEquals(LoginJob.JobFlag.ENABLED.getFlag(), job.getFlag());
        assertEquals(RACE, JobConstants.raceOfLoginIndex(RACE));
    }

    @Test
    public void itFightsWithADominiumAndAQuill() {
        assertSame(WeaponType.Dominium, ItemConstants.getWeaponType(SCHEDA));
        assertTrue(ItemConstants.isSecondary(Lethe.FIRST_QUILL));
        assertSame(BaseStat.inte, GameConstants.getMainStatByJob((short) JOBS[4]));
    }

    @Test
    public void seneschalsSummonsGoesHome() {
        assertTrue(SkillConstants.isHomeTeleportSkill(Lethe.SENESCHALS_SUMMONS));
    }
}
