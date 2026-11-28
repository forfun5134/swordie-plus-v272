package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import static org.junit.Assert.assertEquals;

/**
 * Demon Slayer tutorial 927000020: a scene cut off before the guards spawned must not leave the portal dead.
 */
public class DemonTutorialGuardsScriptTest {

    private static final String SCRIPT = "scripts/portal/ds_tuto_2_0.py";

    private static PythonInterpreter run(String quests, boolean guardsOnField) {
        var py = new PythonInterpreter();
        py.exec("class Stop(Exception):\n"
                + "    pass\n"
                + "class Recorder:\n"
                + "    def __init__(self):\n"
                + "        self.calls = []\n"
                + "    def hasQuest(self, q): return q in [" + quests + "]\n"
                + "    def hasQuestCompleted(self, q): return False\n"
                + "    def hasMobById(self, m): return " + (guardsOnField ? "True" : "False") + "\n"
                + "    def dispose(self):\n"
                + "        self.calls.append(('dispose',))\n"
                + "        raise Stop()\n"
                + "    def __getattr__(self, name):\n"
                + "        def call(*args):\n"
                + "            self.calls.append((name,) + args)\n"
                + "            return 0\n"
                + "        return call\n"
                + "sm = Recorder()\n"
                + "chr = Recorder()\n");
        try {
            py.execfile(SCRIPT);
        } catch (org.python.core.PyException e) {
            if (!e.toString().contains("Stop")) {
                throw e;
            }
        }
        return py;
    }

    private static String calls(PythonInterpreter py) {
        return py.eval("str(sm.calls)").toString();
    }

    @Test
    public void noQuestHeldStartsTheGuardFightAndSpawnsThem() {
        try (var py = run("", false)) {
            String c = calls(py);
            assertEquals(3, c.split("spawnMob", -1).length - 1);
            assertEquals(true, c.contains("('startQuestNoCheck', 23205)"));
        }
    }

    @Test
    public void guardFightWithoutGuardsSpawnsThemAgain() {
        try (var py = run("23205", false)) {
            String c = calls(py);
            assertEquals(3, c.split("spawnMob", -1).length - 1);
            assertEquals(false, c.contains("startQuestNoCheck"));
        }
    }

    @Test
    public void guardFightWithGuardsStandingDoesNothing() {
        try (var py = run("23205", true)) {
            assertEquals("[('dispose',)]", calls(py));
        }
    }

    @Test
    public void firstTimeSceneStillPlaysThenSpawnsTheGuards() {
        try (var py = run("23204", false)) {
            String c = calls(py);
            assertEquals(true, c.contains("('completeQuestNoRewards', 23204)"));
            assertEquals(3, c.split("spawnMob", -1).length - 1);
            assertEquals(true, c.contains("('startQuestNoCheck', 23205)"));
        }
    }
}
