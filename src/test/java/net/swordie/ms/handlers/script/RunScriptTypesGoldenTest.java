package net.swordie.ms.handlers.script;

import net.swordie.ms.client.character.AutoAbilityModule;
import net.swordie.ms.client.character.AutoSkillPointModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.MenuModule;
import net.swordie.ms.client.character.MonsterParkExtreme;
import net.swordie.ms.client.character.challenger.ItemBurningPlus;
import net.swordie.ms.client.character.events.ItemBurningWindow;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.world.field.instance.instancehelper.epic.EpicDungeon;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.invocation.InvocationOnMock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

public class RunScriptTypesGoldenTest {

    private static final int FIELD = 951000000;
    private static final int ENTER_BUTTON = 2;
    /** a client salt from GMS v272 (seed F8558FAB, one random byte), as the client puts in front of every request */
    private static final String SALT = "F8 55 8F AB D5";

    private final List<String> reached = new ArrayList<>();
    private final List<MockedStatic<?>> features = new ArrayList<>();
    private Char chr;

    @Before
    public void setUp() {
        for (Class<?> c : new Class<?>[]{AutoAbilityModule.class, AutoSkillPointModule.class, EpicDungeon.class,
                MonsterParkExtreme.class, MenuModule.class, ItemBurningPlus.class, ItemBurningWindow.class}) {
            features.add(mockStatic(c, this::record));
        }
        chr = mock(Char.class);
        when(chr.getFieldID()).thenReturn(FIELD);
    }

    @After
    public void tearDown() {
        features.forEach(MockedStatic::close);
    }

    private Object record(InvocationOnMock call) {
        String name = call.getMethod().getDeclaringClass().getSimpleName() + "." + call.getMethod().getName();
        Object[] args = call.getArguments();
        if (name.equals("EpicDungeon.handleRunScript")) {
            name += " " + epicButton((Short) args[1]);
        } else if (name.equals("MenuModule.openStorage")) {
            name += args.length == 2 ? " npc " + args[1] : "";
        } else if (name.equals("MonsterParkExtreme.handleWindow")) {
            name += " " + args[1] + " " + args[2];
        }
        reached.add(name);
        return null;
    }

    private static String epicButton(short type) {
        if (type == EpicDungeon.RUN_REWARD) {
            return "clear reward";
        } else if (type == EpicDungeon.RUN_BONUS_REWARD_OK) {
            return "bonus reward ok";
        } else if (type == EpicDungeon.RUN_STORY_START) {
            return "storyModeStart";
        } else if (type == EpicDungeon.RUN_ENTER) {
            return "enter";
        } else if (type == EpicDungeon.RUN_BONUS_REWARD) {
            return "bonusReward";
        } else if (type == EpicDungeon.RUN_EXPRESS) {
            return "quickPath";
        }
        return "type " + type;
    }

