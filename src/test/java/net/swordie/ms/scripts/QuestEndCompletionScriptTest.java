package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** End scripts that GMS finishes with a quest completion: the steps each one takes, in order. */
public class QuestEndCompletionScriptTest {
    private static final int TONE_DEAF_NO_MORE = 37175;
    private static final int SHES_ON_A_BOAT_1 = 30063;

    private static final String RECORDER = "class Recorder:\n"
            + "    def __init__(self, active):\n"
            + "        self.steps = []\n"
            + "        self.active = active\n"
            + "        self.completes = True\n"
            + "    def hasQuest(self, quest): return quest in self.active\n"
            + "    def consumeItem(self, item, count=1): self.steps.append('take %d x%d' % (item, count))\n"
            + "    def setQRValue(self, quest, value, ex=True): self.steps.append('record %d %s' % (quest, value))\n"
            + "    def setQuestEx(self, quest, key, value): self.steps.append('ex %d %s=%s' % (quest, key, value))\n"
            + "    def completeQuestNoCheck(self, quest):\n"
            + "        self.steps.append('complete %d' % quest)\n"
            + "        return self.completes\n"
            + "    def completeQuest(self, quest): self.steps.append('complete %d' % quest)\n"
            + "    def giveExp(self, exp): self.steps.append('exp %d' % exp)\n"
            + "    def showFadeTransition(self, a, b, c): self.steps.append('fade %d,%d,%d' % (a, b, c))\n"
            + "    def lockInGameUI(self, lock, *rest): self.steps.append('lock' if lock else 'unlock')\n"
            + "    def warp(self, field, *rest): self.steps.append('warp %d' % field)\n"
            + "    def __getattr__(self, name): return lambda *args: None\n";

    private static List<String> run(String script, int parentID, int... activeQuests) {
        return run(script, true, parentID, activeQuests);
    }

    private static List<String> run(String script, boolean completes, int parentID, int... activeQuests) {
        try (var py = new PythonInterpreter()) {
            py.exec(RECORDER);
            StringBuilder active = new StringBuilder("[");
            for (int quest : activeQuests) {
                active.append(quest).append(',');
            }
            py.exec("sm = Recorder(" + active.append(']') + ")");
            py.exec("sm.completes = " + (completes ? "True" : "False"));
            py.set("parentID", parentID);
            py.execfile(script);
            List<String> steps = new ArrayList<>();
            for (Object step : (Iterable<?>) py.eval("sm.steps").__tojava__(List.class)) {
                steps.add(step.toString());
            }
            return steps;
        }
    }

    /** Night Walker 2.txt 15:36:17: the fade (0, 1000, 3000 on the wire), the scene unlock, then the completion. */
    @Test public void toneDeafNoMoreFadesUnlocksThenCompletes() {
        assertEquals(List.of("lock", "fade 1000,0,3000", "unlock", "complete 37175"),
                run("scripts/quest/q37175e.py", TONE_DEAF_NO_MORE));
    }

    /** Azwan and Verne Mine Quests.txt 11:29:41: record clear, complete, then the 31,215 EXP; no warp. */
    @Test public void shesOnABoatMarksTheRecordCompletesAndGivesTheExp() {
        assertEquals(List.of("record 30063 clear", "complete 30063", "exp 31215"),
                run("scripts/quest/q30063e.py", SHES_ON_A_BOAT_1));
    }

    /** A completion that fails gives no EXP, so a retry cannot pay the 31,215 twice. */
    @Test public void shesOnABoatGivesNoExpWhenTheCompletionFails() {
        assertEquals(List.of("record 30063 clear", "complete 30063"),
                run("scripts/quest/q30063e.py", false, SHES_ON_A_BOAT_1));
    }

    /** Azwan and Verne Mine Quests.txt 11:29:34: the Jump Pad sets the record the quest's end check asks for. */
    @Test public void jumpPadSetsTheBoatRecordBeforeTheWarp() {
        assertEquals(List.of("lock", "record 30063 clear", "unlock", "warp 106030102"),
                run("scripts/npc/jump_tree.py", 0, SHES_ON_A_BOAT_1));
    }

    @Test public void jumpPadWithoutTheQuestOnlyWarps() {
        assertEquals(List.of("lock", "unlock", "warp 106030102"), run("scripts/npc/jump_tree.py", 0));
    }
}
