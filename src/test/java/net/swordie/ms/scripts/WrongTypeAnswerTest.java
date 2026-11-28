package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;

/** A bot answered q37701s:68's text box with a number; the script died with a ClassCastException. */
public class WrongTypeAnswerTest {

    private final Char chr = spy(MockUtil.createChar());
    private ScriptManagerImpl sm;
    private ScriptInfo quest;

    @Before
    public void setUp() {
        doNothing().when(chr).dispose();
        doNothing().when(chr).write(any(OutPacket.class));
        sm = new ScriptManagerImpl(chr);
        quest = new ScriptInfo(ScriptType.Quest, null, 37701, "q37701s");
        quest.setActive(true);
        sm.getScripts().put(ScriptType.Quest, quest);
        sm.setLastActiveScriptType(ScriptType.Quest);
    }

    @Test
    public void aNumberAnswerToATextBoxEndsTheScriptQuietly() {
        quest.addResponse(7);
        NullPointerException stop = assertThrows(NullPointerException.class, () -> sm.sendAskText("Name?", "", (short) 0, (short) 12));
        assertTrue(stop.getMessage().startsWith(ScriptManagerImpl.INTENDED_NPE_MSG));
    }

    @Test
    public void aTextAnswerToATextBoxIsReturned() {
        quest.addResponse("hello");
        assertEquals("hello", sm.sendAskText("Name?", "", (short) 0, (short) 12));
    }

    @Test
    public void aTextAnswerToANumberBoxEndsTheScriptQuietly() {
        quest.addResponse("hello");
        assertThrows(NullPointerException.class, () -> sm.sendAskNumber("How many?", 1, 0, 9));
    }

    @Test
    public void aNumberAnswerToANumberBoxIsReturned() {
        quest.addResponse(5);
        assertEquals(5, sm.sendAskNumber("How many?", 1, 0, 9));
    }
}
