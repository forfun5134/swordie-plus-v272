package net.swordie.ms.client.character;

import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PlayersUnlockQuestsTest {
    private static final int INNER_ABILITY_QUEST = 12396;
    private static final int LINK_SKILL_QUEST = 6615;
    private static final int LEVEL = 75;

    @Rule public StandInDatabase db = new StandInDatabase();

    @Test public void playersAreLeftTheGmsUnlockQuests() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.CRUSADER.getJobId());
        chr.getAvatarData().getCharacterStat().setLevel(LEVEL);
        assertTrue(LevelUnlockModule.playsUnlockQuests(chr));
        LevelUnlockModule.check(chr);
        assertFalse(chr.getQuestManager().hasQuestCompleted(INNER_ABILITY_QUEST));
        assertNull(chr.getPotentialMan().getPotentialByKey((byte) 1));
        assertFalse(chr.getQuestManager().hasQuestCompleted(LINK_SKILL_QUEST));
    }

    /** The achievements intro is offered to the player, not completed behind their back. */
    @Test public void theAchievementsQuestIsLeftForThePlayer() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.CRUSADER.getJobId());
        chr.getAvatarData().getCharacterStat().setLevel(33);
        LevelUnlockModule.check(chr);
        assertFalse(chr.getQuestManager().hasQuestCompleted(LevelUnlockModule.ACHIEVEMENTS_QUEST));
        assertNull(chr.getQuestManager().getQuestById(LevelUnlockModule.ACHIEVEMENTS_QUEST));
    }
}
