package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import org.junit.Test;
import org.mockito.MockedStatic;

import javax.script.Bindings;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * scripts/quest/undefined.py standing in for a missing start script: [Collector's Request] Forgotten Hero's Will
 * (102009, startscript q102009s, "Accept to move to the next quest location") moves the character to the Act start
 * transferField once the quest starts, and only then.
 */
public class UndefinedQuestStartTransferTest {
    private static final int FORGOTTEN_HEROS_WILL = 102009;
    private static final int COLLECTOR = 9076138;

    private final ScriptEngine engine = new ScriptEngineManager().getEngineByName(ScriptManagerImpl.SCRIPT_ENGINE_NAME);

    private void run(ScriptManagerImpl sm, Char chr, int endNpc) throws Exception {
        QuestInfo info = mock(QuestInfo.class);
        when(info.getEndNpc()).thenReturn(endNpc);
        try (MockedStatic<QuestData> data = mockStatic(QuestData.class)) {
            data.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
            data.when(() -> QuestData.getQuestInfoById(FORGOTTEN_HEROS_WILL)).thenReturn(info);
            Bindings globals = engine.createBindings();
            globals.put("sm", sm);
            globals.put("chr", chr);
            globals.put("parentID", FORGOTTEN_HEROS_WILL);
            globals.put("startQuest", true);
            globals.put("resignQuest", false);
            globals.put("questNpc", 0);
            engine.eval(Files.readString(Path.of("scripts", "quest", "undefined.py")), globals);
        }
    }

    private static Char withQuests(QuestManager qm) {
        Char chr = mock(Char.class);
        when(chr.getQuestManager()).thenReturn(qm);
        return chr;
    }

    @Test
    public void aQuestStartedHereMovesToItsStartField() throws Exception {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(sm.hasQuest(FORGOTTEN_HEROS_WILL)).thenReturn(false, true);
        when(sm.questStartDialogue(FORGOTTEN_HEROS_WILL, 0)).thenReturn(true);
        QuestManager qm = mock(QuestManager.class);
        run(sm, withQuests(qm), COLLECTOR);
        verify(sm).questStartDialogue(FORGOTTEN_HEROS_WILL, 0);
        verify(qm).moveAfterScriptStart(FORGOTTEN_HEROS_WILL);
    }

    @Test
    public void aQuestDeclinedOrAlreadyStartedStays() throws Exception {
        ScriptManagerImpl declined = mock(ScriptManagerImpl.class);
        QuestManager qm = mock(QuestManager.class);
        run(declined, withQuests(qm), COLLECTOR);

        ScriptManagerImpl started = mock(ScriptManagerImpl.class);
        when(started.hasQuest(FORGOTTEN_HEROS_WILL)).thenReturn(true);
        run(started, withQuests(qm), COLLECTOR);

        verify(started, never()).questStartDialogue(anyInt(), anyInt());
        verify(qm, never()).moveAfterScriptStart(anyInt());
    }

    @Test
    public void aQuestFinishedOnStartDoesNotMoveToItsStartField() throws Exception {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(sm.hasQuest(FORGOTTEN_HEROS_WILL)).thenReturn(false, true);
        QuestManager qm = mock(QuestManager.class);
        Char chr = withQuests(qm);
        Quest quest = mock(Quest.class);
        when(quest.isComplete(chr)).thenReturn(true);
        when(qm.getQuestById(FORGOTTEN_HEROS_WILL)).thenReturn(quest);
        when(qm.meetsCompleteRequirements(FORGOTTEN_HEROS_WILL)).thenReturn(true);
        run(sm, chr, 0);
        verify(sm).completeQuestNoCheck(FORGOTTEN_HEROS_WILL);
        verify(qm, never()).moveAfterScriptStart(anyInt());
    }
}
