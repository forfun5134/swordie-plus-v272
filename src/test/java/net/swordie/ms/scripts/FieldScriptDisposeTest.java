package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.life.npc.NpcMessageType;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;

/** A map's entry script (g_reset in a boss waiting room) ending while an npc clicked right after arriving talks. */
public class FieldScriptDisposeTest {

    private static final int WAITING_ROOM = 450020000;
    private static final int PROTECTIVE_MASK = 3003808;

    private final Char chr = spy(MockUtil.createChar());
    private final ScriptManagerImpl sm = new ScriptManagerImpl(chr);
    private ThreadLocal<ScriptType> runningType;

    @Before
    @SuppressWarnings("unchecked")
    public void setUp() throws Exception {
        doNothing().when(chr).dispose();
        Field f = ScriptManagerImpl.class.getDeclaredField("RUNNING_SCRIPT_TYPE");
        f.setAccessible(true);
        runningType = (ThreadLocal<ScriptType>) f.get(null);
        ScriptInfo field = new ScriptInfo(ScriptType.Field, null, WAITING_ROOM, "g_reset");
        field.setActive(true);
        sm.getScripts().put(ScriptType.Field, field);
        ScriptInfo npc = new ScriptInfo(ScriptType.Npc, null, PROTECTIVE_MASK, "ptBossIn");
        npc.setActive(true);
        sm.getScripts().put(ScriptType.Npc, npc);
        sm.setLastActiveScriptType(ScriptType.Npc);
        sm.getNpcScriptInfo().setMessageType(NpcMessageType.AskYesNo);
        chr.setTalkingToNpc(true);
    }

    @After
    public void tearDown() {
        runningType.remove();
    }

    @Test
    public void theFieldScriptsDisposeLeavesTheNpcDialogOpen() {
        runningType.set(ScriptType.Field);
        sm.dispose(false);
        assertEquals(NpcMessageType.AskYesNo, sm.getNpcScriptInfo().getMessageType());
        assertTrue(sm.isActive(ScriptType.Npc));
        assertEquals(ScriptType.Npc, sm.getLastActiveScriptType());
        assertTrue(chr.isTalkingToNpc());
    }

    @Test
    public void theNpcScriptsOwnDisposeStillClosesIt() {
        runningType.set(ScriptType.Npc);
        sm.dispose(false);
        assertNull(sm.getNpcScriptInfo().getMessageType());
        assertTrue(!sm.isActive(ScriptType.Npc));
    }
}
