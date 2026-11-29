package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Scripts only a handler starts with its values: started bare (an NPC click, the script probe) they just close. */
public class HandlerBoundScriptsBareTest {
    private static final String RECORDER = "class Recorder:\n"
            + "    def __init__(self):\n"
            + "        self.calls = []\n"
            + "    def __getattr__(self, name):\n"
            + "        def call(*args):\n"
            + "            self.calls.append(name)\n"
            + "            return False\n"
            + "        return call\n"
            + "class Champion:\n"
            + "    def getName(self): return 'Hero'\n"
            + "    def getId(self): return 7\n"
            + "sm = Recorder()\n"
            + "chr = None\n";

    private static String run(String script, String bound) {
        try (PythonInterpreter py = new PythonInterpreter()) {
            py.exec(RECORDER + bound);
            py.execfile("scripts/npc/" + script + ".py");
            return py.eval("','.join(sm.calls)").toString();
        }
    }

    @Test
    public void luxeSaunaCouponStartedBareCloses() {
        assertEquals("dispose", run("luxeSaunaCoupon", ""));
    }

    @Test
    public void luxeSaunaCouponAsksFirstWhenBound() {
        assertEquals("sendAskYesNo", run("luxeSaunaCoupon", "item = 2638457\ncount = 2\n"));
    }

    @Test
    public void championRegisterStartedBareCloses() {
        assertEquals("dispose", run("union_champion_add", ""));
    }

    @Test
    public void championRegisterAsksForTheWordWhenBound() {
        String calls = run("union_champion_add", "slot = 0\nchampion = Champion()\n");
        assertTrue(calls, calls.contains("sendAskText"));
        assertTrue(calls, calls.endsWith("dispose"));
    }
}
