package net.swordie.ms.scripts;

import net.swordie.ms.constants.BossConstants;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Every boss's way out lands where GMS v272 sends the player: the fight map's forced return, or the GMS log's map. */
public class BossExitScriptsTest {
    private static final int HILLA_TOWER_ENTRANCE = 262030000;
    private static final int HILLA_NORMAL_FIGHT = 262030300;
    private static final int HILLA_HARD_FIGHT = 262031300;
    private static final int PILOTHOUSE = 221030900;
    private static final int RITUAL_ALTAR = 874004000;
    private static final int EXIT_COLUMN = 11;

    private static final String[][] EXITS = {
            {"npc", "balog_InOut", "105100100", "0"},
            {"portal", "balog_end", "105100100", "0"},
            {"npc", "hillah_out", "262030000", "0"},
            {"npc", "out_hillah", "262030000", "0"},
            {"portal", "pt_hillah", "262030000", "0"},
            {"npc", "Akayrum_accept", "272020110", "272020200"},
            {"portal", "pt_portalNPC1", "272020110", "272020200"},
            {"npc", "magnus_out", "401060000", "0"},
            {"npc", "Populatus01", "220080000", "0"},
            {"npc", "PinkBeen_Out", "270050000", "0"},
            {"npc", "cygnus_accept", "271040000", "271040100"},
            {"portal", "out_cygnus", "271040000", "271040100"},
            {"npc", "LionCastle_accept", "211070000", "211070300"},
            {"npc", "rootaBossOut", "105200000", "0"},
            {"portal", "rootabyssOUT", "105200000", "0"},
            {"portal", "rootabyssOut", "105200000", "0"},
            {"portal", "pt_outrootaBoss", "105200000", "0"},
            {"npc", "pt_221030910", "221030900", "0"},
            {"portal", "pt2_221030910", "221030900", "0"},
            {"npc", "bh_bossOut", "350060300", "0"},
            {"portal", "pt_bh_bossOut", "350060300", "0"},
            {"npc", "bh_bossOutN", "350060300", "0"},
            {"portal", "pt_bh_bossOutN", "350060300", "0"},
            {"npc", "suuOut", "350060300", "0"},
            {"portal", "ptSuuOut", "350060300", "0"},
            {"npc", "west_450004150", "450004000", "0"},
            {"npc", "out_450004250", "450004000", "0"},
            {"portal", "out_450004300", "450004000", "0"},
            {"npc", "will_out", "450007240", "0"},
            {"portal", "pt_will_out", "450007240", "0"},
            {"npc", "jinHillah_out", "450011990", "0"},
            {"portal", "pt_jinHillah_out", "450011990", "0"},
            {"npc", "BM1_bossOut", "450009301", "0"},
            {"portal", "BM1_bossOut", "450009301", "0"},
            {"portal", "pt_BM1_bossOut", "450009301", "0"},
            {"npc", "GC_out", "450012200", "0"},
            {"portal", "pt_GC_out", "450012200", "0"},
            {"npc", "karingOut", "410007025", "0"},
            {"portal", "ptKaringOut", "410007025", "0"},
            {"npc", "limboOut", "410007601", "0"},
            {"portal", "ptLimboOut", "410007601", "0"},
            {"portal", "ptBaldrixOut", "410013608", "0"},
            {"npc", "AdversaryOut", "410007019", "0"},
            {"portal", "ptAdversaryOut", "410007019", "0"},
            {"npc", "ymirOut", "410007670", "0"},
            {"portal", "ptYmirOut", "410007670", "0"},
            {"npc", "bmbossfield_out", "450012500", "0"},
            {"portal", "bmbossfield_out", "450012500", "0"},
    };

    private record Exit(int field, int questions) {
    }

    private static Exit run(String kind, String script, int fieldId, int aliveMob) {
        try (var py = new PythonInterpreter()) {
            py.exec("class Info:\n"
                    + "    def getReturnMap(self): return 0\n"
                    + "    def getForcedReturn(self): return 0\n"
                    + "class Field:\n"
                    + "    def getChars(self): return []\n"
                    + "    def getMobs(self): return []\n"
                    + "    def getInfo(self): return Info()\n"
                    + "    def getId(self): return " + fieldId + "\n"
                    + "    def __getattr__(self, name): return lambda *args: None\n"
                    + "class Chr:\n"
                    + "    def getId(self): return 1\n"
                    + "    def __getattr__(self, name): return lambda *args: None\n"
                    + "class Recorder:\n"
                    + "    def __init__(self):\n"
                    + "        self.out = 0\n"
                    + "        self.questions = 0\n"
                    + "    def getFieldID(self): return " + fieldId + "\n"
                    + "    def getField(self): return Field()\n"
                    + "    def hasMobsInField(self, *args):\n"
                    + "        return " + aliveMob + " != 0 and (len(args) < 2 or " + aliveMob + " < 0 or args[1] == " + aliveMob + ")\n"
                    + "    def sendAskYesNo(self, text):\n"
                    + "        self.questions += 1\n"
                    + "        return True\n"
                    + "    def sendAskAccept(self, text):\n"
                    + "        self.questions += 1\n"
                    + "        return True\n"
                    + "    def sendNext(self, text): return 0\n"
                    + "    def warpInstanceOut(self, field, *args):\n"
                    + "        if not self.out: self.out = field\n"
                    + "    def __getattr__(self, name): return lambda *args: None\n"
                    + "sm = Recorder()\n"
                    + "chr = Chr()\n"
                    + "field = Field()\n");
            py.execfile("scripts/" + kind + "/" + script + ".py");
            return new Exit(py.eval("sm.out").asInt(), py.eval("sm.questions").asInt());
        }
    }

