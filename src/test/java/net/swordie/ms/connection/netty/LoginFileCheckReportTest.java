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

/** In 178, the second file-check report the client sends right after the world pick (sibling of In 177), is discarded like GMS. */
public class LoginFileCheckReportTest {

    // gms-1113-v272-lethe-skip-arcane 2026-11-13 2020 Login.txt 20:21:15.389, first 20 bytes of the 344-byte packet
    private static final String GMS_FIRST_BYTES = "b200" + "00000000050000003400" + "44a3c53577f62746" + "9656";

    @Test
    public void opcode178IsTheLoginFileCheckReportAndTheHandlerOnlyDiscards() throws Exception {
        assertEquals(InHeader.LOGIN_FILE_CHECK_REPORT_SINK, InHeader.getInHeaderByOp((short) 178));
        Method method = ClientReportHandler.class.getMethod("handleIgnoredClientPacket", Client.class, InPacket.class);
        assertTrue(Arrays.asList(method.getAnnotation(Handler.class).ops()).contains(InHeader.LOGIN_FILE_CHECK_REPORT_SINK));
        InPacket packet = new InPacket(HexFormat.of().parseHex(GMS_FIRST_BYTES));
        assertEquals(178, packet.decodeShort());
        method.invoke(null, null, packet);
    }
}
