package net.swordie.ms.connection.netty;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.ClientReportHandler;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.user.ClientRecordHandler;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HexFormat;

import static org.junit.Assert.*;

/**
 * Four v272 client requests that GMS v272 show with no reply tied to them (271.5 numbers in brackets):
 * the handler only discards them. The bytes are first samples from (272.3) and
 * / (272.1/272.2, same sizes).
 */
public class BossClientRequestSinkTest {

    private static void check(InHeader header, int opcode, String payloadHex) throws Exception {
        assertEquals(header, InHeader.getInHeaderByOp((short) opcode));
        Method method = ClientReportHandler.class.getMethod("handleIgnoredClientPacket", Client.class, InPacket.class);
        assertTrue(Arrays.asList(method.getAnnotation(Handler.class).ops()).contains(header));
        byte[] payload = HexFormat.of().parseHex(payloadHex);
        byte[] bytes = new byte[payload.length + 2];
        bytes[0] = (byte) opcode;
        bytes[1] = (byte) (opcode >> 8);
        System.arraycopy(payload, 0, bytes, 2, payload.length);
        InPacket packet = new InPacket(bytes);
        assertEquals(opcode, packet.decodeShort());
        method.invoke(null, null, packet);
    }

    /** [1729] 0x06E4 from the field entry: int type 1, (4 bytes) */
    @Test
    public void fieldEnterStateReport() throws Exception {
        check(InHeader.FIELD_ENTER_STATE_REPORT, 1764, "01000000");
    }

    /** [1115] 0x0470: char id + -1, (8 bytes) */
    @Test
    public void userStateRefreshRequest() throws Exception {
        check(InHeader.USER_STATE_REFRESH_REQUEST, 1136, "FED29A09FFFFFFFF");
    }

    /** [1354] 0x056D: mob object id, (4 bytes) */
    @Test
    public void mobStatusExpiryRequest() throws Exception {
        check(InHeader.MOB_STATUS_EXPIRY_REQUEST, 1389, "803DA900");
    }

    /** [1744] 0x06F4 (empty, erellight 272.3 bosses remote) is the boss intro Skip button. */
    @Test
    public void bossIntroSkipRequest() throws Exception {
        assertEquals(InHeader.BOSS_INTRO_SKIP_REQUEST, InHeader.getInHeaderByOp((short) 1780));
        Method sink = ClientReportHandler.class.getMethod("handleIgnoredClientPacket", Client.class, InPacket.class);
        assertFalse(Arrays.asList(sink.getAnnotation(Handler.class).ops()).contains(InHeader.BOSS_INTRO_SKIP_REQUEST));
        Method handler = ClientRecordHandler.class.getMethod("handleBossIntroSkip", Char.class, InPacket.class);
        assertEquals(InHeader.BOSS_INTRO_SKIP_REQUEST, handler.getAnnotation(Handler.class).op());
    }

    /** [1064] 0x043C: the 4 byte form. */
    @Test
    public void clientItemListStateReport() throws Exception {
        check(InHeader.CLIENT_ITEM_LIST_STATE_REPORT_1084, 1084, "03000000");
    }
}
