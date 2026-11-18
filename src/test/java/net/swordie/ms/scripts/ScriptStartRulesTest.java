package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import javax.script.Bindings;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.spy;

/** When a script start is refused, and what a started script is bound to. */
public class ScriptStartRulesTest {

    private static final int QUEST = 1234;
    private static final int LIBAE = 9201875;
    private static final int MAIN_HALL_ELEVATOR = 2;
    private final Char chr = spy(MockUtil.createChar());
    private final ScriptManagerImpl sm = new ScriptManagerImpl(chr);

    @Test
    public void noTypeAndAQuestUnderAnotherScriptAreRefused() {
        assertTrue(sm.refusesStart(QUEST, "q1234s", ScriptType.None));
        assertFalse(sm.refusesStart(QUEST, "q1234s", ScriptType.Quest));
        sm.setLastActiveScriptType(ScriptType.Npc);
        assertTrue(sm.refusesStart(QUEST, "q1234s", ScriptType.Quest));
    }

    @Test
    public void aQuestScriptsNameSaysStartOrResign() {
        Bindings start = sm.startBindings(QUEST, 0, "q1234s", ScriptType.Quest, null, null);
        assertEquals(true, start.get("startQuest"));
        assertEquals(false, start.get("resignQuest"));
        assertEquals(QUEST, start.get("parentID"));
        Bindings given = sm.startBindings(QUEST, 0, "q1234s", ScriptType.Quest, Map.of("startQuest", false), null);
        assertEquals(false, given.get("startQuest"));
    }

    @Test
    public void aPortalScriptSpeaksAsNoNpcAfterAnNpcTalk() {
        sm.setStartSpeaker(LIBAE, ScriptType.Npc);
        assertEquals(LIBAE, sm.getNpcScriptInfo().getTemplateID());
        sm.setStartSpeaker(MAIN_HALL_ELEVATOR, ScriptType.Portal);
        assertEquals(0, sm.getNpcScriptInfo().getTemplateID());
    }
}
