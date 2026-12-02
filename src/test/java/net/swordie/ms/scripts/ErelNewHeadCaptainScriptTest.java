package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import static org.junit.Assert.assertEquals;

/**
 * Erel Light's The New Head Captain: accepting Levy's call ends the quest so Black Shadow 1 (needs 61743 completed)
 * opens, instead of the dialog starting over on every click.
 */
public class ErelNewHeadCaptainScriptTest {

    private static String calls(int field, boolean yes) {
        try (var py = new PythonInterpreter()) {
            py.exec("class Recorder:\n"
                    + "    def __init__(self): self.calls = []\n"
                    + "    def getFieldID(self): return " + field + "\n"
                    + "    def sendNext(self, text): self.calls.append(('sendNext', text[:12]))\n"
                    + "    def sendAskYesNo(self, text):\n"
                    + "        self.calls.append(('sendAskYesNo',))\n"
                    + "        return " + (yes ? "True" : "False") + "\n"
                    + "    def __getattr__(self, name):\n"
                    + "        def call(*args):\n"
                    + "            self.calls.append((name,) + args)\n"
                    + "            return 0\n"
                    + "        return call\n"
                    + "sm = Recorder()\n"
                    + "parentID = 61743\n");
            py.execfile("scripts/quest/q61743s.py");
            return py.eval("str([c for c in sm.calls if c[0] in "
                    + "('sendNext', 'sendAskYesNo', 'startQuest', 'completeQuestNoRewards', 'warp')])").toString();
        }
    }

    @Test
    public void acceptingLevysCallCompletesTheQuestAndMovesErelToHelia() {
        assertEquals("[('sendNext', '#face0#Erel!'), ('sendAskYesNo',), ('startQuest', 61743), "
                        + "('completeQuestNoRewards', 61743), ('warp', 693007001, 0)]",
                calls(260010000, true));
    }

    @Test
    public void decliningLeavesTheQuestAvailable() {
        assertEquals("[('sendNext', '#face0#Erel!'), ('sendAskYesNo',)]", calls(260010000, false));
    }

    @Test
    public void namelessTownAndTheSafeHouseStopAtTheirOneLine() {
        assertEquals("[('sendNext', '#face0#Erel!')]", calls(450001000, true));
        assertEquals("[('sendNext', '#face0#I don')]", calls(931050500, true));
    }
}
