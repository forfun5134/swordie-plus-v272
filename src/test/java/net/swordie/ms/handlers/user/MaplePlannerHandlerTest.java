package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.ArcaneRewards;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.script.QuestHandler;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.loaders.containerclasses.SchedulerContent;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.util.Util;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class MaplePlannerHandlerTest {
    private static final int STARTED_DAILY = 700001;
    private static final int AVAILABLE_DAILY = 700002;

    private final Char chr = mock(Char.class);
    private final QuestManager quests = mock(QuestManager.class);

    @Test
    public void acceptAllStartsRemainingSelectedDailiesAndAcknowledgesClient() {
        when(chr.getQuestManager()).thenReturn(quests);
        Quest daily = new Quest();
        daily.setQrValue("scheduled=1110;typeOrder=quest,contents");
        when(quests.getQuestById(39395)).thenReturn(daily);
        when(quests.hasQuestCompleted(STARTED_DAILY)).thenReturn(true);
        when(quests.hasQuestInProgress(38451)).thenReturn(true);
        when(quests.canStartQuest(AVAILABLE_DAILY)).thenReturn(true);
        Quest accepted = new Quest();
        try (var data = mockStatic(QuestData.class); var scheduler = mockStatic(EtcData.class)) {
            scheduler.when(() -> EtcData.getSchedulerContents("daily")).thenReturn(Map.of(
                    0, new SchedulerContent("contents", 0, List.of(), 951000000, 105, 0, "", 0),
                    1, questRow(STARTED_DAILY, List.of(38451)),
                    2, questRow(AVAILABLE_DAILY, List.of()),
                    3, questRow(38458, List.of())));
            data.when(() -> QuestData.getQuestInfoById(STARTED_DAILY)).thenReturn(mock(QuestInfo.class));
            data.when(() -> QuestData.getQuestInfoById(AVAILABLE_DAILY)).thenReturn(mock(QuestInfo.class));
            data.when(() -> QuestData.createQuestFromId(AVAILABLE_DAILY)).thenReturn(accepted);

            sendAcceptAll();

            verify(quests).addQuest(accepted);
            data.verify(() -> QuestData.getQuestInfoById(38458), never());
            verify(quests, never()).getQuestById(39396);
            verify(quests, never()).completeQuest(anyInt(), anyBoolean());
        }
        ArgumentCaptor<OutPacket> reply = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, times(2)).write(reply.capture());
        assertArrayEquals(accepted(1), reply.getAllValues().get(0).getData());
        InPacket body = new InPacket(reply.getAllValues().get(1).getData());
        assertEquals(OutHeader.MAPLE_PLANNER_UPDATE.getValue(), body.decodeShort());
        assertEquals(3, body.decodeInt());
        assertEquals(0, body.decodeInt());
    }

    @Test
    public void acceptAllStartsScriptedMissionsWithoutOpeningDialogs() {
        when(chr.getQuestManager()).thenReturn(quests);
        ScriptManagerImpl scripts = mock(ScriptManagerImpl.class);
        when(chr.getScriptManager()).thenReturn(scripts);
        Quest daily = new Quest();
        daily.setQrValue("scheduled=1111");
        when(quests.getQuestById(39395)).thenReturn(daily);
        Quest acceptedToday = new Quest();
        acceptedToday.setProperty("date", ResetClock.todayYYMMDD());
        when(quests.getQuestById(38474)).thenReturn(acceptedToday);
        when(quests.hasQuestCompleted(34331)).thenReturn(true);
        when(quests.canStartQuest(38450)).thenReturn(true);
        when(quests.canStartQuest(19020)).thenReturn(true);
        when(quests.canStartQuest(700003)).thenReturn(true);
        when(quests.canStartQuestFromScript(38451)).thenReturn(true);
        when(quests.canStartQuestFromScript(19023)).thenReturn(true);
        when(quests.hasQuestInProgress(38451)).thenReturn(false, true);
        when(quests.hasQuestInProgress(19023)).thenReturn(false, true);
        when(quests.isComplete(38450)).thenReturn(true);
        when(quests.completeQuest(38450)).thenReturn(true);
        when(quests.completeQuest(19020)).thenReturn(true);
        Quest arcane = new Quest();
        Quest grandis = new Quest();
        QuestInfo interactive = mock(QuestInfo.class);
        when(interactive.getStartScript()).thenReturn("npcWithUnreviewedChoices");
        try (var data = mockStatic(QuestData.class); var scheduler = mockStatic(EtcData.class);
             var questHandler = mockStatic(QuestHandler.class)) {
            scheduler.when(() -> EtcData.getSchedulerContents("daily")).thenReturn(Map.of(
                    0, questRow(38450, List.of(38451, 38452, 38453)),
                    1, questRow(19020, List.of(19021, 19022, 19023)),
                    2, questRow(38474, List.of()),
                    3, questRow(700003, List.of())));
            for (int questId : List.of(38450, 38451, 19020, 19023, 38474)) {
                data.when(() -> QuestData.getQuestInfoById(questId)).thenReturn(mock(QuestInfo.class));
            }
            data.when(() -> QuestData.getQuestInfoById(700003)).thenReturn(interactive);
            data.when(() -> QuestData.createQuestFromId(38450)).thenReturn(new Quest());
            data.when(() -> QuestData.createQuestFromId(38451)).thenReturn(arcane);
            data.when(() -> QuestData.createQuestFromId(19023)).thenReturn(grandis);

            sendAcceptAll();

            questHandler.verifyNoInteractions();
            verify(quests).addQuest(arcane);
            verify(quests).addQuest(grandis);
            verify(quests, never()).canStartQuest(38474);
            verify(scripts).setQRValue(38450, "date", ResetClock.todayYYMMDD());
            verify(scripts).setQRValue(19020, "date", ResetClock.todayYYMMDD());
        }
        ArgumentCaptor<OutPacket> writes = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, times(2)).write(writes.capture());
        assertArrayEquals(accepted(2), writes.getAllValues().get(0).getData());
    }

    /** console-20261202-1949.log: Complete All's Yes with five done Arcane dailies, EXP unchecked, and an empty row. */
    private static final String COMPLETE_ALL = "04 00 00 00 06 00 00 00 "
            + "33 96 00 00 01 00 00 00 02 00 00 00 00 00 01 01 37 96 00 00 01 00 00 00 03 00 00 00 00 00 01 01 "
            + "3C 96 00 00 01 00 00 00 04 00 00 00 00 00 01 01 41 96 00 00 01 00 00 00 05 00 00 00 00 00 01 01 "
            + "44 96 00 00 01 00 00 00 06 00 00 00 00 00 01 01 FF FF FF FF";
    private static final List<Integer> LOGGED_DAILIES = List.of(38451, 38455, 38460, 38465, 38468);

    private Map<Integer, SchedulerContent> arcaneRows() {
        return Map.of(
                0, new SchedulerContent("contents", 0, List.of(), 951000000, 105, 0, "", 0),
                2, questRow(38450, List.of(38451, 38452, 38453)),
                3, questRow(38454, List.of(38455, 38456, 38457)),
                4, questRow(38458, List.of(38459, 38460, 38461)),
                5, questRow(38462, List.of(38463, 38464, 38465)),
                6, questRow(38466, List.of(38467, 38468, 38469)));
    }

    private void allDone() {
        when(chr.getQuestManager()).thenReturn(quests);
        for (int questId : LOGGED_DAILIES) {
            when(quests.isComplete(questId)).thenReturn(true);
            when(quests.meetsCompleteRequirements(questId)).thenReturn(true);
        }
    }

    @Test
    public void completeAllClaimsEveryListedDailyWithItsExpCheck() {
        allDone();
        try (var data = mockStatic(QuestData.class); var scheduler = mockStatic(EtcData.class);
             var rewards = mockStatic(ArcaneRewards.class); var questHandler = mockStatic(QuestHandler.class)) {
            scheduler.when(() -> EtcData.getSchedulerContents("daily")).thenReturn(arcaneRows());
            for (int questId : LOGGED_DAILIES) {
                data.when(() -> QuestData.getQuestInfoById(questId)).thenReturn(mock(QuestInfo.class));
                rewards.when(() -> ArcaneRewards.handles(chr, questId)).thenReturn(true);
            }

            MaplePlannerHandler.handleMaplePlannerModified(chr, new InPacket(Util.getByteArrayByString(COMPLETE_ALL)));

            for (int questId : LOGGED_DAILIES) {
                rewards.verify(() -> ArcaneRewards.claimDaily(chr, questId, false));
            }
            questHandler.verifyNoInteractions();
        }
        ArgumentCaptor<OutPacket> reply = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr).write(reply.capture());
        InPacket body = new InPacket(reply.getValue().getData());
        assertEquals(OutHeader.MAPLE_PLANNER_UPDATE.getValue(), body.decodeShort());
        assertEquals(4, body.decodeInt());
    }

    @Test
    public void completeAllOpensTheFirstRewardDialogItCannotBatch() {
        allDone();
        QuestInfo scripted = mock(QuestInfo.class);
        when(scripted.getEndScript()).thenReturn("q38451e");
        try (var data = mockStatic(QuestData.class); var scheduler = mockStatic(EtcData.class);
             var rewards = mockStatic(ArcaneRewards.class); var questHandler = mockStatic(QuestHandler.class)) {
            scheduler.when(() -> EtcData.getSchedulerContents("daily")).thenReturn(arcaneRows());
            for (int questId : LOGGED_DAILIES) {
                data.when(() -> QuestData.getQuestInfoById(questId)).thenReturn(questId == 38451 || questId == 38455
                        ? scripted : mock(QuestInfo.class));
            }

            MaplePlannerHandler.handleMaplePlannerModified(chr, new InPacket(Util.getByteArrayByString(COMPLETE_ALL)));

            verify(quests).completeQuest(38460, true);
            verify(quests).completeQuest(38465, true);
            verify(quests).completeQuest(38468, true);
            verify(quests, never()).completeQuest(38451, true);
            questHandler.verify(() -> QuestHandler.openQuestScript(chr, scripted, false, 0), times(1));
        }
    }

    @Test
    public void completeAllPopupClosingDoesNothing() {
        when(chr.getQuestManager()).thenReturn(quests);
        MaplePlannerHandler.handleMaplePlannerModified(chr,
                new InPacket(Util.getByteArrayByString("08" + COMPLETE_ALL.substring(2))));
        verify(quests, never()).completeQuest(anyInt(), anyBoolean());
        verify(chr).write(org.mockito.ArgumentMatchers.any());
    }

    private static byte[] accepted(int count) {
        return WvsContext.message(MessagePacket.systemMessage(count + " Daily Quest(s) accepted.")).getData();
    }

    private static SchedulerContent questRow(int questId, List<Integer> linkQuests) {
        return new SchedulerContent("quest", questId, linkQuests, 0, 0, 0, "", 0);
    }

    private void sendAcceptAll() {
        MaplePlannerHandler.handleMaplePlannerModified(chr, new InPacket(new byte[]{3, 0, 0, 0}));
    }
}
