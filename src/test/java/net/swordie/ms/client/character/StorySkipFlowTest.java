package net.swordie.ms.client.character;

import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The skip's state between the tutorial (levels and jobs at once, as GMS) and the town (the closing dialog). */
public class StorySkipFlowTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int STORY_RECORD = 89999943;
    private static final int LITH_HARBOR = 104000000;

    @Test
    public void anAppliedSkipStillHasItsDialogsToCome() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getQuestManager().setHiddenRecord(STORY_RECORD, "applied;0");
        assertTrue(StorySkipModule.isPending(chr));
    }

    @Test
    public void aSkipWithoutAClassWaitsForTheTown() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getQuestManager().setHiddenRecord(STORY_RECORD, "skip;0");
        assertFalse(StorySkipModule.applyInTutorial(chr));
        assertEquals("skip;0", chr.getQuestManager().getHiddenRecord(STORY_RECORD));
        assertEquals(LITH_HARBOR, StorySkipModule.landingField(chr, LITH_HARBOR));
    }

    @Test
    public void theLandingTakesOneWarpAndStaysWithTheSession() {
        int town = 102000000;
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setStorySkipLanding(town);
        assertEquals(town, StorySkipModule.landingField(chr, LITH_HARBOR));
        assertEquals(LITH_HARBOR, StorySkipModule.landingField(chr, LITH_HARBOR));
        Char relogged = WorldTestUtil.player(WorldType.Normal);
        assertEquals(LITH_HARBOR, StorySkipModule.landingField(relogged, LITH_HARBOR));
    }
}
