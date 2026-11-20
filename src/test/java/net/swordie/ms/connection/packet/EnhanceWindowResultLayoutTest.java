package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.ExceptionalEnchantModule;
import org.junit.Test;

import java.util.HexFormat;

import static org.junit.Assert.assertEquals;

/**
 * 272 0x145a39170 / 0x145a392f0 / 0x140858b00: the Enhance window's results as the client reads them. No GMS 272
 * sample of these replies exists, so the bytes follow the client's readers:
 * SOUL_ENCHANTER_RESULT (Out 1602): local-user case of 0x1458e5e90 -> 0x145a39170, Decode1 success, then the window's
 * Soul Weapon event type 1 (GMS 271 Soul Collection 17:46:08.448 sent 01).
 * SOUL_OPTION_RESULT (Out 1603): 0x145a392f0 (272.2 0x145a39430), Decode1 success, Decode1 destroyed, Decode4 weapon,
 * Decode4 soul, then the Soul Weapon event type 2.
 * EQUIPMENT_ENCHANT sub 107 (Exceptional tab 5): 0x1425996d0 -> 0x140858b00, Decode4 code, Decode4 type, Decode4 success.
 */
public class EnhanceWindowResultLayoutTest {

    private static String hex(net.swordie.ms.connection.OutPacket packet) {
        return HexFormat.of().formatHex(packet.getData());
    }

    @Test
    public void soulEnchanterResultIsOneByte() {
        assertEquals("4306" + "01", hex(UserPacket.soulEnchanterResult(true)));
    }

    @Test
    public void soulOptionResultIsTwoBytesAndTwoInts() {
        assertEquals("4406" + "01" + "00" + "b4161300" + "c0e42500",
                hex(UserPacket.soulOptionResult(true, false, 1250996, 2483392)));
    }

    @Test
    public void exceptionalResultIsThreeInts() {
        assertEquals("a901" + "6b" + "00000000" + "00000000" + "01000000",
                hex(ExceptionalEnchantModule.result(0, 0, true)));
        assertEquals("a901" + "6b" + "66000000" + "00000000" + "00000000",
                hex(ExceptionalEnchantModule.result(0x66, 0, false)));
    }
}
