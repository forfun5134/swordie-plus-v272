package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The Prototype Etherion, the Sol Erda selector, the Mysterious Star Speck Box and the mount coupons against GMS v272
 * (1118 use-items.txt and bags-use-open-transfer.txt): their dialog lines, speakers and limits, and the
 * item taken only after the last answer, so a dialog closed early or a wrong word keeps it. Runs the scripts on the
 * flow stand-in (src/test/resources/flows/script_stand_in.py); a line of the client's answers starts with '>'.
 * Each line's head is speaker type, template, param, color, inner speaker.
 */
public class ItemDialogScriptsTest {

    private static final String STAND_IN = "src/test/resources/flows/script_stand_in.py";
    private static final String ITEM_STAND_IN = String.join("\n",
            "class ItemStandIn(StandIn):",
            "    def __init__(self, out, chr, held, skill):",
            "        StandIn.__init__(self, out, chr, {}, {}, set())",
            "        self.held = held",
            "        self.picked_up = False",
            "        self.skill = skill",
            "        self.template = 0",
            "        self.records.add(600552)",
            "    def setSpeakerID(self, npc):",
            "        self.template = npc",
            "    def head(self):",
            "        return [self.speaker, self.template] + StandIn.head(self)[1:]",
            "    def getQuantityOfItem(self, item):",
            "        return self.held",
            "    def sendAskNumber(self, text, default, low, high):",
            "        self.line('number', *(self.head() + [shown(text), default, low, high]))",
            "        return self.answer('number')",
            "    def sendAskText(self, text, default, low, high):",
            "        self.line('text', *(self.head() + [shown(text), default, low, high]))",
            "        return self.answer('text')",
            "    def consumeItemWithoutEffect(self, item, count):",
            "        taken = min(count, self.held)",
            "        self.held -= taken",
            "        self.line('consume', item, taken)",
            "        return taken",
            "    def consumeItem(self):",
            "        self.line('consume')",
            "    def giveItemWithoutEffect(self, item, count, days):",
            "        self.line('item', item, count, days)",
            "    def showQuestItemEffectAfterLine(self, items):",
            "        self.line('effect', *['%d:%d' % (i, n) for i, n in items])",
            "    def getSkillByItem(self):",
            "        return self.skill",
            "    def whyMountUnavailable(self, skill):",
            "        return None",
            "    def hasSkill(self, skill):",
            "        return False",
            "    def giveSkill(self, *args):",
            "        self.line('skill', *args)",
            "    def isRunOnPickup(self):",
            "        return self.picked_up",
            "    def chat(self, text):",
            "        self.line('chat', text)",
            "def use(out, player, item, held, skill, ex, answers, picked_up):",
            "    sm = ItemStandIn(out, player, held, skill)",
            "    sm.picked_up = picked_up",
            "    sm.ex[600552] = dict(ex)",
            "    for kind, value in answers:",
            "        sm.answers.append((kind, ['>' + kind, value], value))",
            "    try:",
            "        execfile('scripts/item/consume_%d.py' % item, {'sm': sm, 'chr': player, 'parentID': item})",
            "    except StopScript:",
            "        pass");
    private static final int PROTOTYPE_ETHERION = 2832400;
    private static final int SOL_ERDA_SELECTOR = 2832439;
    private static final int STAR_SPECK_BOX = 2830545;
    private static final int MEOW_MEOW_COUPON = 2830260;
    // Item.wz Consume/0283.img/02830260/info/ridingSkillID
    private static final int MEOW_MEOW_MOUNT = 80012717;
    private static final int CHESTNUT_COUPON = 2437809;
    private static final int CHESTNUT_MOUNT = 80002367;
    private static final short LEVEL = 260;
    // the Etherion record before the use (use-items.txt 12:23:02.326, the character's quest records at login)
    private static final List<List<String>> ETHERION_RECORD = List.of(List.of("etr", "4"), List.of("totalEtr", "4"));

