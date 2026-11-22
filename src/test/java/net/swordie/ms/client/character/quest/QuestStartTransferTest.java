package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.handlers.script.QuestHandler;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * Quest.wz Act's start transferField: [Collector's Request] Sayram's Traces (102005) moves the character to El Nath
 * (211000000) at portal outPT once, right after the accept, as GMS does after the client's AfterActSuccess (07).
 */
public class QuestStartTransferTest {
    private static final int SAYRAMS_TRACES = 102005;
    /** Quest.wz Act/0 sends it to 401050000, and scripts/quest/start_31492.py makes that move itself */
    private static final int HOOKED_QUEST = 31492;
    private static final int EL_NATH = 211000000;
    private static final int LEAFRE = 240000000;
    private static final byte ACCEPT = 1;
    private static final byte AFTER_ACT_SUCCESS = 7;
    private static final byte LATER_STEP = 6;
    /** [Hyper Blink] Worlds Beyond: Check/1 failscript q102448f, Spiegelmann's quest */
    private static final int WORLDS_BEYOND = 102448;
    private static final int SPIEGELMANN = 9063175;

    private static QuestInfo transferringTo(int questId, Integer start) {
        QuestInfo qi = mock(QuestInfo.class);
        Map<Integer, Integer> fields = new HashMap<>();
        if (start != null) {
            fields.put(0, start);
        }
        when(qi.getQuestID()).thenReturn(questId);
        when(qi.getTransferFields()).thenReturn(fields);
        when(qi.getFailScript()).thenReturn("");
        return qi;
    }

    /** A living character on a town map, out of any instance, that keeps the accept mark as Char does. */
    private static Char standingIn(int fieldId, Field target) {
        Char chr = mock(Char.class);
        when(chr.getFieldID()).thenReturn(fieldId);
        when(chr.getHP()).thenReturn(100);
        Field here = mock(Field.class, RETURNS_DEEP_STUBS);
        when(here.getId()).thenReturn(fieldId);
        when(here.isChannelField()).thenReturn(true);
        when(here.getInfo().isTown()).thenReturn(true);
        when(chr.getField()).thenReturn(here);
        when(chr.getOrCreateFieldByCurrentInstanceType(anyInt())).thenReturn(target);
        long[] mark = new long[2];
        doAnswer(inv -> {
            mark[0] = inv.<Integer>getArgument(0);
            mark[1] = inv.<Long>getArgument(1);
            return null;
        }).when(chr).setJustAcceptedQuest(anyInt(), anyLong());
        when(chr.getJustAcceptedQuestId()).thenAnswer(inv -> (int) mark[0]);
        when(chr.getJustAcceptedAt()).thenAnswer(inv -> mark[1]);
        return chr;
    }

    private static Field elNath(Portal outPT) {
        Field field = mock(Field.class, RETURNS_DEEP_STUBS);
        when(field.getId()).thenReturn(EL_NATH);
        when(field.getInfo().getPortalByName("outPT")).thenReturn(outPT);
        return field;
    }

    private static QuestManager questsOf(Char chr, int questId) {
        QuestManager qm = spy(new QuestManager(chr));
        doReturn(true).when(qm).hasQuestInProgress(questId);
        return qm;
    }

    private static FieldInfo plainMap() {
        FieldInfo info = mock(FieldInfo.class);
        when(info.getTimeLimit()).thenReturn(0);
        return info;
    }

    /** Runs moves with Quest.wz starting questId at start, and target as the destination's map data. */
    private static void withData(int questId, Integer start, FieldInfo target, Runnable moves) {
        QuestInfo qi = transferringTo(questId, start);
        try (MockedStatic<QuestData> data = mockStatic(QuestData.class);
             MockedStatic<FieldData> fields = mockStatic(FieldData.class)) {
            data.when(() -> QuestData.getQuestInfoById(questId)).thenReturn(qi);
            fields.when(() -> FieldData.getFieldInfoById(anyInt())).thenReturn(target);
            moves.run();
        }
    }

