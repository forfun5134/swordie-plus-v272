package net.swordie.ms.scripts;

import net.swordie.ms.enums.TextEffectType;
import net.swordie.ms.loaders.DataTable;
import org.junit.Test;
import org.python.core.PyObject;
import org.python.util.PythonInterpreter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * The Explorer story after Rondo's Hat, against what GMS v272 sent a female Bowman: The Truth Beneath the Hat (36327),
 * The Fox-Eared People (36328) with the Specter Battleground, The Mysterious Voice Returns (36329) with the Explorer
 * Job Advancement Map, and the way to the Job Instructor; Rene's 3rd job (1438); then Signs of Suspicion (36330),
 * Suspicious Adventurer (36331), Tess's Past (36332) over its six cutscene maps, Resonance of the Mysterious Voice
 * (36333) and, at level 200, Echoes of the Mysterious Voice (36334).
 */
public class ExplorerThirdJobStoryScriptTest {

    private static final String RECORDER = "import re\n"
            + "from net.swordie.ms.connection.packet import Effect\n"
            + "from net.swordie.ms.enums import TextEffectType\n"
            + "from net.swordie.ms.util import Position\n"
            + "class Disposed(Exception): pass\n"
            + "class Recorder:\n"
            + "    def __init__(self, quests, field, ex):\n"
            + "        self.calls = []\n"
            + "        self.quests = quests\n"
            + "        self.done = ()\n"
            + "        self.choices = []\n"
            + "        self.field = field\n"
            + "        self.ex = ex\n"
            + "    def hasQuest(self, q): return q in self.quests\n"
            + "    def hasQuestCompleted(self, q): return q in self.done\n"
            + "    def dispose(self): raise Disposed()\n"
            + "    def sendSay(self, text):\n"
            + "        self.calls.append(('sendSay', text))\n"
            + "        return self.choices.pop(0) if re.search('#L[0-9]+#', text) else 0\n"
            + "    def getChr(self): return chr\n"
            + "    def createFieldTextEffect(self, msg, letterDelay, showTime, clientPosition, x, y, align, lineSpace,"
            + " type, enterType, leaveType):\n"
            + "        Effect.createFieldTextEffect(msg, letterDelay, showTime, clientPosition, Position(x, y), align,"
            + " lineSpace, TextEffectType.values()[type], enterType, leaveType)\n"
            + "        self.calls.append(('createFieldTextEffect', msg, letterDelay, showTime, clientPosition, x, y,"
            + " align, lineSpace, type, enterType, leaveType))\n"
            + "    def completeQuestNoCheck(self, q):\n"
            + "        self.calls.append(('completeQuestNoCheck', q))\n"
            + "        return True\n"
            + "    def sendAskAccept2(self, *a):\n"
            + "        self.calls.append(('sendAskAccept2',) + a)\n"
            + "        return True\n"
            + "    def getFieldID(self): return self.field\n"
            + "    def getQRValue(self, q, k): return self.ex.get((q, k), '')\n"
            + "    def setQRValue(self, q, k, v):\n"
            + "        self.ex[(q, k)] = v\n"
            + "        self.calls.append(('setQRValue', q, k, v))\n"
            + "    def getExplorerStorySpeaker(self): return 1541050\n"
            + "    def getExplorerInstructorMap(self): return 100000201\n"
            + "    def sendAskYesNo(self, *a):\n"
            + "        self.calls.append(('sendAskYesNo',) + a)\n"
            + "        return True\n"
            + "    def completeQuest(self, q):\n"
            + "        self.calls.append(('completeQuest', q))\n"
            + "        return True\n"
            + "    def __getattr__(self, name):\n"
            + "        def call(*args):\n"
            + "            self.calls.append((name,) + args)\n"
            + "            return 0\n"
            + "        return call\n"
            + "class Chr:\n"
            + "    def __init__(self):\n"
            + "        self.written = []\n"
            + "        self.job = 0\n"
            + "    def getJob(self): return self.job\n"
            + "    def getInstance(self): return self\n"
            + "    def write(self, p): self.written.append(p)\n";

    private record Run(List<String> calls, int written) {
        String last(int n) {
            return String.join("\n", calls.subList(Math.max(0, calls.size() - n), calls.size()));
        }

        long count(String name) {
            return calls.stream().filter(c -> c.startsWith("('" + name + "'")).count();
        }

        String first(String name) {
            return calls.stream().filter(c -> c.startsWith("('" + name + "'")).findFirst().orElse("");
        }
    }

