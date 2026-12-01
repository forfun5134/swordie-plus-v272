package net.swordie.ms.connection.netty;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.item.RaiseHandler;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

/**
 * Raise item windows (Small Bottle and the like): opening one (1932) and dragging an item onto it (1934) reach
 * RaiseHandler; the open/close flag (1933) stays discarded. Was In 1888 / 1890 on 271.5.
 */
public class RaiseRequestHeaderTest {

    private static void check(InHeader header, int opcode, String method) throws Exception {
        assertEquals(header, InHeader.getInHeaderByOp((short) opcode));
        Handler handler = RaiseHandler.class.getMethod(method, Char.class, InPacket.class).getAnnotation(Handler.class);
        assertNotNull(handler);
        assertTrue(handler.op() == header || Arrays.asList(handler.ops()).contains(header));
    }

    /** [1888] 0x0760: raise item 4220196 (4 bytes) */
    @Test
    public void raiseRefresh() throws Exception {
        check(InHeader.RAISE_REFRESH, 1932, "handleRaiseRefresh");
    }

    /** [1890] 0x0762: raise item 4220196, slot 6, item 4036503, quest 37169 (14 bytes) */
    @Test
    public void raiseIncExp() throws Exception {
        check(InHeader.RAISE_INC_EXP, 1934, "handleRaiseIncExp");
    }
}