    @Test
    public void theAcceptsMoveHappensOnceAtItsPortal() {
        Portal outPT = mock(Portal.class);
        Field field = elNath(outPT);
        Char chr = standingIn(LEAFRE, field);
        QuestManager qm = questsOf(chr, SAYRAMS_TRACES);
        withData(SAYRAMS_TRACES, EL_NATH, plainMap(), () -> {
            qm.markJustAccepted(SAYRAMS_TRACES);
            qm.moveToStartTransferField(SAYRAMS_TRACES);
            qm.moveToStartTransferField(SAYRAMS_TRACES);
            qm.moveToStartTransferField(SAYRAMS_TRACES);
        });
        verify(chr).getOrCreateFieldByCurrentInstanceType(EL_NATH);
        verify(chr, times(1)).warp(field, outPT);
    }

    @Test
    public void a07WithoutItsAcceptMovesNothing() {
        Char chr = standingIn(LEAFRE, elNath(mock(Portal.class)));
        QuestManager qm = questsOf(chr, SAYRAMS_TRACES);
        withData(SAYRAMS_TRACES, EL_NATH, plainMap(), () -> {
            qm.moveToStartTransferField(SAYRAMS_TRACES);
            qm.markJustAccepted(SAYRAMS_TRACES + 1);
            qm.moveToStartTransferField(SAYRAMS_TRACES);
        });
        verify(chr, never()).warp(any(Field.class), any(Portal.class));
    }

    @Test
    public void a07ArrivingAfterTheWindowMovesNothing() {
        Char chr = standingIn(LEAFRE, elNath(mock(Portal.class)));
        QuestManager qm = questsOf(chr, SAYRAMS_TRACES);
        withData(SAYRAMS_TRACES, EL_NATH, plainMap(), () -> {
            chr.setJustAcceptedQuest(SAYRAMS_TRACES,
                    System.currentTimeMillis() - QuestManager.START_TRANSFER_WINDOW_MS - 1);
            qm.moveToStartTransferField(SAYRAMS_TRACES);
        });
        verify(chr, never()).warp(any(Field.class), any(Portal.class));
        verify(chr).setJustAcceptedQuest(0, 0);
    }

    private static void refusedWhen(Consumer<Char> state) {
        Char chr = standingIn(LEAFRE, elNath(mock(Portal.class)));
        state.accept(chr);
        QuestManager qm = questsOf(chr, SAYRAMS_TRACES);
        withData(SAYRAMS_TRACES, EL_NATH, plainMap(), () -> {
            qm.markJustAccepted(SAYRAMS_TRACES);
            qm.moveToStartTransferField(SAYRAMS_TRACES);
        });
        verify(chr, never()).getOrCreateFieldByCurrentInstanceType(anyInt());
        verify(chr, never()).warp(any(Field.class), any(Portal.class));
    }

    @Test
    public void deadInAnInstanceOrOnAMapThatCantBeLeftStays() {
        refusedWhen(chr -> when(chr.getHP()).thenReturn(0));
        refusedWhen(chr -> when(chr.getInstance()).thenReturn(mock(Instance.class)));
        refusedWhen(chr -> when(chr.getField().isChannelField()).thenReturn(false));
        refusedWhen(chr -> when(chr.getField()).thenReturn(null));
    }

    @Test
    public void timedMapsAndBossWaitingRoomsAreNotEntered() {
        FieldInfo timed = mock(FieldInfo.class);
        when(timed.getTimeLimit()).thenReturn(600);
        FieldInfo waitingRoom = mock(FieldInfo.class);
        when(waitingRoom.getOnUserEnter()).thenReturn(FieldConstants.WAITING_ROOM_ENTER_SCRIPT);
        for (FieldInfo target : new FieldInfo[]{timed, waitingRoom, null}) {
            Char chr = standingIn(LEAFRE, elNath(mock(Portal.class)));
            QuestManager qm = questsOf(chr, SAYRAMS_TRACES);
            withData(SAYRAMS_TRACES, EL_NATH, target, () -> {
                qm.markJustAccepted(SAYRAMS_TRACES);
                qm.moveToStartTransferField(SAYRAMS_TRACES);
            });
            verify(chr, never()).warp(any(Field.class), any(Portal.class));
        }
    }

