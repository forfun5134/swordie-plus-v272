package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * Mo Xuan's intro (65920-65944): the start and end scripts that were missing, and the two quest maps whose fights
 * GMS plays (gms-1108-moxuan 2026-11-08 0925 Channel 1.txt 09:30:14 Xiao Xiao, 09:31:43 Stump Spooks).
 */
public class MoXuanIntroScriptsTest {

    private static final String RECORDER = "class Stop(Exception): pass\n"
            + "class Recorder:\n"
            + "    def __init__(self, active, done, met, ex):\n"
            + "        self.steps = []\n"
            + "        self.active = active\n"
            + "        self.done = done\n"
            + "        self.met = met\n"
            + "        self.ex = ex\n"
            + "    def hasQuest(self, q): return q in self.active\n"
            + "    def hasQuestCompleted(self, q): return q in self.done\n"
            + "    def isComplete(self, q): return q in self.met\n"
            + "    def getQuestEx(self, q, key): return self.ex.get(key, '')\n"
            + "    def setQuestEx(self, q, key, value):\n"
            + "        if key != 'clockEnd': self.steps.append('ex %d %s=%s' % (q, key, value))\n"
            + "    def startQuest(self, q): self.steps.append('start %d' % q)\n"
            + "    def completeQuest(self, q): self.steps.append('complete %d' % q)\n"
            + "    def warp(self, m, *args): self.steps.append('warp %d' % m)\n"
            + "    def spawnMob(self, m, x, y, *args): self.steps.append('mob %d %d,%d' % (m, x, y))\n"
            + "    def waitForMobDeath(self, *args): self.steps.append('kill')\n"
            + "    def chatScript(self, t): self.steps.append('progress ' + t)\n"
            + "    def addPopUpSay(self, who, ms, t, *args): self.steps.append('popup %d %s' % (who, t))\n"
            + "    def sendAskAccept2(self, t): return True\n"
            + "    def dispose(self): raise Stop()\n"
            + "    def __getattr__(self, name): return lambda *args: None\n";

    private static List<String> run(String script, int quest, int[] active, int[] done, int[] met, String ex) {
        try (var py = new PythonInterpreter()) {
            py.exec(RECORDER);
            py.exec("sm = Recorder(" + Arrays.toString(active) + ", " + Arrays.toString(done) + ", "
                    + Arrays.toString(met) + ", {" + ex + "})");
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

    private static final int[] NONE = {};

    @Test public void trainingInTheYardStartsAgainAfterBeingGivenUp() {
        assertEquals(List.of("start 65922"), run("scripts/quest/q65922s.py", 65922, NONE, new int[]{65921}, NONE, ""));
        assertEquals(List.of(), run("scripts/quest/q65922s.py", 65922, new int[]{65922}, NONE, NONE, ""));
    }

    @Test public void givingUpTrainingInTheYardDoesNothingMore() {
        assertEquals(List.of(), run("scripts/quest/q65922x.py", 65922, NONE, new int[]{65921}, NONE, ""));
        assertEquals(List.of("start 65922"), run("scripts/quest/q65922s.py", 65922, NONE, new int[]{65921}, NONE, ""));
    }

    @Test public void theMatchWithXiaoXiaoIsFoughtBeforeItsScene() {
        assertEquals(List.of("mob 9601665 -420,337", "popup 9401277 #face0#Don't go easy on me!", "kill",
                        "warp 875003004"),
                run("scripts/field/enter_875004000.py", 0, new int[]{65924}, NONE, NONE, ""));
        assertEquals(List.of("warp 875003004"),
                run("scripts/field/enter_875004000.py", 0, new int[]{65924}, NONE, new int[]{65924}, ""));
        assertEquals(List.of(), run("scripts/field/enter_875004000.py", 0, NONE, new int[]{65924}, NONE, ""));
    }

    @Test public void xuanVsXiaoIsHandedInByItsScene() {
        assertEquals(List.of("warp 875003004"),
                run("scripts/quest/q65924e.py", 65924, new int[]{65924}, NONE, new int[]{65924}, ""));
    }

    @Test public void tenStumpSpooksSetTheQuestCheckThenTheScenePlays() {
        List<String> steps = run("scripts/field/enter_875005000.py", 0, new int[]{65926}, NONE, NONE, "");
        assertEquals(10, steps.stream().filter(s -> s.startsWith("mob 9601666 ")).count());
        assertEquals(10, steps.stream().filter("kill"::equals).count());
        assertEquals("progress Stump Spooks Defeated  1/10", steps.get(steps.indexOf("kill") + 1));
        assertEquals(List.of("progress Stump Spooks Defeated  10/10", "ex 65926 chk=1", "warp 875003006"),
                steps.subList(steps.size() - 3, steps.size()));
        assertEquals(List.of("warp 875003006"),
                run("scripts/field/enter_875005000.py", 0, new int[]{65926}, NONE, NONE, "'chk': '1'"));
    }

    @Test public void defeatStumpSpooksIsHandedInByItsScenes() {
        assertEquals(List.of("warp 875003006"),
                run("scripts/quest/q65926e.py", 65926, new int[]{65926}, NONE, NONE, "'chk': '1'"));
    }

    @Test public void arrivingInHejinMeetsOnwardsToHejin() {
        List<String> steps = run("scripts/field/enter_875003010.py", 0, NONE, NONE, NONE, "");
        assertEquals(List.of("start 65927", "ex 65927 chk=1", "warp 875001000"), steps);
    }

    @Test public void missionBriefingIsHandedInOnlyAfterTheShopTalk() {
        assertEquals(List.of("start 65928", "ex 1951 targetMapID=875001000", "ex 1951 questID=0"),
                run("scripts/quest/q65928s.py", 65928, NONE, new int[]{65927}, NONE, ""));
        assertEquals(List.of("ex 65928 NpcSpeech=94012951", "ex 1951 targetMapID=875001100", "ex 1951 questID=0"),
                run("scripts/quest/q65928_npc01.py", 65928, new int[]{65928}, NONE, NONE, ""));
        assertEquals(List.of(), run("scripts/quest/q65928e.py", 65928, new int[]{65928}, NONE, NONE, ""));
        assertEquals(List.of("complete 65928"),
                run("scripts/quest/q65928e.py", 65928, new int[]{65928}, NONE, NONE, "'NpcSpeech': '94012951'"));
    }

    @Test public void theRuinsSceneFinishesScenesUnknownAndStartsNightmaresMadeReal() {
        List<String> steps = run("scripts/field/enter_875003016.py", 0, new int[]{65935}, NONE, NONE, "");
        assertEquals(List.of("ex 65999 main=1", "ex 65999 entrance=1", "ex 65999 training=1", "ex 65999 left=1",
                "ex 65999 right=1", "complete 65935", "start 65936", "warp 875003017"),
                steps.stream().filter(s -> !s.startsWith("popup") && !s.startsWith("mob")).toList());
    }

    @Test public void nightmaresMadeRealPlaysItsScenes() {
        assertEquals(List.of("start 65936", "warp 875003017"),
                run("scripts/quest/q65936s.py", 65936, NONE, new int[]{65935}, NONE, ""));
        assertEquals(List.of(), run("scripts/quest/q65936s.py", 65936, NONE, new int[]{65936}, NONE, ""));
    }
}
