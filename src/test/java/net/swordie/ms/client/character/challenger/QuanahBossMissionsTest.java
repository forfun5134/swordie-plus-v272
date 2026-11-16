package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.ChatType;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Quanah World boss missions, Quanah World Bosses.txt: the Damien (Normal) entry 22:24:53.335 (mission line, chat
 * line, silverCnt 3 -> 2, re-entry record "rediff=1;reTime=202611130624;reboss=15") and clear 22:30:48.772.
 */
public class QuanahBossMissionsTest {

    private static final int OPCODE_BYTES = 2;

    private static String body(OutPacket packet) {
        byte[] data = packet.getData();
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < data.length; i++) {
            sb.append(String.format("%02X", data[i] & 0xff));
        }
        return sb.toString();
    }

    private static String str(String s) {
        byte[] b = s.getBytes(StandardCharsets.US_ASCII);
        StringBuilder sb = new StringBuilder(String.format("%02X%02X", b.length & 0xff, b.length >> 8));
        for (byte x : b) {
            sb.append(String.format("%02X", x));
        }
        return sb.toString();
    }

    @Test
    public void damienAndLotusAreSilverPassMissions() {
        QuanahBossMissions.Mission damien = QuanahBossMissions.mission(15, 1);
        assertNotNull(damien);
        assertEquals(69676, damien.quest());
        assertEquals(1, damien.passes());
        assertTrue(damien.mobs().contains(8880111));
        assertEquals(69675, QuanahBossMissions.mission(13, 1).quest());
    }

    @Test
    public void missionLinesAsGmsSendsThem() {
        String challenge = String.format(QuanahBossMissions.CHALLENGE_TEXT, "Defeat Damien (Normal)");
        assertEquals("[Quanah Boss Mission] You are challenging the Defeat Damien (Normal) by Yourself mission.", challenge);
        assertEquals("0B" + str(challenge), body(WvsContext.message(MessagePacket.systemMessage(challenge))));
        assertEquals(str(challenge), body(UserPacket.scriptProgressMessage(challenge)));
        String success = String.format(QuanahBossMissions.SUCCESS_TEXT, "Defeat Damien (Normal)");
        assertEquals("[Quanah Boss Mission] You succeeded in the Defeat Damien (Normal) mission.", success);
        String used = String.format(QuanahBossMissions.PASSES_USED_TEXT, 1);
        assertEquals("0B00" + str(used), body(UserLocal.chatMsg(ChatType.SystemNotice, used)));
        assertEquals(0x6B, used.length());
    }

    @Test
    public void reEntryLastsAnHourForTheSameBossAndDifficulty() {
        Quest record = new Quest(QuanahBossMissions.RE_ENTRY, null);
        record.setQrValue("rediff=1;reTime=202611130624;reboss=15");
        LocalDateTime inside = LocalDateTime.of(2026, 11, 13, 6, 23);
        assertTrue(QuanahBossMissions.reEnters(record, 15, 1, inside));
        assertFalse(QuanahBossMissions.reEnters(record, 15, 2, inside));
        assertFalse(QuanahBossMissions.reEnters(record, 13, 1, inside));
        assertFalse(QuanahBossMissions.reEnters(record, 15, 1, LocalDateTime.of(2026, 11, 13, 6, 24)));
        assertFalse(QuanahBossMissions.reEnters(null, 15, 1, inside));
    }

    @Test
    public void silverPassesAreReadFromTheirRecord() {
        Quest record = new Quest(QuanahBossMissions.ENTRY_PASSES, null);
        record.setQrValue("silverCnt=3");
        assertEquals(3, QuanahBossMissions.silverPasses(record));
        assertEquals(0, QuanahBossMissions.silverPasses(null));
    }
}
