package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.List;

import static org.junit.Assert.assertEquals;

/** [Elodin] Mood Lighting (37162): Ruenna takes the 20 Lit Lanterns, turns the lights on and finishes the quest. */
public class ElodinMoodLightingScriptTest {
    private static final int MOOD_LIGHTING = 37162;

    @Test public void endScriptTakesTheLanternsThenLightsTheRoomAndCompletes() {
        try (var py = new PythonInterpreter()) {
            py.exec("class Recorder:\n"
                    + "    def __init__(self):\n"
                    + "        self.steps = []\n"
                    + "    def consumeItem(self, item, count): self.steps.append('take %d x%d' % (item, count))\n"
                    + "    def setQuestEx(self, quest, key, value): self.steps.append('ex %d %s=%s' % (quest, key, value))\n"
                    + "    def completeQuestNoCheck(self, quest): self.steps.append('complete %d' % quest)\n"
                    + "    def completeQuest(self, quest): self.steps.append('complete %d' % quest)\n"
                    + "    def sendSay(self, text): self.steps.append('say')\n"
                    + "    def __getattr__(self, name): return lambda *args: None\n"
                    + "sm = Recorder()\n");
            py.set("parentID", MOOD_LIGHTING);
            py.execfile("scripts/quest/q37162e.py");
            List<String> steps = new java.util.ArrayList<>();
            for (Object step : (Iterable<?>) py.eval("sm.steps").__tojava__(List.class)) {
                steps.add(step.toString());
            }
            assertEquals(List.of("say", "take 4036500 x20", "ex 37162 light=on", "complete 37162", "say", "say"),
                    steps);
        }
    }
}