    @Test
    public void staysWithoutAStartFieldOrWhenAlreadyThere() {
        for (Integer start : new Integer[]{null, 0, GameConstants.NO_MAP_ID, EL_NATH}) {
            Char chr = standingIn(EL_NATH, elNath(mock(Portal.class)));
            QuestManager qm = questsOf(chr, SAYRAMS_TRACES);
            withData(SAYRAMS_TRACES, start, plainMap(), () -> {
                qm.markJustAccepted(SAYRAMS_TRACES);
                qm.moveToStartTransferField(SAYRAMS_TRACES);
            });
            verify(chr, never()).warp(any(Field.class), any(Portal.class));
        }
    }

    @Test
    public void aQuestWhoseStartSceneMovesItselfIsNotMovedAgain() {
        Char chr = standingIn(LEAFRE, elNath(mock(Portal.class)));
        QuestManager qm = questsOf(chr, HOOKED_QUEST);
        withData(HOOKED_QUEST, 401050000, plainMap(), () -> {
            qm.markJustAccepted(HOOKED_QUEST);
            qm.moveToStartTransferField(HOOKED_QUEST);
        });
        verify(chr, never()).warp(any(Field.class), any(Portal.class));
    }

    @Test
    public void aScriptStartMovesAtOnceAndOnlyOnce() {
        Portal outPT = mock(Portal.class);
        Field field = elNath(outPT);
        Char chr = standingIn(LEAFRE, field);
        QuestManager qm = questsOf(chr, SAYRAMS_TRACES);
        withData(SAYRAMS_TRACES, EL_NATH, plainMap(), () -> {
            qm.moveAfterScriptStart(SAYRAMS_TRACES);
            qm.moveToStartTransferField(SAYRAMS_TRACES);
        });
        verify(chr, times(1)).warp(field, outPT);
    }

    private static void request(QuestManager qm, byte type) {
        Char chr = mock(Char.class);
        when(chr.getQuestManager()).thenReturn(qm);
        Client client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        byte[] bytes = ByteBuffer.allocate(type == ACCEPT ? 9 : 5).order(ByteOrder.LITTLE_ENDIAN)
                .put(type).putInt(SAYRAMS_TRACES).array();
        QuestInfo qi = transferringTo(SAYRAMS_TRACES, EL_NATH);
        try (MockedStatic<QuestData> data = mockStatic(QuestData.class)) {
            data.when(() -> QuestData.getQuestInfoById(SAYRAMS_TRACES)).thenReturn(qi);
            QuestHandler.handleUserQuestRequest(client, new InPacket(bytes));
        }
    }

    @Test
    public void theAcceptMarksTheQuestAndThe07AsksForTheMove() {
        QuestManager qm = mock(QuestManager.class);
        when(qm.canStartQuest(SAYRAMS_TRACES)).thenReturn(true);
        request(qm, ACCEPT);
        verify(qm).markJustAccepted(SAYRAMS_TRACES);

        QuestManager after = mock(QuestManager.class);
        request(after, AFTER_ACT_SUCCESS);
        verify(after).moveToStartTransferField(SAYRAMS_TRACES);
        verify(after, never()).markJustAccepted(anyInt());
    }

    /** USER_QUEST_REQUEST 06 as the client sends it at the quest's NPC: quest, NPC, then two shorts. */
    private static void laterStep(Char chr, int questId) {
        Client client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        byte[] bytes = ByteBuffer.allocate(13).order(ByteOrder.LITTLE_ENDIAN).put(LATER_STEP).putInt(questId)
                .putInt(SPIEGELMANN).putShort((short) 0x011B).putShort((short) 2).array();
        QuestHandler.handleUserQuestRequest(client, new InPacket(bytes));
    }