    @Test public void everyBossExitScriptLandsOnItsExitMap() {
        List<String> wrong = new ArrayList<>();
        for (String[] exit : EXITS) {
            int expected = Integer.parseInt(exit[2]);
            for (int alive : new int[]{0, -1}) {
                String name = exit[0] + " " + exit[1] + (alive == 0 ? " after the kill" : " mid-fight");
                try {
                    int out = run(exit[0], exit[1], Integer.parseInt(exit[3]), alive).field();
                    if (out != expected) {
                        wrong.add(name + " -> " + out);
                    }
                } catch (RuntimeException e) {
                    wrong.add(name + " -> " + e.toString().lines().filter(l -> l.contains("Error")).findFirst()
                            .orElse("error"));
                }
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test public void everyHillaWayOutLeavesToTheTowerEntranceInBothDifficulties() {
        int[][] fights = {{HILLA_NORMAL_FIGHT, BossConstants.HILLA_NORMAL},
                {HILLA_HARD_FIGHT, BossConstants.HILLA_HARD}};
        for (String[] script : new String[][]{{"npc", "hillah_out"}, {"npc", "out_hillah"}, {"portal", "pt_hillah"}}) {
            for (int[] fight : fights) {
                String name = script[1] + " in " + fight[0];
                Exit alive = run(script[0], script[1], fight[0], fight[1]);
                assertEquals(name + " with Hilla alive", HILLA_TOWER_ENTRANCE, alive.field());
                assertEquals(name + " asks twice with Hilla alive", 2, alive.questions());
                Exit dead = run(script[0], script[1], fight[0], 0);
                assertEquals(name + " after Hilla's defeat", HILLA_TOWER_ENTRANCE, dead.field());
                assertEquals(name + " asks once after Hilla's defeat", 1, dead.questions());
            }
        }
    }

    @Test public void omniClnExitSignAndPortalLeaveToThePilothouse() {
        assertEquals(PILOTHOUSE, run("npc", "pt_221030910", 221030910, 0).field());
        assertEquals(PILOTHOUSE, run("portal", "pt2_221030910", 221030910, 0).field());
    }

    @Test public void bossWindowClockExitsAreTheFightMapsForcedReturns() throws IOException {
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("0/0", 105100100);
        expected.put("11/1", 270050000);
        expected.put("11/3", 270050000);
        expected.put("12/1", 271040000);
        expected.put("21/1", PILOTHOUSE);
        expected.put("22/3", 220080000);
        expected.put("28/2", 410000670);
        expected.put("29/1", 160000000);
        expected.put("29/3", 160000000);
        expected.put("31/0", 410007025);
        expected.put("31/1", 410007025);
        expected.put("31/2", 410007025);
        expected.put("31/4", 410007025);
        expected.put("107/1", RITUAL_ALTAR);
        expected.put("33/1", 410007601);
        expected.put("33/2", 410007601);
        expected.put("34/1", 410013608);
        expected.put("34/2", 410013608);
        expected.put("35/0", 410007019);
        expected.put("35/1", 410007019);
        expected.put("35/2", 410007019);
        expected.put("35/4", 410007019);
        expected.put("37/1", 410007670);
        expected.put("37/2", 410007670);
        expected.put("25/2", 450012500);
        expected.put("25/4", 450012500);
        Map<String, Integer> actual = new LinkedHashMap<>();
        boolean header = true;
        for (String line : Files.readAllLines(Path.of("resources/data/boss-ui-entries.tsv"), StandardCharsets.UTF_8)) {
            if (line.startsWith("#")) {
                continue;
            }
            if (header) {
                header = false;
                continue;
            }
            String[] cols = line.split("\t", -1);
            if (cols.length > EXIT_COLUMN && !cols[EXIT_COLUMN].isEmpty()) {
                actual.put(cols[0] + "/" + cols[1], Integer.parseInt(cols[EXIT_COLUMN]));
            }
        }
        assertEquals(expected, actual);
    }

    @Test public void akechiClockKeepsTheInstanceExit() throws IOException {
        String script = Files.readString(Path.of("scripts/npc/akechi_enter.py"), StandardCharsets.UTF_8);
        assertTrue(script.contains("sm.setInstanceTime(30 * 60)\n") || script.contains("sm.setInstanceTime(30 * 60)\r\n"));
    }
}
