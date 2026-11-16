package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.BossUiEntry;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import java.util.HexFormat;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The boss window's Enter block as the v272 client sends it (client 0x14040fe50: 4 1 4 1 4 1 1 1 1), alone as the
 * request, inside the message box (opcode 0x00E1) and inside the answer to it.
 */
public class BossUiRequestV272GoldenTest {

    private static final String EVENT = "1800656E7465724661696C5F656E7465724974656D436865636B";
    private static final int ZAKUM = 1, PAPULATUS = 22, CHAOS = 3, EASY = 1, NOTICE = 14;

    @Test
    public void requestReadsToTheEnd() {
        InPacket zakum = in("010000000000000000000300000000000000");
        BossUiPacket.Request request = BossUiPacket.Request.decode(zakum);
        assertEquals(new BossUiPacket.Request(ZAKUM, false, CHAOS), request);
        assertEquals(0, zakum.getUnreadAmount());

        InPacket papulatus = in("160000000000000000000100000000000000");
        assertEquals(new BossUiPacket.Request(PAPULATUS, false, EASY), BossUiPacket.Request.decode(papulatus));
        assertEquals(0, papulatus.getUnreadAmount());
    }

    @Test
    public void requestWritesTheSameBytes() {
        OutPacket out = new OutPacket();
        new BossUiPacket.Request(ZAKUM, false, CHAOS).encode(out);
        assertEquals("010000000000000000000300000000000000", HexFormat.of().formatHex(out.getData()));
    }

    @Test
    public void noticeAnswerReadsToTheEnd() {
        InPacket confirmed = in(EVENT + "1600000000000000000001000000000000000E000000160000000100000001000000");
        BossUiPacket.NoticeAnswer answer = BossUiPacket.NoticeAnswer.decode(confirmed);
        assertEquals(BossUiEntry.MISSING_ITEM_EVENT, answer.event());
        assertEquals(new BossUiPacket.Request(PAPULATUS, false, EASY), answer.request());
        assertEquals(NOTICE, answer.noticeId());
        assertTrue(answer.ok());
        assertEquals(0, confirmed.getUnreadAmount());
    }

    @Test
    public void noticeAnswerIsRefusedByItsLastInt() {
        InPacket refused = in(EVENT + "1600000000000000000001000000000000000E000000160000000100000000000000");
        assertFalse(BossUiPacket.NoticeAnswer.decode(refused).ok());
    }

    @Test
    public void missingItemNotice() {
        assertBytes(
            "E10002000000010000009700596F7520646F6E2774207365656D20746F206861"
            + "766520746865206974656D20726571756972656420746F2073756D6D6F6E205A"
            + "616B756D2E20492068617070656E20746F206861766520736F6D6520696E2068"
            + "616E642C20736F206865726520796F7520676F2E5C6E5C6E23653C5265717569"
            + "726564204974656D3E236E202369343030313031372320237434303031303137"
            + "230D0A04000000B8F91E00" + EVENT
            + "00000000010100000000000000000003000000000000000E0000000100000003"
            + "00000000000000",
            BossUiPacket.notice(BossUiEntry.missingItemNotice(BossUiEntry.NoticeText.ITEM, "Zakum", 4001017, 2030008,
                    NOTICE, ZAKUM, CHAOS, false)));
        assertBytes("E0000E000000", BossUiPacket.result(NOTICE));
    }

    @Test
    public void missingMaterialsNotice() {
        assertBytes(
            "E10002000000010000009300596F7520646F6E2774206861766520746865206D"
            + "6174657269616C73206E656564656420746F206D65657420506170756C617475"
            + "732E2049276C6C206769766520796F75207768617420492068617070656E6564"
            + "20746F2068617665206F6E206D652E5C6E5C6E23653C52657175697265642049"
            + "74656D733E236E202369343033313137392320237434303331313739230D0A04"
            + "000000BD241F00" + EVENT
            + "00000000011600000000000000000001000000000000000E0000001600000001"
            + "00000000000000",
            BossUiPacket.notice(BossUiEntry.missingItemNotice(BossUiEntry.NoticeText.MATERIALS, "Papulatus", 4031179,
                    2041021, NOTICE, PAPULATUS, EASY, false)));
    }

    private static InPacket in(String hex) {
        return new InPacket(HexFormat.of().parseHex(hex));
    }
}
