package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;

/**
 * Baldrix Normal's way in and phase 1's spawn, against GMS v272 End Bosses (gms-1112-v272-friend1112): Path to Baldrix
 * opens the boss window, its Enter goes to the waiting room, the Gate there to the intro, the intro to Hallowed
 * Sanctuary, where Baldrix enters at (0, 18) on the map's only floor.
 */
public class BaldrixFieldSequenceTest {

    private static final int NORMAL = 0;
    private static final int BALDRIX_UI = 34;
    // SET_FIELD (IN 0x0316) bytes 36-39, the map id
    private static final String WAITING_ROOM = "C4947018";       // 18:48:02.441
    private static final String INTRO = "30517018";              // 18:48:05.348
    private static final String HALLOWED_SANCTUARY = "94517018"; // 18:48:09.317, 18:50:10.616, 18:51:55.100
    private static final String LOBBY = "A84F7018";              // 18:52:05.277, the Gate's "Do you want to exit?"
    // CLOCK (IN 0x033C) 18:48:05.348 on entering the intro: type 2, 1200 s
    private static final String FIGHT_CLOCK = "02B0040000";
    // MOB_ENTER_FIELD (IN 0x06B9) 18:48:10.617, Baldrix 8881601: the tag, then at 269 x 0, y 18, the move action and
    // foothold 1 (Map.wz 410014100 foothold 1, -900..900 at y 18); the same at 18:50:10.617 and 18:51:55.100
    private static final String ENTER_TAG = "00" + "1300" + "626F737342616C647269785F4E6F726D616C5F";
    private static final String ENTER_SPOT = "00001200" + "02" + "0100";

    private MockedStatic<MobData> mobData;

    @Before
    public void templatesWithoutTheDatFiles() {
        mobData = mockStatic(MobData.class);
        mobData.when(() -> MobData.getMobInfoById(anyInt())).thenAnswer(call -> new MobInfo(call.getArgument(0)));
        mobData.when(() -> MobData.getMobDeepCopyById(anyInt())).thenAnswer(call -> new Mob(call.getArgument(0)));
    }

    @After
    public void releaseTemplates() {
        mobData.close();
    }

    private static int mapId(String le) {
        return ByteBuffer.wrap(HexFormat.of().parseHex(le)).order(ByteOrder.LITTLE_ENDIAN).getInt();
    }

    @Test
    public void theBossWindowsNormalEntryIsTheWaitingRoom() {
        var row = DataTable.read("boss-ui-entries").rows().stream()
                .filter(r -> r.i("boss") == BALDRIX_UI && r.i("difficulty") == NORMAL + 1).findFirst().orElseThrow();
        assertEquals(mapId(WAITING_ROOM), row.i("field"));
        assertEquals(BossConstants.BALDRIX_LOBBY, mapId(LOBBY));
    }

    @Test
    public void theWaitingRoomsGateGoesThroughTheIntroToHallowedSanctuary() {
        var row = DataTable.read("boss-waiting-rooms").rows().stream()
                .filter(r -> r.i("room") == mapId(WAITING_ROOM)).findFirst().orElseThrow();
        assertEquals(mapId(INTRO), row.i("go"));
        assertEquals(mapId(HALLOWED_SANCTUARY), row.i("fight"));
        assertEquals(ByteBuffer.wrap(HexFormat.of().parseHex(FIGHT_CLOCK), 1, 4).order(ByteOrder.LITTLE_ENDIAN).getInt(),
                row.i("clock"));
    }

    @Test
    public void phaseOneIsFoughtInHallowedSanctuary() {
        assertEquals(mapId(HALLOWED_SANCTUARY), BossConstants.BALDRIX_FIELDS[NORMAL][0]);
        assertEquals(mapId(HALLOWED_SANCTUARY), new BaldrixInstanceHelper().stages()[0].fieldId());
    }

    @Test
    public void phaseOneEntersWhereGmsHasIt() {
        List<OutPacket> sent = new ArrayList<>();
        StagedBossHelper.Stage s = new BaldrixInstanceHelper().stages()[0];
        Foothold floor = new Foothold(1, 0, 0, -900, 18, 900, 18, 0, 0, 0);
        Field field = new Field(s.fieldId()) {
            @Override
            public Foothold findFootHoldBelow(Position pos) {
                return floor;
            }
        };
        Char chr = spy(MockUtil.createChar());
        doReturn(false).when(chr).isHidden();
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        field.getChars().add(chr);
        new BaldrixInstanceHelper() {
            @Override
            protected Field getField() {
                return field;
            }
        }.spawnStage(0);
        OutPacket enter = sent.stream().filter(p -> p.getHeader() == OutHeader.MOB_ENTER_FIELD.getValue())
                .filter(p -> ByteBuffer.wrap(p.getData(), 2 + ENTER_TAG.length() / 2 + 5, 4)
                        .order(ByteOrder.LITTLE_ENDIAN).getInt() == s.holderId())
                .findFirst().orElse(null);
        assertNotNull(enter);
        byte[] data = Arrays.copyOfRange(enter.getData(), 2, enter.getData().length);
        HexFormat hex = HexFormat.of().withUpperCase();
        assertEquals(ENTER_TAG, hex.formatHex(data, 0, ENTER_TAG.length() / 2));
        Mob baldrix = field.getMobs().stream().filter(m -> m.getTemplateId() == s.holderId()).findFirst().orElseThrow();
        ByteBuffer spot = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN);
        spot.putShort((short) baldrix.getPosition().getX()).putShort((short) baldrix.getPosition().getY());
        assertEquals(ENTER_SPOT.substring(0, 8), hex.formatHex(spot.array()));
        String foothold = ENTER_SPOT.substring(10);
        assertTrue(hex.formatHex(data).matches("(..)*" + ENTER_SPOT.substring(0, 8) + ".." + foothold + ".*"));
    }
}