    private static InPacket packet(String s) {
        String[] t = s.split(" ");
        byte[] b = new byte[t.length];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(t[i], 16);
        }
        return new InPacket(b);
    }

    private static String le(int v, int bytes) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bytes; i++) {
            sb.append(String.format(" %02X", (v >>> (8 * i)) & 0xFF));
        }
        return sb.toString();
    }

    private List<String> run(String hex) {
        reached.clear();
        ScriptHandler.handleUserRunScript(chr, packet(hex));
        return new ArrayList<>(reached);
    }

    /** a request as the client sends it: salt, short type, int current field, int button */
    private List<String> runType(int type) {
        return run(SALT + le(type, 2) + le(FIELD, 4) + le(ENTER_BUTTON, 4));
    }

    private void reaches(int type, String feature) {
        assertEquals("type " + type, Collections.singletonList(feature), runType(type));
    }

    private static void expect(String hex, int type, int... ints) {
        InPacket in = packet(hex);
        assertTrue(in.skipClientSalt(6, 0xFF));
        assertEquals(type, (int) in.decodeShort());
        for (int v : ints) {
            assertEquals(v, in.decodeInt());
        }
        assertEquals(0, in.getUnreadAmount());
    }

    @Test
    public void epicDungeonButtonsReachTheirButton() {
        // 272 0x143030680, 0x143028920, 0x14303d970, 0x14303de60 (enter, bonusReward, quickPath)
        reaches(87, "EpicDungeon.handleRunScript clear reward");
        reaches(88, "EpicDungeon.handleRunScript bonus reward ok");
        reaches(89, "EpicDungeon.handleRunScript storyModeStart");
        reaches(90, "EpicDungeon.handleRunScript enter");
        reaches(91, "EpicDungeon.handleRunScript bonusReward");
        reaches(92, "EpicDungeon.handleRunScript quickPath");
    }

    @Test
    public void monsterParkExtremeEnterIsType99() {
        // 272 0x142a72c10: int field, int button
        reaches(99, "MonsterParkExtreme.handleWindow " + FIELD + " " + ENTER_BUTTON);
    }

    @Test
    public void storageButtonsReachStorage() {
        reaches(112, "MenuModule.openStorage");
        reaches(113, "MenuModule.openStorage npc " + MenuModule.MENU_STORAGE_NPC);
    }

    @Test
    public void autoAssignAndMissionGearReachTheirFeature() {
        reaches(116, "AutoAbilityModule.toggle");
        reaches(117, "AutoSkillPointModule.toggle");
        reaches(120, "ItemBurningPlus.sendGear");
    }

    @Test
    public void theEightStageWindowsStagesAreType119AndWindow1798KeepsType120() {
        reaches(ItemBurningWindow.RUN_SCRIPT_STAGES, "ItemBurningWindow.sendStages");
        reaches(ItemBurningPlus.RUN_SCRIPT_MISSION_GEAR, "ItemBurningPlus.sendGear");
    }

    @Test
    public void typesWithoutAFeatureReachNone() {
        for (int type : new int[]{86, 93, 96, 97, 98}) {
            assertEquals("type " + type, Collections.emptyList(), runType(type));
        }
    }

    @Test
    public void unsaltedRequestsKeepTheirType() {
        // bots and the test driver send no salt; with a 2-byte minimum the first four bytes of these passed for one,
        // so 92 read as type 0, 99 as type 2 and 89 as type 0, and nothing answered
        assertEquals(Collections.singletonList("EpicDungeon.handleRunScript quickPath"), run("5C 00 00 E1 F5 05 00 00 00 00"));
        assertEquals(Collections.singletonList("MonsterParkExtreme.handleWindow 951000000 2"), run("63 00 C0 1B AF 38 02 00 00 00"));
        assertEquals(Collections.singletonList("EpicDungeon.handleRunScript storyModeStart"), run("59 00 74 1C 70 18 00 00 00 00"));
        // the same run's three that were answered
        assertEquals(Collections.singletonList("EpicDungeon.handleRunScript bonusReward"), run("5B 00 00 E1 F5 05 00 00 00 00"));
        assertEquals(Collections.singletonList("EpicDungeon.handleRunScript storyModeStart"), run("59 00 00 E1 F5 05 00 00 00 00"));
        assertEquals(Collections.singletonList("EpicDungeon.handleRunScript enter"), run("5A 00 00 E1 F5 05 00 00 00 00"));
        // a bare type and field never carries a salt either
        assertEquals(Collections.singletonList("AutoSkillPointModule.toggle"), run("75 00 42 97 33 3B"));
    }

    @Test
    public void challengerListRequestIsType68AndReachesNone() {
        // GMS v272 0x0355 (26 bytes, Challenger World 4 Events.txt 18:29:34.916): salt, type 0x44, int field 450001000, int 1796, int 0
        String gms = "3A 8B 8E C4 BE 15 F8 27 7F EB 94 E9 44 00 68 78 D2 1A 04 07 00 00 00 00 00 00";
        expect(gms, 68, 450001000, 1796, 0);
        assertEquals(Collections.emptyList(), run(gms));
    }

    @Test
    public void levelPromptIsType96AndReachesNone() {
        // GMS v272 0x0355 (23 bytes, 2234 Channel 1.txt 22:49:29.736), no reply from GMS: salt, type 0x60, int field 100000000, int 60
        String gms = "C3 0F F5 9E 76 7C 08 03 22 B7 2D ED C4 60 00 00 E1 F5 05 3C 00 00 00";
        expect(gms, 96, 100000000, 60);
        assertEquals(Collections.emptyList(), run(gms));
        // the same request in 2356 Channel 1.txt 23:57:43.814: field 224000100, int 97
        String gms2 = "BD C8 53 C2 5A 3C 60 00 64 F8 59 0D 61 00 00 00";
        expect(gms2, 96, 224000100, 97);
        assertEquals(Collections.emptyList(), run(gms2));
    }

    @Test
    public void menuStorageIsType113() {
        // GMS v272 0x0355 (20 bytes, 2356 Channel 1.txt 00:30:02.755), answered by TRUNK_DLG: salt, type 0x71, int field 262030000
        String gms = "40 28 51 01 B4 8B 23 1E 2C CF E0 AE 27 6F 71 00 B0 42 9E 0F";
        expect(gms, 113, 262030000);
        when(chr.getFieldID()).thenReturn(262030000);
        assertEquals(Collections.singletonList("MenuModule.openStorage npc " + MenuModule.MENU_STORAGE_NPC), run(gms));
    }

    @Test
    public void autoAssignApIsType116() {
        // GMS v272 0x0355 USER_RUN_SCRIPT (15 bytes), answered by the instant-AP question: salt, type 0x74, int field 993236802
        String gms = "C3 84 04 ED C6 DE 4F 48 AB 74 00 42 97 33 3B";
        expect(gms, 116, 993236802);
        assertEquals(Collections.singletonList("AutoAbilityModule.toggle"), run(gms));
    }

    @Test
    public void autoAssignSpIsType117() {
        // GMS v272 0x0355 (11 bytes), answered by the SP Auto-Assign question: salt, type 0x75, int field 993236802
        String gms = "F8 55 8F AB D5 75 00 42 97 33 3B";
        expect(gms, 117, 993236802);
        assertEquals(Collections.singletonList("AutoSkillPointModule.toggle"), run(gms));
    }

    @Test
    public void missionGearRequestIsType120() {
        // GMS v272 0x0355 (11 bytes), answered by every Item Burning Plus mission gear: salt, type 0x78, int 0
        String gms = "37 20 00 9C 0E 78 00 00 00 00 00";
        expect(gms, 120, 0);
        assertEquals(Collections.singletonList("ItemBurningPlus.sendGear"), run(gms));
    }
}
