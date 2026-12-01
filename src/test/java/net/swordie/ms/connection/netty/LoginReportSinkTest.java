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

/**
 * Reports the v272 client sends around login that need no answer: the handler only discards them. Bytes from our own
 * server log.
 */
public class LoginReportSinkTest {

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

    @Test
    public void localeReport() throws Exception {
        check(InHeader.LOGIN_LOCALE_REPORT_SINK, 240, "0000000500656E2D5553");
    }

    @Test
    public void loginScreenReportCanBeEmpty() throws Exception {
        check(InHeader.LOGIN_SCREEN_REPORT_SINK, 219, "");
    }

    @Test
    public void fileListReport() throws Exception {
        check(InHeader.LOGIN_FILE_LIST_REPORT_SINK, 120, "55E78E4E000C866854AC030001000000");
    }

    @Test
    public void securityHandle() throws Exception {
        check(InHeader.CREATE_SECURITY_HANDLE, 161, "");
    }

    @Test
    public void opcode865() throws Exception {
        check(InHeader.UNKNOWN_OPCODE_848_SINK, 865, "00000000940D0000");
    }
}
