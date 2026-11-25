package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.handlers.ClientReportHandler;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.HexFormat;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * In 1727 / Out 2604 (Sellas illuminantCluster launch), In 1729 (Mu Lung Dojo clear time) and In 1730 (boss debuff window).
 * GMS bytes: gms-1112-v272-friend1112 6.txt, request 18:26:24.129 (17 bytes), answer 18:26:24.179 (21 bytes).
 */
public class IlluminantClusterTest {
    private static final String REQUEST = "4DF3C600" + "0B00" + "696C6C756D696E616E7431";
    private static final String ANSWER = "00000000" + "4DF3C600" + "0B00" + "696C6C756D696E616E7431";
    private static final int CHAR_ID = 0xC6F34D;

    private static byte[] body(String hex) {
        return HexFormat.of().parseHex(hex);
    }

    @Test
    public void opcodesAreTheClientsNumbers() {
        assertEquals(InHeader.ILLUMINANT_CLUSTER_REQUEST, InHeader.getInHeaderByOp((short) 1727));
        assertEquals(InHeader.DOJANG_FLOOR_CLEAR_TIME_REPORT, InHeader.getInHeaderByOp((short) 1729));
        assertEquals(InHeader.BOSS_DEBUFF_WINDOW_REQUEST, InHeader.getInHeaderByOp((short) 1730));
        assertEquals(2604, OutHeader.ILLUMINANT_CLUSTER_RESULT.getValue());
    }

    @Test
    public void resultBytesAreTheGmsOnesAndTheClientLayout() {
        OutPacket p = UserLocal.illuminantClusterResult(0, CHAR_ID, "illuminant1");
        assertEquals(2604, p.getHeader());
        assertEquals(ANSWER, HexFormat.of().withUpperCase().formatHex(p.getData(), 2, p.getData().length));
        // the client (0x1408f5fa0): int result, int char id, string
        InPacket in = new InPacket(p.getData());
        in.decodeShort();
        assertEquals(0, in.decodeInt());
        assertEquals(CHAR_ID, in.decodeInt());
        assertEquals("illuminant1", in.decodeString());
        // the cooldown refusal: result -9999 (0xFFFFD8F1) as the client compares it (0x1431f39f0)
        assertEquals("F1D8FFFF", HexFormat.of().withUpperCase().formatHex(
                UserLocal.illuminantClusterResult(IlluminantClusterHandler.RESULT_COOLDOWN, 1, "a").getData(), 2, 6));
    }

    @Test
    public void everyMapDataObjectIsKnown() {
        assertNotNull(IlluminantClusterHandler.cluster(450016030, "illuminant1"));
        assertNotNull(IlluminantClusterHandler.cluster(450016030, "illuminant2"));
        assertNotNull(IlluminantClusterHandler.cluster(993215407, "illuminant1"));
        assertNull(IlluminantClusterHandler.cluster(450016030, "illuminant3"));
        assertNull(IlluminantClusterHandler.cluster(100000000, "illuminant1"));
    }

    private static Char charIn(int fieldId, Field[] fieldOut) {
        Field field = mock(Field.class);
        when(field.getId()).thenReturn(fieldId);
        Char chr = spy(new Char());
        chr.setId(CHAR_ID);
        doReturn(field).when(chr).getField();
        fieldOut[0] = field;
        return chr;
    }

    @Test
    public void theWholeMapGetsTheLaunchOfAnObjectOfTheMap() {
        Field[] f = new Field[1];
        Char chr = charIn(450016030, f);
        IlluminantClusterHandler.handleRequest(chr, new InPacket(body(REQUEST)));
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(f[0]).broadcastPacket(sent.capture());
        assertEquals(ANSWER, HexFormat.of().withUpperCase().formatHex(sent.getValue().getData(), 2, sent.getValue().getData().length));
    }

    @Test
    public void anObjectOfAnotherMapOrAnotherCharacterGetsNothing() {
        Field[] f = new Field[1];
        Char chr = charIn(100000000, f);
        IlluminantClusterHandler.handleRequest(chr, new InPacket(body(REQUEST)));
        Char other = charIn(450016030, f);
        other.setId(5);
        IlluminantClusterHandler.handleRequest(other, new InPacket(body(REQUEST)));
        verify(f[0], never()).broadcastPacket(any(OutPacket.class));
    }

    @Test
    public void in1729And1730AreHandledNotDropped() throws Exception {
        var report = DojoFloorClearTimeHandler.class.getMethod("handleReport", Char.class, InPacket.class);
        assertEquals(InHeader.DOJANG_FLOOR_CLEAR_TIME_REPORT, report.getAnnotation(Handler.class).op());
        var sink = ClientReportHandler.class.getMethod("handleIgnoredClientPacket", Client.class, InPacket.class);
        assertTrue(Arrays.asList(sink.getAnnotation(Handler.class).ops()).contains(InHeader.BOSS_DEBUFF_WINDOW_REQUEST));
        for (InHeader h : new InHeader[]{InHeader.ILLUMINANT_CLUSTER_REQUEST, InHeader.DOJANG_FLOOR_CLEAR_TIME_REPORT,
                InHeader.BOSS_DEBUFF_WINDOW_REQUEST}) {
            assertTrue(h + " is not on the field gate's allow list", NettyClient.FIELD_TEST_IN_ALLOW.contains(h.name()));
        }
        assertTrue(NettyClient.FIELD_TEST_OUT_ALLOW.contains("ILLUMINANT_CLUSTER_RESULT"));
        // 0x1439c67a0: 4 minutes, 4 seconds; a report without a Dojo run is read and dropped
        DojoFloorClearTimeHandler.handleReport(new Char(), new InPacket(body("0200000005000000")));
        assertArrayEquals(new int[]{2, 5}, DojoFloorClearTimeHandler.clientClock(125));
        assertArrayEquals(new int[]{0, 59}, DojoFloorClearTimeHandler.clientClock(3659));
        ClientReportHandler.handleIgnoredClientPacket(null, new InPacket(body("0100000002000000")));
    }
}
