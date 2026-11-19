package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.connection.packet.BossUiPacket;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory;
import net.swordie.ms.world.field.instance.instancehelper.boss.CygnusInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.boss.HardHillaInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.boss.LotusV265InstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.boss.MagnusInstanceHelper;
import org.junit.Assume;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * The boss window's Enter (BOSS_UI_REQUEST): GMS v272 presses it on the boss's entrance map (BossParty.img
 * enterFieldID) and goes straight to the boss's first map, the waiting room where there is one; away from the entrance
 * it is Move to Boss, to the entrance map.
 */
public class BossUiEnterRouteTest {

    private static final int LOTUS = 13;
    private static final int BLACK_HEAVEN_DECK = 350060300;
    private static final int[] LOTUS_DIFFICULTIES = {1, 2, 4};
    private static final int[] LOTUS_ROOMS = {350069600, 350069700, 350069800};
    private static final int[] LOTUS_FIGHTS = {350066100, 350067100, 350068100};
    private static final int ELSEWHERE = 410013608;

    /** boss, difficulty, the map GMS pressed Enter on, the map GMS went to */
    private static final int[][] GMS_ENTERS = {
            {13, 1, 350060300, 350069600},
            {13, 2, 350060300, 350069700},
            {15, 1, 105300303, 350160500},
            {15, 2, 105300303, 350160600},
            {0, 0, 105100100, 105100400},
            {1, 0, 211042300, 280030200},
            {2, 3, 240050400, 240060001},
            {8, 2, 211070000, 211070400},
            {9, 1, 272020110, 272020200},
            {11, 1, 270050000, 270050100},
            {17, 2, 807300100, 807300210},
            {22, 1, 220080000, 220080200},
            {22, 3, 220080000, 220080400},
            {33, 1, 410007601, 410031100},
            {34, 1, 410013608, 410031300},
            {37, 1, 410007670, 410031900},
            {3, 2, 262030000, 262031300},
            {10, 1, 401060000, 401060200},
            {11, 3, 270050000, 270051100},
            {12, 1, 271040000, 271040100},
            {21, 1, 221030900, 221030910},
            {31, 0, 410007025, 410030700},
            {35, 0, 410007019, 410031500},
    };

    /** boss, difficulty, the numbered copy GMS went to (base + n, no map of its own in Map.wz), its base map */
    private static final int[][] GMS_COPY_ENTERS = {
            {1, 3, 211042501, 211042500},
            {3, 1, 262030301, 262030300},
            {11, 3, 270051102, 270051100},
    };

    /** boss, difficulty, waiting room the window enters, the fight that room starts (boss-waiting-rooms.tsv) */
    private static final int[][] WZ_WAITING_ROOMS = {
            {28, 2, 410030100, 410002020},
            {31, 1, 410030800, 410007140},
            {31, 2, 410030900, 410008340},
            {31, 4, 410031000, 410008640},
            {35, 1, 410031600, 410021100},
            {35, 2, 410031700, 410022100},
            {35, 4, 410031800, 410023100},
            {26, 3, 450020700, 450009450},
            {27, 2, 450021100, 450012600},
            {24, 1, 450020800, 450010930},
            {24, 2, 450020900, 450010500},
    };

    /** BossParty.img entries the window has no entry for yet: Enter on their entrance map does nothing */
    private static final Set<String> NO_ENTRY_YET = Set.of("14/1", "16/1", "17/1", "28/1",
            "28/4", "30/0", "30/1", "30/3", "30/4", "36/1", "38/1", "38/2", "40/1", "40/2");

    private static void v272Data() {
        GameDataAssume.wz();
        Assume.assumeTrue("no boss window in the game data", BossUiAccess.getEntry(LOTUS, 1) != null);
    }

    @Test
    public void enterGoesWhereGmsWent() {
        for (int[] e : GMS_ENTERS) {
            String at = e[0] + "/" + e[1];
            assertEquals(at, BossUiEntry.Route.ENTER, BossUiEntry.route(e[2], e[2], BossUiEntry.hasRow(e[0], e[1])));
            assertEquals(at + " map", e[3], BossUiEntry.enterField(e[0], e[1]));
        }
    }

