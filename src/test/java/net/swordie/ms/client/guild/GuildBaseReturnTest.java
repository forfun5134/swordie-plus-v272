package net.swordie.ms.client.guild;

import org.junit.BeforeClass;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.handlers.user.MigrationHandler;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.field.PortalType;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.python.core.PyObject;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import java.util.Arrays;

import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Every way out of the Guild Base (Map.wz 200000301): portal out00 (pt 7, script out_guild) and the guild window's
 * Guild HQ button pressed inside (USER_FIELD_TRANSFER_REQUEST 26015). Each one warps: to the map the button was used
 * in, or to Top of the Hill (200000300) at in00 when there is no usable return map.
 */
public class GuildBaseReturnTest {
    /** Skips without the generated item and skill data (a plain `mvn package` has none). */
    @BeforeClass
    public static void needsGameData() {
        GameDataAssume.dats();
    }


    private static final int HENESYS = 100000000;
    private static final int INSTANCE_MAP = 910000000;
    private static final int TOWN = 200000300;
    private static final int TOWN_ENTRANCE_PORTAL = 11;
    private static final int RETURN_RECORD = 26010;
    private static final int EXIT_PORTAL = 3;
    /** USER_PORTAL_SCRIPT_REQUEST as the 272 client sends it (field key, name, x, y). */
    private static final byte[] OUT00_REQUEST = {0x28, 5, 0, 'o', 'u', 't', '0', '0', 0x55, 0x02, (byte) 0x8F, 0};

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final Map<Integer, Field> fields = new HashMap<>();
    private final List<OutPacket> sent = new ArrayList<>();
    private Char chr;
    private Portal arrivedAt;
    private int disposes;
    private int sentBeforeWarp = -1;
    private Guild guild = new Guild(true);
    private final List<String> chat = new ArrayList<>();

    private Field field(int id, boolean town, boolean channelField) {
        FieldInfo info = new FieldInfo(id);
        info.setTown(town);
        info.addPortal(new Portal(0, PortalType.StartPoint, "sp", 999999999, "", 0, 0, 0, 0, "", false, false, 0));
        if (id == GameConstants.GUILD_BASE) {
            info.addPortal(new Portal(EXIT_PORTAL, PortalType.PortalScript, "out00", 999999999, "", 597, 143, 0, 0,
                    "out_guild", false, false, 0));
        }
        if (id == TOWN) {
            info.addPortal(new Portal(TOWN_ENTRANCE_PORTAL, PortalType.PortalScript, "in00", 999999999, "", 0, 0, 0, 0,
                    "in_guild", false, false, 0));
        }
        Field f = new Field(id) {
            @Override
            public FieldInfo getInfo() {
                return info;
            }
        };
        f.setChannelField(channelField);
        fields.put(id, f);
        return f;
    }

