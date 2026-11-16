package net.swordie.ms.client;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Switch Characters as GMS v272 sent it (friend v272 logs: gms-1112-v272-friend1112 Switch Char 1, and gms-1111-v272-lethe-friend 1621 Channel 1). */
public class CharacterSwitchGoldenTest {
    private static final int TARGET = 0x00D0D163;
    private static final String COOKIE = "j0R9p4oW0I4Of9xtYl8_3nktEqo~0yXxxihxih1ocl6unkpW2B8NTCXQbAtFjniL82BPKRQXCqZrHAuAdSzwlOkunzcrfYjuJh4hyE11DoQbPn2GJPO95BUy3yPHhp96A2XjUDTGbcG4EQQHJpgMFvbRQWJFVy7f457zvz9baAw_rZ4T1zFllQ7NkgxO4PanLFjGpMopztyJei";

    private static String hex(String text) {
        StringBuilder sb = new StringBuilder();
        for (char ch : text.toCharArray()) {
            sb.append(String.format("%02X", (int) ch));
        }
        return sb.toString();
    }

    @Test
    public void switchAccepted() {
        // Switch Char 1, 19:02:58.676 USER_SWITCH_CHARACTER_RESULT (opcode 634), 9 bytes
        assertBytes("7A02" + "00" + "63D1D000" + "01" + "01002E", CharacterSwitch.accepted(TARGET));
    }

    @Test
    public void cookieForTheTarget() {
        // lethe-friend 1621 Channel 1 16:21:40.167 ISSUE_RELOGIN_COOKIE, 215 bytes: the cookie, the target id and "."
        assertBytes("6801" + "CE00" + hex(COOKIE) + "63D1D000" + "01002E", CharacterSwitch.reloginCookie(COOKIE, TARGET));
    }
}
