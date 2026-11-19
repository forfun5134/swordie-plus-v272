package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.field.LimboFieldPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

/**
 * A fall below Specter A and B's platforms on Normal, as GMS answers it (272 End Bosses 18:46:04.841): the platform
 * hit teleport, the notice, the area unlock, then the Erosion.
 */
public class LimboAreaPitTest {

    private static final int NORMAL = 0;
    private static final int CHAR_ID = 0x00CB60E8;
    /** A field id with no Map.wz image: no platforms, so the fall returns to the start point. */
    private static final int NO_MAP_DATA = 999_999_999;
    /** GMS put the player back at (691, -2); the start point stands in for the platform here. */
    private static final int BACK_X = 691;
    private static final int BACK_Y = -2;
    /** Below the platforms, where pt04 catches the fall. */
    private static final int FALL_Y = 300;
    private static final int PACKETS_PER_FALL = 4;
    private static final int PACKETS_PER_REPEAT = 2;
    private static final String GMS_TELEPORT = "2D06 22B70906 00000000 B3020000 FEFFFFFF";
    private static final String GMS_NOTICE = "B500 0B 4600 546F756368696E67206172656173206F66206F7665727768656C6D696E6720736F756C"
            + "732077696C6C206361757365207468652065726F73696F6E20746F20776F7273656E2E";
    private static final String GMS_UNLOCK = "B200";
    /** The Erosion entry after the stamp: count 1, the character, 50. */
    private static final String FIRST_FALL_EROSION = "01000000 E860CB00 32000000";

    private final List<OutPacket> sent = new CopyOnWriteArrayList<>();
    private Char chr;
    private LimboInstanceHelper helper;

    @Before
    public void setUp() throws Exception {
        chr = spy(MockUtil.createChar());
        chr.setId(CHAR_ID);
        chr.setPosition(new Position(BACK_X, FALL_Y));
        doAnswer(inv -> sent.add(inv.getArgument(0))).when(chr).write(any(OutPacket.class));
        Portal start = new Portal(0);
        start.setX(BACK_X);
        start.setY(BACK_Y);
        FieldInfo info = mock(FieldInfo.class);
        when(info.getDefaultPortal()).thenReturn(start);
        Field field = mock(Field.class);
        when(field.getId()).thenReturn(NO_MAP_DATA);
        when(field.getInfo()).thenReturn(info);
        doAnswer(inv -> sent.add(inv.getArgument(0))).when(field).broadcastPacket(any(OutPacket.class));
        Instance instance = mock(Instance.class);
        when(instance.getProperty(BossConstants.LIMBO_MODE_KEY)).thenReturn(NORMAL);
        when(instance.getField(anyInt())).thenReturn(field);
        helper = new LimboInstanceHelper();
        Method setInstance = InstanceHelper.class.getDeclaredMethod("setInstance", Instance.class);
        setInstance.setAccessible(true);
        setInstance.invoke(helper, instance);
    }

    @Test
    public void aFallAnswersInGmsOrder() {
        chr.awaitPortalAreaUnlock();
        helper.onAreaPitFall(chr);
        assertEquals(PACKETS_PER_FALL, sent.size());
        PacketBytes.assertBytes(GMS_TELEPORT, sent.get(0));
        PacketBytes.assertBytes(GMS_NOTICE, sent.get(1));
        PacketBytes.assertBytes(GMS_UNLOCK, sent.get(2));
        assertErosion(sent.get(3));
    }

    @Test
    public void aRepeatOfTheSameFallTeleportsAndUnlocksWithoutMoreErosion() {
        chr.awaitPortalAreaUnlock();
        helper.onAreaPitFall(chr);
        sent.clear();
        chr.awaitPortalAreaUnlock();
        helper.onAreaPitFall(chr);
        assertEquals(PACKETS_PER_REPEAT, sent.size());
        PacketBytes.assertBytes(GMS_TELEPORT, sent.get(0));
        PacketBytes.assertBytes(GMS_UNLOCK, sent.get(1));
    }

    @Test
    public void withoutAnAreaRequestThereIsNoUnlock() {
        helper.onAreaPitFall(chr);
        assertEquals(0, sent.stream().filter(p -> p.getHeader() == OutHeader.EXCL_REQUEST_2.getValue()).count());
    }

    private static void assertErosion(OutPacket packet) {
        assertEquals(LimboFieldPacket.erosionList(0, Map.of()).getHeader(), packet.getHeader());
        assertTrue(PacketBytes.hex(packet).replace(" ", "").endsWith(FIRST_FALL_EROSION.replace(" ", "")));
    }
}
