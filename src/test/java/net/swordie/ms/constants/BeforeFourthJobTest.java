package net.swordie.ms.constants;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * A level 200 character still before its 4th job (a Ranger, 311) has no 5th job skills yet: those come with the 4th
 * job. Pink Bean and Yeti have no 4th job.
 */
public class BeforeFourthJobTest {

    @Test public void thirdJobsAreBeforeTheFourth() {
        assertTrue(JobConstants.isBeforeFourthJob(311));
        assertTrue(JobConstants.isBeforeFourthJob(433));
        assertTrue(JobConstants.isBeforeFourthJob(2214));
        assertTrue(JobConstants.isBeforeFourthJob(0));
    }

    @Test public void fourthJobsAndClassesWithoutOneAreNot() {
        assertFalse(JobConstants.isBeforeFourthJob(312));
        assertFalse(JobConstants.isBeforeFourthJob(434));
        assertFalse(JobConstants.isBeforeFourthJob(2217));
        assertFalse(JobConstants.isBeforeFourthJob(JobConstants.JobEnum.ZERO_4.getJobId()));
        assertFalse(JobConstants.isBeforeFourthJob(JobConstants.JobEnum.PINK_BEAN_1.getJobId()));
        assertFalse(JobConstants.isBeforeFourthJob(JobConstants.JobEnum.YETI.getJobId()));
    }
}