    @Test
    public void aNumberedCopyGmsWentToIsEnteredAsItsBaseMap() {
        for (int[] e : GMS_COPY_ENTERS) {
            int base = BossUiEntry.enterField(e[0], e[1]);
            assertEquals(e[0] + "/" + e[1], e[3], base);
            assertTrue(e[0] + "/" + e[1], e[2] - base > 0 && e[2] - base < 10);
        }
    }

    @Test
    public void waitingRoomsTheWindowEntersStartTheirFight() {
        for (int[] e : WZ_WAITING_ROOMS) {
            String at = e[0] + "/" + e[1];
            assertEquals(at, e[2], BossUiEntry.enterField(e[0], e[1]));
            assertEquals(at, e[3], waitingRoom(e[2]).i("fight"));
            assertTrue(at, helperOf(e[3]) != null);
        }
        for (int[] e : GMS_ENTERS) {
            if (e[0] == 31 || e[0] == 35) {
                assertTrue(e[0] + "/" + e[1], helperOf(waitingRoom(e[3]).i("fight")) != null);
            }
        }
    }

    @Test
    public void enterStraightIntoTheFightWhereGmsDoes() {
        int[][] fights = {{3, 2, 262031300}, {10, 1, 401060200}, {12, 1, 271040100}, {21, 1, 221030910}};
        Class<?>[] helpers = {HardHillaInstanceHelper.class, MagnusInstanceHelper.class, CygnusInstanceHelper.class, null};
        for (int i = 0; i < fights.length; i++) {
            int[] f = fights[i];
            assertEquals(f[0] + "/" + f[1], f[2], BossUiEntry.enterField(f[0], f[1]));
            assertTrue(f[0] + "/" + f[1], DataTable.read("boss-waiting-rooms").rows().stream().noneMatch(r -> r.i("room") == f[2]));
            InstanceHelper helper = helperOf(f[2]);
            assertEquals(f[0] + "/" + f[1], helpers[i], helper == null ? null : helper.getClass());
        }
        assertEquals(270051100, BossUiEntry.enterField(11, 3));
    }

    @Test
    public void everyRowEntersAMapTheGameDataHas() {
        Assume.assumeTrue("no game data in " + ServerConstants.DAT_DIR,
                Files.exists(Path.of(ServerConstants.DAT_DIR, "fields.dat")));
        Assume.assumeTrue("the game data is older than v272", FieldData.getFieldInfoById(410031500) != null);
        List<String> missing = new ArrayList<>();
        for (var r : DataTable.read("boss-ui-entries").rows()) {
            if (FieldData.getFieldInfoById(r.i("field")) == null) {
                missing.add(r.i("boss") + "/" + r.i("difficulty") + " " + r.i("field"));
            }
        }
        assertTrue("rows entering no map: " + missing, missing.isEmpty());
    }

    private static DataTable.Row waitingRoom(int room) {
        return DataTable.read("boss-waiting-rooms").rows().stream().filter(r -> r.i("room") == room).findFirst()
                .orElseThrow(() -> new AssertionError("no waiting room " + room));
    }

    private static InstanceHelper helperOf(int fight) {
        Instance instance = Mockito.mock(Instance.class);
        Mockito.when(instance.getEnterFieldId()).thenReturn(fight);
        InstanceHelperFactory.getHelperByInstance(instance);
        ArgumentCaptor<InstanceHelper> helper = ArgumentCaptor.forClass(InstanceHelper.class);
        Mockito.verify(instance, Mockito.atMost(1)).setInstanceHelper(helper.capture());
        return helper.getAllValues().isEmpty() ? null : helper.getValue();
    }

    @Test
    public void lotusEnterOnTheDeckGoesToTheWaitingRoomAndElsewhereToTheDeck() {
        for (int i = 0; i < LOTUS_DIFFICULTIES.length; i++) {
            boolean entry = BossUiEntry.hasRow(LOTUS, LOTUS_DIFFICULTIES[i]);
            assertEquals(BossUiEntry.Route.ENTER, BossUiEntry.route(BLACK_HEAVEN_DECK, BLACK_HEAVEN_DECK, entry));
            assertEquals(BossUiEntry.Route.MOVE, BossUiEntry.route(ELSEWHERE, BLACK_HEAVEN_DECK, entry));
            assertEquals(LOTUS_ROOMS[i], BossUiEntry.enterField(LOTUS, LOTUS_DIFFICULTIES[i]));
        }
    }

