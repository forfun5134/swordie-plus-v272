package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory;
import net.swordie.ms.world.field.instance.instancehelper.boss.VerusHillaInstanceHelper;
import org.junit.Assume;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.python.util.PythonInterpreter;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Verus Hilla from the boss window as GMS runs it: Enter on the Altar of Desire Entrance (450011990) goes to the
 * mode's waiting room, whose ptBossIn sends the party through the intro into the fight (271 Akechi Normal
 * 17:55:28-17:55:46 Normal; First Adversary Easy 21:49:09-21:49:28 Hard, on numbered copies of these maps).
 */
public class BossUiVerusHillaTest {

    private static final int BOSS = 24;
    private static final int ENTRANCE = 450011990;
    /** difficulty, waiting room, intro, fight */
    private static final int[][] CHAIN = {
            {1, 450020800, 450010900, 450010930},
            {2, 450020900, 450010400, 450010500},
    };
    private static final int CLOCK = 1800;
    private static final int DEATHS = 5;
    private static final String SPAWN_SCRIPT = "JinHillah_onFirstUserEnterpre";
    private static final String INTRO_SCRIPT = "JinHillah_direction1";
    private static final String ENTRANCE_PORTAL = "inMaze";
    private static final String ENTRANCE_SCRIPT = "JinHillah_enter";

    @Test
    public void theWindowEntersTheWaitingRoomWithTheGmsClockAndDeaths() {
        for (int[] c : CHAIN) {
            DataTable.Row row = row("boss-ui-entries", r -> r.i("boss") == BOSS && r.i("difficulty") == c[0]);
            assertEquals(c[1], BossUiEntry.enterField(BOSS, c[0]));
            assertEquals(CLOCK, row.i("clock"));
            assertEquals(DEATHS, row.i("deaths"));
        }
        DataTable.Row hard = row("boss-ui-entries", r -> r.i("boss") == BOSS && r.i("difficulty") == 2);
        assertEquals(BossConstants.HARD_MODE_KEY, hard.str("property").trim());
        assertEquals("VerusHillaHard", hard.str("cooldown").trim());
    }

    @Test
    public void eachWaitingRoomGoesThroughItsIntroIntoItsFight() {
        for (int[] c : CHAIN) {
            DataTable.Row room = row("boss-waiting-rooms", r -> r.i("room") == c[1]);
            assertEquals(c[2], room.i("go"));
            assertEquals(c[3], room.i("fight"));
            assertEquals(CLOCK, room.i("clock"));
            assertEquals("Commander Verus Hilla", room.str("name").trim());
        }
    }

    @Test
    public void bothFightsRunVerusHillasHelper() {
        for (int[] c : CHAIN) {
            Instance instance = Mockito.mock(Instance.class);
            Mockito.when(instance.getEnterFieldId()).thenReturn(c[3]);
            InstanceHelperFactory.getHelperByInstance(instance);
            ArgumentCaptor<InstanceHelper> helper = ArgumentCaptor.forClass(InstanceHelper.class);
            Mockito.verify(instance).setInstanceHelper(helper.capture());
            assertTrue(helper.getValue() instanceof VerusHillaInstanceHelper);
        }
    }

    @Test
    public void eachIntroMovesOnToItsOwnFight() {
        for (int[] c : CHAIN) {
            String calls = calls("field/" + INTRO_SCRIPT, c[2], false);
            assertTrue(calls, calls.contains("('warpLaterIfStillIn', 20000, " + c[2] + ", " + c[3] + ")"));
            assertTrue(calls, calls.endsWith("('warp', " + c[3] + ", 0)]"));
        }
    }

    @Test
    public void theFightSpawnsTheModesVerusHilla() {
        assertTrue(calls("field/" + SPAWN_SCRIPT, CHAIN[0][3], false).contains("('spawnMob', " + BossConstants.VERUS_HILLA + ", "));
        assertTrue(calls("field/" + SPAWN_SCRIPT, CHAIN[1][3], true).contains("('spawnMob', " + BossConstants.VERUS_HILLA_HARD + ", "));
    }

    @Test
    public void theMapsAndTheirScriptsAreInTheGameData() {
        Assume.assumeTrue("no game data in " + ServerConstants.DAT_DIR,
                Files.exists(Path.of(ServerConstants.DAT_DIR, "fields.dat")));
        Assume.assumeTrue("the game data is older than v272", FieldData.getFieldInfoById(410031500) != null);
        for (int[] c : CHAIN) {
            for (int map : new int[]{c[1], c[2], c[3]}) {
                assertTrue("no map " + map, FieldData.getFieldInfoById(map) != null);
            }
            assertEquals(INTRO_SCRIPT, FieldData.getFieldInfoById(c[2]).getOnUserEnter());
            FieldInfo fight = FieldData.getFieldInfoById(c[3]);
            assertEquals(SPAWN_SCRIPT, fight.getOnFirstUserEnter());
        }
    }

    @Test
    public void enterOnTheEntranceIsTheWindowsEnter() {
        GameDataAssume.wz();
        Assume.assumeTrue("no boss window in the game data", BossUiAccess.getEntry(BOSS, 1) != null);
        for (int[] c : CHAIN) {
            assertEquals(ENTRANCE, BossUiAccess.getEntry(BOSS, c[0])[0]);
            assertEquals(BossUiEntry.Route.ENTER, BossUiEntry.route(ENTRANCE, BOSS, c[0]));
        }
    }

    @Test
    public void theEntrancePortalOpensTheBossWindow() {
        // 271 Akechi Normal 17:55:19.963 portal inMaze -> 17:55:19.997 BOSS_UI_OPEN boss 24
        assertEquals("[('openBossUi', " + BOSS + "), ('dispose',)]", calls("portal/" + ENTRANCE_SCRIPT, ENTRANCE, false));
    }

    @Test
    public void theEntrancePortalRunsTheEntranceScript() {
        Assume.assumeTrue("no game data in " + ServerConstants.DAT_DIR,
                Files.exists(Path.of(ServerConstants.DAT_DIR, "fields.dat")));
        FieldInfo entrance = FieldData.getFieldInfoById(ENTRANCE);
        Assume.assumeTrue("no map " + ENTRANCE, entrance != null);
        assertEquals(ENTRANCE_SCRIPT, entrance.getPortalByName(ENTRANCE_PORTAL).getScript());
    }

    private static DataTable.Row row(String table, java.util.function.Predicate<DataTable.Row> match) {
        return DataTable.read(table).rows().stream().filter(match).findFirst()
                .orElseThrow(() -> new AssertionError("no row in " + table));
    }

    private static String calls(String script, int fieldId, boolean hard) {
        try (var py = new PythonInterpreter()) {
            py.exec("class Recorder:\n"
                    + "    def __init__(self):\n"
                    + "        self.calls = []\n"
                    + "    def getFieldID(self): return " + fieldId + "\n"
                    + "    def hasInstanceProperty(self, key): return " + (hard ? "True" : "False") + "\n"
                    + "    def __getattr__(self, name):\n"
                    + "        def call(*args):\n"
                    + "            self.calls.append((name,) + args)\n"
                    + "            return 0\n"
                    + "        return call\n"
                    + "sm = Recorder()\n");
            py.execfile("scripts/" + script + ".py");
            return py.eval("str(sm.calls)").toString();
        }
    }
}