    private static List<String> use(int item, int held, int skill, List<List<Object>> answers) {
        return use(item, held, skill, answers, ETHERION_RECORD, false);
    }

    private static List<String> use(int item, int held, int skill, List<List<Object>> answers,
                                    List<List<String>> etherionRecord, boolean pickedUp) {
        Char chr = mock(Char.class);
        when(chr.getLevel()).thenReturn(LEVEL);
        List<String> sent = new ArrayList<>();
        try (var py = new PythonInterpreter()) {
            py.execfile(STAND_IN);
            py.exec(ITEM_STAND_IN);
            py.set("out", sent);
            py.set("player", chr);
            py.set("item", item);
            py.set("held", held);
            py.set("skill", skill);
            py.set("ex", etherionRecord);
            py.set("answers", answers);
            py.set("picked_up", pickedUp);
            py.exec("use(out, player, item, held, skill, ex, answers, picked_up)");
        }
        return sent;
    }

    private static final String ETHERION_NUMBER = "number\t3\t0\t4\t0\t9063986\tYou have #b#i2832400:# #t2832400:##k x#b3#k "
            + "in your inventory.\\nHow many do you want to use #b#eat once#n#k?\\n\\n#r* The first #t2832400# in your "
            + "inventory is used first, regardless of tradability.\t3\t1\t3";
    private static final String ETHERION_YES_NO = "yesno\t3\t0\t4\t0\t9063986\tDo you really want to use #b#i2832400:# "
            + "#t2832400:##k x#b3#k?\\nYou'll get #b#eEtherion x3#n#k.\\n\\n#r* The first #t2832400# in your inventory "
            + "is used first, regardless of tradability.";

    /** use-items.txt 12:23:31.637-12:23:34.017: all 3 at once, etr then totalEtr 4 -> 7, the Say, the -3 effect. */
    @Test
    public void etherionAllAtOnce() {
        List<String> sent = use(PROTOTYPE_ETHERION, 3, 0, List.of(List.of("number", 3), List.of("yesno", true)));

        assertEquals(List.of(ETHERION_NUMBER, ">number\t3", ETHERION_YES_NO, ">yesno\tTrue",
                "consume\t2832400\t3",
                "ex\t600552\tetr=7",
                "ex\t600552\ttotalEtr=7",
                "effect\t2832400:-3",
                "say\t3\t0\t4\t0\t9063986\t01\tYou got #b#i4037499:# #t4037499:##k x#e#b3#n#k!"), sent);
    }

    @Test
    public void etherionClosedAtTheQuestionKeepsThem() {
        List<String> sent = use(PROTOTYPE_ETHERION, 3, 0, List.of(List.of("number", 3)));

        assertEquals(List.of(ETHERION_NUMBER, ">number\t3", ETHERION_YES_NO, "unanswered\tyesno"), sent);
    }

    @Test
    public void etherionAnsweredNoKeepsThem() {
        List<String> sent = use(PROTOTYPE_ETHERION, 3, 0, List.of(List.of("number", 2), List.of("yesno", false)));

        assertTrue(sent.stream().noneMatch(line -> line.startsWith("consume") || line.startsWith("ex")));
    }

    /** A record that is not a count is read before the stack is taken, so it can't use them up for nothing. */
    @Test
    public void etherionWithABadRecordKeepsThem() {
        List<String> sent = use(PROTOTYPE_ETHERION, 3, 0, List.of(List.of("number", 3), List.of("yesno", true)),
                List.of(List.of("etr", "4"), List.of("totalEtr", "four")), false);

        assertEquals(List.of(ETHERION_NUMBER, ">number	3", ETHERION_YES_NO, ">yesno	True"), sent);
    }

    private static final String SOL_ERDA_MENU = "menu\t4\t9010000\t0\t0\t0\tPlease select the item you'd like.\\n\\n"
            + "Owned #b#t2832439:##k: #rx#e5#k#n\\n\\n#L1# #b#i2637338:# #t2637338# (x1 per selector coupon)#l\\n"
            + "#L2# #b#i4009548:# #t4009548# (x30 per selector coupon)#l";

