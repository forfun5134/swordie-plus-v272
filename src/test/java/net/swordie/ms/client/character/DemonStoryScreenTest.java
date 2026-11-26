package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.mockito.ArgumentMatchers.anyByte;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A new Demon's tutorial map (927000000) opens with the client's own intro, which dismisses the job story's SKIP / PLAY
 * screen as PLAY before it is ever shown: live, the answer came 2 s after the ask with no click (Kinesis, the same
 * screen, waited 17 s for one). A PLAY that quick is not the player's, so the Demon is asked again.
 */
public class DemonStoryScreenTest {
    private static final int PLAY = 1001;
    private static final long INTRO_DISMISS_MS = 2_000;
    private static final long PLAYER_CLICK_MS = 17_000;

    @Rule public StandInDatabase db = new StandInDatabase();

    private final AtomicLong now = new AtomicLong(1_000_000);

    @After
    public void restoreClock() {
        StorySkipModule.clock = System::currentTimeMillis;
    }

    private static Char newCharacter(JobEnum job) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(job.getJobId());
        chr.getAvatarData().getCharacterStat().setLevel(1);
        chr.getQuestManager().getQuests().put(StorySkipModule.STORY_QR,
                new Quest(StorySkipModule.STORY_QR, QuestStatus.Started));
        return chr;
    }

    /** Answers PLAY each time, after the given delays in turn. */
    private ScriptManagerImpl answeringPlayAfter(long... delays) {
        StorySkipModule.clock = now::get;
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        int[] call = {0};
        when(sm.sendAskStoryUI(anyString(), anyString(), anyByte())).thenAnswer(inv -> {
            now.addAndGet(delays[Math.min(call[0]++, delays.length - 1)]);
            return PLAY;
        });
        return sm;
    }

    @Test public void aDemonPlayTheIntroDismissedIsAskedAgain() {
        Char chr = newCharacter(JobEnum.DEMON);
        ScriptManagerImpl sm = answeringPlayAfter(INTRO_DISMISS_MS, PLAYER_CLICK_MS);
        assertEquals(Boolean.FALSE, StorySkipModule.askInTutorial(sm, chr, true));
        verify(sm, times(2)).sendAskStoryUI(anyString(), anyString(), anyByte());
    }

    @Test public void aDemonIsNotAskedForever() {
        Char chr = newCharacter(JobEnum.DEMON);
        ScriptManagerImpl sm = answeringPlayAfter(INTRO_DISMISS_MS);
        assertEquals(Boolean.FALSE, StorySkipModule.askInTutorial(sm, chr, true));
        verify(sm, times(3)).sendAskStoryUI(anyString(), anyString(), anyByte());
        assertFalse(StorySkipModule.isPending(chr));
    }

    @Test public void otherClassesKeepAQuickPlay() {
        Char chr = newCharacter(JobEnum.KINESIS_0);
        ScriptManagerImpl sm = answeringPlayAfter(INTRO_DISMISS_MS);
        assertEquals(Boolean.FALSE, StorySkipModule.askInTutorial(sm, chr, true));
        verify(sm, times(1)).sendAskStoryUI(anyString(), anyString(), anyByte());
    }
}
