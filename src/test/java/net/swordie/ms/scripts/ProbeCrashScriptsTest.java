package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.python.core.PyException;
import org.python.util.PythonInterpreter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Scripts the script probe saw fail: Sengoku's stage exit (StageOutSengo) passed the character to warpInstanceOut,
 * the jewel craft NPC (9000131, open_jewelCraft) picked from an empty list when nothing could be enhanced, and
 * scripts that only run with their caller's bindings or in their own maps failed when started bare or elsewhere,
 * a stage portal ran after its character had left the stage, and a map's own scripts (first-enter, map and monster-death
 * scripts, and what they schedule) ran after the character left the map (the map's script manager then has no character).
 */
public class ProbeCrashScriptsTest {

    private static final int SENGOKU_STAGE = 744000021;
    private static final int SENGOKU_EXIT = 744000020;
    private static final int ENHANCE = 2;
    private static final int OTHER_MAP = 180000106;
    private static final int BAT_FLOCK_1 = 302030200;
    private static final int BAT_FLOCK_2 = 302030300;
    private static final int NORAS_COVE = 141010400;
    private static final int NORAS_COVE_PORTAL = 7;
    private static final int RIENA_STRAIT = 141060000;
    private static final int KULAN_FIELD_V = 221040400;
    private static final int ZENOS_FIELD = 931050414;
    private static final int LETHE_FLOOR_1 = 993299750;
    private static final int LETHE_FLOOR_2 = 993299760;
    private static final int CHIEF_PRIEST_EXIT = 701220601;
    private static final int CHIEF_PRIEST_QUEST = 62022;
    private static final String[] SCENES_FOR_ONE_CHARACTER = {"scripts/field/ZipangTengou_SC.py",
            "scripts/field/map_800022180.py"};
    private static final String[] MAPS_OWN_SCRIPTS_WITHOUT_A_CHARACTER = {"scripts/field/Akayrum_Before.py",
            "scripts/field/Akayrum_Before2.py", "scripts/field/map915020001.py", "scripts/field/pyramidWeather.py",
            "scripts/field/StageMsg_goddess.py"};
    private static final String[] MAP_TABLE_SCRIPTS = {"scripts/npc/goto_141060000.py", "scripts/npc/holySton.py",
            "scripts/npc/huntingZoneIn.py", "scripts/npc/npc_3004990.py", "scripts/npc/aqua_taxi.py",
            "scripts/npc/crane.py", "scripts/portal/lethe_mp_next.py", "scripts/portal/lethe_mp_out.py"};
    private static final String MAP_TABLE_ACTIONS = "'warp', 'warpInstanceIn', 'warpInstanceOut', 'setInstanceTime', "
            + "'consumeItem', 'setQRValue', 'sendSayOkay', 'sendNext'";

    private static PythonInterpreter run(String script, int fieldId, int answer) {
        var py = new PythonInterpreter();
        py.exec("class Inventory:\n"
                + "    def getItems(self): return []\n"
                + "class Chr:\n"
                + "    def getFieldID(self): return " + fieldId + "\n"
                + "    def getInstance(self): return None\n"
                + "    def getInventoryByType(self, t): return Inventory()\n"
                + "class Recorder:\n"
                + "    def __init__(self):\n"
                + "        self.calls = []\n"
                + "    def __getattr__(self, name):\n"
                + "        def call(*args):\n"
                + "            self.calls.append((name,) + args)\n"
                + "            return " + answer + "\n"
                + "        return call\n"
                + "chr = Chr()\n"
                + "sm = Recorder()\n");
        py.execfile(script);
        return py;
    }

    @Test
    public void sengokuStageExitWarpsOut() {
        try (var py = run("scripts/portal/StageOutSengo.py", SENGOKU_STAGE, 1)) {
            assertEquals("('warpInstanceOut', " + SENGOKU_EXIT + ")", py.eval("str(sm.calls[-1])").toString());
        }
    }

    @Test
    public void jewelCraftSaysWhenNothingCanBeEnhanced() {
        try (var py = run("scripts/npc/open_jewelCraft.py", 0, ENHANCE)) {
            assertEquals("sendSayOkay", py.eval("sm.calls[-1][0]").toString());
        }
    }

    @Test
    public void itemBurningMissionStartedBareCloses() {
        try (var py = run("scripts/npc/IBP2606_mission.py", 0, 0)) {
            assertEquals("False", py.eval("str(any(c[0] == 'sendSayOkay' for c in sm.calls))").toString());
        }
    }

    @Test
    public void operationUltimaScriptStartsQuestAndOpensItsWindows() {
        try (var py = run("scripts/npc/q103101s.py", 0, 0)) {
            assertEquals("True", py.eval("str(any(c[0] == 'startQuestNoCheck' and c[1] == 103101 "
                    + "for c in sm.calls))").toString());
            assertEquals("True", py.eval("str(any(c[0] == 'completeQuestNoCheck' and c[1] == 103101 "
                    + "for c in sm.calls))").toString());
            assertEquals("True", py.eval("str(any(c[0] == 'openUI' and c[1] == 1794 for c in sm.calls))").toString());
            assertEquals("True", py.eval("str(any(c[0] == 'openUI' and c[1] == 1795 for c in sm.calls))").toString());
        }
    }

    /**
     * Operation Ultima's entry scripts: the windows their OPEN_UI writes open, in order. Runs each script with a
     * mocked character rather than the probe's Python stand-in, because the scripts hand that character to the Java
     * {@code UltimaEvent}, which takes a real {@code Char}. Expected bytes: OutHeader.OPEN_UI (1278, FE04 little
     * endian) then the window id.
     */
    @Test
    public void operationUltimaEntryScriptsOpenTheirWindows() {
        assertUltimaScript("scripts/npc/q102982s.py", List.of("FE0402070000", "FE0403070000"));
        assertUltimaScript("scripts/npc/1794_openUI.py", List.of("FE0402070000", "FE0403070000"));
        assertUltimaScript("scripts/npc/ultima_skill_checkUI.py", List.of("FE0402070000", "FE0404070000"));
        assertUltimaScript("scripts/npc/open_Eterion.py", List.of("FE0402070000", "FE040E070000"));
        assertUltimaScript("scripts/npc/q506229s.py", List.of("FE0402070000", "FE04BE060000"));
        assertUltimaScript("scripts/npc/2606BossEvent_OpenUI.py", List.of("FE0402070000", "FE04BE060000"));
    }

    /** Rows 4/1 and 4/4 start their quest only when it is neither in progress nor completed. */
    @Test
    public void operationUltimaEntryScriptsStartTheirQuestsOnce() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        assertUltimaScript(sm, mock(Char.class), "scripts/npc/q102982s.py");
        verify(sm).startQuestNoCheck(102982);
        ScriptManagerImpl bounties = mock(ScriptManagerImpl.class);
        assertUltimaScript(bounties, mock(Char.class), "scripts/npc/q506229s.py");
        verify(bounties).startQuestNoCheck(506229);
    }

    @Test
    public void operationUltimaFobScriptAsksThenWarps() {
        Char chr = mock(Char.class);
        ScriptManagerImpl yes = mock(ScriptManagerImpl.class);
        when(yes.sendAskYesNo(anyString())).thenReturn(true);
        assertUltimaScript(yes, chr, "scripts/npc/pt_in_993299900.py");
        verify(yes).sendAskYesNo("Do you want to go to the forward operating base now?");
        verify(chr).warp(993299900);

        Char declined = mock(Char.class);
        ScriptManagerImpl no = mock(ScriptManagerImpl.class);
        when(no.sendAskYesNo(anyString())).thenReturn(false);
        assertUltimaScript(no, declined, "scripts/npc/pt_in_993299900.py");
        verify(declined, never()).warp(anyInt());

        Char there = mock(Char.class);
        when(there.getFieldID()).thenReturn(993299900);
        assertUltimaScript(yes, there, "scripts/npc/pt_in_993299900.py");
        verify(there).chatMessage("You're already at the forward operating base.");
        verify(there, never()).warp(anyInt());
    }

    private static void assertUltimaScript(String script, List<String> expectedOpens) {
        Char chr = mock(Char.class);
        assertUltimaScript(mock(ScriptManagerImpl.class), chr, script);
        var opens = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, times(expectedOpens.size())).write(opens.capture());
        assertEquals(script, expectedOpens,
                opens.getAllValues().stream().map(p -> PacketBytes.hex(p).replace(" ", "")).toList());
    }

    private static void assertUltimaScript(ScriptManagerImpl sm, Char chr, String script) {
        try (var py = new PythonInterpreter()) {
            py.set("sm", sm);
            py.set("chr", chr);
            py.execfile(script);
        }
    }

    @Test
    public void challengerEventScriptsCompile() throws Exception {
        try (var py = new PythonInterpreter()) {
            for (String script : List.of("scripts/npc/q103060s.py", "scripts/npc/q103101s.py",
                    "scripts/npc/2606Challengers_getReward.py", "scripts/npc/2606Challengers_openUI.py",
                    "scripts/quest/q103061s.py", "scripts/quest/q103061e.py")) {
                py.compile(Files.readString(Path.of(script)), script);
            }
        }
    }

    @Test
    public void insightScriptsOutsideTheirMapsClose() {
        for (String script : new String[]{"scripts/npc/InsightNpc_Answer.py", "scripts/field/ZipanguScene_insightQuiz.py",
                "scripts/field/stormField_stageEff.py"}) {
            try (var py = run(script, OTHER_MAP, OTHER_MAP)) {
                assertEquals(script, "dispose", py.eval("sm.calls[-1][0]").toString());
                assertEquals(script, "False", py.eval("str(any(c[0] in ('sendNext', 'warp', 'createClock') for c in sm.calls))").toString());
            }
        }
    }

    /**
     * Runs the script with a recording sm whose answers come from {@code answers} (Python: name -> value; a list is
     * answered one call at a time; {@code '_stopOnDispose': True} ends the script at dispose, as the server does).
     */
    private static PythonInterpreter runWith(String script, String answers) {
        var py = new PythonInterpreter();
        py.exec("class Pos:\n"
                + "    def getX(self): return 0\n"
                + "    def getY(self): return 0\n"
                + "class Chr:\n"
                + "    def getPosition(self): return Pos()\n"
                + "    def getFieldID(self): return sm.getFieldID()\n"
                + "    def write(self, packet): pass\n"
                + "class Disposed(Exception): pass\n"
                + "class Recorder:\n"
                + "    def __init__(self, answers):\n"
                + "        self.calls = []\n"
                + "        self.answers = answers\n"
                + "    def __getattr__(self, name):\n"
                + "        def call(*args):\n"
                + "            self.calls.append((name,) + args)\n"
                + "            if name == 'dispose' and self.answers.get('_stopOnDispose'): raise Disposed()\n"
                + "            answer = self.answers.get(name, False)\n"
                + "            return answer.pop(0) if isinstance(answer, list) else answer\n"
                + "        return call\n"
                + "chr = Chr()\n"
                + "sm = Recorder(" + answers + ")\n");
        try {
            py.execfile(script);
        } catch (PyException e) {
            if (!e.match(py.get("Disposed"))) {
                throw e;
            }
        }
        return py;
    }

    private static String called(PythonInterpreter py, String names) {
        return py.eval("str(any(c[0] in (" + names + ",) for c in sm.calls))").toString();
    }

    @Test
    public void stagePortalsAfterTheStageWasLeftDoNothing() {
        for (String script : new String[]{"scripts/portal/batField_next.py", "scripts/portal/stormField_next.py"}) {
            try (var py = runWith(script, "{'getFieldID': " + OTHER_MAP + ", 'hasMobsInField': False}")) {
                assertEquals(script, "dispose", py.eval("sm.calls[-1][0]").toString());
                assertEquals(script, "False", called(py, "'warp', 'systemMessage'"));
            }
        }
    }

    @Test
    public void clearedBatFlockStageWarpsToTheNext() {
        try (var py = runWith("scripts/portal/batField_next.py",
                "{'getFieldID': " + BAT_FLOCK_1 + ", 'hasMobsInField': False}")) {
            assertEquals("('warp', " + BAT_FLOCK_2 + ", 0)", py.eval("str(sm.calls[-2])").toString());
        }
    }

    @Test
    public void mapTableScriptsAfterTheMapWasLeftDoNothing() {
        for (String script : MAP_TABLE_SCRIPTS) {
            try (var py = runWith(script, "{'getFieldID': " + OTHER_MAP + ", 'hasQuest': True, "
                    + "'hasItem': True, 'sendAskYesNo': True, 'hasMobsInField': False}")) {
                assertEquals(script, "False", called(py, MAP_TABLE_ACTIONS));
            }
        }
    }

    @Test
    public void mysticGateLeftDuringItsQuestionDoesNotEnter() {
        try (var py = runWith("scripts/npc/huntingZoneIn.py",
                "{'getFieldID': [" + KULAN_FIELD_V + ", " + OTHER_MAP + "], 'sendAskYesNo': True}")) {
            assertEquals("True", called(py, "'sendAskYesNo'"));
            assertEquals("False", called(py, "'warpInstanceIn', 'setInstanceTime'"));
        }
    }

    @Test
    public void mapTableScriptsInTheirMapsKeepTheirWarps() {
        try (var py = runWith("scripts/npc/goto_141060000.py", "{'getFieldID': " + NORAS_COVE + ", 'sendAskYesNo': True}")) {
            assertEquals("('warp', " + RIENA_STRAIT + ", " + NORAS_COVE_PORTAL + ")", py.eval("str(sm.calls[-2])").toString());
        }
        try (var py = runWith("scripts/npc/huntingZoneIn.py", "{'getFieldID': " + KULAN_FIELD_V + ", 'sendAskYesNo': True}")) {
            assertEquals("True", py.eval("str(('warpInstanceIn', " + ZENOS_FIELD + ", 0) in sm.calls)").toString());
        }
        try (var py = runWith("scripts/portal/hunterOut.py", "{'getFieldID': " + ZENOS_FIELD + ", 'sendAskYesNo': True}")) {
            assertEquals("('warpInstanceOut', " + KULAN_FIELD_V + ", 0)", py.eval("str(sm.calls[-1])").toString());
        }
        try (var py = runWith("scripts/portal/lethe_mp_next.py", "{'getFieldID': " + LETHE_FLOOR_1 + ", 'hasMobsInField': False}")) {
            assertEquals("('warp', " + LETHE_FLOOR_2 + ", 0)", py.eval("str(sm.calls[-1])").toString());
        }
    }

    @Test
    public void mysticGateExitOutsideItsZonesUsesTheReturnMap() {
        try (var py = runWith("scripts/portal/hunterOut.py",
                "{'getFieldID': " + OTHER_MAP + ", 'sendAskYesNo': True, 'getReturnField': " + KULAN_FIELD_V + "}")) {
            assertEquals("('warpInstanceOut', " + KULAN_FIELD_V + ", 0)", py.eval("str(sm.calls[-1])").toString());
        }
    }

    @Test
    public void violettaCameraOutsideTheSymbolMapsNamesThem() {
        try (var py = runWith("scripts/item/consume_2432656.py", "{'getFieldID': " + OTHER_MAP + ", 'hasQuest': True}")) {
            assertEquals("False", called(py, "'giveItem'"));
            assertEquals("chatScript", py.eval("sm.calls[-2][0]").toString());
        }
    }

    @Test
    public void firstEnterScriptsWithNobodyLeftInTheMapUseNoCharacter() {
        try (var py = runWith("scripts/field/summon_ani.py", "{'getChr': None}")) {
            assertEquals("False", called(py, "'hasQuest', 'isComplete', 'hasItem', 'spawnMob'"));
        }
        try (var py = runWith("scripts/field/enter_811000500.py", "{'getChr': None}")) {
            assertEquals("False", called(py, "'showEffectOnPosition'"));
            assertEquals("True", called(py, "'spawnMob'"));
            assertEquals("5", py.eval("str(len([c for c in sm.calls if c[0] == 'spawnNpc']))").toString());
        }
    }

    @Test
    public void scenesForOneCharacterWithNobodyLeftStopFirst() {
        for (String script : SCENES_FOR_ONE_CHARACTER) {
            try (var py = runWith(script, "{'getChr': None, '_stopOnDispose': True}")) {
                assertEquals(script, "dispose", py.eval("sm.calls[-1][0]").toString());
                assertEquals(script, "False", called(py, "'lockInGameUI', 'sendNext', 'spawnMob'"));
            }
        }
    }

    @Test
    public void chiefPriestDeathWithNobodyLeftStillLeavesButTalksToNobody() {
        try (var py = runWith("scripts/field/die_chiefPriest.py", "{'getChr': None}")) {
            assertEquals("True", called(py, "'showWeatherNotice'"));
            assertEquals("True", py.eval("str(('invokeAfterDelay', 10000, 'warpInstanceOut', " + CHIEF_PRIEST_EXIT
                    + ", 0) in sm.calls)").toString());
            assertEquals("False", called(py, "'startQuestNoCheck', 'sendNext'"));
        }
        try (var py = runWith("scripts/field/die_chiefPriest.py", "{'getChr': True}")) {
            assertEquals("True", py.eval("str(('startQuestNoCheck', " + CHIEF_PRIEST_QUEST + ") in sm.calls)").toString());
        }
    }

    @Test
    public void mapsOwnScriptsWithoutACharacterUseNone() {
        for (String script : MAPS_OWN_SCRIPTS_WITHOUT_A_CHARACTER) {
            try (var py = runWith(script, "{'getChr': None, 'getFieldID': " + OTHER_MAP + "}")) {
                assertEquals(script, "False", called(py, "'completeQuestNoCheck'"));
            }
        }
    }

    @Test
    public void aMapsScriptManagerWithNobodyInTheMapActsForNobody() {
        var sm = new ScriptManagerImpl(new Field(OTHER_MAP));
        assertNull(sm.getChr());
        sm.chatScript("nobody reads this");
        sm.chatRed("nobody reads this");
        sm.warpInstanceOut(CHIEF_PRIEST_EXIT, 0);
        sm.warp(CHIEF_PRIEST_EXIT, 0, false, false);
        sm.progressMessageFont(1, 14, 4, 0, "nobody reads this");
        sm.showEffect("Effect/OnUserEff.img/emotionBalloon/exclamation3", 0, 0);
        sm.setQRValue(CHIEF_PRIEST_QUEST, "1");
        sm.startQuest(CHIEF_PRIEST_QUEST);
        sm.giveExp(1);
        sm.avatarOrientedRepeat("UI/tutorial.img/Erel/skill", 1);
        sm.removeClock();
        assertFalse(sm.hasQuest(CHIEF_PRIEST_QUEST));
        assertFalse(sm.hasQuestCompleted(CHIEF_PRIEST_QUEST));
        assertFalse(sm.isComplete(CHIEF_PRIEST_QUEST));
        assertFalse(sm.completeQuestNoCheck(CHIEF_PRIEST_QUEST));
        assertEquals("", sm.getQRValue(CHIEF_PRIEST_QUEST));
        assertEquals(-1, sm.getCurClockTimeSec());
        assertEquals(0, sm.getAmountOfMobsInField(CHIEF_PRIEST_EXIT));
    }
}
