package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import static org.junit.Assert.assertEquals;

/**
 * Class story quests whose missing scripts left them unfinishable: Mo Xuan's three fights and the portal to the Small
 * Temple, Illium's tree, Edelstein's whipped cream machine, Angelic Buster's West Sanctum Patrol and Evan's Pirate
 * Hideout.
 */
public class ClassStoryFillInScriptTest {

    private static String calls(String script, String quests, int field, int parent, String extra) {
        try (var py = new PythonInterpreter()) {
            py.exec("class Pos:\n"
                    + "    def getX(self): return 10\n"
                    + "    def getY(self): return 20\n"
                    + "class Reactor:\n"
                    + "    def __init__(self): self.hits = 3\n"
                    + "    def incHitCount(self): self.hits += 1\n"
                    + "    def getHitCount(self): return self.hits\n"
                    + "class Recorder:\n"
                    + "    def __init__(self):\n"
                    + "        self.calls = []\n"
                    + "        self.ex = {}\n"
                    + "    def hasQuest(self, q): return q in (" + quests + ")\n"
                    + "    def hasItem(self, i, n=1): return False\n"
                    + "    def canHold(self, i, n=1): return True\n"
                    + "    def getFieldID(self): return " + field + "\n"
                    + "    def getPosition(self, o): return Pos()\n"
                    + "    def getQuestEx(self, q, k): return self.ex.get((q, k), '')\n"
                    + "    def questStartDialogue(self, *a): return True\n"
                    + "    def sendAskYesNo(self, *a): return True\n"
                    + "    def __getattr__(self, name):\n"
                    + "        def call(*args):\n"
                    + "            self.calls.append((name,) + args)\n"
                    + "            return 0\n"
                    + "        return call\n"
                    + "sm = Recorder()\n"
                    + "reactor = Reactor()\n"
                    + "objectID = 1\n"
                    + "parentID = " + parent + "\n"
                    + extra);
            py.execfile(script);
            return py.eval("str([c for c in sm.calls if c[0] not in ('chat', 'chatScript', 'dispose', 'sendSayOkay')])")
                    .toString();
        }
    }

    @Test
    public void knowledgeIsPowerTakesYouToYunWuInTheSmallTemple() {
        assertEquals("[('warpInstanceIn', 875000108, 1), ('spawnMob', 9601661, 127, 420, False)]",
                calls("scripts/quest/q65981s.py", "0,", 875000107, 65981, ""));
        assertEquals("[('warpInstanceIn', 875000108, 1), ('spawnMob', 9601661, 127, 420, False)]",
                calls("scripts/portal/muk_0107_0108.py", "65981,", 875000107, 3, ""));
    }

    @Test
    public void theSmallTemplePortalIsAPlainWayUpOtherwise() {
        assertEquals("[('warp', 875000108, 1)]", calls("scripts/portal/muk_0107_0108.py", "0,", 875000107, 3, ""));
    }

    @Test
    public void theDevilClanFightsStandWhereTheirNpcsStand() {
        assertEquals("[('warpInstanceIn', 875002001, 0), ('spawnMob', 9601662, 39, 82, False)]",
                calls("scripts/quest/q65985s.py", "0,", 875002001, 65985, ""));
        assertEquals("[('warpInstanceIn', 875002001, 0), ('spawnMob', 9601663, 320, 77, False)]",
                calls("scripts/quest/q65986s.py", "0,", 875002001, 65986, ""));
    }

    @Test
    public void acceptingGuidedByCandlelightRecordsItSoFengOffersTheHandIn() {
        assertEquals("[('setQuestEx', 65980, 'chk', '1')]",
                calls("scripts/quest/q65980s.py", "0,", 875000100, 65980, ""));
    }

    @Test
    public void reachingCandlewickMountainsideIsRecordedForFeng() {
        assertEquals("[('setQuestEx', 65980, 'chk', '1'), ('questEndDialogue', 65980, 9401348)]",
                calls("scripts/quest/q65980e.py", "65980,", 875000107, 65980, ""));
    }

    @Test
    public void bothErimosTreesHoldBarasDocument() {
        assertEquals("[('giveItem', 4037087, 1)]", calls("scripts/npc/npc_3006233.py", "36707,", 410007505, 0, ""));
        assertEquals("[('giveItem', 4037087, 1)]", calls("scripts/npc/npc_3006234.py", "36707,", 410007505, 0, ""));
        assertEquals("[]", calls("scripts/npc/npc_3006234.py", "0,", 410007505, 0, ""));
    }

    @Test
    public void theWhippedCreamMachineGivesCreamOnTheFourthHit() {
        assertEquals("[('dropItem', 4032760, 10, 20), ('removeReactor',)]",
                calls("scripts/reactor/edelItem2.py", "23928,", 931010020, 0, ""));
        assertEquals("[('warpInstanceIn', 931010020, 0)]",
                calls("scripts/quest/q23928s.py", "0,", 310000000, 23928, ""));
    }

    @Test
    public void eskaladesWordOnTheWestSanctumIsRecordedForCartalion() {
        assertEquals("[('setQuestEx', 36735, 'dir', 'end')]",
                calls("scripts/quest/q36735s.py", "0,", 400000000, 36735, ""));
        assertEquals("[('setQuestEx', 36735, 'dir', 'end'), ('questEndDialogue', 36735, 3000000)]",
                calls("scripts/quest/q36735e.py", "36735,", 400000000, 36735, ""));
    }

    @Test
    public void rondosHatSceneLeavesTheClickMarkerOverTheBush() {
        String calls = calls("scripts/field/enter_993166026.py", "36326,", 993166026, 0, "");
        String lastCall = calls.substring(calls.lastIndexOf("('"));
        assertEquals("('reservedEffectRepeat', 'Map/Obj/guide.img/tutorial/key/8', True, False, -820, 350, 1)]",
                lastCall);
    }

    @Test
    public void captainHwangTakesYouToThePirateHideout() {
        assertEquals("[('warp', 925110001, 0)]", calls("scripts/npc/hwang.py", "22587,", 251000000, 0, ""));
        assertEquals("[]", calls("scripts/npc/hwang.py", "0,", 251000000, 0, ""));
    }
}
