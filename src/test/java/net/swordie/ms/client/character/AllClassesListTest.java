package net.swordie.ms.client.character;

import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * !allclasses makes one character per row of creatable-classes.tsv that isn't parked: every class the v272 creation
 * screen offers, the newest ones included (String.wz: 16112 is Ren, the class also written Len), with the gender the
 * screen allows (Etc.wz MakeCharInfo choosableGender) and a valid name.
 */
public class AllClassesListTest {
    private static final int LONGEST_PREFIX = 5;
    private static final int MOST_CLASSES = 54;

    private static List<CreatableClasses.Entry> made() {
        return CreatableClasses.entries().stream().filter(e -> !e.isParked()).toList();
    }

    private static Map<Integer, CreatableClasses.Entry> byJob() {
        Map<Integer, CreatableClasses.Entry> out = new HashMap<>();
        made().forEach(e -> out.put(e.finalJob(), e));
        return out;
    }

    @Test public void theNewestClassesAreMade() {
        Map<Integer, CreatableClasses.Entry> jobs = byJob();
        for (JobEnum job : new JobEnum[]{JobEnum.LYNN_4, JobEnum.KHALI_4, JobEnum.LETHE_4, JobEnum.SIA_ASTELLE_4,
                JobEnum.MO_XUAN_4, JobEnum.REN_4, JobEnum.EREL_LIGHT_4, JobEnum.LARA_4, JobEnum.KAIN_4,
                JobEnum.ADELE_4}) {
            assertTrue(job + " is made", jobs.containsKey(job.getJobId()));
        }
    }

    @Test public void everyOfferedLoginJobHasAClass() {
        Set<String> loginJobs = new HashSet<>();
        made().forEach(e -> loginJobs.add(e.loginJob()));
        for (JobConstants.LoginJob lj : JobConstants.LoginJob.values()) {
            boolean offered = lj.getFlag() == JobConstants.LoginJob.JobFlag.ENABLED.getFlag();
            if (offered && CreatableClasses.isLoginJob(lj.name())) {
                assertTrue(lj + " has a class", loginJobs.contains(lj.name()));
            }
        }
        assertTrue(made().size() <= MOST_CLASSES);
        assertTrue(made().size() >= 50);
    }

    @Test public void everyRowIsARealJobWithAShortUniqueName() {
        Set<String> names = new HashSet<>();
        for (CreatableClasses.Entry e : made()) {
            assertNotNull(e.className(), JobEnum.getJobById(e.finalJob()));
            JobConstants.LoginJob.valueOf(e.loginJob());
            assertFalse(e.className(), e.shortName().isEmpty());
            assertTrue(e.className() + " short name is unique", names.add(e.shortName().toLowerCase()));
            assertTrue(e.className(), GameConstants.isValidName("Test" + e.shortName()));
            assertTrue(e.className(), GameConstants.isValidName("A".repeat(LONGEST_PREFIX) + e.shortName() + "9"));
        }
    }

    @Test public void genderLockedClassesFollowTheCreationScreen() {
        Map<Integer, CreatableClasses.Entry> jobs = byJob();
        assertEquals(1, jobs.get(JobEnum.ANGELIC_BUSTER_4.getJobId()).gender());
        assertEquals(1, jobs.get(JobEnum.SIA_ASTELLE_4.getJobId()).gender());
        assertEquals(0, jobs.get(JobEnum.MIHILE_4.getJobId()).gender());
        assertEquals(0, jobs.get(JobEnum.ZERO_4.getJobId()).gender());
        assertEquals(-1, jobs.get(JobEnum.HERO.getJobId()).gender());
    }
}
