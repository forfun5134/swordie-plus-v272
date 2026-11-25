package net.swordie.ms.handlers.user;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The Luxe Sauna requests as the 272.3 client writes them (0x145dc5ad0, 0x145dc7ac0, 0x145dbd360, 0x145dbc510). */
public class LuxeSaunaHandlerTest {

    @Test
    public void chargeAndExitLevelRequestsAreOneInt() {
        byte[] body = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(3).array();
        InPacket in = new InPacket(body);

        assertEquals(3, LuxeSaunaHandler.readInt(in));
        assertEquals(0, in.getUnreadAmount());
        assertEquals(-1, LuxeSaunaHandler.readInt(new InPacket(new byte[2])));
    }

    @Test
    public void theFieldTestGateLetsTheSaunaPacketsThrough() {
        // the gate drops every In and Out packet not on its lists (server.defaults.properties test.field*Allow*):
        // without them the Charge button's In 1215 never reached the handler
        for (InHeader in : new InHeader[]{InHeader.LUXE_SAUNA_CHARGE_MP, InHeader.LUXE_SAUNA_CHARGE_COUPON,
                InHeader.LUXE_SAUNA_EXIT_LEVEL, InHeader.LUXE_SAUNA_ROOM_START, InHeader.LUXE_SAUNA_RESULT_SEEN,
                InHeader.UI_BUTTON_REQUEST}) {
            assertTrue(in.name(), NettyClient.FIELD_TEST_IN_ALLOW.contains(in.name()));
        }
        for (OutHeader out : new OutHeader[]{OutHeader.LUXE_SAUNA_EXP, OutHeader.OPEN_UI, OutHeader.SET_MAPLE_POINT}) {
            assertTrue(out.name(), NettyClient.FIELD_TEST_OUT_ALLOW.contains(out.name()));
        }
    }

    @Test
    public void roomStartIsLevelExpTicksAndEventEnd() {
        byte[] body = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(260).putLong(123_456_789_012L).putInt(1440).putLong(0x01DB_D8A0_0000_0000L).array();
        InPacket in = new InPacket(body);

        LuxeSaunaHandler.RoomStart start = LuxeSaunaHandler.readRoomStart(in);

        assertNotNull(start);
        assertEquals(260, start.level());
        assertEquals(123_456_789_012L, start.exp());
        assertEquals(1440, start.remainingTicks());
        assertEquals(0x01DB_D8A0_0000_0000L, start.eventEnd());
        assertEquals(0, in.getUnreadAmount());
        assertNull(LuxeSaunaHandler.readRoomStart(new InPacket(new byte[20])));
    }
}
