package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;

/**
 * Scripts give what they show, once: the den's clear window pays its EXP itself, the gift box gives the choice picked,
 * a counter item adds only what was taken, and the Ludibrium ambush marks its kill. Runs the scripts on the flow
 * stand-in (src/test/resources/flows/script_stand_in.py).
 */
public class ScriptGrantsTest {

    private static final String STAND_IN = "src/test/resources/flows/script_stand_in.py";
    private static final String GRANTS_STAND_IN = String.join("\n",
            "class GrantsStandIn(StandIn):",
            "    def __init__(self, out, chr, held, taken):",
            "        StandIn.__init__(self, out, chr, {}, {}, set())",
            "        self.held = held",
            "        self.taken = taken",
            "    def getQuantityOfItem(self, item):",
            "        return self.held",
            "    def sendAskNumber(self, text, default, low, high):",
            "        return default",
            "    def consumeItem(self, item=0, count=1):",
            "        self.line('consume', item, count)",
            "        return self.taken",
            "    def giveExp(self, exp, *args):",
            "        self.line('exp', exp)",
            "    def showClearStageExpWindow(self, exp):",
            "        self.line('clear window', exp)",
            "    def startQuestNoCheck(self, quest):",
            "        self.startQuest(quest)",
            "    def warp(self, field, *args):",
            "        self.line('warp', field)",
            "def run(out, player, path, held, taken, picks, records):",
            "    sm = GrantsStandIn(out, player, held, taken)",
            "    for q in records:",
            "        sm.records.add(q)",
            "    for p in picks:",
            "        sm.answers.append(('pick', ['>pick', p], p))",
            "    sm.answers.append(('yesno', ['>yes'], True))",
            "    try:",
            "        execfile(path, {'sm': sm, 'chr': player, 'parentID': 0})",
            "    except StopScript:",
            "        pass");

    private static List<String> run(String path, int held, int taken, List<Integer> picks, List<Integer> records) {
        Char chr = mock(Char.class, RETURNS_DEEP_STUBS);
        List<String> sent = new ArrayList<>();
        try (var py = new PythonInterpreter()) {
            py.execfile(STAND_IN);
            py.exec(GRANTS_STAND_IN);
            py.set("out", sent);
            py.set("player", chr);
            py.set("path", path);
            py.set("held", held);
            py.set("taken", taken);
            py.set("picks", picks);
            py.set("records", records);
            py.exec("run(out, player, path, held, taken, picks, records)");
        }
        return sent;
    }

    @Test
    public void theDenExitPaysItsClearExpOnce() {
        List<String> sent = run("scripts/portal/BHdungeon_done.py", 0, 0, List.of(), List.of());

        assertTrue(sent.contains("clear window\t4302160"));
        assertFalse(sent.stream().anyMatch(line -> line.startsWith("exp\t")));
    }

    @Test
    public void theGiftBoxGivesTheSecondChoice() {
        List<String> sent = run("scripts/item/consume_2830001.py", 1, 1, List.of(2), List.of());

        assertTrue(sent.contains("item\t2637168\t3"));
        assertFalse(sent.contains("item\t2534001\t1"));
    }

    @Test
    public void theGiftBoxGivesTheFirstChoice() {
        List<String> sent = run("scripts/item/consume_2830001.py", 1, 1, List.of(1), List.of());

        assertTrue(sent.contains("item\t2534001\t1"));
    }

    @Test
    public void aCounterItemAddsOnlyWhatWasTaken() {
        List<String> sent = run("scripts/item/consume_2833562.py", 5, 2, List.of(), List.of(506455));

        assertTrue(sent.contains("consume\t2833562\t5"));
        assertTrue(sent.contains("ex\t506455\tmapaefrag=2"));
    }

    @Test
    public void aCounterItemAddsNothingWhenNoneWasTaken() {
        List<String> sent = run("scripts/item/consume_2833474.py", 3, 0, List.of(), List.of(61768));

        assertFalse(sent.stream().anyMatch(line -> line.startsWith("ex\t")));
    }

    @Test
    public void theLudibriumAmbushMarksItsKill() {
        List<String> sent = run("scripts/field/enter_993166710.py", 0, 0, List.of(), List.of(36513));

        assertEquals(List.of("quest\t36513\tstarted", "ex\t36513\tkill=1", "warp\t993166430"), sent);
    }
}
