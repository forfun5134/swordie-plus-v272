package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * Reclaiming a Memory (39601), Adele's memory quest: its start script starts it with j and q already counting the
 * Sword's Calling and Hidden Memory quests finished before it.
 */
public class AdeleReclaimingAMemoryScriptTest {
    private static final int RECLAIMING_A_MEMORY = 39601;

    private static List<String> run(String completed) {
        try (var py = new PythonInterpreter()) {
            py.exec("class Recorder:\n"
                    + "    def __init__(self):\n"
                    + "        self.steps = []\n"
                    + "        self.done = set([" + completed + "])\n"
                    + "    def hasQuest(self, quest): return False\n"
                    + "    def hasQuestCompleted(self, quest): return quest in self.done\n"
                    + "    def startQuest(self, quest): self.steps.append('start %d' % quest)\n"
                    + "    def setQuestEx(self, quest, values):\n"
                    + "        self.steps.append('ex %d %s' % (quest, ';'.join('%s=%s' % (k, values[k]) for k in sorted(values))))\n"
                    + "    def sendNext(self, text): self.steps.append('say')\n"
                    + "    def __getattr__(self, name): return lambda *args: None\n"
                    + "sm = Recorder()\n");
            py.set("parentID", RECLAIMING_A_MEMORY);
            py.execfile("scripts/quest/q39601s.py");
            List<String> steps = new ArrayList<>();
            for (Object step : (Iterable<?>) py.eval("sm.steps").__tojava__(List.class)) {
                steps.add(step.toString());
            }
            return steps;
        }
    }

    @Test
    public void startsRightAfterTheFirstJobWithOneSwordsCalling() {
        assertEquals(List.of("say", "start 39601", "ex 39601 j=1;q=0"), run("39651"));
    }

    @Test
    public void countsTheQuestsAlreadyFinishedAsOnGms() {
        assertEquals(List.of("say", "start 39601", "ex 39601 j=2;q=3"),
                run("39651, 39652, 39650, 39661, 39662, 39663"));
    }
}