    private static String solErdaNumber(int owned, int item, int per) {
        return "number\t3\t0\t4\t0\t9010000\t\\nOwned #b#t2832439:##k: #rx#e" + owned + "#k#n\\n\\nExchange #b#e#i"
                + item + ":# #t" + item + ":##r x" + per + "#k#n\\nfor #r1#k #b#e#i2832439:# #t2832439:##k.#n\\n\\n"
                + "#eEnter the amount of #b#t2832439:#s#k you want to use.\\n\\n#r#n* Selector coupons are used "
                + "starting from the top of your inventory.\\n* You can exchange up to 300 at once.\t" + owned + "\t1\t"
                + owned;
    }

    private static String solErdaText(int item, int total) {
        return "text\t3\t0\t4\t0\t9010000\tIf you're sure you want #r#fs18##i" + item + ":# #t" + item + ":# x" + total
                + "#fs12##k,\\nenter #eClaim#n in the box\\n below.\\n\\n#r#fs18##e(Example) Claim#n#fs12##k\\n\\n"
                + "#b#fs18##e<Current Character> Lv. 260 #h0# #n#fs12##k\t\t1\t30";
    }

    /** use-items.txt 12:23:45.028-12:23:52.055: a misspelt word ends it with the coupon kept. */
    @Test
    public void solErdaMisspeltKeepsTheCoupon() {
        List<String> sent = use(SOL_ERDA_SELECTOR, 5, 0,
                List.of(List.of("pick", 1), List.of("number", 1), List.of("text", "Claiom")));

        assertEquals(List.of(SOL_ERDA_MENU, ">pick\t1", solErdaNumber(5, 2637338, 1), ">number\t1",
                solErdaText(2637338, 1), ">text\tClaiom",
                "say\t3\t0\t5\t0\t9010000\t00\t\\nYou need to enter it correctly to receive the item."), sent);
    }

    /** 12:24:03.809-12:24:06.791: 3 coupons for 3 Sol Erda (7 days), the Say, then the coupons' and Sol Erda's effect. */
    @Test
    public void solErdaThreeAtOnce() {
        List<String> sent = use(SOL_ERDA_SELECTOR, 3, 0,
                List.of(List.of("pick", 1), List.of("number", 3), List.of("text", "Claim")));

        assertEquals(List.of(SOL_ERDA_MENU.replace("x#e5#k", "x#e3#k"), ">pick\t1", solErdaNumber(3, 2637338, 1),
                ">number\t3", solErdaText(2637338, 3), ">text\tClaim",
                "consume\t2832439\t3",
                "item\t2637338\t3\t7",
                "effect\t2832439:-3\t2637338:3",
                "say\t4\t9010000\t0\t0\t0\t01\t\\nI've given you #b#t2637338:# x3#k! \\n\\n\\n"
                        + "#fUI/UIWindow2.img/QuestIcon/4/0##b#e\\n#i2637338:# #t2637338:# x3#n#k"), sent);
    }

    /** 12:23:59.244-12:24:02.351: one coupon for 30 Sol Erda Fragments, which never expire. */
    @Test
    public void solErdaFragments() {
        List<String> sent = use(SOL_ERDA_SELECTOR, 4, 0,
                List.of(List.of("pick", 2), List.of("number", 1), List.of("text", "Claim")));

        assertEquals(solErdaNumber(4, 4009548, 30), sent.get(2));
        assertEquals(solErdaText(4009548, 30), sent.get(4));
        assertEquals(List.of("consume\t2832439\t1", "item\t4009548\t30\t0", "effect\t2832439:-1\t4009548:30"),
                sent.subList(6, 9));
    }

    @Test
    public void solErdaClosedAtTheWordKeepsTheCoupon() {
        List<String> sent = use(SOL_ERDA_SELECTOR, 5, 0, List.of(List.of("pick", 1), List.of("number", 1)));

        assertEquals("unanswered\ttext", sent.get(sent.size() - 1));
        assertTrue(sent.stream().noneMatch(line -> line.startsWith("consume")));
    }

