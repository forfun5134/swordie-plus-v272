package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.SymbolAreas;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * Each Arcane River region skip (answer Yes, type Skip) against what GMS v272 sent: the reward, the skip record, the
 * completed story chain, the symbol's reqQuestOnProgress quest started as a quest record with the 1099 alert, the
 * area records and the move to the town, in GMS order (the Maple Guide mission records 503135/102619/102620 are left
 * out). Runs the scripts on the flow stand-in (src/test/resources/flows/script_stand_in.py).
 */
public class ArcaneSkipScriptsTest {

    private static final String STAND_IN = "src/test/resources/flows/script_stand_in.py";
    private static final String SKIP_STAND_IN = String.join("\n",
            "class SkipStandIn(StandIn):",
            "    def sendAskYesNo(self, text):",
            "        return True",
            "    def sendAskText(self, *args):",
            "        return 'Skip'",
            "    def sendSay(self, text):",
            "        return 1",
            "    def completeQuestNoRewards(self, quest):",
            "        self.quests[quest] = DONE",
            "        self.line('complete', quest)",
            "    def startRecordQRValue(self, quest, value='', alert=True):",
            "        self.quests[quest] = STARTED",
            "        self.line('record', quest, value, 'alert' if alert else 'quiet')",
            "    def startQuestNoCheck(self, quest):",
            "        self.quests[quest] = STARTED",
            "        self.line('started', quest)",
            "    def createQuestWithQRValue(self, quest, value, *args):",
            "        self.line('ex', quest, value)",
            "    def addQRValue(self, quest, value, *args):",
            "        self.line('ex', quest, value)",
            "def skip(out, player, name, done):",
            "    sm = SkipStandIn(out, player, {}, {}, set())",
            "    for q in done:",
            "        sm.quests[q] = DONE",
            "    try:",
            "        execfile('scripts/quest/%s.py' % name, {'sm': sm, 'chr': player, 'parentID': int(name[1:-1])})",
            "    except StopScript:",
            "        pass",
            "    if sm.warp_to is not None:",
            "        sm.line('field', sm.warp_to)");
    private static final int A_GREATER_POWER = 1466;

    private static List<String> play(String script, int... done) {
        List<String> sent = new ArrayList<>();
        List<Integer> held = new ArrayList<>();
        for (int q : done) {
            held.add(q);
        }
        try (var py = new PythonInterpreter()) {
            py.execfile(STAND_IN);
            py.exec(SKIP_STAND_IN);
            py.set("out", sent);
            py.set("player", mock(Char.class));
            py.set("name", script);
            py.set("done", held);
            py.exec("skip(out, player, name, done)");
        }
        return sent;
    }

    private static List<String> lines(Object... parts) {
        List<String> out = new ArrayList<>();
        for (Object p : parts) {
            if (p instanceof List<?> l) {
                l.forEach(x -> out.add(String.valueOf(x)));
            } else {
                out.add(String.valueOf(p));
            }
        }
        return out;
    }

    private static List<String> complete(int first, int last) {
        List<String> out = new ArrayList<>();
        for (int q = first; q <= last; q++) {
            out.add("complete\t" + q);
        }
        return out;
    }

    private static void assertSymbolQuest(int symbol, List<String> sent) {
        SymbolAreas.Area area = SymbolAreas.byItem(symbol);
        assertTrue(sent.contains("complete\t" + area.catalyst()));
        assertTrue(sent.contains("record\t" + area.progress() + "\t\talert"));
    }

    /** 2026-11-11 2356 Channel 1.txt 24:23:20.083 */
    @Test
    public void vanishingJourney() {
        List<String> sent = play("q34100s", A_GREATER_POWER);
        assertEquals(lines("item\t1712001\t1", "ex\t38500\treward=1", "complete\t38500", complete(34100, 34120),
                "record\t34162\t\talert", "ex\t34124\t000=2;300=2",
                "ex\t34125\t310=2;320=2;330=2;340=2;350=2;360=2;370=2;380=2;390=2", "record\t34156\t2\tquiet",
                "field\t450001000"), sent);
        assertSymbolQuest(1712001, sent);
    }

    /** 2026-11-11 2016 Channel 1.txt 20:21:01.417 */
    @Test
    public void chuChuIsland() {
        List<String> sent = play("q34200s");
        assertEquals(lines("item\t1712002\t1", "ex\t38502\treward=1", "complete\t38502", "complete\t34173",
                complete(34200, 34218), "ex\t34219\tfoodname=Wha-! Hng? Round and round it goes! The sandwich",
                "record\t34221\t\talert", "ex\t34220\ta=1;b=1;c=1;d=1;e=1;f=1;g=1", "field\t450002000"), sent);
        assertSymbolQuest(1712002, sent);
    }

    /** 2026-11-11 2016 Channel 1.txt 20:25:26.025 (the Lachelein skip gives an Amazing Nodestone, not the symbol) */
    @Test
    public void lachelein() {
        List<String> sent = play("q34300s");
        assertEquals(lines("item\t2436037\t1", "ex\t38504\treward=1", "complete\t38504", complete(34300, 34332),
                "record\t34343\t\talert", "field\t450003000"), sent);
        assertSymbolQuest(1712003, sent);
    }

    /** gms-1112-v272-friend1112/4.txt 17:27:19.235 */
    @Test
    public void arcana() {
        List<String> sent = play("q34450s");
        assertEquals(lines("item\t1712004\t1", "ex\t38505\treward=1", "complete\t38505", complete(34450, 34478),
                "record\t34458\t\talert", "complete\t34479", "started\t34487", "started\t34488", "started\t34490",
                "field\t450005000"), sent);
        assertSymbolQuest(1712004, sent);
    }

    /** gms-1112-v272-friend1112/4.txt 17:56:14.493 */
    @Test
    public void morass() {
        List<String> sent = play("q34249s");
        assertEquals(lines("item\t1712005\t1", "ex\t38506\treward=1", "complete\t38506", complete(34249, 34272),
                "record\t34270\t\talert",
                "ex\t34271\t20=h0;21=h0;30=h0;31=h0;32=h1;33=h0;34=h0;18=h0;35=h0;36=h0;29=h0", "ex\t34245\t69=h1",
                "record\t34299\t\talert", "field\t450006130"), sent);
        assertSymbolQuest(1712005, sent);
    }

    /** gms-1112-v272-friend1112/6.txt 18:10:28.728 (the Esfera skip gives a Mirror World Nodestone, not the symbol) */
    @Test
    public void esfera() {
        List<String> sent = play("q37851s");
        assertEquals(lines("item\t2438411\t1", "ex\t38507\treward=1", "complete\t38507", complete(37851, 37871),
                "record\t34590\t\talert", "started\t34593", "ex\t34560\t30=h1;31=h1;32=h0;33=h1;38=h1",
                "ex\t37900\t41=h0", "field\t450007040"), sent);
        assertSymbolQuest(1712006, sent);
    }
}
