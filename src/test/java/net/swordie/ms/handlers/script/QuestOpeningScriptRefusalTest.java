package net.swordie.ms.handlers.script;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.enums.QuestType;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.QuestSayData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class QuestOpeningScriptRefusalTest {

    private static final int GOLLUX_FACE_OF_FEAR = 17534;
    private static final int HEART_TREE_GUARDIAN = 9390120;
    private static final String REASON = "Complete '[Gollux] The Cracks of Corruption' first.";

    @Before
    public void clearRefusalThrottle() throws Exception {
        var refusals = QuestHandler.class.getDeclaredField("lastRefusalAt");
        refusals.setAccessible(true);
        ((Map<?, ?>) refusals.get(null)).clear();
    }

    private static InPacket openingScriptPacket(int questId, int npcId) {
        ByteBuffer buf = ByteBuffer.allocate(9).order(ByteOrder.LITTLE_ENDIAN);
        buf.put(QuestType.QuestReq_OpeningScript.getVal());
        buf.putInt(questId);
        buf.putInt(npcId);
        return new InPacket(buf.array());
    }

    @Test
    public void openingScriptWithoutStopLinesTellsWhyInChat() {
        Client client = mock(Client.class);
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getId()).thenReturn(42);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.getScriptManager()).thenReturn(sm);
        when(qm.canStartQuest(GOLLUX_FACE_OF_FEAR)).thenReturn(false);
        when(qm.stopReason(GOLLUX_FACE_OF_FEAR, 0, HEART_TREE_GUARDIAN)).thenReturn("quest");
        when(qm.playerReasonCantStart(GOLLUX_FACE_OF_FEAR)).thenReturn(REASON);
        when(sm.questStopLines(GOLLUX_FACE_OF_FEAR, 0, HEART_TREE_GUARDIAN, "quest")).thenReturn(List.of());

        QuestInfo qi = new QuestInfo();
        qi.setQuestID(GOLLUX_FACE_OF_FEAR);
        qi.setStartScript("q17534s");
        qi.setStartNpc(HEART_TREE_GUARDIAN);

        try (MockedStatic<QuestData> data = Mockito.mockStatic(QuestData.class)) {
            data.when(() -> QuestData.getQuestInfoById(GOLLUX_FACE_OF_FEAR)).thenReturn(qi);
            QuestHandler.handleUserQuestRequest(client, openingScriptPacket(GOLLUX_FACE_OF_FEAR, HEART_TREE_GUARDIAN));
        }

        verify(chr).chatMessage(REASON);
        verify(sm, never()).startScript(anyInt(), anyString(), any(ScriptType.class), anyMap());
    }

    @Test
    public void openingScriptWithStopLinesPlaysDialogueWithoutChatFallback() {
        Client client = mock(Client.class);
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getId()).thenReturn(42);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.getScriptManager()).thenReturn(sm);
        when(qm.canStartQuest(GOLLUX_FACE_OF_FEAR)).thenReturn(false);
        when(qm.stopReason(GOLLUX_FACE_OF_FEAR, 0, HEART_TREE_GUARDIAN)).thenReturn("quest");
        when(qm.playerReasonCantStart(GOLLUX_FACE_OF_FEAR)).thenReturn(REASON);
        when(sm.questStopLines(GOLLUX_FACE_OF_FEAR, 0, HEART_TREE_GUARDIAN, "quest"))
                .thenReturn(List.of(mock(QuestSayData.Line.class)));

        QuestInfo qi = new QuestInfo();
        qi.setQuestID(GOLLUX_FACE_OF_FEAR);
        qi.setStartScript("q17534s");
        qi.setStartNpc(HEART_TREE_GUARDIAN);

        try (MockedStatic<QuestData> data = Mockito.mockStatic(QuestData.class)) {
            data.when(() -> QuestData.getQuestInfoById(GOLLUX_FACE_OF_FEAR)).thenReturn(qi);
            QuestHandler.handleUserQuestRequest(client, openingScriptPacket(GOLLUX_FACE_OF_FEAR, HEART_TREE_GUARDIAN));
        }

        verify(sm).startScript(eq(GOLLUX_FACE_OF_FEAR), eq("questStop"), eq(ScriptType.Quest), anyMap());
        verify(chr, never()).chatMessage(anyString());
    }

    @Test
    public void openingScriptAutoStartRefusalStaysSilent() {
        Client client = mock(Client.class);
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getId()).thenReturn(42);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.getScriptManager()).thenReturn(sm);
        when(qm.canStartQuest(GOLLUX_FACE_OF_FEAR)).thenReturn(false);
        when(qm.playerReasonCantStart(GOLLUX_FACE_OF_FEAR)).thenReturn(REASON);

        QuestInfo qi = new QuestInfo();
        qi.setQuestID(GOLLUX_FACE_OF_FEAR);
        qi.setStartScript("q17534s");
        qi.setStartNpc(HEART_TREE_GUARDIAN);
        qi.setNormalAutoStart(true);

        try (MockedStatic<QuestData> data = Mockito.mockStatic(QuestData.class)) {
            data.when(() -> QuestData.getQuestInfoById(GOLLUX_FACE_OF_FEAR)).thenReturn(qi);
            QuestHandler.handleUserQuestRequest(client, openingScriptPacket(GOLLUX_FACE_OF_FEAR, HEART_TREE_GUARDIAN));
        }

        verify(chr, never()).chatMessage(anyString());
        verify(sm, never()).startScript(anyInt(), anyString(), any(ScriptType.class), anyMap());
    }
}
