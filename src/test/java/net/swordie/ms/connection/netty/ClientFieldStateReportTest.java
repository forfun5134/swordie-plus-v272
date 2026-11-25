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

/** In 719, the report the client sends after every field load, is discarded like GMS (it answers none; USER_PETS_REFRESH and the field tags follow the field entry, not it). */
public class ClientFieldStateReportTest {

    // gms-1111-v272-1111-night 2026-11-11 2356 Channel 1.txt 00:27:34.195, first 20 bytes of the 243-byte packet
    private static final String GMS_FIRST_BYTES = "cf02" + "00000000" + "03000000" + "00000000" + "0D000000" + "10C2C404";

    @Test
    public void opcode719IsTheFieldStateReportAndTheHandlerOnlyDiscards() throws Exception {
        assertEquals(InHeader.CLIENT_FIELD_STATE_REPORT_SINK, InHeader.getInHeaderByOp((short) 719));
        Method method = ClientReportHandler.class.getMethod("handleIgnoredClientPacket", Client.class, InPacket.class);
        assertTrue(Arrays.asList(method.getAnnotation(Handler.class).ops()).contains(InHeader.CLIENT_FIELD_STATE_REPORT_SINK));
        InPacket packet = new InPacket(HexFormat.of().parseHex(GMS_FIRST_BYTES));
        assertEquals(719, packet.decodeShort());
        method.invoke(null, null, packet);
    }
}
