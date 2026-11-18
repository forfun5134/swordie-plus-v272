package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import static org.junit.Assert.assertEquals;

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

    @Test public void phaseTwoGateLeavesToTheEntrance() {
        assertEquals(LUCID_ENTRANCE, exitTarget("out_450004250", true));
        assertEquals(LUCID_ENTRANCE, exitTarget("out_450004250", false));
    }
}
