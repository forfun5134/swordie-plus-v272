package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The symbol selector coupons' "Combine with Equipped Symbol" against GMS v272: the area menu, the claim menu, the
 * count (all of them, up to what the worn symbol still takes to its max level), the confirmation, then the growth
 * goes into the worn symbol before the coupons are taken and the "Combined" line shows. Runs the scripts on the flow
 * stand-in (src/test/resources/flows/script_stand_in.py).
 */
public class SymbolSelectorScriptTest {

    private static final String STAND_IN = "src/test/resources/flows/script_stand_in.py";
    private static final String SELECTOR_STAND_IN = String.join("\n",
            "class SelectorStandIn(StandIn):",
            "    def __init__(self, out, chr, owned, need):",
            "        StandIn.__init__(self, out, chr, {}, {}, set())",
            "        self.owned = owned",
            "        self.need = need",
            "    def getQuantityOfItem(self, item):",
            "        return self.owned",
            "    def getSymbolGrowthToMax(self, symbol):",
            "        return self.need",
            "    def sendAskNumber(self, text, default, low, high):",
            "        self.line('number', *(self.head() + [shown(text), default, low, high]))",
            "        return default",
            "    def combineIntoWornSymbol(self, symbol, count):",
            "        self.line('combine', symbol, count)",
            "        return True",
            "    def consumeItem(self, item, count=1):",
            "        self.line('consume', item, count)",
            "def use(out, player, item, owned, need, picks, done):",
            "    sm = SelectorStandIn(out, player, owned, need)",
            "    for q in done:",
            "        sm.quests[q] = DONE",
            "    for p in picks:",
            "        sm.answers.append(('pick', ['>pick', p], p))",
            "    sm.answers.append(('yesno', ['>yes'], True))",
            "    try:",
            "        execfile('scripts/item/consume_%d.py' % item, {'sm': sm, 'chr': player, 'parentID': item})",
            "    except StopScript:",
            "        pass");
    private static final int ARCANE_SELECTOR = 2630437;
    private static final int SACRED_SELECTOR = 2636375;
    private static final int RECORD_OF_POWER = 1465;
    private static final int CERNIUM_STORY = 39818;

    private static List<String> use(int item, int level, int owned, int need, List<Integer> picks, int... done) {
        Char chr = mock(Char.class);
        when(chr.getLevel()).thenReturn((short) level);
        when(chr.getQuestManager()).thenReturn(new QuestManager(chr));
        for (int q : done) {
            chr.getQuestManager().getQuests().put(q, new Quest(q, QuestStatus.Completed));
        }
        List<String> sent = new ArrayList<>();
        List<Integer> held = new ArrayList<>();
        for (int q : done) {
            held.add(q);
        }
        try (var py = new PythonInterpreter()) {
            py.execfile(STAND_IN);
            py.exec(SELECTOR_STAND_IN);
            py.set("out", sent);
            py.set("player", chr);
            py.set("item", item);
            py.set("owned", owned);
            py.set("need", need);
            py.set("picks", picks);
            py.set("done", held);
            py.exec("use(out, player, item, owned, need, picks, done)");
        }
        return sent;
    }

    /** 2026-11-11 1928 Channel 1.txt 20:07:33.929-20:07:37.409: 20 coupons into a worn Lv 2 (EXP 1) Vanishing Journey. */
    @Test
    public void arcaneCombineWithTheWornSymbol() {
        int need = ItemConstants.getSymbolExpToMaxLevel(1712001) - 13;
        assertEquals(2666, need);

        List<String> sent = use(ARCANE_SELECTOR, 205, 20, need, List.of(5, 1), RECORD_OF_POWER);

        assertEquals(List.of(
                "menu\t4\t0\t0\t0\tPlease select the #bArcane Symbol#k you'd like!\\n\\n#L5# #b#i1712001:# #t1712001:# #k#l",
                ">pick\t5",
                "menu\t3\t4\t0\t9010000\t\\nDo you want to claim the selected #b#i1712001:# #t1712001:##k item?\\n"
                        + "#L1# #e#bCombine with Equipped Symbol#n#k#l\\n#L0# #b#eReceive Equipment Item in Inventory#n#k#l",
                ">pick\t1",
                "number\t3\t4\t0\t9010000\t\\nI see that #b#i2630437:# #t2630437:##k you have there. It looks like you "
                        + "have #b20#k of them. How many would you like to #b#euse to enhance a currently equipped "
                        + "Symbol#n#k?\\n#r(Number of Symbols required for max enhancement: #e2666#n)\t20\t1\t20",
                "yesno\t4\t0\t0\t0\tAre you sure you want to combine #b#i1712001:# #t1712001:# 20#k with the currently "
                        + "equipped Symbols?",
                ">yes",
                "combine\t1712001\t20",
                "consume\t2630437\t20",
                "say\t4\t0\t0\t0\t00\tCombined #e#b20#k#n with the currently equipped #e#t1712001##n#k."), sent);
    }

