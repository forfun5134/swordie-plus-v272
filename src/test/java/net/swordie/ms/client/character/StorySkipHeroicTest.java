package net.swordie.ms.client.character;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.*;

/**
 * Upstream made the job story skip always on; Heroic worlds keep the story_skip setting (off in the GMS-like and
 * Heroic presets), so a Heroic character plays the tutorial unless a server owner turns it on.
 */
public class StorySkipHeroicTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    @After public void restore() {
        FeatureOverrides.clear();
    }

    private static void storySkip(StandInDatabase db, String value) {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.STORY_SKIP, "1".equals(value)));
    }

    @Test public void heroicFollowsTheSettingAndInteractiveAlwaysGetsTheSkip() {
        storySkip(db, "0");
        assertFalse(StorySkipModule.skipOffered(WorldTestUtil.player(WorldType.Reboot)));
        assertTrue(StorySkipModule.skipOffered(WorldTestUtil.player(WorldType.Normal)));
        storySkip(db, "1");
        assertTrue(StorySkipModule.skipOffered(WorldTestUtil.player(WorldType.Reboot)));
    }
}
