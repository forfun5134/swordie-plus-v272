package net.swordie.ms.client.character;

import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A tutorial map's skip question is only for a character still at its Beginner job or never given a class with @job. */
public class TutorialPastJobTest {
    private static final List<Integer> MO_XUAN_PATH = List.of(17500, 17510, 17511, 17512);
    private static final int PATHFINDER_1 = 301;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static Char withJob(int job) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(job);
        return chr;
    }

    @Test
    public void aBeginnerGivenMoXuanWithJobIsPastTheExplorerTutorial() {
        Char chr = withJob(JobConstants.JobEnum.MO_XUAN_1.getJobId());
        JobPathModule.setActivePath(chr, MO_XUAN_PATH);
        assertTrue(TutorialModule.isPastTutorial(chr));
        assertTrue(chr.getScriptManager().askTutorialSkip(104000000));
    }

    @Test
    public void aBeginnerIsAskedEvenWithAPath() {
        Char chr = withJob(JobConstants.JobEnum.BEGINNER.getJobId());
        JobPathModule.setActivePath(chr, MO_XUAN_PATH);
        assertFalse(TutorialModule.isPastTutorial(chr));
    }

    @Test
    public void aClassMadeAtItsFirstJobWithoutJobPathIsStillAsked() {
        assertFalse(TutorialModule.isPastTutorial(withJob(PATHFINDER_1)));
        assertFalse(TutorialModule.isPastTutorial(withJob(JobConstants.JobEnum.MO_XUAN.getJobId())));
    }
}
