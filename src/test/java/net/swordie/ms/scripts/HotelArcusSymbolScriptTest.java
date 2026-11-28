package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** Finishing 'Til We Meet Again (38120) hands over Sacred Symbol: Arcus (Quest.wz Act is empty), once. */
public class HotelArcusSymbolScriptTest {
    private static final String RECORDER = "class Recorder:\n"
            + "    def __init__(self, room, owned):\n"
            + "        self.steps = []\n"
            + "        self.room = room\n"
            + "        self.owned = owned\n"
            + "    def hasQuest(self, q): return True\n"
            + "    def hasQuestCompleted(self, q): return False\n"
            + "    def hasItem(self, i, n=1): return i in self.owned\n"
            + "    def canHold(self, i, n=1): return self.room\n"
            + "    def giveItem(self, i, n=1): self.steps.append('give %d' % i)\n"
            + "    def completeQuest(self, q): self.steps.append('complete %d' % q)\n"
            + "    def completeQuestNoRewards(self, q): self.steps.append('title quest %d' % q)\n"
            + "    def sendSayOkay(self, t): self.steps.append('say')\n"
            + "    def dispose(self): pass\n"
            + "    def __getattr__(self, name): return lambda *args: None\n";

    private static List<String> run(String script, boolean room, String owned) {
        try (var py = new PythonInterpreter()) {
            py.exec(RECORDER);
            py.exec("sm = Recorder(" + (room ? "True" : "False") + ", " + owned + ")");
            py.set("parentID", 38120);
            py.execfile(script);
            List<String> steps = new ArrayList<>();
            for (Object s : (Iterable<?>) py.eval("sm.steps").__tojava__(List.class)) {
                steps.add(s.toString());
            }
            return steps;
        }
    }

    @Test public void doneScriptGivesTheMedalAndTheArcusSymbol() {
        assertEquals(List.of("give 1143244", "give 1713001", "title quest 38121"),
                run("scripts/quest/done_38120.py", true, "[]"));
    }

    @Test public void doneScriptDoesNotGiveASecondSymbol() {
        assertEquals(List.of("give 1143244", "title quest 38121"),
                run("scripts/quest/done_38120.py", true, "[1713001]"));
    }

    @Test public void endScriptWaitsForRoomForTheSymbol() {
        assertEquals(List.of("say"), run("scripts/quest/q38120e.py", false, "[]"));
        assertEquals(List.of("complete 38120"), run("scripts/quest/q38120e.py", true, "[]"));
    }
}