    private static Run run(String script, String quests, int field, int parent, String ex) {
        return run(script, quests, field, parent, ex, "");
    }

    /** setup: Python run before the script, such as "sm.done = (36331,)", "sm.choices = [0]" or "chr.job = 310". */
    private static Run run(String script, String quests, int field, int parent, String ex, String setup) {
        try (var py = new PythonInterpreter()) {
            py.exec(RECORDER + "sm = Recorder((" + quests + "), " + field + ", {" + ex + "})\n"
                    + "chr = Chr()\nparentID = " + parent + "\n" + setup + "\n");
            py.exec("try:\n    execfile('" + script + "')\nexcept Disposed:\n    pass\n");
            List<String> out = new ArrayList<>();
            for (PyObject c : py.eval("[str(c) for c in sm.calls if c[0] != 'dispose']").asIterable()) {
                out.add(c.toString());
            }
            return new Run(out, py.eval("len(chr.written)").asInt());
        }
    }

    @Test
    public void rondoTellsTheTruthAndTheyHeadForPantheon() {
        Run r = run("scripts/quest/q36327s.py", "0,", 104020000, 36327, "");
        assertEquals("('sendNext', '#face0#Can I ask why you need the hat so badly?')", r.first("sendNext"));
        assertTrue(r.calls().contains("('setInnerOverrideSpeakerTemplateID', 1541050)"));
        assertEquals("('sendAskYesNo', \"#face1#But yeah, if you're looking for adventure, why not go check out a "
                + "whole other world? How about it?\")", r.first("sendAskYesNo"));
        assertEquals("('setQRValue', 36300, '07', 'h0')\n"
                + "('setQRValue', 36300, '74', 'h1')\n"
                + "('setQuestEx', 1099, 'qid', '36327')\n"
                + "('startQuest', 36327)\n"
                + "('reservedEffectRepeat', 'Map/Obj/guide.img/tutorial/key/5', True, False, -870, -1100, 1)", r.last(5));
        assertEquals("the guide to Cartalion", 1, r.written());
    }

    @Test
    public void cartalionHandsInTheTruthWithGmsExp() {
        Run r = run("scripts/quest/q36327e.py", "36327,", 400000000, 36327, "");
        assertEquals("('sendNext', '#face0#You need something?')\n('completeQuest', 36327)\n('giveExp', 22462)",
                r.last(3));
    }

    @Test
    public void cartalionWalksThemToTheSpecterBattleground() {
        Run r = run("scripts/quest/q36328s.py", "0,", 400000000, 36328, "");
        assertEquals("('sendNext', '#face0#Do you know anything about a race of people with fox ears?')",
                r.first("sendNext"));
        assertEquals("('sendAskYesNo', \"#face0#I'll guide you to the border. You ready?\")", r.first("sendAskYesNo"));
        assertEquals("('setQuestEx', 1099, 'qid', '36328')\n('startQuest', 36328)\n"
                + "('warpInstanceIn', 993166250, 0)", r.last(3));
    }

    @Test
    public void fiftySpectersWithRondoAlongSetTheKillFlag() {
        Run r = run("scripts/field/enter_993166250.py", "36328,", 993166250, 0, "");
        assertEquals("('setInstanceTime', 1200, 400000000)", r.calls().get(0));
        assertEquals("('spawnMob', 8645268, 0, 29, False)", r.calls().get(1));
        assertEquals(50, r.count("waitForMobDeath"));
        assertEquals("the pause clock and 50 kill counters", 51, r.written());
        assertEquals("('setQRValue', 36328, 'kill', '1')\n('setQRValue', 36328, 'fail', '0')\n"
                + "('invokeAfterDelay', 2300, 'warpInstanceOut', 400000000, 0)", r.last(3));
    }

    @Test
    public void theBattlegroundIsQuietOnceTheFlagIsSet() {
        Run r = run("scripts/field/enter_993166250.py", "36328,", 993166250, 0, "(36328, 'kill'): '1'");
        assertEquals(List.of(), r.calls());
    }

    @Test
    public void rondoThanksThePlayerAndLeavesPantheonsCrowd() {
        Run r = run("scripts/quest/q36328e.py", "36328,", 400000000, 36328, "");
        assertEquals("('sendNext', \"#face0#This is impossible. There's no end to these things.\")",
                r.first("sendNext"));
        assertEquals("('completeQuest', 36328)\n('giveExp', 25457)\n('setQRValue', 36300, '74', 'h0')", r.last(3));
    }

