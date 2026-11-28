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
 * Class skill-side client requests that GMS answers with nothing tied to them (271.5 numbers in
 * brackets): the handler only discards them. Bytes from GMS 272.3 where it has the request, else from GMS 271.5,
 * whose layout the v272 sender keeps.
 */
public class ClassClientRequestSinkTest {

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

    /** [453] 0x01CD: type 1, mob 0x7FFF76, -1 (12 bytes) */
    @Test
    public void userDebuffObjCollision() throws Exception {
        check(InHeader.USER_DEBUFF_OBJ_COLLISION, 461, "0100000076FF7F00FFFFFFFF");
    }

    /** [923] 0x03AD: -1 only (4 bytes) */
    @Test
    public void unknownOpcode941() throws Exception {
        check(InHeader.UNKNOWN_OPCODE_941_SINK, 941, "FFFFFFFF");
    }

    /** [906] 0x039B: 0x51 (4 bytes) */
    @Test
    public void authCodeChangedReply() throws Exception {
        check(InHeader.AUTH_CODE_CHANGED_REPLY, 923, "51000000");
    }

    /** [563] 0x0233: -1 only (4 bytes) */
    @Test
    public void unknownOpcode572() throws Exception {
        check(InHeader.UNKNOWN_OPCODE_572_SINK, 572, "FFFFFFFF");
    }

    /** [430] 0x01AE: skill 61111100, 265, 0, -1 (13 bytes) */
    @Test
    public void unknownOpcode438() throws Exception {
        check(InHeader.UNKNOWN_OPCODE_438_SINK, 438, "3C7BA4030901000000FFFFFFFF");
    }

    /** [295] 0x0127: item 5010088 (4 bytes) */
    @Test
    public void unknownOpcode298() throws Exception {
        check(InHeader.UNKNOWN_OPCODE_298_SINK, 298, "A8724C00");
    }

    /** [296] 0x0128: item 5010091 (4 bytes) */
    @Test
    public void unknownOpcode299() throws Exception {
        check(InHeader.UNKNOWN_OPCODE_299_SINK, 299, "AB724C00");
    }

    /** [1889] 0x0761: object 0x406524, 1 (5 bytes) */
    @Test
    public void unknownOpcode1933() throws Exception {
        check(InHeader.UNKNOWN_OPCODE_1933_SINK, 1933, "2465400001");
    }

    /** [1890] 0x0762: object 0x406524, 6, 4036503, 37169 (14 bytes) */
    @Test
    public void unknownOpcode1934() throws Exception {
        check(InHeader.UNKNOWN_OPCODE_1934_SINK, 1934, "24654000060097973D0031910000");
    }
}
