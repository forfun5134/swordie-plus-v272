package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** Gollux Heart Tree Guardian quest scripts (17524-17528, 17534). */
public class GolluxQuestScriptsTest {

    private static final String RECORDER = "class Disposed(Exception): pass\n"
            + "class Recorder:\n"
            + "    def __init__(self, yes_no, can_hold, expiry_ok):\n"
            + "        self.steps = []\n"
            + "        self.yes_no = yes_no\n"
            + "        self.can_hold = can_hold\n"
            + "        self.expiry_ok = expiry_ok\n"
            + "    def sendAskYesNo(self, text): return self.yes_no\n"
            + "    def canHold(self, item, count=1): return self.can_hold\n"
            + "    def giveItem(self, item, count=1): self.steps.append('give %d x%d' % (item, count))\n"
            + "    def giveItemWithExpiry(self, item, hours):\n"
            + "        self.steps.append('giveExpiry %d %dh' % (item, hours))\n"
            + "        return self.expiry_ok\n"
            + "    def getQRValue(self, q): return ''\n"
            + "    def getCurrentDateAsString(self): return '26/10/10'\n"
            + "    def startRecordQRValue(self, q, value, alert): self.steps.append('record %d %s' % (q, value))\n"
            + "    def setQRValue(self, q, value, ex=True): self.steps.append('record %d %s' % (q, value))\n"
            + "    def startQuest(self, q): self.steps.append('start %d' % q)\n"
            + "    def completeQuestNoCheck(self, q): self.steps.append('complete %d' % q)\n"
            + "    def dispose(self):\n"
            + "        self.steps.append('dispose')\n"
            + "        raise Disposed()\n"
            + "    def __getattr__(self, name): return lambda *args: None\n";

    private static List<String> run(String script, int questId, boolean yesNo, boolean canHold, boolean expiryOk) {
        try (var py = new PythonInterpreter()) {
            py.exec(RECORDER);
            py.exec("sm = Recorder(" + (yesNo ? "True" : "False") + ", " + (canHold ? "True" : "False") + ", "
                    + (expiryOk ? "True" : "False") + ")");
            py.set("parentID", questId);
            py.exec("try:\n    execfile('" + script + "')\nexcept Disposed:\n    pass\n");
            List<String> steps = new ArrayList<>();
            for (Object step : (Iterable<?>) py.eval("sm.steps").__tojava__(List.class)) {
                steps.add(step.toString());
            }
            return steps;
        }
    }

    @Test
    public void faceOfFearGivesOneKeyStampsTheDayAndCompletesWhenAccepted() {
        assertEquals(List.of("give 4033981 x1", "record 17535 26/10/10", "start 17534", "complete 17534"),
                run("scripts/quest/q17534s.py", 17534, true, true, true));
    }

    @Test
    public void faceOfFearDisposesWithoutStartingWhenDeclined() {
        assertEquals(List.of("dispose"),
                run("scripts/quest/q17534s.py", 17534, false, true, true));
    }

    @Test
    public void faceOfFearDisposesWithoutCompletingWhenInventoryFull() {
        assertEquals(List.of("dispose"),
                run("scripts/quest/q17534s.py", 17534, true, false, true));
    }

    @Test
    public void golluxPartStartScriptsRespectYesAndNo() {
        for (int questId = 17524; questId <= 17528; questId++) {
            String script = "scripts/quest/q" + questId + "s.py";
            assertEquals("accept " + questId, List.of("start " + questId), run(script, questId, true, true, true));
            assertEquals("decline " + questId, List.of("dispose"), run(script, questId, false, true, true));
        }
    }

    @Test
    public void golluxPartEndScriptsGiveCoinsAndCheckRoom() {
        int[][] quests = {{17525, 1}, {17526, 2}, {17527, 3}, {17528, 4}};
        for (int[] entry : quests) {
            int questId = entry[0];
            int coins = entry[1];
            String script = "scripts/quest/q" + questId + "e.py";
            assertEquals("reward " + questId, List.of("give 4310288 x" + coins, "complete " + questId),
                    run(script, questId, true, true, true));
            assertEquals("full " + questId, List.of("dispose"),
                    run(script, questId, true, false, true));
        }
    }
}