    @Test
    public void theVoiceCallsAndKeepsTheWayBack() {
        Run r = run("scripts/quest/q36329s.py", "0,", 400000000, 36329, "");
        assertTrue(r.calls().contains("('speechBalloonForUser', True, 0, 1, '......!', 2000, 1, 0, 0, 0, 4, 0)"));
        assertEquals("('setQuestEx', 1099, 'qid', '36329')\n('startQuest', 36329)\n"
                + "('setQRValue', 36329, 'rMap', '400000000')\n('lockInGameUI', False, True)\n('warp', 993166033)",
                r.last(5));
    }

    @Test
    public void theVoiceSpeaksAndSendsThePlayerBack() {
        Run r = run("scripts/field/enter_993166033.py", "36329,", 993166033, 0, "(36329, 'rMap'): '400000000'");
        assertEquals(4, r.count("createFieldTextEffect"));
        assertTrue(r.calls().stream().anyMatch(c -> c.startsWith("('createFieldTextEffect'")
                && c.endsWith("ExtraBold##fs30#Good-natured warrior.', 0, 3000, 4, 0, -80, 0, 4, 1, 300, 300)")));
        assertEquals("('setQRValue', 36329, 'talk', '1')", r.first("setQRValue"));
        assertEquals("('lockInGameUI', False, True)\n('warp', 400000000)", r.last(2));
    }

    @Test
    public void theVoiceDoneTheBowmanGoesToTheBowmanInstructionalSchool() {
        Run r = run("scripts/quest/q36329e.py", "36329,", 400000000, 36329, "");
        assertEquals("('sendSay', '#face0#(I should go see the Job Instructor.)')\n('completeQuest', 36329)\n"
                + "('giveExp', 28452)\n('warp', 100000201)", r.last(4));
    }

