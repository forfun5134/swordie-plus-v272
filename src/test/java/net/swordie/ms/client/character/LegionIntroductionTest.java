package net.swordie.ms.client.character;

import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertFalse;

public class LegionIntroductionTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static Char character(int level) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.HERO.getJobId());
        chr.getAvatarData().getCharacterStat().setLevel(level);
        return chr;
    }

    @Test public void playersAreOfferedTheIntroductionByDameAppropriation() {
        assertFalse(LevelUnlockModule.completesLegionIntro(character(60)));
        assertFalse(LevelUnlockModule.completesLegionIntro(character(120)));
    }
}
