package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyByte;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class TownStartStoryScreenTest {
    private static final int PLAY = 1001;
    private static final int START_LEVEL = 10;

    @Rule public StandInDatabase db = new StandInDatabase();

    private static Char newLynn() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.LYNN_1.getJobId());
        chr.getAvatarData().getCharacterStat().setLevel(START_LEVEL);
        Quest record = new Quest(StorySkipModule.STORY_QR, QuestStatus.Started);
        chr.getQuestManager().getQuests().put(StorySkipModule.STORY_QR, record);
        return chr;
    }

    private static ScriptManagerImpl answering(int button) {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(sm.sendAskStoryUI(anyString(), anyString(), anyByte())).thenReturn(button);
        return sm;
    }

    @Test public void aTownStartClassGetsTheScreenOnceAndPlayIsKept() {
        Char chr = newLynn();
        assertTrue(TutorialModule.storyScreenDue(chr));
        ScriptManagerImpl sm = answering(PLAY);
        TutorialModule.askStoryScreen(sm, chr);
        TutorialModule.askStoryScreen(sm, chr);
        verify(sm, times(1)).sendAskStoryUI(anyString(), anyString(), anyByte());
        assertFalse(TutorialModule.storyScreenDue(chr));
        assertFalse(StorySkipModule.isPending(chr));
    }

    @Test public void aBotNeverGetsTheScreen() {
        Char bot = newLynn();
        ServerHooks.register(new ServerHooks.Hooks() {
            @Override public boolean isAutomated(Char c) {
                return c == bot;
            }
        });
        assertFalse(TutorialModule.storyScreenDue(bot));
        ScriptManagerImpl sm = answering(PLAY);
        TutorialModule.askStoryScreen(sm, bot);
        verify(sm, never()).sendAskStoryUI(anyString(), anyString(), anyByte());
    }
}
