package net.swordie.ms.client.character;

import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.enums.QuestStatus;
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

    /** The achievements' intro quest never reached players, so at level 33 the login completes it for them. */
    @Test public void mapleAchievementsAreUnlockedAtThirtyThree() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.CRUSADER.getJobId());
        chr.getAvatarData().getCharacterStat().setLevel(33);
        chr.getQuestManager().addCustomQuest(new Quest(LevelUnlockModule.ACHIEVEMENTS_QUEST, QuestStatus.NotStarted));
        LevelUnlockModule.check(chr);
        assertTrue(chr.getQuestManager().hasQuestCompleted(LevelUnlockModule.ACHIEVEMENTS_QUEST));
    }
}