    @Test
    public void everyFieldTextEffectNamesATextEffectType() throws IOException {
        Pattern call = Pattern.compile("createFieldTextEffect\\(.*,\\s*(-?\\d+),\\s*-?\\w+,\\s*-?\\w+\\)\\s*$",
                Pattern.MULTILINE);
        List<String> bad = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(Path.of("scripts"))) {
            for (Path path : paths.filter(f -> f.toString().endsWith(".py")).toList()) {
                Matcher m = call.matcher(Files.readString(path, StandardCharsets.ISO_8859_1));
                while (m.find()) {
                    int type = Integer.parseInt(m.group(1));
                    if (type < 0 || type >= TextEffectType.values().length) {
                        bad.add(path + ": " + m.group().trim());
                    }
                }
            }
        }
        assertEquals(List.of(), bad);
    }

    @Test
    public void reneMakesAHunterARanger() {
        Run r = run("scripts/quest/q1438e.py", "1438,", 211000001, 1438, "", "chr.job = 310");
        assertEquals("('sendNext', \"Those eyes... Athena Pierce must have sent you. It's a pleasure to meet you, "
                + "#h0#.\")", r.first("sendNext"));
        assertEquals("('completeQuest', 1438)\n('jobAdvance', 311)\n"
                + "('sendSay', \"Rangers need not only agility, but meticulousness. Concentrate on the subtle sensation "
                + "of aiming a nocked and drawn arrow. Work on your attention to detail, and you'll become a crack "
                + "shot.\")\n('sendPrev', 'Keep moving forward.')", r.last(4));
    }

    @Test
    public void reneMakesACrossbowmanASniper() {
        Run r = run("scripts/quest/q1438e.py", "1438,", 211000001, 1438, "", "chr.job = 320");
        assertEquals("('completeQuest', 1438)\n('jobAdvance', 321)\n('sendPrev', 'Keep moving forward.')", r.last(3));
        assertEquals(List.of(), run("scripts/quest/q1438e.py", "1438,", 211000001, 1438, "", "chr.job = 311")
                .calls());
    }

    @Test
    public void athenaCallsThePlayerToTheBowmanInstructionalSchool() {
        Run r = run("scripts/quest/q36330s.py", "0,", 100000000, 36330, "");
        assertTrue(r.first("sendAskAccept2").contains("Can you come to the Bowman Instructional School"));
        assertEquals("('setQuestEx', 1099, 'qid', '36330')\n('startQuest', 36330)\n('warp', 993166010)", r.last(3));
    }

    @Test
    public void athenaSendsTheFriendsOutAndTessSwapsTowns() {
        Run r = run("scripts/field/enter_993166010.py", "36330,", 993166010, 0, "");
        assertEquals(4, r.calls().stream().filter(c -> c.startsWith("('sendNpcController', 15410")).count());
        assertTrue(r.calls().contains("('sendSay', '#face0#Tess, you should go to Nautilus.\\r\\n#h0#, can you go to "
                + "Perion and Ellinia?')"));
        assertEquals("('warp', 120000101)", r.last(1));
        assertEquals("('showEffect', 'Effect/OnUserEff.img/emotion/whatl', 0, 0, 0, -2, -2, True, 0)",
                r.first("showEffect"));
        assertEquals(List.of(), run("scripts/field/enter_993166010.py", "0,", 993166010, 0, "").calls());
    }

    @Test
    public void kyrinHandsInSignsOfSuspicionWithGmsExp() {
        Run r = run("scripts/quest/q36330e.py", "36330,", 120000101, 36330, "");
        assertEquals("('completeQuest', 36330)\n('giveExp', 236072)", r.last(2));
    }

    @Test
    public void kyrinsWordOnTessPutsHimByTheForest() {
        Run r = run("scripts/quest/q36331s.py", "0,", 120000101, 36331, "");
        assertEquals("('setQuestEx', 1099, 'qid', '36331')\n('startQuest', 36331)\n"
                + "('setQRValue', 36300, '09', 'h1')\n('warp', 993166030)", r.last(4));
    }

    @Test
    public void theEdgeOfTheForestPlaysTheSceneOfTheQuestAtHand() {
        Run spot = run("scripts/field/enter_993166030.py", "36331,", 993166030, 0, "");
        assertEquals("('sendNext', '#face0#Tess!')", spot.first("sendNext"));
        assertEquals("('warp', 101010100)", spot.last(1));
        Run past = run("scripts/field/enter_993166030.py", "0,", 993166030, 0, "", "sm.done = (36331,)");
        assertEquals("('sendNext', '#face9#My father said he felt like his heart was burning.')",
                past.first("sendNext"));
        assertEquals("('warp', 993166031)", past.last(1));
        assertEquals(List.of(), run("scripts/field/enter_993166030.py", "0,", 993166030, 0, "",
                "sm.done = (36331, 36332)").calls());
    }

    @Test
    public void tessOwnsUpWithGmsExp() {
        Run r = run("scripts/quest/q36331e.py", "36331,", 101010100, 36331, "");
        assertEquals("('completeQuest', 36331)\n('giveExp', 306893)", r.last(2));
    }

    @Test
    public void tessStartsHisStoryWithoutStartingTheQuest() {
        Run r = run("scripts/quest/q36332s.py", "0,", 101010100, 36332, "", "sm.done = (36331,)");
        assertEquals(0, r.count("startQuest"));
        assertEquals("('sendSay', '#face9#But I had to leave, because...')\n('warp', 993166028)", r.last(2));
    }

    @Test
    public void tessStoryMovesThroughEveryCutsceneMap() {
        int[][] chain = {{993166028, 993166029}, {993166029, 993166030}, {993166031, 993166032},
                {993166032, 993166040}};
        for (int[] step : chain) {
            String script = "scripts/field/enter_" + step[0] + ".py";
            Run r = run(script, "0,", step[0], 0, "", "sm.done = (36331,)");
            assertEquals(script, "('warp', " + step[1] + ")", r.last(1));
            assertEquals(script, "('lockInGameUI', True, False)", r.first("lockInGameUI"));
            assertEquals(script, List.of(), run(script, "0,", step[0], 0, "", "sm.done = (36331, 36332)").calls());
        }
        assertTrue(run("scripts/field/enter_993166029.py", "0,", 993166029, 0, "", "sm.done = (36331,)").calls()
                .contains("('showNpcSpecialActionsByObjectId', 0, ['special', 'special2'], [1, -1])"));
        Run camp = run("scripts/field/enter_993166032.py", "0,", 993166032, 0, "", "sm.done = (36331,)");
        assertEquals("('sendNpcController', 1541073, 76, 68)", camp.first("sendNpcController"));
        assertTrue(camp.calls().contains("('showNpcSpecialActionsByObjectId', 0, ['special2', 'special4'], [1, -1])"));
    }

    @Test
    public void theLastCutsceneCompletesTessPastWithGmsExp() {
        Run r = run("scripts/field/enter_993166040.py", "0,", 993166040, 0, "", "sm.done = (36331,)");
        assertEquals("('completeQuestNoCheck', 36332)\n('giveExp', 354107)\n('setQRValue', 36300, '09', 'h0')\n"
                + "('sendNpcController', 0, False)\n('warp', 101010100)", r.last(5));
    }

    @Test
    public void theVoiceResonatesAndKeepsTheWayBack() {
        Run r = run("scripts/quest/q36333s.py", "0,", 101010100, 36333, "");
        assertEquals("('setQuestEx', 1099, 'qid', '36333')\n('startQuest', 36333)\n"
                + "('setQRValue', 36333, 'rMap', '101010100')\n('lockInGameUI', False, True)\n('warp', 993166033)",
                r.last(5));
    }

    @Test
    public void theResonatingVoiceSpeaksItsOwnLines() {
        Run r = run("scripts/field/enter_993166033.py", "36333,", 993166033, 0, "(36333, 'rMap'): '101010100'");
        assertEquals(4, r.count("createFieldTextEffect"));
        assertTrue(r.calls().stream().anyMatch(c -> c.endsWith(
                "ExtraBold##fs30#Your heart will lead you to your fate.', 0, 3800, 4, 0, -80, 0, 4, 1, 300, 300)")));
        assertEquals("('setQRValue', 36333, 'talk', '1')", r.first("setQRValue"));
        assertEquals("('warp', 101010100)", r.last(1));
    }

    @Test
    public void resonanceEndsAtTheChiefsResidence() {
        Run r = run("scripts/quest/q36333e.py", "36333,", 101010100, 36333, "");
        assertEquals("('completeQuest', 36333)\n('giveExp', 401322)\n('warp', 211000001)", r.last(3));
    }

    @Test
    public void echoesTakeTheLevel200PlayerToTheVoice() {
        Run r = run("scripts/quest/q36334s.py", "0,", 270010111, 36334, "");
        assertEquals("('setQuestEx', 1099, 'qid', '36334')\n('startQuest', 36334)\n"
                + "('setQRValue', 36334, 'rMap', '270010111')\n('warp', 993166033)", r.last(4));
    }

    @Test
    public void theVoiceAnswersEveryQuestionOnceThenSaysGoodbye() {
        Run r = run("scripts/field/enter_993166033.py", "36334,", 993166033, 0, "(36334, 'rMap'): '270010111'",
                "sm.choices = [2, 0, 1]");
        List<String> menus = r.calls().stream().filter(c -> c.contains("#L1#") || c.contains("#L0#")).toList();
        assertEquals(3, menus.size());
        assertTrue(menus.get(0).contains("#L0#") && menus.get(0).contains("#L1#") && menus.get(0).contains("#L2#"));
        assertTrue(menus.get(1).contains("#L0#") && menus.get(1).contains("#L1#") && !menus.get(1).contains("#L2#"));
        assertTrue(menus.get(2).contains("#L1#") && !menus.get(2).contains("#L0#"));
        assertTrue(r.calls().contains("('sendNext', '#face0#Your power flows from mine, as it flows to men and women "
                + "#bwho desire a safe, stable world#k, and have the heart to bring it about.')"));
        assertEquals(3, r.count("createFieldTextEffect"));
        assertEquals(0, r.count("setQRValue"));
        assertEquals("('completeQuestNoCheck', 36334)", r.first("completeQuestNoCheck"));
        assertEquals("('warp', 270010111)", r.last(1));
    }

    @Test
    public void everyExplorerJobOfTheStoryHasItsOwnBoxAndInstructor() {
        List<DataTable.Row> rows = DataTable.read("explorer-story").rows();
        Set<Integer> boxes = new TreeSet<>();
        for (int job : new int[]{110, 120, 130, 210, 220, 230, 310, 320, 410, 420, 430, 431, 432, 510, 520, 530,
                111, 121, 131, 211, 221, 231, 311, 321, 411, 421, 433, 511, 521, 531}) {
            DataTable.Row row = ScriptManagerImpl.explorerStoryRow(rows, job);
            assertNotEquals("job " + job, 0, row.i("branch"));
            assertTrue("job " + job, row.i("instructor") > 0);
            boxes.add(row.i("male"));
            boxes.add(row.i("female"));
        }
        assertEquals("Npc.wz 1541035-1541062: one pair per 3rd job line", 28, boxes.size());
        assertEquals(1541035, (int) ((TreeSet<Integer>) boxes).first());
        assertEquals(1541062, (int) ((TreeSet<Integer>) boxes).last());
        DataTable.Row bowman = ScriptManagerImpl.explorerStoryRow(rows, 310);
        assertEquals(1541050, bowman.i("female"));
        assertEquals(100000201, bowman.i("instructor"));
        assertEquals(1541034, ScriptManagerImpl.explorerStoryRow(rows, 0).i("female"));
        assertEquals(1541034, ScriptManagerImpl.explorerStoryRow(rows, 300).i("female"));
    }
}
