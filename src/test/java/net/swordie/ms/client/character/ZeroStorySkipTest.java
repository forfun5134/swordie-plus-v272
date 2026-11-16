package net.swordie.ms.client.character;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class ZeroStorySkipTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    @After public void restore() {
        FeatureOverrides.clear();
    }

    private static Char newCharacter(int job, String mode) {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(Feature.NEW_PLAYER_MODE, mode));
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(job);
        return chr;
    }

    @Test public void zeroGetsTheSkipScreenInEveryModeThatAsks() {
        int zero = JobEnum.ZERO_4.getJobId();
        assertTrue(PlayStyleModule.showsStoryScreen(newCharacter(zero, "classic")));
        assertTrue(PlayStyleModule.showsStoryScreen(newCharacter(zero, "choice")));
        assertTrue(PlayStyleModule.showsStoryScreen(newCharacter(zero, "default")));
        assertFalse(PlayStyleModule.showsStoryScreen(newCharacter(zero, "express")));
    }

    @Test public void everyClassGetsTheSkipScreenInClassic() {
        assertTrue(PlayStyleModule.showsStoryScreen(newCharacter(JobEnum.BEGINNER.getJobId(), "classic")));
        assertTrue(PlayStyleModule.showsStoryScreen(newCharacter(JobEnum.BEGINNER.getJobId(), "choice")));
    }

    @Test public void zeroSkipEndsInZerosTempleWithGmsQuests() {
        int row = StorySkipModule.rowOf(JobEnum.ZERO_4.getJobId());
        assertTrue(row >= 0);
        Char chr = newCharacter(JobEnum.ZERO_4.getJobId(), "choice");
        assertEquals(320000000, StorySkipModule.townAfterSkip(chr));
        List<Integer> quests = StorySkipModule.storyQuests(chr);
        for (int q : new int[]{40063, 40905, 41908, 41909, 41929, 40112, 40914, 41400, 41401}) {
            assertTrue("quest " + q, quests.contains(q));
        }
        assertFalse(quests.contains(40200));
        assertFalse(quests.contains(40201));
    }
}
