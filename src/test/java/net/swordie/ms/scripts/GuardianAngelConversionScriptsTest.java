package net.swordie.ms.scripts;

import net.swordie.ms.handlers.item.SetConversionScroll;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Chief Slime's quest 36019 hands over the Guardian Angel Ring Set Conversion Scroll (Item.wz 2539000 forceReplace). */
public class GuardianAngelConversionScriptsTest {

    private static final String RECORDER = "class Recorder:\n"
            + "    def __init__(self, active, done, room):\n"
            + "        self.steps = []\n"
            + "        self.active = active\n"
            + "        self.done = done\n"
            + "        self.room = room\n"
            + "    def hasQuest(self, q): return q in self.active\n"
            + "    def hasQuestCompleted(self, q): return q in self.done\n"
            + "    def hasItem(self, i, n=1): return False\n"
            + "    def canHold(self, i, n=1): return self.room\n"
            + "    def giveItem(self, i, n=1): self.steps.append('give %d' % i)\n"
            + "    def startQuest(self, q): self.steps.append('start %d' % q)\n"
            + "    def completeQuest(self, q): self.steps.append('complete %d' % q)\n"
            + "    def sendAskAccept(self, t): return True\n"
            + "    def sendSayOkay(self, t): self.steps.append('say')\n"
            + "    def __getattr__(self, name): return lambda *args: None\n";

    private static List<String> run(String script, boolean room, int[] active, int[] done) {
        try (var py = new PythonInterpreter()) {
            py.exec(RECORDER);
            py.exec("sm = Recorder(" + java.util.Arrays.toString(active) + ", " + java.util.Arrays.toString(done) + ", "
                    + (room ? "True" : "False") + ")");
            py.set("parentID", 36019);
            py.execfile(script);
            List<String> steps = new ArrayList<>();
            for (Object step : (Iterable<?>) py.eval("sm.steps").__tojava__(List.class)) {
                steps.add(step.toString());
            }
            return steps;
        }
    }

    @Test public void startsOnlyAfterTheCutestQuestIsDone() {
        assertEquals(List.of(), run("scripts/quest/q36019s.py", true, new int[]{}, new int[]{}));
        assertEquals(List.of("start 36019"), run("scripts/quest/q36019s.py", true, new int[]{}, new int[]{36013}));
    }

    @Test public void handingInGivesTheScrollThenCompletes() {
        assertEquals(List.of("give 2539000", "complete 36019"),
                run("scripts/quest/q36019e.py", true, new int[]{36019}, new int[]{36013}));
    }

    @Test public void aFullBagKeepsTheQuestOpen() {
        assertEquals(List.of("say"), run("scripts/quest/q36019e.py", false, new int[]{36019}, new int[]{36013}));
    }

    @Test public void theScrollIsRegistered() {
        assertTrue(SetConversionScroll.isScroll(2539000));
        assertFalse(SetConversionScroll.isScroll(2539001));
    }
}
