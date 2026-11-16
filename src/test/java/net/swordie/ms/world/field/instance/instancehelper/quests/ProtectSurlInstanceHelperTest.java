package net.swordie.ms.world.field.instance.instancehelper.quests;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.quest.progress.QuestProgressRequirement;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class ProtectSurlInstanceHelperTest {
    @Rule public StandInDatabase db = new StandInDatabase();
    private final AtomicLong now = new AtomicLong();
    private final Char chr = mock(Char.class);
    private final QuestManager qm = mock(QuestManager.class);
    private final Instance instance = mock(Instance.class);
    private final Field field = mock(Field.class);
    private final ProtectSurlInstanceHelper helper = new ProtectSurlInstanceHelper(now::get);
    private Quest quest;
    private QuestInfo previous;

    @Before public void setup() {
        QuestInfo info = new QuestInfo();
        info.setQuestID(23127);
        info.setFieldSet("Resi_23127_");
        info.setFieldSetKeepTime(1);
        previous = QuestData.getBaseQuests().put(23127, info);
        quest = new Quest(23127, QuestStatus.Started);
        when(chr.getQuestManager()).thenReturn(qm);
        when(qm.getQuestById(23127)).thenReturn(quest);
        when(chr.isOnline()).thenReturn(true);
        when(chr.getInstance()).thenReturn(instance);
        when(chr.getFieldID()).thenReturn(931000441);
        when(instance.getChr()).thenReturn(chr);
        when(instance.getChars()).thenReturn(List.of(chr));
        when(instance.getField(931000441)).thenReturn(field);
        when(instance.getInstanceHelper()).thenReturn(helper);
        helper.setup(instance);
    }

    @After public void restore() {
        if (previous == null) QuestData.getBaseQuests().remove(23127);
        else QuestData.getBaseQuests().put(23127, previous);
    }

    private void expire() {
        now.set(TimeUnit.SECONDS.toNanos(70));
        helper.onInstanceCleared(instance);
    }

    private void noCredit() {
        assertNull(quest.getProperty("kept"));
        verify(chr, never()).write(any(OutPacket.class));
    }

    @Test public void instanceOwnsOneSeventySecondClockAndExit() {
        verify(instance).setTimeout(70);
        verify(instance).setForcedReturn(931000440);
        verify(field).generateMobs(true);
        assertTrue(helper.usesField(931000441));
        assertFalse(helper.usesField(931000440));
    }

    @Test public void factorySelectsTheHelperForParkCorner() {
        Instance fresh = mock(Instance.class);
        when(fresh.getEnterFieldId()).thenReturn(931000441);
        doAnswer(call -> {
            when(fresh.getInstanceHelper()).thenReturn(call.getArgument(0));
            return null;
        }).when(fresh).setInstanceHelper(any());
        // This factory also checks unrelated Zero maps; the test has no client WZ archive.
        try (var mirror = mockStatic(MirrorDungeonInstanceHelper.class)) {
            assertTrue(InstanceHelperFactory.getHelperByInstance(fresh) instanceof ProtectSurlInstanceHelper);
        }
    }

    @Test public void successfulRunUnlocksNormalHandInWithoutCompletingQuest() {
        assertFalse(quest.isComplete(chr));
        expire();
        assertEquals("1", quest.getProperty("kept"));
        assertTrue(quest.isComplete(chr));
        assertEquals(QuestStatus.Started, quest.getStatus());
        verify(qm, never()).completeQuest(anyInt());
        var packet = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr).write(packet.capture());
        // MESSAGE 181, quest-ex 13, quest 23127, "kept=1". This is the record the client checks.
        assertBytes("b500 0d 575a0000 0600 6b6570743d31", packet.getValue());
        helper.onInstanceCleared(instance);
        verify(chr, times(1)).write(any(OutPacket.class));
    }

    @Test public void earlyClearDoesNotCount() {
        now.set(TimeUnit.SECONDS.toNanos(69));
        helper.onInstanceCleared(instance);
        noCredit();
    }

    @Test public void deathDoesNotCountEvenIfRevivedBeforeDeadline() {
        helper.onChrDeath(chr);
        expire();
        noCredit();
    }

    @Test public void deadAtDeadlineDoesNotCount() {
        when(chr.isDead()).thenReturn(true);
        expire();
        noCredit();
    }

    @Test public void disconnectDoesNotCount() {
        when(chr.isOnline()).thenReturn(false);
        expire();
        noCredit();
    }

    @Test public void leavingDoesNotCountEvenIfTheCharacterReturns() {
        helper.onLeave(chr, field, null);
        expire();
        noCredit();
    }

    @Test public void oldInstanceCannotCreditANewRun() {
        when(chr.getInstance()).thenReturn(mock(Instance.class));
        expire();
        noCredit();
    }

    @Test public void retryAfterDeathCanEarnCreditInAFreshInstance() {
        helper.onChrDeath(chr);
        expire();
        noCredit();
        Instance fresh = mock(Instance.class);
        var retry = new ProtectSurlInstanceHelper(now::get);
        when(fresh.getChr()).thenReturn(chr);
        when(fresh.getChars()).thenReturn(List.of(chr));
        when(fresh.getField(931000441)).thenReturn(field);
        when(fresh.getInstanceHelper()).thenReturn(retry);
        when(chr.getInstance()).thenReturn(fresh);
        retry.setup(fresh);
        now.addAndGet(TimeUnit.SECONDS.toNanos(70));
        retry.onInstanceCleared(fresh);
        assertEquals("1", quest.getProperty("kept"));
        assertEquals(QuestStatus.Started, quest.getStatus());
    }

    @Test public void wrongMapDoesNotCount() {
        when(chr.getFieldID()).thenReturn(931000440);
        expire();
        noCredit();
    }

    @Test public void forfeitDoesNotCount() {
        when(qm.getQuestById(23127)).thenReturn(null);
        expire();
        noCredit();
    }

    @Test public void forfeitAndReacceptCannotReuseOldAttempt() {
        when(qm.getQuestById(23127)).thenReturn(new Quest(23127, QuestStatus.Started));
        expire();
        noCredit();
    }

    @Test public void plainWorkaroundRecordDoesNotSatisfyNativeCondition() {
        quest.setQrValue("1");
        assertFalse(quest.isComplete(chr));
        quest.setProperty("kept", "1");
        assertTrue(quest.isComplete(chr));
    }

    @Test public void nativeMarkerDoesNotBypassOtherProgressRequirements() {
        quest.setProperty("kept", "1");
        QuestProgressRequirement unmet = mock(QuestProgressRequirement.class);
        quest.setProgressRequirements(List.of(unmet));
        assertFalse(quest.isComplete(chr));
    }

    @Test public void questsWithoutFieldSetDoNotNeedTheMarker() {
        QuestData.getBaseQuests().get(23127).setFieldSet("");
        assertTrue(quest.isComplete(chr));
    }
}