    /** A character with Sayram's Traces in progress (and, for Act/1, completed) in the given state. */
    private static Char laterStepsFrom(Consumer<Char> state) {
        Char chr = standingIn(LEAFRE, elNath(mock(Portal.class)));
        state.accept(chr);
        QuestManager qm = questsOf(chr, SAYRAMS_TRACES);
        doReturn(true).when(qm).hasQuestCompleted(SAYRAMS_TRACES);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.hasQuestInProgress(SAYRAMS_TRACES)).thenReturn(true);
        return chr;
    }

    @Test
    public void laterStepsMoveNobodyAliveDeadOrInAnInstance() {
        Consumer<Char> alive = chr -> { };
        Consumer<Char> dead = chr -> when(chr.getHP()).thenReturn(0);
        Consumer<Char> inInstance = chr -> when(chr.getInstance()).thenReturn(mock(Instance.class));
        for (Consumer<Char> state : List.of(alive, dead, inInstance)) {
            Char chr = laterStepsFrom(state);
            withData(SAYRAMS_TRACES, EL_NATH, plainMap(), () -> {
                laterStep(chr, SAYRAMS_TRACES);
                laterStep(chr, SAYRAMS_TRACES);
                laterStep(chr, SAYRAMS_TRACES);
            });
            verify(chr, never()).getOrCreateFieldByCurrentInstanceType(anyInt());
            verify(chr, never()).warp(any(Field.class), any(Portal.class));
            verify(chr, never()).warp(any(Field.class));
        }
    }

    @Test
    public void aLaterStepLeavesTheAcceptsMoveToIts07() {
        Portal outPT = mock(Portal.class);
        Field field = elNath(outPT);
        Char chr = standingIn(LEAFRE, field);
        QuestManager qm = questsOf(chr, SAYRAMS_TRACES);
        when(chr.getQuestManager()).thenReturn(qm);
        withData(SAYRAMS_TRACES, EL_NATH, plainMap(), () -> {
            qm.markJustAccepted(SAYRAMS_TRACES);
            laterStep(chr, SAYRAMS_TRACES);
            verify(chr, never()).warp(any(Field.class), any(Portal.class));
            qm.moveToStartTransferField(SAYRAMS_TRACES);
            laterStep(chr, SAYRAMS_TRACES);
        });
        verify(chr, times(1)).warp(field, outPT);
    }

    /** gms-1111-v272-1111-night 2356 Channel 1 00:15:29.058: 06 for 102448 at Spiegelmann, his fail dialog 0.1 s later. */
    @Test
    public void theGmsLaterStepRunsTheFailScriptEachTime() {
        Char chr = standingIn(LEAFRE, elNath(mock(Portal.class)));
        QuestManager qm = questsOf(chr, WORLDS_BEYOND);
        when(chr.getQuestManager()).thenReturn(qm);
        ScriptManagerImpl scripts = mock(ScriptManagerImpl.class);
        when(chr.getScriptManager()).thenReturn(scripts);
        QuestInfo qi = transferringTo(WORLDS_BEYOND, null);
        when(qi.getFailScript()).thenReturn("q102448f");
        try (MockedStatic<QuestData> data = mockStatic(QuestData.class)) {
            data.when(() -> QuestData.getQuestInfoById(WORLDS_BEYOND)).thenReturn(qi);
            laterStep(chr, WORLDS_BEYOND);
            laterStep(chr, WORLDS_BEYOND);
        }
        verify(scripts, times(2)).startScript(WORLDS_BEYOND, "q102448f", ScriptType.Quest,
                Map.<String, Object>of("startQuest", false, "resignQuest", false, "questNpc", SPIEGELMANN));
        verify(chr, never()).warp(any(Field.class), any(Portal.class));
    }
}
