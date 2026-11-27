package net.swordie.ms.scripts;

import net.swordie.ms.constants.BossConstants;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Lucid's Gate NPCs (phase 1 west_450004150, phase 2 out_450004250) leave to the entrance map, 450004000. */
public class LucidExitScriptTest {
    private static final int LUCID_ENTRANCE = 450004000;

    private static int exitTarget(String script, boolean mobsInField) {
        try (var py = new PythonInterpreter()) {
            py.exec("class Recorder:\n"
                    + "    def __init__(self):\n"
                    + "        self.out = 0\n"
                    + "    def hasMobsInField(self): return " + (mobsInField ? "True" : "False") + "\n"
                    + "    def sendAskYesNo(self, text): return True\n"
                    + "    def warpInstanceOut(self, field): self.out = field\n"
                    + "    def __getattr__(self, name): return lambda *args: None\n"
                    + "sm = Recorder()\n");
            py.execfile("scripts/npc/" + script + ".py");
            return py.eval("sm.out").asInt();
        }
    }

    @Test public void phaseOneGateLeavesToTheEntrance() {
        assertEquals(LUCID_ENTRANCE, exitTarget("west_450004150", true));
        assertEquals(LUCID_ENTRANCE, exitTarget("west_450004150", false));
    }

    @Test public void phaseTwoFieldsAreOnlyTheThreeInstanceMaps() {
        for (int id : new int[]{450003920, 450004250, 450004550}) {
            assertTrue(id + "", BossConstants.isLucidPhase2Field(id));
            assertFalse(id + "", BossConstants.isLucidPhase1Field(id));
            // the next map is the reward map in the same set
            assertEquals(id + 40 + (id == 450003920 ? 0 : 10),
                    id + BossConstants.lucidStep(id));
        }
        for (int id : new int[]{450003840, 450004150, 450004450, 450004100, 450004300, 180010054, 180000156, 180000057, 0})
            assertFalse(id + "", BossConstants.isLucidPhase2Field(id));
    }

    @Test public void phaseTwoGateLeavesToTheEntrance() {
        assertEquals(LUCID_ENTRANCE, exitTarget("out_450004250", true));
        assertEquals(LUCID_ENTRANCE, exitTarget("out_450004250", false));
    }
}
