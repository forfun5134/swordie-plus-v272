package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** Chief Slime's Ramuramu quests 36011-36013: started at the Chief, handed in once every Slime has been talked to. */
public class RamuramuQuestScriptsTest {

    private static final String RECORDER = "class Recorder:\n"
            + "    def __init__(self, active, done, talks):\n"
            + "        self.steps = []\n"
            + "        self.active = active\n"
            + "        self.done = done\n"
            + "        self.talks = talks\n"
            + "    def hasQuest(self, q): return q in self.active\n"
            + "    def hasQuestCompleted(self, q): return q in self.done\n"
            + "    def getQuestEx(self, q, key): return self.talks if key == 'NpcSpeech' else ''\n"
            + "    def startQuest(self, q): self.steps.append('start %d' % q)\n"
            + "    def completeQuest(self, q): self.steps.append('complete %d' % q)\n"
            + "    def sendAskAccept(self, t): return True\n"
            + "    def sendSayOkay(self, t): self.steps.append('say ' + t)\n"
            + "    def __getattr__(self, name): return lambda *args: None\n";

    private static final String ALL_MET_36011 = "10135061/10135102/10135093/10135114";
    private static final String ALL_MET_36012 = "10135011/10135162/10135033/10135144";
    private static final String NOT_ALL_MET = "say *Ahem, ahem* Haven't you meet all the Slimes yet?";

    private static List<String> run(String script, int quest, int[] active, int[] done, String talks) {
        try (var py = new PythonInterpreter()) {
            py.exec(RECORDER);
            py.exec("sm = Recorder(" + Arrays.toString(active) + ", " + Arrays.toString(done) + ", '" + talks + "')");
            py.set("parentID", quest);
            py.execfile(script);
            List<String> steps = new ArrayList<>();
            for (Object step : (Iterable<?>) py.eval("sm.steps").__tojava__(List.class)) {
                steps.add(step.toString());
            }
            return steps;
        }
    }

    @Test public void eachStartScriptStartsItsQuest() {
        assertEquals(List.of("start 36011"), run("scripts/quest/q36011s.py", 36011, new int[]{}, new int[]{36010}, ""));
        assertEquals(List.of("start 36012"), run("scripts/quest/q36012s.py", 36012, new int[]{}, new int[]{36011}, ""));
        assertEquals(List.of("start 36013"), run("scripts/quest/q36013s.py", 36013, new int[]{}, new int[]{36012}, ""));
    }

    @Test public void aStartedOrFinishedQuestIsNotStartedAgain() {
        assertEquals(List.of(), run("scripts/quest/q36011s.py", 36011, new int[]{36011}, new int[]{}, ""));
        assertEquals(List.of(), run("scripts/quest/q36013s.py", 36013, new int[]{}, new int[]{36013}, ""));
    }

    @Test public void handInCompletesOnceEverySlimeWasTalkedTo() {
        assertEquals(List.of("complete 36011"),
                run("scripts/quest/q36011e.py", 36011, new int[]{36011}, new int[]{}, ALL_MET_36011));
        assertEquals(List.of("complete 36012"),
                run("scripts/quest/q36012e.py", 36012, new int[]{36012}, new int[]{}, ALL_MET_36012));
    }

    @Test public void aMissingTalkKeepsTheQuestOpen() {
        assertEquals(List.of(NOT_ALL_MET),
                run("scripts/quest/q36011e.py", 36011, new int[]{36011}, new int[]{}, "10135061/10135102/10135093"));
        assertEquals(List.of(NOT_ALL_MET), run("scripts/quest/q36012e.py", 36012, new int[]{36012}, new int[]{}, ""));
        assertEquals(List.of(NOT_ALL_MET),
                run("scripts/quest/q36012e.py", 36012, new int[]{36012}, new int[]{}, ALL_MET_36011));
    }

    @Test public void handInWithoutTheQuestDoesNothing() {
        assertEquals(List.of(), run("scripts/quest/q36011e.py", 36011, new int[]{}, new int[]{}, ALL_MET_36011));
    }
}