    /** friend1112 5.txt 18:10:48.049: every area the level has reached, Esfera first. */
    @Test
    public void arcaneMenuListsEveryReachedArea() {
        List<String> sent = use(ARCANE_SELECTOR, 250, 400, 2242, List.of(5, 1), RECORD_OF_POWER);

        assertEquals("menu\t4\t0\t0\t0\tPlease select the #bArcane Symbol#k you'd like!\\n"
                + "\\n#L0# #b#i1712006:# #t1712006:# #k#l\\n#L1# #b#i1712005:# #t1712005:# #k#l"
                + "\\n#L2# #b#i1712004:# #t1712004:# #k#l\\n#L3# #b#i1712003:# #t1712003:# #k#l"
                + "\\n#L4# #b#i1712002:# #t1712002:# #k#l\\n#L5# #b#i1712001:# #t1712001:# #k#l", sent.get(0));
        assertEquals("combine\t1712001\t400", sent.get(sent.size() - 3));
    }

    /** 1928 Channel 1.txt 20:07:24.666: no worn symbol to grow. */
    @Test
    public void arcaneCombineWithoutAWornSymbol() {
        List<String> sent = use(ARCANE_SELECTOR, 205, 20, 0, List.of(5, 1), RECORD_OF_POWER);

        assertEquals("say\t4\t0\t0\t0\t00\tThere are no Arcane Symbols that can be enhanced. \\nPlease check if there "
                + "are Symbols currently equipped, or if the maximum value has already been reached.", sent.get(4));
        assertEquals(5, sent.size());
    }

    /** friend1112b lethe 6.txt 21:36:4x-21:36:59.068: 100 coupons into a worn Lv 5 (EXP 1) Cernium. */
    @Test
    public void sacredCombineWithTheWornSymbol() {
        int need = ItemConstants.getSymbolExpToMaxLevel(1713000) - 471;
        assertEquals(4094, need);

        List<String> sent = use(SACRED_SELECTOR, 262, 100, need, List.of(0, 1), CERNIUM_STORY);

        assertEquals(List.of(
                "menu\t3\t4\t0\t9010000\tPlease select the #bSacred Symbol#k you'd like!\\n\\n#L0# #b#i1713000:# #t1713000:# #k#l",
                ">pick\t0",
                "menu\t3\t4\t0\t9010000\t\\nDo you want to claim the #b#i1713000:# #t1713000:##k you selected right now?\\n"
                        + "#L1# #e#bCombine with Equipped Symbol#n#k#l\\n#L0# #b#eReceive Equipment Item in Inventory#n#k#l",
                ">pick\t1",
                "number\t3\t4\t0\t9010000\t\\nI see that #b#i2636375:# #t2636375:##k you have there. It looks like you "
                        + "have #b100#k of them. How many would you like to #b#euse to enhance a currently equipped "
                        + "Symbol#n#k?\\n#r(Number of Symbols required for max enhancement: #e4094#n)\t100\t1\t100",
                "yesno\t4\t0\t0\t0\tAre you sure you want to combine #b#i1713000:# #t1713000:# 100#k with the currently "
                        + "equipped Symbols?",
                ">yes",
                "combine\t1713000\t100",
                "consume\t2636375\t100",
                "say\t4\t0\t0\t0\t00\tCombined #e#b100#k#n with the currently equipped #e#t1713000##n#k."), sent);
    }
}
