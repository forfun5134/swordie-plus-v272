package net.swordie.ms.world.eventlist;

import net.swordie.ms.handlers.life.NpcHandler;
import net.swordie.ms.life.npc.Npc;
import net.swordie.ms.loaders.NpcData;
import org.junit.After;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * The Event List's "[Hyper Blink] World Inside the Hat" (EVENT_LIST_ENTRY_REQUEST category 2, entry 2) opens
 * Spiegelmann's own dialog as a click on him does: GMS answers with his "What can I do for you?" menu, then "Welcome!
 * Take a good look inside the hat!" and the warp after Yes (gms-1115-v272-bowmaster 1355 Channel 1 14:26:01.007,
 * 14:41:39.650, 14:50:01.949, 14:57:59.530). Before, the click looked for 9063173.py and showed his idle line.
 */
public class EventListNpcClickTest {

    private static final int HAT_CATEGORY = 2;
    private static final int HAT_ENTRY = 2;
    private static final int SPIEGELMANN = 9063173;
    /** Npc.wz 9063173.img/info/script/0/script */
    private static final String NPC_WZ_SCRIPT = "npc_9063173";

    private Npc before;
    private boolean replaced;

    private void spiegelmann(String script) {
        Npc npc = new Npc(SPIEGELMANN);
        if (script != null) {
            npc.getScripts().put(0, script);
        }
        before = NpcData.getBaseNpcs().put(SPIEGELMANN, npc);
        replaced = true;
    }

    @After
    public void restore() {
        if (!replaced) {
            return;
        }
        if (before == null) {
            NpcData.getBaseNpcs().remove(SPIEGELMANN);
        } else {
            NpcData.getBaseNpcs().put(SPIEGELMANN, before);
        }
    }

    @Test
    public void theHatEntryIsSpiegelmannsClick() {
        EventList.Entry entry = EventList.find(HAT_CATEGORY, HAT_ENTRY);
        assertEquals(EventList.ClickKind.NPC, entry.click().kind());
        assertEquals(SPIEGELMANN, entry.click().value());
    }

    @Test
    public void theClickRunsHisNpcWzScript() {
        spiegelmann(NPC_WZ_SCRIPT);
        assertEquals(NPC_WZ_SCRIPT, NpcHandler.scriptName(SPIEGELMANN));
    }

    @Test
    public void anNpcWithoutAScriptRunsItsId() {
        spiegelmann(null);
        assertEquals(String.valueOf(SPIEGELMANN), NpcHandler.scriptName(SPIEGELMANN));
    }
}
