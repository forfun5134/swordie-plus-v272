package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import static org.junit.Assert.assertEquals;

/**
 * Mu Lung Dojo's back door (925020000 back00, enterBackStreet) on Ren's With Open Eyes (36844): GMS 271.5
 * 2026-11-08 0800 Channel 1 08:36:54.993 USER_PORTAL_SCRIPT_REQUEST back00, 08:36:55.078 SET_FIELD 925040000.
 */
public class DojoBackStreetScriptTest {

    private static final String SCRIPT = "scripts/portal/enterBackStreet.py";
    private static final int BACK_ALLEY = 925040000;
    private static final int REN_WITH_OPEN_EYES = 36844;

    private static PythonInterpreter run(int questInProgress) {
        var py = new PythonInterpreter();
        py.exec("class Recorder:\n"
                + "    def __init__(self):\n"
                + "        self.calls = []\n"
                + "    def hasQuest(self, q): return q == " + questInProgress + "\n"
                + "    def hasQuestCompleted(self, q): return False\n"
                + "    def __getattr__(self, name):\n"
                + "        def call(*args):\n"
                + "            self.calls.append((name,) + args)\n"
                + "            return 0\n"
                + "        return call\n"
                + "sm = Recorder()\n"
                + "chr = Recorder()\n");
        py.execfile(SCRIPT);
        return py;
    }

    @Test
    public void renOnWithOpenEyesGoesThroughToTheBackAlley() {
        try (var py = run(REN_WITH_OPEN_EYES)) {
            assertEquals("[('warp', " + BACK_ALLEY + ", 1), ('dispose',)]", py.eval("str(sm.calls)").toString());
        }
    }

    @Test
    public void withoutOneOfItsQuestsTheDoorStaysShut() {
        try (var py = run(0)) {
            assertEquals("[('dispose',)]", py.eval("str(sm.calls)").toString());
            assertEquals("[('chatMessage', \"You don't have permission to go back there.\")]",
                    py.eval("str(chr.calls)").toString());
        }
    }
}
