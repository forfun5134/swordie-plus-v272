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
import static org.junit.Assert.assertTrue;

public class LegionIntroductionTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    @After public void restore() {
        FeatureOverrides.clear();
    }

    private static Char character(String mode, int level) {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(Feature.NEW_PLAYER_MODE, mode));
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.HERO.getJobId());
        chr.getAvatarData().getCharacterStat().setLevel(level);
        return chr;
    }

    @Test public void classicCharactersAreOfferedTheIntroductionByDameAppropriation() {
        assertFalse(LevelUnlockModule.completesLegionIntro(character("classic", 60)));
        assertFalse(LevelUnlockModule.completesLegionIntro(character("default", 120)));
    }

    @Test public void expressCharactersHaveItDoneAtLevelSixty() {
        assertTrue(LevelUnlockModule.completesLegionIntro(character("express", 60)));
        assertFalse(LevelUnlockModule.completesLegionIntro(character("express", 59)));
    }
}