    @Test
    public void solErdaTakesAtMost300() {
        List<String> sent = use(SOL_ERDA_SELECTOR, 400, 0, List.of(List.of("pick", 2)));

        assertTrue(sent.get(2), sent.get(2).endsWith("at once.\t300\t1\t300"));
    }

    /** use-items.txt 12:24:18.551-12:24:19.972: 7 boxes, each taken then its specks, the Say, then 7 effects. */
    @Test
    public void starSpeckBoxesOpenedAtOnce() {
        List<String> sent = use(STAR_SPECK_BOX, 7, 0, List.of(List.of("number", 7)));

        assertEquals("number\t4\t9010000\t4\t0\t9201664\t\\nI see you've got a Mysterious Star Speck Box.\\nYou can use up "
                + "to #b100#k boxes at a time.\\n\\nHow many #i2830545:# #b#t2830545##k do you want to use? "
                + "(Owned: #b7#k)\t7\t1\t7", sent.get(0));
        List<String> opened = sent.subList(2, 2 + 7 * 3);
        for (int i = 0; i < 7; i++) {
            assertEquals("consume\t2830545\t1", opened.get(i * 3));
            String item = opened.get(i * 3 + 1);
            assertTrue(item, List.of("item\t4037446\t1\t0", "item\t4037446\t2\t0", "item\t4037446\t3\t0",
                    "item\t4037447\t1\t0").contains(item));
            String[] got = item.split("\t");
            assertEquals("effect\t" + got[1] + ":" + got[2] + "\t2830545:-1", opened.get(i * 3 + 2));
        }
        assertEquals("say\t4\t9010000\t4\t0\t9201664\t00\t\\nOpened #i2830545:# #b#t2830545##k #r#ex7#k#n.",
                sent.get(sent.size() - 1));
        assertEquals(2 + 7 * 3 + 1, sent.size());
    }

    @Test
    public void starSpeckBoxesTakeAtMost100AndKeepThemWhenClosed() {
        List<String> sent = use(STAR_SPECK_BOX, 250, 0, List.of());

        assertTrue(sent.get(0), sent.get(0).endsWith("(Owned: #b250#k)\t100\t1\t100"));
        assertEquals(List.of("unanswered\tnumber"), sent.subList(1, sent.size()));
    }

    /** bags-use-open-transfer.txt 12:18:08.891-12:18:08.967: the coupon, the skill (level 1, master 0), the Say. */
    @Test
    public void meowMeowMountCoupon() {
        List<String> sent = use(MEOW_MEOW_COUPON, 1, MEOW_MEOW_MOUNT, List.of());

        assertEquals(List.of("consume", "skill\t80012717\t1\t0",
                "say\t3\t0\t4\t0\t9010000\t01\tYou learned the #b#s 80012717# #q80012717# #kskill!"), sent);
    }

    /** 12:18:11.323-12:18:11.362: the Chestnut coupon (shared _mount_coupon.py) shows the same Say. */
    @Test
    public void everyMountCouponShowsTheLearnedSay() {
        List<String> sent = use(CHESTNUT_COUPON, 1, CHESTNUT_MOUNT, List.of());

        assertEquals("say\t3\t0\t4\t0\t9010000\t01\tYou learned the #b#s 80002367# #q80002367# #kskill!",
                sent.get(sent.size() - 1));
    }

    /** A coupon used as it is picked up gives the mount at once, with no Say to wait on (no GMS log of one). */
    @Test
    public void aMountCouponPickedUpShowsNoSay() {
        List<String> sent = use(MEOW_MEOW_COUPON, 0, MEOW_MEOW_MOUNT, List.of(), ETHERION_RECORD, true);

        assertEquals(List.of("skill	80012717", "chat	Successfully added the 'Meow Meow Interstellar Traveler' mount."),
                sent);
    }
}
