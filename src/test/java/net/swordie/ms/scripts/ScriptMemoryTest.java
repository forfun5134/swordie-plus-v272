package net.swordie.ms.scripts;

import net.swordie.ms.life.npc.NpcMessageType;
import net.swordie.ms.life.npc.NpcScriptInfo;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ScriptMemoryTest {

    @Test
    public void aDialogResetBeforeItIsRememberedClearsTheMemory() {
        ScriptMemory memory = new ScriptMemory();
        NpcScriptInfo said = new NpcScriptInfo();
        said.setMessageType(NpcMessageType.Say);
        memory.addMemoryInfo(said);
        assertEquals(1, memory.getMemory().size());
        NpcScriptInfo reset = new NpcScriptInfo();
        reset.setMessageType(NpcMessageType.Say);
        reset.reset();
        memory.addMemoryInfo(reset);
        assertEquals(0, memory.getMemory().size());
    }
}
