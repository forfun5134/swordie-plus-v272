package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Scripts whose content the server has no data for answer instead of failing: the Monster Carnival revive portal
 * (Map.wz 980000102 pt00 script MCrevive, info/forcedReturn 980000010), the waiting rooms' exit NPC (mc_roomout) and
 * Wence's supply shop (Npc.wz 9073006 info/shop, no shop list yet).
 */
public class UnbuiltContentScriptsTest {

    private static final int CARNIVAL_EXIT = 980000010;
    private static final int WENCE = 9073006;

    private static PythonInterpreter run(String script, boolean hasShop) {
        var py = new PythonInterpreter();
        py.exec("class Info:\n"
                + "    def getForcedReturn(self): return " + CARNIVAL_EXIT + "\n"
                + "class Field:\n"
                + "    def getInfo(self): return Info()\n"
                + "class Recorder:\n"
                + "    def __init__(self):\n"
                + "        self.calls = []\n"
                + "    def getField(self): return Field()\n"
                + "    def hasShop(self, shop): return " + (hasShop ? "True" : "False") + "\n"
                + "    def __getattr__(self, name):\n"
                + "        def call(*args):\n"
                + "            self.calls.append((name,) + args)\n"
                + "            return 0\n"
                + "        return call\n"
                + "sm = Recorder()\n");
        py.execfile(script);
        return py;
    }

    @Test
    public void theRevivePortalLeadsToTheCarnivalExit() {
        try (var py = run("scripts/portal/MCrevive.py", false)) {
            assertEquals("[('warp', " + CARNIVAL_EXIT + ", 0)]", py.eval("str(sm.calls)").toString());
        }
    }

    @Test
    public void theWaitingRoomExitLeadsOutOfTheCarnival() {
        try (var py = run("scripts/npc/mc_roomout.py", false)) {
            assertEquals("[('warp', " + CARNIVAL_EXIT + ", 0)]", py.eval("str(sm.calls)").toString());
        }
    }

    @Test
    public void wenceSpeaksHisLineWhileHisShopHasNoList() {
        try (var py = run("scripts/npc/9073006.py", false)) {
            assertTrue(py.eval("[c[0] for c in sm.calls] == ['sendSayOkay']").__nonzero__());
        }
    }

    @Test
    public void wenceOpensHisShopOnceItHasOne() {
        try (var py = run("scripts/npc/9073006.py", true)) {
            assertEquals("[('openShop', " + WENCE + ")]", py.eval("str(sm.calls)").toString());
        }
    }
}
