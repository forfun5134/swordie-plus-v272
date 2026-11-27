package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * Stellar Detectives (59700-59708, 59737, 59741, 59743): the quest ids its start and end scripts start and complete,
 * the three Henesys fliers of Where's Tutu?, and the two chapters Quest.wz gives no start script.
 */
public class StellarDetectivesScriptsTest {

    private static final String RECORDER = "class Stop(Exception): pass\n"
            + "class Recorder:\n"
            + "    def __init__(self, active, done, ex):\n"
            + "        self.steps = []\n"
            + "        self.active = active\n"
            + "        self.done = done\n"
            + "        self.ex = ex\n"
            + "    def hasQuest(self, q): return q in self.active\n"
            + "    def hasQuestCompleted(self, q): return q in self.done\n"
            + "    def getQuestEx(self, q, key): return self.ex.get(key, '')\n"
            + "    def setQuestEx(self, q, key, value): self.steps.append('ex %d %s=%s' % (q, key, value))\n"
            + "    def getQRValue(self, q): return ''\n"
            + "    def getFieldID(self): return 101000003\n"
            + "    def startQuest(self, q): self.steps.append('start %d' % q)\n"
            + "    def completeQuest(self, q): self.steps.append('complete %d' % q)\n"
            + "    def completeQuestNoRewards(self, q): self.steps.append('record %d' % q)\n"
            + "    def completeQuestNoCheck(self, q): self.steps.append('complete %d' % q)\n"
            + "    def warp(self, m, *args): self.steps.append('warp %d' % m)\n"
            + "    def sendSay(self, *args): return 0\n"
            + "    def sendAskYesNo(self, *args): return True\n"
            + "    def sendSayOkay(self, t, *args): self.steps.append('stop')\n"
            + "    def dispose(self): raise Stop()\n"
            + "    def __getattr__(self, name): return lambda *args: None\n";

    private static final int[] NONE = {};

    private static List<String> run(String script, int quest, int[] active, int[] done, String ex) {
        try (var py = new PythonInterpreter()) {
            py.exec(RECORDER);
            py.exec("sm = Recorder(" + Arrays.toString(active) + ", " + Arrays.toString(done) + ", {" + ex + "})");
            py.set("parentID", quest);
            py.set("script", script);
            py.exec("try:\n    execfile(script)\nexcept Stop:\n    pass\n");
            List<String> steps = new ArrayList<>();
            for (Object step : (Iterable<?>) py.eval("sm.steps").__tojava__(List.class)) {
                steps.add(step.toString());
            }
            return steps;
        }
    }

    @Test public void theErasedDiaryIsReadAndFinished() {
        assertEquals(List.of("start 59700", "record 59700", "ex 59761 1=1"),
                run("scripts/quest/q59700s.py", 59700, NONE, NONE, ""));
    }

    @Test public void memoriesBestUnForgottenGoesToTheLibraryAndGrendelHandsItIn() {
        assertEquals(List.of("start 59701", "warp 101000003"), run("scripts/quest/q59701s.py", 59701, NONE, NONE, ""));
        assertEquals(List.of("complete 59701", "ex 59761 2=1"),
                run("scripts/quest/q59701e.py", 59701, new int[]{59701}, NONE, ""));
    }

    @Test public void theDiaryPagesStartTheirScenes() {
        assertEquals(List.of("start 59702", "warp 867111000"), run("scripts/quest/q59702s.py", 59702, NONE, NONE, ""));
        assertEquals(List.of("start 59704", "warp 867111002"), run("scripts/quest/q59704s.py", 59704, NONE, NONE, ""));
        assertEquals(List.of("start 59706", "warp 867111003"), run("scripts/quest/q59706s.py", 59706, NONE, NONE, ""));
        assertEquals(List.of("start 59708", "warp 867111005"), run("scripts/quest/q59708s.py", 59708, NONE, NONE, ""));
        assertEquals(List.of("start 59703", "record 59703", "ex 59761 4=1"),
                run("scripts/quest/q59703s.py", 59703, NONE, NONE, ""));
    }

    @Test public void eachFlierIsPostedOnceAndResendsItsRecord() {
        int[] tutu = {59704};
        assertEquals(List.of("ex 59746 chk1=1", "record 59747"), run("scripts/npc/n9400050.py", 0, tutu, NONE, ""));
        assertEquals(List.of("ex 59746 chk2=1", "record 59748"), run("scripts/npc/n9400059.py", 0, tutu, NONE, ""));
        assertEquals(List.of("ex 59746 chk3=1", "record 59749"), run("scripts/npc/n9400060.py", 0, tutu, NONE, ""));
        assertEquals(List.of("record 59747"), run("scripts/npc/n9400050.py", 0, tutu, NONE, "'chk1': '1'"));
        assertEquals(List.of(), run("scripts/npc/n9400050.py", 0, NONE, new int[]{59704}, ""));
    }

    @Test public void wheresTutuIsHandedInOnlyWithAllThreeFliersPosted() {
        int[] tutu = {59704};
        assertEquals(List.of("stop"), run("scripts/quest/q59704e.py", 59704, tutu, NONE, "'chk1': '1', 'chk2': '1'"));
        assertEquals(List.of("complete 59704", "ex 59761 5=1", "warp 101000003"),
                run("scripts/quest/q59704e.py", 59704, tutu, NONE, "'chk1': '1', 'chk2': '1', 'chk3': '1'"));
    }

    @Test public void canvassingAndGarbageInTheWindPlayTheirHandInScenes() {
        assertEquals(List.of("warp 867111004"), run("scripts/quest/q59706e.py", 59706, new int[]{59706}, NONE, ""));
        assertEquals(List.of("warp 867111006"), run("scripts/quest/q59708e.py", 59708, new int[]{59708}, NONE, ""));
    }

    @Test public void cuddlyCaptiveAnimalsOnlyRecordsItsCaseStep() {
        // no start script on GMS: the client accepts and completes it, and the completion hook records the step
        assertEquals(List.of("ex 59761 38=1"), run("scripts/quest/done_59737.py", 59737, NONE, new int[]{59737}, ""));
    }

    @Test public void aConspiracyContinuedPlaysTheEndingAfterTheAccept() {
        // no start script on GMS either: the accept hook takes the player to the ending, which completes the quest
        int[] ending = {59741};
        assertEquals(List.of("warp 867111039"), run("scripts/quest/start_59741.py", 59741, ending, NONE, ""));
        assertEquals(List.of("complete 59741", "ex 59761 42=1", "warp 240010000"),
                run("scripts/field/enter_867111039.py", 0, ending, NONE, ""));
    }
}
