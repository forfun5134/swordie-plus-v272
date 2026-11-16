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

import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ClassicUnlockQuestsTest {
    private static final int INNER_ABILITY_QUEST = 12396;
    private static final int LINK_SKILL_QUEST = 6615;

    @Rule public StandInDatabase db = new StandInDatabase();

    @After public void restore() {
        FeatureOverrides.clear();
    }

    private static Char character(String mode, int level) {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(Feature.NEW_PLAYER_MODE, mode));
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.CRUSADER.getJobId());
        chr.getAvatarData().getCharacterStat().setLevel(level);
        return chr;
    }

    @Test public void classicCharactersAreLeftTheGmsUnlockQuests() {
        Char chr = character("classic", 75);
        assertTrue(LevelUnlockModule.playsUnlockQuests(chr));
        LevelUnlockModule.check(chr);
        assertFalse(chr.getQuestManager().hasQuestCompleted(INNER_ABILITY_QUEST));
        assertNull(chr.getPotentialMan().getPotentialByKey((byte) 1));
        assertFalse(chr.getQuestManager().hasQuestCompleted(LINK_SKILL_QUEST));
    }

    @Test public void onlyExpressCharactersHaveThemDoneSilently() {
        assertTrue(LevelUnlockModule.playsUnlockQuests(character("default", 75)));
        assertFalse(LevelUnlockModule.playsUnlockQuests(character("express", 75)));
    }
}
