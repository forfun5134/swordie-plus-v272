package net.swordie.ms.client.character;

import net.swordie.ms.client.character.commands.AdminCommands;
import net.swordie.ms.client.jobs.JobManager;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** !job leaves the character on the job path of its new job's class, as @job would, and never on the old class's. */
public class JobCommandPathTest {
    private static final List<Integer> HERO_PATH = List.of(100, 110, 111, 112);
    private static final List<Integer> BOWMASTER_PATH = List.of(300, 310, 311, 312);

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static Char withPath(JobEnum job, List<Integer> path) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(job.getJobId());
        cs.setLevel(200);
        if (path != null) {
            JobPathModule.setActivePath(chr, path);
        }
        return chr;
    }

    /** What !job does after {@link Char#setJob}, whose job handlers need the WZ data. */
    private static void job(Char chr, JobEnum job) {
        chr.getAvatarData().getCharacterStat().setJob(job.getJobId());
        JobPathModule.followJob(chr);
    }

    private static String record(Char chr) {
        return chr.getQuestManager().getHiddenRecord(GameConstants.JOB_PATH_QR);
    }

    @Test
    public void aHeroWithABowmasterPathGetsTheHeroPath() {
        Char chr = withPath(JobEnum.HERO, BOWMASTER_PATH);
        job(chr, JobEnum.HERO);
        assertEquals(HERO_PATH, JobPathModule.getActivePath(chr));
        assertEquals("100,110,111,112", record(chr));
        assertEquals("Job path: Hero (4th job). You have reached your final job.", JobPathModule.getStatus(chr));
    }

    @Test
    public void aBeginnerJobClearsThePath() {
        Char chr = withPath(JobEnum.HERO, HERO_PATH);
        job(chr, JobEnum.BEGINNER);
        assertEquals("", record(chr));
        assertTrue(JobPathModule.getActivePath(chr).isEmpty());
    }

    @Test
    public void aGmJobClearsThePath() {
        Char chr = withPath(JobEnum.BOWMASTER, BOWMASTER_PATH);
        job(chr, JobEnum.GM);
        assertEquals("", record(chr));
        assertTrue(JobPathModule.getActivePath(chr).isEmpty());
    }

    @Test
    public void anotherClassFamilyGetsItsOwnPath() {
        Char chr = withPath(JobEnum.BOWMASTER, BOWMASTER_PATH);
        job(chr, JobEnum.ARAN_4);
        assertEquals(List.of(2100, 2110, 2111, 2112), JobPathModule.getActivePath(chr));
    }

    @Test
    public void anEarlierJobOfTheSameClassKeepsThePath() {
        Char chr = withPath(JobEnum.HERO, HERO_PATH);
        job(chr, JobEnum.FIGHTER);
        assertEquals(HERO_PATH, JobPathModule.getActivePath(chr));
        assertEquals("Job path: Hero (2nd job). Next job advancement at level 60.", JobPathModule.getStatus(chr));
    }

    @Test
    public void aFirstJobSeveralClassesShareClearsAPathItIsNotOn() {
        Char chr = withPath(JobEnum.BOWMASTER, BOWMASTER_PATH);
        job(chr, JobEnum.WARRIOR);
        assertEquals("", record(chr));
    }

    @Test
    public void aDualBladeSetToANightLordLosesItsSubJob() {
        Char chr = withPath(JobEnum.BLADE_MASTER, JobPathModule.getJobPath(JobEnum.BLADE_MASTER.getJobId()));
        chr.getAvatarData().getCharacterStat().setSubJob(1);
        job(chr, JobEnum.NIGHT_LORD);
        assertEquals(0, chr.getSubJob());
        assertEquals(List.of(400, 410, 411, 412), JobPathModule.getActivePath(chr));
    }

    @Test
    public void aDualBladeSetToItsThiefJobKeepsItsPath() {
        List<Integer> dualBlade = JobPathModule.getJobPath(JobEnum.BLADE_MASTER.getJobId());
        Char chr = withPath(JobEnum.BLADE_MASTER, dualBlade);
        chr.getAvatarData().getCharacterStat().setSubJob(1);
        job(chr, JobEnum.THIEF);
        assertEquals(1, chr.getSubJob());
        assertEquals(dualBlade, JobPathModule.getActivePath(chr));
    }

    @Test
    public void theJobCommandRewritesThePath() {
        GameDataAssume.wz();
        Char chr = withPath(JobEnum.HERO, BOWMASTER_PATH);
        chr.setJobHandler(JobManager.getJobById((short) JobEnum.BOWMASTER.getJobId(), chr));
        AdminCommands.Job.execute(chr, new String[]{"job", String.valueOf(JobEnum.HERO.getJobId())});
        assertEquals(HERO_PATH, JobPathModule.getActivePath(chr));
    }

    @Test
    public void aCharacterWithoutAPathGetsNone() {
        Char chr = withPath(JobEnum.BOWMASTER, null);
        job(chr, JobEnum.HERO);
        assertNull(record(chr));
    }
}
