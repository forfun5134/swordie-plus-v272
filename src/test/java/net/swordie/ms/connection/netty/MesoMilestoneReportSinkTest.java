package net.swordie.ms.connection.netty;

import net.swordie.ms.client.Client;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.ClientReportHandler;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HexFormat;

import static org.junit.Assert.*;

/** In 1241, the report the client sends after a meso change while it holds over 9,999,999 meso, is discarded like GMS. */
public class MesoMilestoneReportSinkTest {

    private static final String BODY = "d904" + "0900" + "8096980000000000";

    @Test
    public void opcode1241IsDiscarded() throws Exception {
        assertEquals(InHeader.UNKNOWN_OPCODE_1241_SINK, InHeader.getInHeaderByOp((short) 1241));
        Method method = ClientReportHandler.class.getMethod("handleIgnoredClientPacket", Client.class, InPacket.class);
        assertTrue(Arrays.asList(method.getAnnotation(Handler.class).ops()).contains(InHeader.UNKNOWN_OPCODE_1241_SINK));
        InPacket packet = new InPacket(HexFormat.of().parseHex(BODY));
        assertEquals(1241, packet.decodeShort());
        method.invoke(null, null, packet);
    }
}