    @Before
    public void setUp() {
        field(HENESYS, true, true);
        field(TOWN, true, true);
        field(GameConstants.GUILD_BASE, true, true);
        field(INSTANCE_MAP, false, false);
        field(GuildCulvert.ENTRANCE, false, true);
        chr = new Char() {
            @Override
            public Field getOrCreateFieldByCurrentInstanceType(int id) {
                return fields.get(id);
            }

            @Override
            public void warp(Field toField, Portal portal, boolean characterData) {
                arrivedAt = portal;
                sentBeforeWarp = sent.size();
                setField(toField);
            }

            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }

            @Override
            public void dispose() {
                disposes++;
            }

            @Override
            public Guild getGuild() {
                return guild;
            }

            @Override
            public void chatMessage(String msg) {
                chat.add(msg);
            }
        };
        Char template = WorldTestUtil.player(WorldType.Reboot);
        chr.setAvatarData(template.getAvatarData());
        chr.setAccount(template.getAccount());
        chr.setId(101);
        chr.setQuestManager(new QuestManager(chr));
    }

    private void enterFrom(int map) {
        chr.setField(fields.get(map));
        GuildBaseReturn.enter(chr);
        assertEquals(GameConstants.GUILD_BASE, chr.getFieldID());
    }

    private void useExitPortal() {
        try (PythonInterpreter py = new PythonInterpreter()) {
            py.set("chr", chr);
            py.exec("class Sm:\n"
                    + "    def __init__(self):\n"
                    + "        self.disposed = False\n"
                    + "    def dispose(self):\n"
                    + "        self.disposed = True\n"
                    + "sm = Sm()\n");
            py.execfile("scripts/portal/out_guild.py");
            PyObject disposed = py.eval("sm.disposed");
            assertTrue("out_guild.py ends with sm.dispose()", disposed.__nonzero__());
        }
    }

    private void pressGuildHqButton() {
        InPacket in = new InPacket(new byte[]{(byte) 0x9F, 0x65, 0, 0});
        MigrationHandler.handleUserFieldTransferRequest(chr, in);
    }

    @Test
    public void theButtonRecordsWhereTheCharacterCameFrom() {
        enterFrom(HENESYS);
        assertEquals(String.valueOf(HENESYS), chr.getQuestManager().getHiddenRecord(RETURN_RECORD));
        assertEquals("quest 26015 link, quest-ex 26015 returnMap, quest 26010 map", 3, sent.size());
    }

    @Test
    public void theExitPortalGoesBackToThatMap() {
        enterFrom(HENESYS);
        useExitPortal();
        assertEquals(HENESYS, chr.getFieldID());
    }

    /** Out00 completes quest 26010 (01 9A650000 02 FILETIME), then warps. */
    @Test
    public void theExitCompletesTheReturnRecordBeforeTheWarp() {
        enterFrom(HENESYS);
        sent.clear();
        useExitPortal();
        assertEquals(1, sent.size());
        assertEquals(1, sentBeforeWarp);
        String body = PacketBytes.hex(sent.get(0)).replace(" ", "").substring(4);
        assertEquals("quest 26010, completed, then the time", 2 * 14, body.length());
        assertEquals("019A65000002", body.substring(0, 12));
        assertEquals(String.valueOf(HENESYS), chr.getQuestManager().getHiddenRecord(RETURN_RECORD));
    }

    @Test
    public void theWayToTopOfTheHillCompletesItToo() {
        chr.setField(fields.get(GameConstants.GUILD_BASE));
        useExitPortal();
        assertEquals(TOWN, chr.getFieldID());
        assertEquals(1, sentBeforeWarp);
        assertEquals("019A65000002", PacketBytes.hex(sent.get(0)).replace(" ", "").substring(4, 16));
    }

    @Test
    public void theButtonInsideGoesBackToThatMap() {
        enterFrom(HENESYS);
        pressGuildHqButton();
        assertEquals(HENESYS, chr.getFieldID());
    }

    @Test
    public void theButtonInsideDoesNotOverwriteTheReturnMap() {
        enterFrom(HENESYS);
        GuildBaseReturn.enter(chr);
        assertEquals(String.valueOf(HENESYS), chr.getQuestManager().getHiddenRecord(RETURN_RECORD));
    }

    @Test
    public void withoutAReturnMapTheExitLeadsToTopOfTheHill() {
        chr.setField(fields.get(GameConstants.GUILD_BASE));
        useExitPortal();
        assertEquals(TOWN, chr.getFieldID());
        assertEquals(TOWN_ENTRANCE_PORTAL, arrivedAt.getId());
    }

    @Test
    public void aReturnMapThatCannotBeWarpedToLeadsToTopOfTheHill() {
        enterFrom(INSTANCE_MAP);
        useExitPortal();
        assertEquals(TOWN, chr.getFieldID());
    }

    @Test
    public void aMissingReturnMapLeadsToTopOfTheHill() {
        chr.getQuestManager().setHiddenRecord(RETURN_RECORD, "123456789");
        chr.setField(fields.get(GameConstants.GUILD_BASE));
        useExitPortal();
        assertEquals(TOWN, chr.getFieldID());
        assertEquals(0, disposes);
    }

    @Test
    public void theClientsUpKeyAtOut00StartsOutGuild() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char inBase = mock(Char.class);
        Client client = mock(Client.class);
        when(client.getChr()).thenReturn(inBase);
        when(inBase.getField()).thenReturn(fields.get(GameConstants.GUILD_BASE));
        when(inBase.getFieldID()).thenReturn(GameConstants.GUILD_BASE);
        when(inBase.getScriptManager()).thenReturn(sm);
        MigrationHandler.handleUserPortalScriptRequest(client, new InPacket(OUT00_REQUEST));
        verify(sm).startScript(EXIT_PORTAL, "out_guild", ScriptType.Portal);
    }

    @Test
    public void theV272BaseButtonRecordsClosesTheWindowAndWarps() {
        chr.setField(fields.get(HENESYS));
        assertTrue(GuildBaseReturn.onButton(chr, GuildBaseReturn.GUILD_WINDOW, GuildBaseReturn.BASE_BUTTON));
        assertEquals(GameConstants.GUILD_BASE, chr.getFieldID());
        assertEquals(String.valueOf(HENESYS), chr.getQuestManager().getHiddenRecord(RETURN_RECORD));
        assertEquals("quest 26010 map, then CLOSE_UI 1257", 2, sent.size());
        OutPacket close = sent.get(1);
        assertEquals(FieldPacket.closeUI(GuildBaseReturn.GUILD_WINDOW).getHeader(), close.getHeader());
        byte[] data = close.getData();
        assertArrayEquals(new byte[]{(byte) 0xE9, 0x04, 0, 0}, Arrays.copyOfRange(data, data.length - 4, data.length));
    }

    @Test
    public void theV272BaseButtonInsideGoesBack() {
        chr.setField(fields.get(HENESYS));
        GuildBaseReturn.onButton(chr, GuildBaseReturn.GUILD_WINDOW, GuildBaseReturn.BASE_BUTTON);
        GuildBaseReturn.onButton(chr, GuildBaseReturn.GUILD_WINDOW, GuildBaseReturn.BASE_BUTTON);
        assertEquals(HENESYS, chr.getFieldID());
    }

    @Test
    public void theV272BaseButtonNeedsAGuild() {
        guild = null;
        chr.setField(fields.get(HENESYS));
        assertTrue(GuildBaseReturn.onButton(chr, GuildBaseReturn.GUILD_WINDOW, GuildBaseReturn.BASE_BUTTON));
        assertEquals(HENESYS, chr.getFieldID());
        assertEquals(1, disposes);
    }

    /** Only Flag Race still says so; the Culvert button enters the Culvert. */
    @Test
    public void flagRaceAndCulvertSayTheyAreNotHere() {
        chr.setField(fields.get(HENESYS));
        assertTrue(GuildBaseReturn.onButton(chr, GuildBaseReturn.GUILD_WINDOW, GuildBaseReturn.FLAG_RACE_BUTTON));
        assertEquals(HENESYS, chr.getFieldID());
        assertEquals(1, chat.size());
        assertEquals(1, disposes);
    }

    /** As Daedal's "Enter the Sharenian Culvert.": quest-ex 100811 rMap, CLOSE_UI 1257, the Culvert Entrance. */
    @Test
    public void theCulvertButtonGoesToTheCulvertEntrance() {
        chr.setField(fields.get(HENESYS));
        assertTrue(GuildBaseReturn.onButton(chr, GuildBaseReturn.GUILD_WINDOW, GuildBaseReturn.CULVERT_BUTTON));
        assertEquals(GuildCulvert.ENTRANCE, chr.getFieldID());
        assertEquals(HENESYS, GuildCulvert.returnMap(chr));
        assertTrue(chat.isEmpty());
        assertEquals("quest-ex 100811, then CLOSE_UI 1257", 2, sent.size());
        assertEquals(2, sentBeforeWarp);
        assertTrue(PacketBytes.hex(sent.get(0)).replace(" ", "").contains(hexOf("rMap=" + HENESYS)));
        assertEquals(FieldPacket.closeUI(GuildBaseReturn.GUILD_WINDOW).getHeader(), sent.get(1).getHeader());
    }

    @Test
    public void theCulvertNeedsAGuild() {
        guild = null;
        chr.setField(fields.get(HENESYS));
        GuildBaseReturn.onButton(chr, GuildBaseReturn.GUILD_WINDOW, GuildBaseReturn.CULVERT_BUTTON);
        assertEquals(HENESYS, chr.getFieldID());
        assertEquals(1, disposes);
    }

    @Test
    public void theCulvertEntranceExitGoesBackWhereTheCharacterCameFrom() {
        chr.setField(fields.get(HENESYS));
        GuildBaseReturn.onButton(chr, GuildBaseReturn.GUILD_WINDOW, GuildBaseReturn.CULVERT_BUTTON);
        useCulvertExit();
        assertEquals(HENESYS, chr.getFieldID());
    }

    @Test
    public void theCulvertEntranceExitWithoutAReturnMapGoesToTheGuildBase() {
        chr.setField(fields.get(GuildCulvert.ENTRANCE));
        useCulvertExit();
        assertEquals(GameConstants.GUILD_BASE, chr.getFieldID());
    }

    @Test
    public void daedalOnlyLeadsToTheAltarFromThePath() {
        chr.setField(fields.get(GuildCulvert.ENTRANCE));
        GuildCulvert.toAltar(chr);
        assertEquals(GuildCulvert.ENTRANCE, chr.getFieldID());
        assertEquals(1, disposes);
    }

    @Test
    public void theAltarLastsTheCountdownTheFightAndTheFinish() {
        assertEquals(131, GuildCulvert.altarSeconds());
    }

    private void useCulvertExit() {
        try (PythonInterpreter py = new PythonInterpreter()) {
            py.set("chr", chr);
            py.exec("class Sm:\n"
                    + "    def __init__(self):\n"
                    + "        self.disposed = False\n"
                    + "    def getFieldID(self):\n"
                    + "        return chr.getFieldID()\n"
                    + "    def dispose(self):\n"
                    + "        self.disposed = True\n"
                    + "sm = Sm()\n");
            py.execfile("scripts/portal/gb_out.py");
            assertTrue("gb_out.py ends with sm.dispose()", py.eval("sm.disposed").__nonzero__());
        }
    }

    private static String hexOf(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            sb.append(String.format("%02X", (int) c));
        }
        return sb.toString();
    }

    @Test
    public void otherWindowsAndButtonsAreLeftAlone() {
        assertFalse(GuildBaseReturn.onButton(chr, 1799, GuildBaseReturn.BASE_BUTTON));
        assertFalse(GuildBaseReturn.onButton(chr, GuildBaseReturn.GUILD_WINDOW, 1));
    }
}
