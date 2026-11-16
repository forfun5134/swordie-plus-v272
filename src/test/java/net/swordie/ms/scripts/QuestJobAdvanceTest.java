package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.InOrder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A quest's job advancement as GMS sends it: the quest record first, then the job, no job change effect for the
 * character (gms-1111-v272-1111-night 2234 Channel 1 22:58:23.385/.477 and 23:15:46.812, Lethe's 3rd and 4th jobs;
 * 271.5 gms-1103 182600_8585-channel 18:37:25.501, Wild Hunter).
 */
public class QuestJobAdvanceTest {

    private static final int QUEST = 37231;
    private static final int FROM = 19211;
    private static final int TO = 19212;

    private final Char chr = mock(Char.class, RETURNS_DEEP_STUBS);
    private final QuestManager qm = mock(QuestManager.class);
    private ScriptManagerImpl sm;

    private void setUp(boolean started) {
        when(chr.getJob()).thenReturn((short) FROM);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.getField()).thenReturn(mock(Field.class));
        when(qm.hasQuestCompleted(QUEST)).thenReturn(false);
        when(qm.hasQuestInProgress(QUEST)).thenReturn(started);
        sm = spy(new ScriptManagerImpl(chr));
        doReturn(chr).when(sm).getChr();
        doReturn(true).when(sm).completeQuestNoCheck(anyInt());
        doNothing().when(sm).startQuestNoCheck(anyInt());
        doAnswer(i -> {
            when(chr.getJob()).thenReturn((short) TO);
            return null;
        }).when(sm).jobAdvance(anyShort());
    }

    @Test
    public void unstartedQuestCompletesBeforeTheJobWithoutAStartedRecord() {
        setUp(false);
        Assert.assertTrue(sm.questJobAdvanceUnstarted(QUEST, FROM, TO));
        InOrder order = inOrder(sm);
        order.verify(sm).completeQuestNoCheck(QUEST);
        order.verify(sm).jobAdvance((short) TO);
        verify(sm, never()).startQuestNoCheck(anyInt());
        verify(chr, never()).write(any(OutPacket.class));
    }

    @Test
    public void questJobAdvanceStartsAQuestNotStartedThenCompletesItBeforeTheJob() {
        setUp(false);
        Assert.assertTrue(sm.questJobAdvance(QUEST, FROM, TO));
        InOrder order = inOrder(sm);
        order.verify(sm).startQuestNoCheck(QUEST);
        order.verify(sm).completeQuestNoCheck(QUEST);
        order.verify(sm).jobAdvance((short) TO);
        verify(chr, never()).write(any(OutPacket.class));
    }
}