    @Test
    public void awayFromTheEntranceEnterMovesThere() {
        assertEquals(BossUiEntry.Route.MOVE, BossUiEntry.route(ELSEWHERE, BLACK_HEAVEN_DECK, true));
        assertEquals(BossUiEntry.Route.MOVE, BossUiEntry.route(ELSEWHERE, BLACK_HEAVEN_DECK, false));
        assertEquals(BossUiEntry.Route.NONE, BossUiEntry.route(BLACK_HEAVEN_DECK, BLACK_HEAVEN_DECK, false));
        assertEquals(BossUiEntry.Route.NONE, BossUiEntry.route(ELSEWHERE, 0, true));
    }

    @Test
    public void theEntrancesAreWhereGmsPressedEnter() {
        v272Data();
        for (int[] e : GMS_ENTERS) {
            assertEquals(e[0] + "/" + e[1], e[2], BossUiAccess.getEntry(e[0], e[1])[0]);
            assertEquals(e[0] + "/" + e[1], BossUiEntry.Route.ENTER, BossUiEntry.route(e[2], e[0], e[1]));
        }
        for (int difficulty : LOTUS_DIFFICULTIES) {
            assertEquals(BLACK_HEAVEN_DECK, BossUiAccess.getEntry(LOTUS, difficulty)[0]);
            assertEquals(BossUiEntry.Route.MOVE, BossUiEntry.route(ELSEWHERE, LOTUS, difficulty));
        }
    }

    @Test
    public void lotusWaitingRoomsStartTheLotusFight() {
        for (int i = 0; i < LOTUS_ROOMS.length; i++) {
            int room = LOTUS_ROOMS[i];
            var waiting = DataTable.read("boss-waiting-rooms").rows().stream().filter(r -> r.i("room") == room)
                    .findFirst().orElseThrow(() -> new AssertionError("no waiting room " + room));
            assertEquals(LOTUS_FIGHTS[i], waiting.i("fight"));
            Instance instance = Mockito.mock(Instance.class);
            Mockito.when(instance.getEnterFieldId()).thenReturn(waiting.i("fight"));
            InstanceHelperFactory.getHelperByInstance(instance);
            Mockito.verify(instance).setInstanceHelper(Mockito.isA(LotusV265InstanceHelper.class));
        }
    }

    @Test
    public void enterNeverMovesTheCharacterOntoTheMapItIsOn() {
        v272Data();
        List<String> none = new ArrayList<>();
        int checked = 0;
        for (int boss = 0; boss < 200; boss++) {
            for (int difficulty : BossUiAccess.getLevelMins(boss).keySet()) {
                int entrance = BossUiAccess.getEntry(boss, difficulty)[0];
                BossUiEntry.Route here = BossUiEntry.route(entrance, boss, difficulty);
                assertNotEquals(boss + "/" + difficulty, BossUiEntry.Route.MOVE, here);
                assertNotEquals(boss + "/" + difficulty, BossUiEntry.Route.NONE,
                        BossUiEntry.route(ELSEWHERE == entrance ? BLACK_HEAVEN_DECK : ELSEWHERE, boss, difficulty));
                if (here == BossUiEntry.Route.NONE) {
                    none.add(boss + "/" + difficulty);
                }
                checked++;
            }
        }
        assertTrue(checked > 60);
        assertTrue("entries without a row: " + none, NO_ENTRY_YET.containsAll(none));
    }

    /**
     * 272 SendBOSS_UI_REQUEST checks the window's pending byte at 0x146088fb0 (cmp byte [rbx+0x309],0) and sets it at
     * 0x1460890b2; OnBOSS_UI_RESULT 0x146089a10 clears it for every code at 0x146089ae1 (mov [rax+0x309],dil, edi
     * zeroed at 0x146089a22), and code 0 is none of its messages (2, 0x44, 0x45, 0xE).
     */
    @Test
    public void aRefusedEnterAnswersTheWindow() {
        assertBytes("E00000000000", BossUiPacket.requestAnswered());
    }
}
