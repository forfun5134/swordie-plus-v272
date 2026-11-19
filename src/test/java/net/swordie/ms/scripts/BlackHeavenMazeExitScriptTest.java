package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import static org.junit.Assert.assertEquals;

/**
 * Black Heaven Maze 7 (310070490) east00, script pt_310070490_E: Map.wz pairs it with the Core Entrance
 * (350060300), whose out00 (portal 2, blackHeaven_boss_back) leads back to east00.
 */
public class BlackHeavenMazeExitScriptTest {

    private static final String SCRIPT = "scripts/portal/pt_310070490_E.py";
    private static final String BACK_SCRIPT = "scripts/portal/blackHeaven_boss_back.py";
    private static final int MAZE_7 = 310070490;
    private static final int MAZE_7_EAST = 4;
    private static final int CORE_ENTRANCE = 350060300;
    private static final int CORE_ENTRANCE_OUT = 2;

    private static String calls(String script, int fieldId) {
        try (var py = new PythonInterpreter()) {
            py.exec("class Recorder:\n"
                    + "    def __init__(self):\n"
                    + "        self.calls = []\n"
                    + "    def getFieldID(self): return " + fieldId + "\n"
                    + "    def __getattr__(self, name):\n"
                    + "        def call(*args):\n"
                    + "            self.calls.append((name,) + args)\n"
                    + "            return 0\n"
                    + "        return call\n"
                    + "sm = Recorder()\n");
            py.execfile(script);
            return py.eval("str(sm.calls)").toString();
        }
    }

    @Test
    public void mazeSevensEastExitLeadsIntoTheCoreEntrance() {
        assertEquals("[('warp', " + CORE_ENTRANCE + ", " + CORE_ENTRANCE_OUT + "), ('dispose',)]",
                calls(SCRIPT, MAZE_7));
    }

    @Test
    public void theCoreEntrancesWayOutLeadsBackToTheSamePortal() {
        assertEquals("[('warp', " + MAZE_7 + ", " + MAZE_7_EAST + ")]", calls(BACK_SCRIPT, CORE_ENTRANCE));
    }

    @Test
    public void elsewhereItDoesNothing() {
        assertEquals("[('dispose',)]", calls(SCRIPT, CORE_ENTRANCE));
    }
}
