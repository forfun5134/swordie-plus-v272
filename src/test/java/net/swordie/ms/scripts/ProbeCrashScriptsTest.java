package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import static org.junit.Assert.assertEquals;

/**
 * Scripts the script probe saw fail: Sengoku's stage exit (StageOutSengo) passed the character to warpInstanceOut,
 * the jewel craft NPC (9000131, open_jewelCraft) picked from an empty list when nothing could be enhanced, and
 * scripts that only run with their caller's bindings or in their own maps failed when started bare or elsewhere.
 */
public class ProbeCrashScriptsTest {

    private static final int SENGOKU_STAGE = 744000021;
    private static final int SENGOKU_EXIT = 744000020;
    private static final int ENHANCE = 2;
    private static final int OTHER_MAP = 180000106;

    private static PythonInterpreter run(String script, int fieldId, int answer) {
        var py = new PythonInterpreter();
        py.exec("class Inventory:\n"
                + "    def getItems(self): return []\n"
                + "class Chr:\n"
                + "    def getFieldID(self): return " + fieldId + "\n"
                + "    def getInstance(self): return None\n"
                + "    def getInventoryByType(self, t): return Inventory()\n"
                + "class Recorder:\n"
                + "    def __init__(self):\n"
                + "        self.calls = []\n"
                + "    def __getattr__(self, name):\n"
                + "        def call(*args):\n"
                + "            self.calls.append((name,) + args)\n"
                + "            return " + answer + "\n"
                + "        return call\n"
                + "chr = Chr()\n"
                + "sm = Recorder()\n");
        py.execfile(script);
        return py;
    }

    @Test
    public void sengokuStageExitWarpsOut() {
        try (var py = run("scripts/portal/StageOutSengo.py", SENGOKU_STAGE, 1)) {
            assertEquals("('warpInstanceOut', " + SENGOKU_EXIT + ")", py.eval("str(sm.calls[-1])").toString());
        }
    }

    @Test
    public void jewelCraftSaysWhenNothingCanBeEnhanced() {
        try (var py = run("scripts/npc/open_jewelCraft.py", 0, ENHANCE)) {
            assertEquals("sendSayOkay", py.eval("sm.calls[-1][0]").toString());
        }
    }

    @Test
    public void itemBurningMissionStartedBareCloses() {
        try (var py = run("scripts/npc/IBP2606_mission.py", 0, 0)) {
            assertEquals("False", py.eval("str(any(c[0] == 'sendSayOkay' for c in sm.calls))").toString());
        }
    }

    @Test
    public void insightScriptsOutsideTheirMapsClose() {
        for (String script : new String[]{"scripts/npc/InsightNpc_Answer.py", "scripts/field/ZipanguScene_insightQuiz.py",
                "scripts/field/stormField_stageEff.py"}) {
            try (var py = run(script, OTHER_MAP, OTHER_MAP)) {
                assertEquals(script, "dispose", py.eval("sm.calls[-1][0]").toString());
                assertEquals(script, "False", py.eval("str(any(c[0] in ('sendNext', 'warp', 'createClock') for c in sm.calls))").toString());
            }
        }
    }
}
